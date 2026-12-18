package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.alarm.NextPulseSchedule
import com.example.model.CustomPulseStep
import com.example.model.PatternCodec
import com.example.model.VibrationPreset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun PulsoScreen(
    uiState: PulsoUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleHourStart: (Boolean) -> Unit,
    onSelectPreset: (VibrationPreset) -> Unit,
    onUpdateCustomStep: (Int, Long, Long) -> Unit,
    onAddCustomStep: () -> Unit,
    onRemoveCustomStep: (Int) -> Unit,
    onTestVibration: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onTickClock: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Updates clock & countdown ONLY while UI is composed in foreground.
    LaunchedEffect(uiState.isEnabled, uiState.canScheduleExactAlarms) {
        while (true) {
            onTickClock()
            delay(1_000L)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeaderSection(uiState = uiState)

                AnimatedVisibility(
                    visible = !uiState.canScheduleExactAlarms,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ExactAlarmPermissionBanner(
                        onOpenSettings = onOpenExactAlarmSettings
                    )
                }

                if (!uiState.hasVibrator) {
                    NoVibratorNotice()
                }

                HeroDialCard(uiState = uiState)

                MainSwitchesCard(
                    isEnabled = uiState.isEnabled,
                    vibrateOnHourStart = uiState.vibrateOnHourStart,
                    onToggleEnabled = onToggleEnabled,
                    onToggleHourStart = onToggleHourStart
                )

                PatternSelectorSection(
                    selectedPreset = uiState.selectedPreset,
                    customSteps = uiState.customSteps,
                    activePattern = uiState.activePattern,
                    onSelectPreset = onSelectPreset,
                    onUpdateCustomStep = onUpdateCustomStep,
                    onAddCustomStep = onAddCustomStep,
                    onRemoveCustomStep = onRemoveCustomStep,
                    onTestVibration = onTestVibration
                )

                OfflineFooter()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HeaderSection(uiState: PulsoUiState) {
    val isActive = uiState.isEnabled && uiState.canScheduleExactAlarms
    val statusText = when {
        !uiState.isEnabled -> stringResource(R.string.status_inactive)
        !uiState.canScheduleExactAlarms -> stringResource(R.string.next_pulse_permission_needed)
        uiState.vibrateOnHourStart -> stringResource(R.string.status_active_both)
        else -> stringResource(R.string.status_active)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.hero_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            shape = CircleShape,
            color = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun ExactAlarmPermissionBanner(onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.permission_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                text = stringResource(R.string.permission_banner_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
            )
            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_alarm_settings_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.permission_banner_action))
            }
        }
    }
}

@Composable
private fun NoVibratorNotice() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.no_vibrator_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HeroDialCard(uiState: PulsoUiState) {
    val isActive = uiState.isEnabled && uiState.canScheduleExactAlarms
    val nextPulse = uiState.nextPulse
    val calendar = remember(uiState.nowMillis) {
        Calendar.getInstance().apply { timeInMillis = uiState.nowMillis }
    }
    val currentMinute = calendar.get(Calendar.MINUTE)
    val currentSecond = calendar.get(Calendar.SECOND)

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_ring")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_vibration_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            } else {
                                Color.Transparent
                            },
                            Color.Transparent
                        )
                    )
                )
                .padding(vertical = 22.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(204.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PrecisionMinuteDial(
                        currentMinute = currentMinute,
                        currentSecond = currentSecond,
                        isActive = isActive,
                        includeHourStart = uiState.vibrateOnHourStart,
                        pulseAlpha = if (isActive) glowAlpha else 0.15f,
                        primaryColor = MaterialTheme.colorScheme.primary,
                        secondaryColor = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.next_pulse_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isActive && nextPulse != null) {
                            Text(
                                text = formatExactTime(nextPulse.triggerAtMillis),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("next_vibration_time")
                            )
                            Text(
                                text = formatCountdown(nextPulse.triggerAtMillis - uiState.nowMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("next_vibration_countdown")
                            )
                        } else {
                            Text(
                                text = "--:--:--",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.testTag("next_vibration_time")
                            )
                            Text(
                                text = if (!uiState.canScheduleExactAlarms) {
                                    stringResource(R.string.next_pulse_permission_needed)
                                } else {
                                    stringResource(R.string.next_pulse_paused)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }

                if (isActive && nextPulse != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (nextPulse.isHourEnd) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AlarmOn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (nextPulse.isHourEnd) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                            Text(
                                text = if (nextPulse.isHourEnd) {
                                    "Fin de hora (:59:00) · Sin sonido"
                                } else {
                                    "Inicio de hora (:00:00) · Sin sonido"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (nextPulse.isHourEnd) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrecisionMinuteDial(
    currentMinute: Int,
    currentSecond: Int,
    isActive: Boolean,
    includeHourStart: Boolean,
    pulseAlpha: Float,
    primaryColor: Color,
    secondaryColor: Color,
    trackColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 6.dp.toPx()
        val inset = 12.dp.toPx()
        val diameter = size.minDimension - inset * 2
        val topLeft = Offset(inset, inset)
        val arcSize = Size(diameter, diameter)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = diameter / 2f

        // Base ring
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        // Minute ticks around the dial
        for (tick in 0 until 60) {
            val angleRad = ((tick * 6f) - 90f) * (PI / 180.0)
            val isTarget59 = tick == 59
            val isTarget00 = tick == 0
            val isMajor = tick % 5 == 0
            val innerR = when {
                isTarget59 -> radius - 12.dp.toPx()
                isTarget00 && includeHourStart -> radius - 10.dp.toPx()
                isMajor -> radius - 7.dp.toPx()
                else -> radius - 4.dp.toPx()
            }
            val outerR = radius + 2.dp.toPx()
            val start = Offset(
                center.x + (innerR * cos(angleRad)).toFloat(),
                center.y + (innerR * sin(angleRad)).toFloat()
            )
            val end = Offset(
                center.x + (outerR * cos(angleRad)).toFloat(),
                center.y + (outerR * sin(angleRad)).toFloat()
            )
            val tickColor = when {
                isTarget59 -> primaryColor.copy(alpha = if (isActive) 1f else 0.45f)
                isTarget00 && includeHourStart -> secondaryColor.copy(alpha = if (isActive) 1f else 0.45f)
                isMajor -> trackColor.copy(alpha = 0.9f)
                else -> trackColor.copy(alpha = 0.4f)
            }
            val tickStroke = if (isTarget59 || (isTarget00 && includeHourStart)) 3.5.dp.toPx() else 1.5.dp.toPx()
            drawLine(
                color = tickColor,
                start = start,
                end = end,
                strokeWidth = tickStroke,
                cap = StrokeCap.Round
            )
        }

        // Progress arc up to current minute + seconds
        val progressMinutes = currentMinute + (currentSecond / 60f)
        val sweep = (progressMinutes / 60f) * 360f
        if (isActive) {
            drawArc(
                color = primaryColor.copy(alpha = 0.9f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Glowing marker dot at :59
        val angle59Rad = ((59f * 6f) - 90f) * (PI / 180.0)
        val markerCenter = Offset(
            center.x + (radius * cos(angle59Rad)).toFloat(),
            center.y + (radius * sin(angle59Rad)).toFloat()
        )
        drawCircle(
            color = primaryColor.copy(alpha = pulseAlpha * 0.45f),
            radius = 9.dp.toPx(),
            center = markerCenter
        )
        drawCircle(
            color = if (isActive) primaryColor else trackColor,
            radius = 4.5.dp.toPx(),
            center = markerCenter
        )
    }
}

@Composable
private fun MainSwitchesCard(
    isEnabled: Boolean,
    vibrateOnHourStart: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleHourStart: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) { onToggleEnabled(!isEnabled) }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.toggle_main_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.toggle_main_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("main_enable_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) { onToggleHourStart(!vibrateOnHourStart) }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.toggle_start_title),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.toggle_start_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = vibrateOnHourStart,
                    onCheckedChange = onToggleHourStart,
                    modifier = Modifier.testTag("hour_start_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PatternSelectorSection(
    selectedPreset: VibrationPreset,
    customSteps: List<CustomPulseStep>,
    activePattern: LongArray,
    onSelectPreset: (VibrationPreset) -> Unit,
    onUpdateCustomStep: (Int, Long, Long) -> Unit,
    onAddCustomStep: () -> Unit,
    onRemoveCustomStep: (Int) -> Unit,
    onTestVibration: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.section_pattern_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${PatternCodec.totalDurationMs(activePattern)} ms",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VibrationPreset.entries.forEach { preset ->
                    val isSelected = preset == selectedPreset
                    val previewTimings = if (preset == VibrationPreset.CUSTOM) {
                        PatternCodec.toWaveformArray(customSteps)
                    } else {
                        preset.timings
                    }
                    PatternChoiceCard(
                        preset = preset,
                        timings = previewTimings,
                        isSelected = isSelected,
                        onClick = { onSelectPreset(preset) }
                    )
                }
            }

            AnimatedVisibility(
                visible = selectedPreset == VibrationPreset.CUSTOM,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CustomPatternEditor(
                    steps = customSteps,
                    onUpdateStep = onUpdateCustomStep,
                    onAddStep = onAddCustomStep,
                    onRemoveStep = onRemoveCustomStep
                )
            }

            FilledTonalButton(
                onClick = onTestVibration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("test_vibration_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.test_vibration_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun PatternChoiceCard(
    preset: VibrationPreset,
    timings: LongArray,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .widthIn(min = 148.dp)
            .testTag("pattern_${preset.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = preset.title,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )

            WaveformMiniBar(
                timings = timings,
                activeColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                }
            )

            Text(
                text = if (preset == VibrationPreset.CUSTOM) {
                    PatternCodec.formatCsv(timings)
                } else {
                    preset.subtitle
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WaveformMiniBar(
    timings: LongArray,
    activeColor: Color
) {
    Row(
        modifier = Modifier
            .height(14.dp)
            .fillMaxWidth(0.9f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val total = timings.sum().coerceAtLeast(1L).toFloat()
        timings.forEachIndexed { index, ms ->
            if (ms > 0L) {
                val isVibrate = index % 2 == 1
                val weightFraction = (ms / total).coerceIn(0.08f, 1f)
                Box(
                    modifier = Modifier
                        .weight(weightFraction)
                        .height(if (isVibrate) 12.dp else 3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isVibrate) activeColor
                            else activeColor.copy(alpha = 0.2f)
                        )
                )
            }
        }
    }
}

@Composable
private fun CustomPatternEditor(
    steps: List<CustomPulseStep>,
    onUpdateStep: (Int, Long, Long) -> Unit,
    onAddStep: () -> Unit,
    onRemoveStep: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.custom_pattern_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.custom_pattern_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        steps.forEachIndexed { index, step ->
            CustomStepRow(
                index = index,
                step = step,
                canDelete = steps.size > 1,
                onUpdate = { pause, vib -> onUpdateStep(index, pause, vib) },
                onRemove = { onRemoveStep(index) }
            )
        }

        if (steps.size < 6) {
            OutlinedButton(
                onClick = onAddStep,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_custom_step_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.custom_pattern_add_step))
            }
        }
    }
}

@Composable
private fun CustomStepRow(
    index: Int,
    step: CustomPulseStep,
    canDelete: Boolean,
    onUpdate: (Long, Long) -> Unit,
    onRemove: () -> Unit
) {
    var pauseText by remember(step.pauseMs, index) { mutableStateOf(step.pauseMs.toString()) }
    var vibText by remember(step.vibrateMs, index) { mutableStateOf(step.vibrateMs.toString()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = pauseText,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(4)
                pauseText = filtered
                val parsed = filtered.toLongOrNull() ?: 0L
                onUpdate(parsed, step.vibrateMs)
            },
            label = { Text(if (index == 0) "Retardo (ms)" else "Pausa (ms)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("custom_pause_$index"),
            textStyle = MaterialTheme.typography.labelMedium
        )

        OutlinedTextField(
            value = vibText,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(4)
                vibText = filtered
                val parsed = filtered.toLongOrNull()?.coerceAtLeast(20L) ?: 20L
                onUpdate(step.pauseMs, parsed)
            },
            label = { Text("Vibra (ms)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("custom_vibrate_$index"),
            textStyle = MaterialTheme.typography.labelMedium
        )

        if (canDelete) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_custom_step_$index")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar pulso ${index + 1}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OfflineFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.NotificationsOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.offline_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}

private fun formatExactTime(triggerAtMillis: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(triggerAtMillis))
}

private fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "en %02d min %02d s", minutes, seconds)
}
