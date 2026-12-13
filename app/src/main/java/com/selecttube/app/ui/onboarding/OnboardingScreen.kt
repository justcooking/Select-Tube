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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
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
        state                      = state,
        onSelectMode               = viewModel::selectMode,
        onContinueClick            = viewModel::onContinueClick,
        onPasswordInputChange      = viewModel::onPasswordInputChange,
        onConfirmPasswordChange    = viewModel::onConfirmPasswordInputChange,
        onDismissPasswordDialog    = viewModel::dismissPasswordDialog,
        onSubmitParentPassword     = viewModel::submitParentPassword,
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
        modifier         = Modifier
            .fillMaxSize()
            .background(colors.surface0)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier            = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Precision monochrome emblem
            Box(
                modifier         = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.surface1)
                    .hairlineBorder(CircleShape, colors.hairlineStrong),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector        = Icons.Default.Tv,
                    contentDescription = null,
                    tint               = colors.accent,
                    modifier           = Modifier.size(30.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text      = "Select Tube",
                style     = MaterialTheme.typography.headlineMedium,
                color     = colors.textPrimary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text      = "Watch what matters. Zero leakage, subscription-only.",
                style     = MaterialTheme.typography.bodyMedium,
                color     = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(30.dp))

            ModeSelectionCard(
                title        = "For Myself",
                badge        = "ADULT MODE",
                subtitle     = "Mindful, intentional watching for digital focus.",
                icon         = Icons.Default.Person,
                bulletPoints = listOf(
                    "No passwords to remember",
                    "2-hour cooling-off wait on new channels stops binge impulses",
                    "Zero algorithms or recommendation rabbit holes",
                ),
                isSelected   = state.selectedMode == AppMode.ADULT,
                onClick      = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMode(AppMode.ADULT)
                },
            )

            Spacer(modifier = Modifier.height(14.dp))

            ModeSelectionCard(
                title        = "For My Child",
                badge        = "PARENTAL CONTROLS",
                subtitle     = "Strictly supervised, safe viewing for children.",
                icon         = Icons.Default.ChildCare,
                bulletPoints = listOf(
                    "Parent Master Password required to add channels",
                    "Block Shorts to eliminate doom-scrolling",
                    "Screen time limits and bedtime schedule locks",
                ),
                isSelected   = state.selectedMode == AppMode.CHILD,
                onClick      = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMode(AppMode.CHILD)
                },
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onContinueClick()
                },
                enabled  = !state.isCompleting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape    = RoundedCornerShape(SelectTubeRadius.Thumbnail),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor   = colors.onAccent,
                ),
            ) {
                if (state.isCompleting) {
                    CircularProgressIndicator(
                        color       = colors.onAccent,
                        modifier    = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text  = if (state.selectedMode == AppMode.ADULT) {
                            "Continue in Adult Mode"
                        } else {
                            "Set Up Parental Controls"
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }

        if (state.showPasswordDialog) {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor       = colors.textPrimary,
                unfocusedTextColor     = colors.textPrimary,
                focusedBorderColor     = colors.accent,
                unfocusedBorderColor   = colors.hairlineStrong,
                focusedLabelColor      = colors.accent,
                unfocusedLabelColor    = colors.textSecondary,
                cursorColor            = colors.accent,
            )

            AlertDialog(
                onDismissRequest = onDismissPasswordDialog,
                containerColor   = colors.surface1,
                icon             = {
                    Icon(
                        imageVector        = Icons.Default.Lock,
                        contentDescription = null,
                        tint               = colors.accent,
                        modifier           = Modifier.size(24.dp),
                    )
                },
                title            = {
                    Text(
                        text  = "Set Parent Master Password",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text             = {
                    Column(
                        modifier            = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text  = "Required whenever you add channels, adjust limits, or open Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )

                        OutlinedTextField(
                            value                = state.passwordInput,
                            onValueChange        = onPasswordInputChange,
                            label                = { Text("Parent Master Password") },
                            singleLine           = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions      = KeyboardOptions(imeAction = ImeAction.Next),
                            colors               = fieldColors,
                            modifier             = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value                = state.confirmPasswordInput,
                            onValueChange        = onConfirmPasswordChange,
                            label                = { Text("Confirm Password") },
                            singleLine           = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions      = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions      = KeyboardActions(onDone = { onSubmitParentPassword() }),
                            colors               = fieldColors,
                            modifier             = Modifier.fillMaxWidth(),
                        )

                        if (!state.passwordError.isNullOrBlank()) {
                            Text(
                                text  = state.passwordError,
                                color = colors.destructive,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
                confirmButton    = {
                    Button(
                        onClick = onSubmitParentPassword,
                        colors  = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor   = colors.onAccent,
                        ),
                    ) {
                        Text("Confirm & Start")
                    }
                },
                dismissButton    = {
                    TextButton(onClick = onDismissPasswordDialog) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                },
            )
        }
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
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    val containerColor by animateColorAsState(
        targetValue   = if (isSelected) colors.surface2 else colors.surface1,
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "modeCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue   = if (isSelected) colors.accent else colors.hairline,
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "modeCardBorder",
    )

    Surface(
        shape    = cardShape,
        color    = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .hairlineBorder(
                shape = cardShape,
                color = borderColor,
                width = if (isSelected) 1.dp else 0.5.dp,
            )
            .semantics(mergeDescendants = true) { selected = isSelected }
            .tactileClickable(role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier         = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent else colors.surface2)
                        .hairlineBorder(CircleShape, colors.hairline),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector        = icon,
                        contentDescription = null,
                        tint               = if (isSelected) colors.onAccent else colors.textSecondary,
                        modifier           = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text  = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Surface(
                            shape    = badgeShape,
                            color    = colors.surface3,
                            modifier = Modifier.hairlineBorder(badgeShape, colors.hairline),
                        ) {
                            Text(
                                text     = badge,
                                style    = SelectTubeTextStyles.SectionHeader,
                                color    = if (isSelected) colors.textPrimary else colors.textMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text  = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }

                Box(
                    modifier         = Modifier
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
                            imageVector        = Icons.Default.Check,
                            contentDescription = null,
                            tint               = colors.onAccent,
                            modifier           = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bulletPoints.forEach { point ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text  = "—  ",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) colors.textPrimary else colors.textMuted,
                        )
                        Text(
                            text  = point,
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
            state                   = OnboardingUiState(selectedMode = AppMode.ADULT),
            onSelectMode            = {},
            onContinueClick         = {},
            onPasswordInputChange   = {},
            onConfirmPasswordChange = {},
            onDismissPasswordDialog = {},
            onSubmitParentPassword  = {},
        )
    }
}
