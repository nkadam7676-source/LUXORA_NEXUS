package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AuthErrorReason
import com.example.data.security.PasswordStrength
import com.example.data.security.SecurityUtils
import com.example.ui.components.BrandLogoEmblem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassOutlineButton
import com.example.ui.components.GlowButton
import com.example.ui.components.LuxoraBackdrop
import com.example.ui.components.LuxoraTextField
import com.example.ui.components.SandboxBadge
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LuxoraStrings
import com.example.ui.theme.LuxoraCyan
import com.example.ui.theme.LuxoraMidnight
import com.example.ui.theme.LuxoraTextSecondary
import com.example.ui.theme.LuxoraViolet
import com.example.ui.theme.LuxoraWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.AuthMode

@Composable
fun AuthScreen(
    authMode: AuthMode,
    language: AppLanguage,
    strings: LuxoraStrings,
    isBusy: Boolean,
    authError: AuthErrorReason?,
    bannerMessage: String?,
    showGoogleOAuthDialog: Boolean,
    onModeChange: (AuthMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onOpenGoogleOAuth: () -> Unit,
    onDismissGoogleOAuth: () -> Unit
) {
    // Saved state survives recompositions and visibility toggles without clearing password fields!
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var localValidationErr by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = authMode != AuthMode.LOGIN) {
        onModeChange(AuthMode.LOGIN)
        localValidationErr = null
    }

    val errorText = localValidationErr ?: when (authError) {
        AuthErrorReason.INVALID_NAME -> strings.nameRequiredErr
        AuthErrorReason.INVALID_EMAIL -> strings.invalidEmailErr
        AuthErrorReason.WEAK_PASSWORD -> strings.weakPasswordErr
        AuthErrorReason.EMAIL_EXISTS -> strings.emailExistsErr
        AuthErrorReason.WRONG_CREDENTIALS -> strings.wrongCredentialsErr
        AuthErrorReason.ACCOUNT_LOCKED -> strings.accountLockedErr
        null -> null
    }

    val strength = SecurityUtils.evaluatePasswordStrength(password)
    val strengthFraction = when (strength) {
        PasswordStrength.WEAK -> 0.25f
        PasswordStrength.FAIR -> 0.50f
        PasswordStrength.STRONG -> 0.78f
        PasswordStrength.VERY_STRONG -> 1f
    }
    val strengthColor = when (strength) {
        PasswordStrength.WEAK -> StatusError
        PasswordStrength.FAIR -> StatusWarning
        PasswordStrength.STRONG -> LuxoraCyan
        PasswordStrength.VERY_STRONG -> StatusSuccess
    }
    val strengthLabel = when (strength) {
        PasswordStrength.WEAK -> strings.weak
        PasswordStrength.FAIR -> strings.fair
        PasswordStrength.STRONG -> strings.strong
        PasswordStrength.VERY_STRONG -> strings.veryStrong
    }

    LuxoraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 460.dp)) {
                // Compact language selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SandboxBadge(text = strings.sandboxBadge)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == language
                            Surface(
                                onClick = { onLanguageChange(lang) },
                                shape = CircleShape,
                                color = if (selected) LuxoraCyan.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) LuxoraCyan else Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .testTag("auth_lang_${lang.code}")
                                    .height(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = lang.code.uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) LuxoraCyan else LuxoraTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Brand Header
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BrandLogoEmblem(size = 64.dp, animated = true)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "LUXORA NEXUS",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = LuxoraWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.publicAppLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = LuxoraCyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.zeroOtpBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = LuxoraTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Mode Switch Tabs (Login / Register)
                if (authMode != AuthMode.FORGOT_PASSWORD) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(LuxoraMidnight.copy(alpha = 0.8f))
                            .padding(4.dp)
                    ) {
                        listOf(
                            AuthMode.LOGIN to strings.signIn,
                            AuthMode.REGISTER to strings.createAccount
                        ).forEach { (mode, title) ->
                            val selected = authMode == mode
                            Surface(
                                onClick = {
                                    onModeChange(mode)
                                    localValidationErr = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) LuxoraCyan.copy(alpha = 0.22f) else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, LuxoraCyan.copy(alpha = 0.6f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auth_tab_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) LuxoraWhite else LuxoraTextSecondary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                GlassCard(
                    highlightBorder = true,
                    padding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = authMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_mode_content"
                    ) { mode ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (mode == AuthMode.FORGOT_PASSWORD) {
                                Text(
                                    text = strings.resetPassword,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = LuxoraWhite
                                )
                                Text(
                                    text = strings.noMobileRequiredNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LuxoraTextSecondary
                                )
                            }

                            if (mode == AuthMode.REGISTER) {
                                LuxoraTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; localValidationErr = null },
                                    label = strings.fullName,
                                    leadingIcon = Icons.Rounded.Person,
                                    testTag = "auth_fullname_input"
                                )
                            }

                            LuxoraTextField(
                                value = email,
                                onValueChange = { email = it; localValidationErr = null },
                                label = strings.emailAddress,
                                leadingIcon = Icons.Rounded.Email,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                testTag = "auth_email_input"
                            )

                            if (mode != AuthMode.FORGOT_PASSWORD) {
                                LuxoraTextField(
                                    value = password,
                                    onValueChange = { password = it; localValidationErr = null },
                                    label = strings.password,
                                    leadingIcon = Icons.Rounded.Lock,
                                    isPassword = true,
                                    passwordVisible = passwordVisible,
                                    onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                                    showPasswordDesc = strings.showPassword,
                                    hidePasswordDesc = strings.hidePassword,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    testTag = "auth_password_input"
                                )
                            }

                            if (mode == AuthMode.REGISTER) {
                                // Password strength bar
                                if (password.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = strings.passwordStrengthLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LuxoraTextSecondary
                                            )
                                            Text(
                                                text = strengthLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = strengthColor
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { strengthFraction },
                                            color = strengthColor,
                                            trackColor = Color.White.copy(alpha = 0.1f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }

                                LuxoraTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it; localValidationErr = null },
                                    label = strings.confirmPassword,
                                    leadingIcon = Icons.Rounded.Lock,
                                    isPassword = true,
                                    passwordVisible = confirmPasswordVisible,
                                    onTogglePasswordVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
                                    showPasswordDesc = strings.showPassword,
                                    hidePasswordDesc = strings.hidePassword,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    testTag = "auth_confirm_password_input"
                                )

                                LuxoraTextField(
                                    value = referralCode,
                                    onValueChange = { referralCode = it.uppercase() },
                                    label = strings.referralCodeOptional,
                                    leadingIcon = Icons.Rounded.CardGiftcard,
                                    testTag = "auth_referral_input"
                                )
                                Text(
                                    text = strings.noMobileRequiredNote,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LuxoraCyan.copy(alpha = 0.85f)
                                )
                            }

                            if (!errorText.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StatusErrorBg,
                                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StatusError,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (!bannerMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StatusSuccessBg,
                                    border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = StatusSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = bannerMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StatusSuccess
                                        )
                                    }
                                }
                            }

                            if (isBusy) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = LuxoraCyan, modifier = Modifier.size(30.dp))
                                }
                            } else {
                                when (mode) {
                                    AuthMode.LOGIN -> {
                                        GlowButton(
                                            text = strings.signIn,
                                            onClick = {
                                                localValidationErr = null
                                                onLogin(email, password)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "login_submit_button"
                                        )
                                        TextButton(
                                            onClick = {
                                                onModeChange(AuthMode.FORGOT_PASSWORD)
                                                localValidationErr = null
                                            },
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .testTag("forgot_password_button")
                                        ) {
                                            Text(strings.forgotPassword, color = LuxoraCyan)
                                        }
                                    }
                                    AuthMode.REGISTER -> {
                                        GlowButton(
                                            text = strings.createAccount,
                                            onClick = {
                                                if (fullName.trim().length < 2) {
                                                    localValidationErr = strings.nameRequiredErr
                                                } else if (!SecurityUtils.isValidEmail(email)) {
                                                    localValidationErr = strings.invalidEmailErr
                                                } else if (SecurityUtils.evaluatePasswordStrength(password) == PasswordStrength.WEAK) {
                                                    localValidationErr = strings.weakPasswordErr
                                                } else if (password != confirmPassword) {
                                                    localValidationErr = strings.passwordMismatchErr
                                                } else {
                                                    localValidationErr = null
                                                    onRegister(fullName, email, password, referralCode)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "register_submit_button"
                                        )
                                    }
                                    AuthMode.FORGOT_PASSWORD -> {
                                        GlowButton(
                                            text = strings.sendResetLink,
                                            icon = Icons.Rounded.LockReset,
                                            onClick = {
                                                localValidationErr = null
                                                onForgotPassword(email)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "reset_submit_button"
                                        )
                                        TextButton(
                                            onClick = { onModeChange(AuthMode.LOGIN) },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(strings.backToLogin, color = LuxoraCyan)
                                        }
                                    }
                                }
                            }

                            if (mode != AuthMode.FORGOT_PASSWORD) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.12f))
                                    Text(
                                        text = "OR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LuxoraTextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.12f))
                                }
                                GlassOutlineButton(
                                    text = strings.continueWithGoogle,
                                    icon = Icons.Rounded.AccountCircle,
                                    onClick = onOpenGoogleOAuth,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "google_oauth_button"
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.sandboxBannerDesc,
                    style = MaterialTheme.typography.labelMedium,
                    color = LuxoraTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showGoogleOAuthDialog) {
        AlertDialog(
            onDismissRequest = onDismissGoogleOAuth,
            containerColor = LuxoraMidnight,
            titleContentColor = LuxoraWhite,
            textContentColor = LuxoraTextSecondary,
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusInfo) },
            title = { Text(strings.googleOAuthNoticeTitle, style = MaterialTheme.typography.titleLarge) },
            text = { Text(strings.googleOAuthNoticeBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = onDismissGoogleOAuth) {
                    Text(strings.understood, color = LuxoraCyan, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
