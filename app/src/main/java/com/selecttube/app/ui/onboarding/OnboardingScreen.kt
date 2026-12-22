package com.selecttube.app.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable

@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isComplete) {
        if (state.isComplete) {
            onOnboardingComplete()
        }
    }

    OnboardingContent(
        state = state,
        onSelectMode = viewModel::selectMode,
        onContinueClick = viewModel::onContinueClick,
        onPasswordInputChange = viewModel::onPasswordInputChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordInputChange,
        onDismissPasswordDialog = viewModel::dismissPasswordDialog,
        onSubmitParentPassword = viewModel::submitParentPassword,
    )
}

@Composable
private fun OnboardingContent(
    state: OnboardingUiState,
    onSelectMode: (AppMode) -> Unit,
    onContinueClick: () -> Unit,
    onPasswordInputChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onDismissPasswordDialog: () -> Unit,
    onSubmitParentPassword: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface0)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LiquidGlassEmptyMedallion(
                icon = Icons.Default.Tv,
                size = 76.dp,
                iconSize = 32.dp,
                iconTint = colors.accent,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Select Tube",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Watch what matters. Zero leakage, subscription-only.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(30.dp))

            ModeSelectionCard(
                title = "For Myself",
                badge = "ADULT MODE",
                subtitle = "Mindful, intentional watching for digital focus.",
                icon = Icons.Default.Person,
                bulletPoints = listOf(
                    "No passwords to remember",
                    "2-hour cooling-off wait on new channels stops binge impulses",
                    "Zero algorithms or recommendation rabbit holes",
                ),
                isSelected = state.selectedMode == AppMode.ADULT,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMode(AppMode.ADULT)
                },
            )

            Spacer(modifier = Modifier.height(14.dp))

            ModeSelectionCard(
                title = "For My Child",
                badge = "PARENTAL CONTROLS",
                subtitle = "Strictly supervised, safe viewing for children.",
                icon = Icons.Default.ChildCare,
                bulletPoints = listOf(
                    "Parent Master Password required to add channels",
                    "Block Shorts to eliminate doom-scrolling",
                    "Screen time limits and bedtime schedule locks",
                ),
                isSelected = state.selectedMode == AppMode.CHILD,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMode(AppMode.CHILD)
                },
            )

            Spacer(modifier = Modifier.height(28.dp))

            LiquidGlassPrimaryPillButton(
                text = when {
                    state.isCompleting -> "Starting..."
                    state.selectedMode == AppMode.ADULT -> "Continue in Adult Mode"
                    else -> "Set Up Parental Controls"
                },
                height = 52.dp,
                enabled = !state.isCompleting,
                onClick = onContinueClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.showPasswordDialog) {
            LiquidGlassDialog(
                onDismissRequest = onDismissPasswordDialog,
                icon = Icons.Default.Lock,
                title = "Set Parent Master Password",
                buttons = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassSecondaryPillButton(
                            text = "Cancel",
                            height = 42.dp,
                            onClick = onDismissPasswordDialog,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidGlassPrimaryPillButton(
                            text = "Confirm",
                            height = 42.dp,
                            onClick = onSubmitParentPassword,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            ) {
                Text(
                    text = "Required whenever you add channels, adjust limits, or open Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                OnboardingPasswordField(
                    value = state.passwordInput,
                    onValueChange = onPasswordInputChange,
                    placeholder = "Parent Master Password",
                    imeAction = ImeAction.Next,
                )

                OnboardingPasswordField(
                    value = state.confirmPasswordInput,
                    onValueChange = onConfirmPasswordChange,
                    placeholder = "Confirm Password",
                    imeAction = ImeAction.Done,
                    onDone = onSubmitParentPassword,
                )

                if (!state.passwordError.isNullOrBlank()) {
                    Text(
                        text = state.passwordError,
                        color = colors.destructive,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .liquidGlassShell(RoundedCornerShape(14.dp), blurRadius = 16.dp, elevation = 0.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.5.sp),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ModeSelectionCard(
    title: String,
    badge: String,
    subtitle: String,
    icon: ImageVector,
    bulletPoints: List<String>,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val cardShape = RoundedCornerShape(SelectTubeRadius.Card)

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.hairline,
        animationSpec = SelectTubeMotion.snappySpring(),
        label = "modeCardBorder",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(cardShape, blurRadius = 20.dp, elevation = 0.dp)
            .hairlineBorder(
                shape = cardShape,
                color = borderColor,
                width = if (isSelected) 1.dp else 0.5.dp,
            )
            .semantics(mergeDescendants = true) { selected = isSelected }
            .tactileClickable(role = Role.RadioButton, pressedScale = 0.98f, onClick = onClick)
            .padding(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else colors.surface2)
                        .hairlineBorder(CircleShape, colors.hairline),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) colors.onAccent else colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surface3)
                                .hairlineBorder(CircleShape, colors.hairline)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badge,
                                style = SelectTubeTextStyles.SectionHeader,
                                color = if (isSelected) colors.textPrimary else colors.textMuted,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else Color.Transparent)
                        .hairlineBorder(
                            shape = CircleShape,
                            color = if (isSelected) colors.accent else colors.hairlineStrong,
                            width = 1.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bulletPoints.forEach { point ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "—  ",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) colors.textPrimary else colors.textMuted,
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@SelectTubePreviews
@Composable
private fun OnboardingPreview() {
    SelectTubeTheme {
        OnboardingContent(
            state = OnboardingUiState(selectedMode = AppMode.ADULT),
            onSelectMode = {},
            onContinueClick = {},
            onPasswordInputChange = {},
            onConfirmPasswordChange = {},
            onDismissPasswordDialog = {},
            onSubmitParentPassword = {},
        )
    }
}
