package com.lentlog.app.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lentlog.app.data.preferences.CurrencyOption
import com.lentlog.app.data.preferences.SUPPORTED_CURRENCY_OPTIONS
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.ui.components.LentLogLogo
import com.lentlog.app.ui.components.StatusBadge
import com.lentlog.app.ui.theme.LentLogColors
import com.lentlog.app.ui.theme.LentLogTheme

private const val SETUP_STEP_COUNT = 3
private const val SAMPLE_BALANCE_MINOR = 1500_00L

@Composable
fun SetupScreen(
    currentCurrency: String,
    currentThemeMode: ThemeMode,
    isDark: Boolean,
    onSelectCurrency: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onFinishSetup: () -> Unit,
    initialStep: Int = 0,
    modifier: Modifier = Modifier
) {
    var currentStep by rememberSaveable { mutableIntStateOf(initialStep.coerceIn(0, SETUP_STEP_COUNT - 1)) }

    BackHandler(enabled = currentStep > 0) {
        currentStep -= 1
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            SetupProgressHeader(
                currentStep = currentStep,
                totalSteps = SETUP_STEP_COUNT,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideOffset: (Int) -> Int = { width -> if (forward) width / 5 else -width / 5 }
                    val exitOffset: (Int) -> Int = { width -> if (forward) -width / 6 else width / 6 }
                    (slideInHorizontally(animationSpec = tween(260), initialOffsetX = slideOffset) +
                        fadeIn(animationSpec = tween(220))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(220), targetOffsetX = exitOffset) +
                            fadeOut(animationSpec = tween(180)))
                },
                label = "setup_step_transition",
                modifier = Modifier.weight(1f)
            ) { step ->
                when (step) {
                    0 -> WelcomeStep(
                        isDark = isDark,
                        onGetStarted = { currentStep = 1 }
                    )
                    1 -> CurrencyStep(
                        selectedSymbol = currentCurrency,
                        onSelectCurrency = onSelectCurrency,
                        onBack = { currentStep = 0 },
                        onNext = { currentStep = 2 }
                    )
                    else -> ColorModeStep(
                        currencySymbol = currentCurrency,
                        selectedThemeMode = currentThemeMode,
                        isDark = isDark,
                        onSelectTheme = onSelectTheme,
                        onBack = { currentStep = 1 },
                        onFinish = onFinishSetup
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupProgressHeader(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalSteps) { index ->
                val active = index == currentStep
                val width by animateDpAsState(
                    targetValue = if (active) 24.dp else 8.dp,
                    animationSpec = tween(220),
                    label = "setup_dot_width"
                )
                val color by animateColorAsState(
                    targetValue = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = tween(220),
                    label = "setup_dot_color"
                )
                Surface(
                    modifier = Modifier
                        .width(width)
                        .height(8.dp),
                    shape = CircleShape,
                    color = color,
                    content = {}
                )
            }
        }

        Text(
            text = "${currentStep + 1} of $totalSteps",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WelcomeStep(
    isDark: Boolean,
    onGetStarted: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            LentLogLogo(
                isDark = isDark,
                modifier = Modifier.height(152.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Welcome to LentLog",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Private, offline lending tracker",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FeatureRow(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        text = "Track loans & partial repayments per person with auto-splitting"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FeatureRow(
                        icon = Icons.Rounded.Share,
                        text = "Spot overdue entries quickly and share clean unpaid balance summaries"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FeatureRow(
                        icon = Icons.Rounded.Backup,
                        text = "Local JSON & CSV backup/restore (keep your data portable)"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    FeatureRow(
                        icon = Icons.Rounded.OfflinePin,
                        iconTint = LentLogColors.semantic.settled,
                        text = "100% offline — no internet permission, no accounts, no ads"
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Button(
                onClick = onGetStarted,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(
                    text = "Get started",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    text: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CurrencyStep(
    selectedSymbol: String,
    onSelectCurrency: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Choose your default currency",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "You can change this anytime in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sample balance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyUtils.formatCurrency(SAMPLE_BALANCE_MINOR, selectedSymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SUPPORTED_CURRENCY_OPTIONS.forEach { option ->
                    CurrencyOptionRow(
                        option = option,
                        selected = option.symbol == selectedSymbol,
                        onClick = { onSelectCurrency(option.symbol) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        SetupBottomBar(
            primaryLabel = "Next",
            onBack = onBack,
            onPrimary = onNext
        )
    }
}

@Composable
private fun CurrencyOptionRow(
    option: CurrencyOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, LentLogColors.cardBorder)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = option.symbol,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = option.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = if (selected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun ColorModeStep(
    currencySymbol: String,
    selectedThemeMode: ThemeMode,
    isDark: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Choose your look",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The logo and colors adapt automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Live preview card showing the auto-switching logo and a sample loan row.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, LentLogColors.cardBorder),
                tonalElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LentLogLogo(
                        isDark = isDark,
                        modifier = Modifier.height(86.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LentLogColors.cardBorder),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Mari",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusBadge(status = LoanStatus.PENDING, compact = true)
                                }
                                Text(
                                    text = "${MoneyUtils.formatCurrency(SAMPLE_BALANCE_MINOR, currencySymbol, formatMode = LentLogColors.numberFormatMode)} left",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Lent ${MoneyUtils.formatCurrency(2500_00L, currencySymbol, formatMode = LentLogColors.numberFormatMode)} · Returned ${MoneyUtils.formatCurrency(1000_00L, currencySymbol, formatMode = LentLogColors.numberFormatMode)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { 0.4f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = LentLogColors.semantic.settled,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeOptionCard(
                    title = "System default",
                    subtitle = "Follows device theme",
                    icon = Icons.Rounded.BrightnessAuto,
                    selected = selectedThemeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectTheme(ThemeMode.SYSTEM) }
                )
                ThemeOptionCard(
                    title = "Light",
                    subtitle = "Clean light surfaces",
                    icon = Icons.Rounded.LightMode,
                    selected = selectedThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) }
                )
                ThemeOptionCard(
                    title = "Dark",
                    subtitle = "Calm dark slate surfaces",
                    icon = Icons.Rounded.DarkMode,
                    selected = selectedThemeMode == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) }
                )
                ThemeOptionCard(
                    title = "AMOLED",
                    subtitle = "Pure black canvas with crisp borders",
                    icon = Icons.Rounded.Contrast,
                    selected = selectedThemeMode == ThemeMode.AMOLED,
                    onClick = { onSelectTheme(ThemeMode.AMOLED) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        SetupBottomBar(
            primaryLabel = "Finish",
            onBack = onBack,
            onPrimary = onFinish
        )
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, LentLogColors.cardBorder)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = if (selected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SetupBottomBar(
    primaryLabel: String,
    onBack: () -> Unit,
    onPrimary: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
        ) {
            Text(
                text = "Back",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                softWrap = false
            )
        }

        Button(
            onClick = onPrimary,
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1.4f)
                .heightIn(min = 50.dp)
        ) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Preview(name = "Setup Welcome Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SetupWelcomeLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        SetupScreen(
            currentCurrency = "₹",
            currentThemeMode = ThemeMode.LIGHT,
            isDark = false,
            onSelectCurrency = {},
            onSelectTheme = {},
            onFinishSetup = {},
            initialStep = 0
        )
    }
}

@Preview(name = "Setup Welcome Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SetupWelcomeDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        SetupScreen(
            currentCurrency = "₹",
            currentThemeMode = ThemeMode.DARK,
            isDark = true,
            onSelectCurrency = {},
            onSelectTheme = {},
            onFinishSetup = {},
            initialStep = 0
        )
    }
}

@Preview(name = "Setup Currency Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SetupCurrencyPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        SetupScreen(
            currentCurrency = "₹",
            currentThemeMode = ThemeMode.SYSTEM,
            isDark = false,
            onSelectCurrency = {},
            onSelectTheme = {},
            onFinishSetup = {},
            initialStep = 1
        )
    }
}

@Preview(name = "Setup Theme Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SetupThemeDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        SetupScreen(
            currentCurrency = "₹",
            currentThemeMode = ThemeMode.DARK,
            isDark = true,
            onSelectCurrency = {},
            onSelectTheme = {},
            onFinishSetup = {},
            initialStep = 2
        )
    }
}
