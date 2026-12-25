package com.lentlog.app.ui.detail

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.NumberFormatMode
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.StatementData
import com.lentlog.app.domain.StatementEntryRow
import com.lentlog.app.domain.StatementPdfHelpers
import com.lentlog.app.domain.StatementRepaymentRow
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Offline A4 PDF statement generator backed by Android's built-in [PdfDocument].
 * Uses calm, print-friendly light colors with green strictly for paid > 0 / NIL / Settled
 * and coral-red strictly for Overdue items.
 */
object StatementPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points (72 dpi)
    private const val MARGIN_X = 32f
    private const val MARGIN_TOP = 34f
    private const val MARGIN_BOTTOM = 40f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val STATEMENTS_SUBDIR = "statements"

    // Print-friendly calm palette
    private val colorInk = Color.parseColor("#18181B")
    private val colorMuted = Color.parseColor("#5F5F67")
    private val colorHairline = Color.parseColor("#E4E4E7")
    private val colorSurface = Color.parseColor("#F4F4F5")
    private val colorSurfaceAlt = Color.parseColor("#FAFAFB")
    private val colorSettled = Color.parseColor("#1D7A4C")
    private val colorSettledBg = Color.parseColor("#E3F3EA")
    private val colorOverdue = Color.parseColor("#B33F2B")
    private val colorOverdueBg = Color.parseColor("#FBEAE6")
    private val colorPendingBg = Color.parseColor("#ECECEF")
    private val colorPendingInk = Color.parseColor("#27272A")

    // Exact column layout inside CONTENT_WIDTH (531pt)
    private const val COL_DATE_W = 54f
    private const val COL_DUE_W = 52f
    private const val COL_LENT_W = 62f
    private const val COL_PAID_W = 62f
    private const val COL_BAL_W = 62f
    private const val COL_STATUS_W = 56f
    private const val COL_GAP = 5f
    private const val COL_REMARK_W =
        CONTENT_WIDTH - COL_DATE_W - COL_DUE_W - COL_LENT_W - COL_PAID_W - COL_BAL_W - COL_STATUS_W - (COL_GAP * 6f)

    private val colDateX = MARGIN_X
    private val colDueX = colDateX + COL_DATE_W + COL_GAP
    private val colLentRight = colDueX + COL_DUE_W + COL_GAP + COL_LENT_W
    private val colPaidRight = colLentRight + COL_GAP + COL_PAID_W
    private val colBalRight = colPaidRight + COL_GAP + COL_BAL_W
    private val colStatusX = colBalRight + COL_GAP
    private val colRemarkX = colStatusX + COL_STATUS_W + COL_GAP

    private sealed class PdfBlock(val height: Float) {
        data object EntriesHeader : PdfBlock(24f)
        data class EntryRow(val row: StatementEntryRow, val rowHeight: Float, val remarkLayout: StaticLayout, val index: Int) : PdfBlock(rowHeight)
        data object TotalsRow : PdfBlock(26f)
        data object RepaymentsTitle : PdfBlock(34f)
        data object EmptyRepayments : PdfBlock(24f)
        data class RepaymentRow(val row: StatementRepaymentRow, val rowHeight: Float, val subtitleLayout: StaticLayout, val index: Int) : PdfBlock(rowHeight)
    }

    /**
     * Generates a cached PDF statement under `cacheDir/statements/`, cleans up older statement
     * files, and returns the created [File] along with its [FileProvider] content URI.
     */
    fun generateToCache(
        context: Context,
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): Pair<File, Uri> {
        val dir = File(context.cacheDir, STATEMENTS_SUBDIR).apply { mkdirs() }
        // Remove previous statement files so cache stays minimal.
        dir.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile && oldFile.extension.equals("pdf", ignoreCase = true)) {
                runCatching { oldFile.delete() }
            }
        }

        val filename = StatementPdfHelpers.sanitizePdfFilename(person.displayName, LocalDate.now())
        val targetFile = File(dir, filename)
        val data = buildData(person, currencySymbol, currentYear)

        FileOutputStream(targetFile).use { fos ->
            writePdf(data, fos, formatMode)
            fos.flush()
            runCatching { fos.fd.sync() }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )
        return targetFile to uri
    }

    /**
     * Streams a newly generated PDF statement directly to a user-selected SAF destination [Uri].
     */
    fun writeToUri(
        context: Context,
        destinationUri: Uri,
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ) {
        val data = buildData(person, currencySymbol, currentYear)
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            writePdf(data, out, formatMode)
            out.flush()
        } ?: error("Unable to open destination file.")
    }

    private fun buildData(
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int
    ): StatementData {
        val generatedAt = LocalDateTime.now().format(
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        )
        return StatementPdfHelpers.buildStatementData(
            person = person,
            currencySymbol = currencySymbol,
            currentYear = currentYear,
            generatedDateLabel = generatedAt
        )
    }

    private fun writePdf(data: StatementData, outputStream: OutputStream, formatMode: NumberFormatMode) {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 9.5f
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            textSize = 8.7f
        }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInk
            textSize = 8.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val remarkPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorMuted
            textSize = 8.3f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorHairline
            strokeWidth = 0.8f
        }

        // Pre-measure every block so exact page count ("Page X of Y") is known before rendering.
        val minEntryRowHeight = if (data.hasBothDirections) 28f else 22f
        val blocks = mutableListOf<PdfBlock>()
        blocks.add(PdfBlock.EntriesHeader)
        data.entries.forEachIndexed { idx, row ->
            val layout = StaticLayout.Builder
                .obtain(row.remark, 0, row.remark.length, remarkPaint, COL_REMARK_W.toInt().coerceAtLeast(40))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(1.2f, 1.0f)
                .setIncludePad(false)
                .build()
            val height = maxOf(minEntryRowHeight, layout.height + 12f)
            blocks.add(PdfBlock.EntryRow(row = row, rowHeight = height, remarkLayout = layout, index = idx))
        }
        blocks.add(PdfBlock.TotalsRow)
        blocks.add(PdfBlock.RepaymentsTitle)
        if (data.repayments.isEmpty()) {
            blocks.add(PdfBlock.EmptyRepayments)
        } else {
            data.repayments.forEachIndexed { idx, row ->
                val detail = buildString {
                    append("for ${row.linkedLoanDateLabel}")
                    if (data.hasBothDirections) {
                        append(if (row.direction == LoanDirection.BORROWED) " (Borrowed)" else " (Lent)")
                    }
                    if (row.linkedLoanNote.isNotBlank()) append(" · ${row.linkedLoanNote}")
                    if (row.note.isNotBlank()) append(" — ${row.note}")
                }
                val subtitleLayout = StaticLayout.Builder
                    .obtain(detail, 0, detail.length, remarkPaint, (CONTENT_WIDTH - 140f).toInt().coerceAtLeast(80))
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(1.2f, 1.0f)
                    .setIncludePad(false)
                    .build()
                val height = maxOf(28f, subtitleLayout.height + 18f)
                blocks.add(PdfBlock.RepaymentRow(row = row, rowHeight = height, subtitleLayout = subtitleLayout, index = idx))
            }
        }

        val firstPageHeaderHeight = 132f
        val contPageHeaderHeight = 36f
        val footerReserve = 28f
        val firstAvailable = PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - firstPageHeaderHeight - footerReserve
        val contAvailable = PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - contPageHeaderHeight - footerReserve

        val pageAssignments = StatementPdfHelpers.assignItemsToPages(
            itemHeights = blocks.map { it.height },
            firstPageAvailableHeight = firstAvailable,
            continuationPageAvailableHeight = contAvailable
        )
        val totalPages = (pageAssignments.maxOrNull() ?: 0) + 1

        val document = PdfDocument()
        try {
            for (pageIndex in 0 until totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                // White print-friendly background
                canvas.drawColor(Color.WHITE)

                var cursorY = if (pageIndex == 0) {
                    drawFirstPageHeader(canvas, data, formatMode, titlePaint, subtitlePaint, headerPaint, fillPaint, linePaint)
                } else {
                    drawContinuationHeader(canvas, data, sectionPaint, subtitlePaint, linePaint)
                }

                val pageBlocks = blocks.filterIndexed { i, _ -> pageAssignments[i] == pageIndex }
                var repeatedEntriesHeader = false

                for (block in pageBlocks) {
                    if (pageIndex > 0 && block is PdfBlock.EntryRow && !repeatedEntriesHeader) {
                        drawEntriesTableHeader(canvas, cursorY, data, headerPaint, fillPaint, linePaint)
                        cursorY += PdfBlock.EntriesHeader.height
                        repeatedEntriesHeader = true
                    }
                    when (block) {
                        PdfBlock.EntriesHeader -> {
                            repeatedEntriesHeader = true
                            drawEntriesTableHeader(canvas, cursorY, data, headerPaint, fillPaint, linePaint)
                        }
                        is PdfBlock.EntryRow -> {
                            drawEntryRow(canvas, cursorY, block, data, formatMode, cellPaint, fillPaint, linePaint)
                        }
                        PdfBlock.TotalsRow -> {
                            drawTotalsRow(canvas, cursorY, data, formatMode, cellBoldPaint, fillPaint, linePaint)
                        }
                        PdfBlock.RepaymentsTitle -> {
                            canvas.drawText(
                                "Repayment history (${data.repayments.size})",
                                MARGIN_X,
                                cursorY + 22f,
                                sectionPaint
                            )
                            canvas.drawLine(MARGIN_X, cursorY + 28f, MARGIN_X + CONTENT_WIDTH, cursorY + 28f, linePaint)
                        }
                        PdfBlock.EmptyRepayments -> {
                            canvas.drawText("No returns recorded yet.", MARGIN_X, cursorY + 15f, subtitlePaint)
                        }
                        is PdfBlock.RepaymentRow -> {
                            drawRepaymentRow(canvas, cursorY, block, data.currencySymbol, formatMode, cellBoldPaint, subtitlePaint, fillPaint, linePaint)
                        }
                    }
                    cursorY += block.height
                }

                drawFooter(canvas, pageIndex + 1, totalPages, subtitlePaint, linePaint)
                document.finishPage(page)
            }

            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun drawFirstPageHeader(
        canvas: Canvas,
        data: StatementData,
        formatMode: NumberFormatMode,
        titlePaint: TextPaint,
        subtitlePaint: TextPaint,
        labelPaint: TextPaint,
        fillPaint: Paint,
        linePaint: Paint
    ): Float {
        var y = MARGIN_TOP
        canvas.drawText("LentLog", MARGIN_X, y + 18f, titlePaint)
        val badgeText = "Account Statement"
        val badgeW = subtitlePaint.measureText(badgeText)
        canvas.drawText(badgeText, MARGIN_X + CONTENT_WIDTH - badgeW, y + 16f, subtitlePaint)

        y += 28f
        val personPaint = TextPaint(titlePaint).apply { textSize = 14.5f }
        canvas.drawText(data.personName, MARGIN_X, y + 14f, personPaint)
        val genText = "Generated ${data.generatedDateLabel}"
        val genW = subtitlePaint.measureText(genText)
        canvas.drawText(genText, MARGIN_X + CONTENT_WIDTH - genW, y + 13f, subtitlePaint)

        y += 26f
        // Summary strip
        val stripRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 54f)
        fillPaint.color = colorSurface
        canvas.drawRoundRect(stripRect, 8f, 8f, fillPaint)
        linePaint.color = colorHairline
        fillPaint.style = Paint.Style.STROKE
        fillPaint.color = colorHairline
        fillPaint.strokeWidth = 0.8f
        canvas.drawRoundRect(stripRect, 8f, 8f, fillPaint)
        fillPaint.style = Paint.Style.FILL

        val colW = CONTENT_WIDTH / 3f
        val valuePaint = TextPaint(titlePaint).apply { textSize = 14f }
        val x2 = MARGIN_X + colW
        val x3 = MARGIN_X + colW * 2f

        canvas.drawLine(x2, y + 10f, x2, y + 44f, linePaint)
        canvas.drawLine(x3, y + 10f, x3, y + 44f, linePaint)

        when {
            data.hasBothDirections -> {
                canvas.drawText("TO RECEIVE", MARGIN_X + 14f, y + 18f, labelPaint)
                valuePaint.color = if (data.lentRemainingMinor > 0L) colorInk else colorSettled
                val recText = if (data.lentRemainingMinor <= 0L) "NIL" else MoneyUtils.formatCurrency(data.lentRemainingMinor, data.currencySymbol, formatMode = formatMode)
                canvas.drawText(recText, MARGIN_X + 14f, y + 39f, valuePaint)

                canvas.drawText("TO PAY", x2 + 14f, y + 18f, labelPaint)
                valuePaint.color = if (data.borrowedRemainingMinor > 0L) colorInk else colorSettled
                val payText = if (data.borrowedRemainingMinor <= 0L) "NIL" else MoneyUtils.formatCurrency(data.borrowedRemainingMinor, data.currencySymbol, formatMode = formatMode)
                canvas.drawText(payText, x2 + 14f, y + 39f, valuePaint)

                val net = data.netRemainingMinor
                val netLabel = when {
                    net > 0L -> "NET (OWED TO YOU)"
                    net < 0L -> "NET (YOU OWE)"
                    else -> "NET BALANCE"
                }
                canvas.drawText(netLabel, x3 + 14f, y + 18f, labelPaint)
                valuePaint.color = when {
                    net == 0L -> colorSettled
                    data.status == LoanStatus.OVERDUE -> colorOverdue
                    else -> colorInk
                }
                val netText = if (net == 0L) "NIL" else MoneyUtils.formatCurrency(kotlin.math.abs(net), data.currencySymbol, formatMode = formatMode)
                canvas.drawText(netText, x3 + 14f, y + 39f, valuePaint)
            }
            data.hasBorrowed -> {
                canvas.drawText("TOTAL BORROWED", MARGIN_X + 14f, y + 18f, labelPaint)
                valuePaint.color = colorInk
                canvas.drawText(
                    MoneyUtils.formatCurrency(data.totalBorrowedMinor, data.currencySymbol, formatMode = formatMode),
                    MARGIN_X + 14f,
                    y + 39f,
                    valuePaint
                )

                canvas.drawText("TOTAL PAID", x2 + 14f, y + 18f, labelPaint)
                valuePaint.color = if (data.totalBorrowedPaidMinor > 0L) colorSettled else colorMuted
                canvas.drawText(
                    MoneyUtils.formatCurrency(data.totalBorrowedPaidMinor, data.currencySymbol, formatMode = formatMode),
                    x2 + 14f,
                    y + 39f,
                    valuePaint
                )

                canvas.drawText("BALANCE TO PAY", x3 + 14f, y + 18f, labelPaint)
                val balText = if (data.borrowedRemainingMinor <= 0L) {
                    "NIL"
                } else {
                    MoneyUtils.formatCurrency(data.borrowedRemainingMinor, data.currencySymbol, formatMode = formatMode)
                }
                valuePaint.color = when {
                    data.borrowedRemainingMinor <= 0L -> colorSettled
                    data.status == LoanStatus.OVERDUE -> colorOverdue
                    else -> colorInk
                }
                canvas.drawText(balText, x3 + 14f, y + 39f, valuePaint)
            }
            else -> {
                canvas.drawText("TOTAL LENT", MARGIN_X + 14f, y + 18f, labelPaint)
                valuePaint.color = colorInk
                canvas.drawText(
                    MoneyUtils.formatCurrency(data.totalLentMinor, data.currencySymbol, formatMode = formatMode),
                    MARGIN_X + 14f,
                    y + 39f,
                    valuePaint
                )

                canvas.drawText("TOTAL RETURNED", x2 + 14f, y + 18f, labelPaint)
                valuePaint.color = if (data.totalReturnedMinor > 0L) colorSettled else colorMuted
                canvas.drawText(
                    MoneyUtils.formatCurrency(data.totalReturnedMinor, data.currencySymbol, formatMode = formatMode),
                    x2 + 14f,
                    y + 39f,
                    valuePaint
                )

                canvas.drawText("BALANCE LEFT", x3 + 14f, y + 18f, labelPaint)
                val balText = if (data.remainingMinor <= 0L) {
                    "NIL"
                } else {
                    MoneyUtils.formatCurrency(data.remainingMinor, data.currencySymbol, formatMode = formatMode)
                }
                valuePaint.color = when {
                    data.remainingMinor <= 0L -> colorSettled
                    data.status == LoanStatus.OVERDUE -> colorOverdue
                    else -> colorInk
                }
                canvas.drawText(balText, x3 + 14f, y + 39f, valuePaint)
            }
        }

        y += 70f
        val entriesTitlePaint = TextPaint(titlePaint).apply { textSize = 11.5f }
        canvas.drawText("Entries (${data.entries.size})", MARGIN_X, y + 2f, entriesTitlePaint)
        return y + 10f
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        data: StatementData,
        sectionPaint: TextPaint,
        subtitlePaint: TextPaint,
        linePaint: Paint
    ): Float {
        val y = MARGIN_TOP
        canvas.drawText("LentLog – ${data.personName} (continued)", MARGIN_X, y + 14f, sectionPaint)
        val genW = subtitlePaint.measureText(data.generatedDateLabel)
        canvas.drawText(data.generatedDateLabel, MARGIN_X + CONTENT_WIDTH - genW, y + 14f, subtitlePaint)
        canvas.drawLine(MARGIN_X, y + 22f, MARGIN_X + CONTENT_WIDTH, y + 22f, linePaint)
        return y + 34f
    }

    private fun drawEntriesTableHeader(
        canvas: Canvas,
        y: Float,
        data: StatementData,
        headerPaint: TextPaint,
        fillPaint: Paint,
        linePaint: Paint
    ) {
        val currencySymbol = data.currencySymbol
        val amtLabel = when {
            data.hasBothDirections -> "Amt ($currencySymbol)"
            data.hasBorrowed -> "Borrowed ($currencySymbol)"
            else -> "Lent ($currencySymbol)"
        }
        fillPaint.color = colorSurface
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + PdfBlock.EntriesHeader.height, fillPaint)
        val baseY = y + 15.5f
        canvas.drawText("Date", colDateX + 4f, baseY, headerPaint)
        canvas.drawText("Due", colDueX, baseY, headerPaint)
        drawRightAligned(canvas, amtLabel, colLentRight, baseY, headerPaint)
        drawRightAligned(canvas, "Paid ($currencySymbol)", colPaidRight, baseY, headerPaint)
        drawRightAligned(canvas, "Bal ($currencySymbol)", colBalRight, baseY, headerPaint)
        drawCentered(canvas, "Status", colStatusX + COL_STATUS_W / 2f, baseY, headerPaint)
        canvas.drawText("Remark", colRemarkX, baseY, headerPaint)
        canvas.drawLine(MARGIN_X, y + PdfBlock.EntriesHeader.height, MARGIN_X + CONTENT_WIDTH, y + PdfBlock.EntriesHeader.height, linePaint)
    }

    private fun drawEntryRow(
        canvas: Canvas,
        y: Float,
        block: PdfBlock.EntryRow,
        data: StatementData,
        formatMode: NumberFormatMode,
        cellPaint: TextPaint,
        fillPaint: Paint,
        linePaint: Paint
    ) {
        val row = block.row
        val currencySymbol = data.currencySymbol
        if (block.index % 2 == 1) {
            fillPaint.color = colorSurfaceAlt
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + block.rowHeight, fillPaint)
        }
        val baseY = y + 13.5f
        val isSettled = row.status == LoanStatus.SETTLED
        val isOverdue = row.status == LoanStatus.OVERDUE

        cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        cellPaint.color = if (isSettled) colorMuted else colorInk
        canvas.drawText(row.dateLabel, colDateX + 4f, baseY, cellPaint)
        if (data.hasBothDirections) {
            val microPaint = TextPaint(cellPaint).apply {
                textSize = 6.9f
                color = colorMuted
            }
            canvas.drawText(row.direction.shortLabel, colDateX + 4f, baseY + 8.5f, microPaint)
        }

        cellPaint.color = if (isOverdue) colorOverdue else colorMuted
        canvas.drawText(row.dueLabel, colDueX, baseY, cellPaint)

        cellPaint.color = if (isSettled) colorMuted else colorInk
        drawRightAligned(canvas, MoneyUtils.formatAmount(row.lentMinor, currencySymbol, formatMode = formatMode), colLentRight, baseY, cellPaint)

        cellPaint.color = when {
            isSettled -> colorMuted
            row.paidMinor > 0L -> colorSettled
            else -> colorMuted
        }
        drawRightAligned(canvas, MoneyUtils.formatAmount(row.paidMinor, currencySymbol, formatMode = formatMode), colPaidRight, baseY, cellPaint)

        cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val balStr = if (row.balanceMinor <= 0L) "NIL" else MoneyUtils.formatAmount(row.balanceMinor, currencySymbol, formatMode = formatMode)
        cellPaint.color = when {
            row.balanceMinor <= 0L -> colorSettled
            isOverdue -> colorOverdue
            else -> colorInk
        }
        drawRightAligned(canvas, balStr, colBalRight, baseY, cellPaint)
        cellPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        drawStatusPill(canvas, colStatusX + 2f, y + 5.5f, COL_STATUS_W - 4f, 12.5f, row.status, fillPaint)

        canvas.save()
        canvas.translate(colRemarkX, y + 5.8f)
        block.remarkLayout.draw(canvas)
        canvas.restore()

        canvas.drawLine(MARGIN_X, y + block.rowHeight, MARGIN_X + CONTENT_WIDTH, y + block.rowHeight, linePaint)
    }

    private fun drawTotalsRow(
        canvas: Canvas,
        y: Float,
        data: StatementData,
        formatMode: NumberFormatMode,
        cellBoldPaint: TextPaint,
        fillPaint: Paint,
        linePaint: Paint
    ) {
        fillPaint.color = colorSurface
        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + PdfBlock.TotalsRow.height, fillPaint)
        val baseY = y + 16.5f

        cellBoldPaint.color = colorInk
        if (data.hasBothDirections) {
            canvas.drawText("Net", colDateX + 4f, baseY, cellBoldPaint)
            val net = data.netRemainingMinor
            val balText = if (net == 0L) "NIL" else MoneyUtils.formatAmount(kotlin.math.abs(net), data.currencySymbol, formatMode = formatMode)
            cellBoldPaint.color = if (net == 0L) colorSettled else colorInk
            drawRightAligned(canvas, balText, colBalRight, baseY, cellBoldPaint)
            val notePaint = TextPaint(cellBoldPaint).apply {
                textSize = 7.8f
                color = if (net == 0L) colorSettled else colorMuted
            }
            val note = when {
                net > 0L -> "Owed to you"
                net < 0L -> "You owe"
                else -> "Even"
            }
            canvas.drawText(note, colRemarkX, baseY, notePaint)
        } else if (data.hasBorrowed) {
            canvas.drawText("Total", colDateX + 4f, baseY, cellBoldPaint)
            drawRightAligned(canvas, MoneyUtils.formatAmount(data.totalBorrowedMinor, data.currencySymbol, formatMode = formatMode), colLentRight, baseY, cellBoldPaint)

            cellBoldPaint.color = if (data.totalBorrowedPaidMinor > 0L) colorSettled else colorMuted
            drawRightAligned(canvas, MoneyUtils.formatAmount(data.totalBorrowedPaidMinor, data.currencySymbol, formatMode = formatMode), colPaidRight, baseY, cellBoldPaint)

            val balText = if (data.borrowedRemainingMinor <= 0L) "NIL" else MoneyUtils.formatAmount(data.borrowedRemainingMinor, data.currencySymbol, formatMode = formatMode)
            cellBoldPaint.color = if (data.borrowedRemainingMinor <= 0L) colorSettled else colorInk
            drawRightAligned(canvas, balText, colBalRight, baseY, cellBoldPaint)
        } else {
            canvas.drawText("Total", colDateX + 4f, baseY, cellBoldPaint)
            drawRightAligned(canvas, MoneyUtils.formatAmount(data.totalLentMinor, data.currencySymbol, formatMode = formatMode), colLentRight, baseY, cellBoldPaint)

            cellBoldPaint.color = if (data.totalReturnedMinor > 0L) colorSettled else colorMuted
            drawRightAligned(canvas, MoneyUtils.formatAmount(data.totalReturnedMinor, data.currencySymbol, formatMode = formatMode), colPaidRight, baseY, cellBoldPaint)

            val balText = if (data.remainingMinor <= 0L) "NIL" else MoneyUtils.formatAmount(data.remainingMinor, data.currencySymbol, formatMode = formatMode)
            cellBoldPaint.color = if (data.remainingMinor <= 0L) colorSettled else colorInk
            drawRightAligned(canvas, balText, colBalRight, baseY, cellBoldPaint)
        }

        drawStatusPill(canvas, colStatusX + 2f, y + 6.5f, COL_STATUS_W - 4f, 12.5f, data.status, fillPaint)
        canvas.drawLine(MARGIN_X, y + PdfBlock.TotalsRow.height, MARGIN_X + CONTENT_WIDTH, y + PdfBlock.TotalsRow.height, linePaint)
    }

    private fun drawRepaymentRow(
        canvas: Canvas,
        y: Float,
        block: PdfBlock.RepaymentRow,
        currencySymbol: String,
        formatMode: NumberFormatMode,
        cellBoldPaint: TextPaint,
        subtitlePaint: TextPaint,
        fillPaint: Paint,
        linePaint: Paint
    ) {
        val row = block.row
        if (block.index % 2 == 1) {
            fillPaint.color = colorSurfaceAlt
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + block.rowHeight, fillPaint)
        }
        cellBoldPaint.color = colorSettled
        val verb = if (row.direction == LoanDirection.BORROWED) "paid back" else "received"
        canvas.drawText(
            "${MoneyUtils.formatCurrency(row.amountMinor, currencySymbol, formatMode = formatMode)} $verb",
            MARGIN_X + 4f,
            y + 13.5f,
            cellBoldPaint
        )
        drawRightAligned(canvas, row.dateLabel, MARGIN_X + CONTENT_WIDTH - 4f, y + 13.5f, subtitlePaint)

        canvas.save()
        canvas.translate(MARGIN_X + 4f, y + 17f)
        block.subtitleLayout.draw(canvas)
        canvas.restore()

        canvas.drawLine(MARGIN_X, y + block.rowHeight, MARGIN_X + CONTENT_WIDTH, y + block.rowHeight, linePaint)
    }

    private fun drawStatusPill(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        status: LoanStatus,
        fillPaint: Paint
    ) {
        val (label, bg, fg) = when (status) {
            LoanStatus.SETTLED -> Triple("Settled", colorSettledBg, colorSettled)
            LoanStatus.OVERDUE -> Triple("Overdue", colorOverdueBg, colorOverdue)
            LoanStatus.PENDING -> Triple("Pending", colorPendingBg, colorPendingInk)
        }
        fillPaint.color = bg
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), 6f, 6f, fillPaint)

        val pillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fg
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        drawCentered(canvas, label, x + w / 2f, y + h - 3.6f, pillPaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        subtitlePaint: TextPaint,
        linePaint: Paint
    ) {
        val footerY = PAGE_HEIGHT - MARGIN_BOTTOM + 14f
        canvas.drawLine(MARGIN_X, footerY - 14f, MARGIN_X + CONTENT_WIDTH, footerY - 14f, linePaint)
        val footerPaint = TextPaint(subtitlePaint).apply { textSize = 8f }
        canvas.drawText("Generated offline by LentLog", MARGIN_X, footerY, footerPaint)
        drawRightAligned(canvas, "Page $pageNumber of $totalPages", MARGIN_X + CONTENT_WIDTH, footerY, footerPaint)
    }

    private fun drawRightAligned(canvas: Canvas, text: String, rightX: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, rightX - w, baselineY, paint)
    }

    private fun drawCentered(canvas: Canvas, text: String, centerX: Float, baselineY: Float, paint: Paint) {
        val w = paint.measureText(text)
        canvas.drawText(text, centerX - w / 2f, baselineY, paint)
    }
}
