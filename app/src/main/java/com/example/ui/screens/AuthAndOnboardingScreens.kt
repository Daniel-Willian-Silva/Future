package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.AppErrorLogger
import com.example.core.SystemErrorCategory
import com.example.core.computeAgeYears
import com.example.core.normalizeBirthDateIso
import com.example.data.repository.AuthManager
import com.example.domain.model.UserProfile
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.FutureLogoWordmark
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.PlanetaryArcBackdrop
import com.example.ui.theme.futureColors

@Composable
fun AuthScreen(
    rememberMe: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isCreateAccountMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var copiedError by remember { mutableStateOf(false) }
    LaunchedEffect(errorMessage) { copiedError = false }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    val submitEmailPassword: () -> Unit = {
        errorMessage = null
        infoMessage = null
        if (isCreateAccountMode && passwordInput != confirmPasswordInput) {
            errorMessage = "As senhas informadas não coincidem."
        } else {
            isLoading = true
            if (isCreateAccountMode) {
                AuthManager.createAccountWithEmailPassword(
                    email = emailInput,
                    password = passwordInput,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    }
                )
            } else {
                AuthManager.signInWithEmailPassword(
                    email = emailInput,
                    password = passwordInput,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    }
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedEntrance(delayMillis = 40) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FutureLogoWordmark(
                        titleSize = 40.sp,
                        subtitleSize = 9.5.sp,
                        centered = true,
                        showEmblem = true
                    )
                    Spacer(Modifier.height(10.dp))
                    FutureTagChip(
                        label = "O FUTURO COMEÇA AQUI",
                        selected = false
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            AnimatedEntrance(delayMillis = 120) {
                NeonBorderCard(
                    modifier = Modifier.widthIn(max = 460.dp),
                    brightBorder = true,
                    cornerRadius = 18.dp
                ) {
                    Text(
                        text = "VOCÊ PRECISA EVOLUIR",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.accentGlow,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isCreateAccountMode) "Criar conta na FUTURE" else "Entrar na FUTURE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FutureTagChip(
                            label = "Entrar",
                            selected = !isCreateAccountMode,
                            onClick = {
                                isCreateAccountMode = false
                                errorMessage = null
                                infoMessage = null
                            },
                            modifier = Modifier.testTag("auth_mode_login_tab")
                        )
                        FutureTagChip(
                            label = "Criar conta",
                            selected = isCreateAccountMode,
                            onClick = {
                                isCreateAccountMode = true
                                errorMessage = null
                                infoMessage = null
                            },
                            modifier = Modifier.testTag("auth_mode_signup_tab")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isCreateAccountMode) {
                            "Crie uma senha exclusiva para acessar a FUTURE com seu Gmail/e-mail."
                        } else {
                            "Use a senha criada aqui na FUTURE ou entre direto pelo botão do Google abaixo."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text("Gmail ou E-mail") },
                        placeholder = { Text("seunome@gmail.com") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = null, tint = c.textSecondary)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input")
                    )

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Senha") },
                        placeholder = { Text("Mínimo 6 caracteres") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.textSecondary)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
                                    tint = c.textSecondary
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isCreateAccountMode) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isCreateAccountMode && !isLoading && !isGoogleLoading) {
                                    submitEmailPassword()
                                }
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    if (isCreateAccountMode) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmPasswordInput,
                            onValueChange = { confirmPasswordInput = it },
                            label = { Text("Confirmar senha") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = c.textSecondary)
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!isLoading && !isGoogleLoading) submitEmailPassword()
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = futureTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_confirm_password_input")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    isLoading = true
                                    AuthManager.sendPasswordReset(
                                        email = emailInput,
                                        scope = scope,
                                        onSuccess = { msg ->
                                            isLoading = false
                                            infoMessage = msg
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        }
                                    )
                                },
                                enabled = !isLoading && !isGoogleLoading,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text("Esqueci minha senha", color = c.accentGlow, fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    FuturePrimaryButton(
                        text = if (isCreateAccountMode) "Criar Conta com E-mail" else "Entrar com Gmail e Senha",
                        isLoading = isLoading,
                        enabled = !isGoogleLoading,
                        onClick = submitEmailPassword,
                        modifier = Modifier.testTag("email_sign_in_button")
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(color = c.divider, modifier = Modifier.weight(1f))
                        Text(
                            text = "  ou  ",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textMuted
                        )
                        HorizontalDivider(color = c.divider, modifier = Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(14.dp))

                    FutureOutlinedButton(
                        text = if (isGoogleLoading) "Conectando com Google..." else "Continuar com Google",
                        enabled = !isLoading && !isGoogleLoading,
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isGoogleLoading = true
                            AuthManager.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMessage = msg
                                    AppErrorLogger.logError(
                                        context = context,
                                        category = SystemErrorCategory.AUTH,
                                        component = "AuthScreen",
                                        description = msg
                                    )
                                },
                                scope = scope,
                                onAuthCancelled = { detail ->
                                    isGoogleLoading = false
                                    val extra = detail?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                    errorMessage = "Login Google não concluído$extra. Selecione sua conta Google para continuar."
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    )

                    if (infoMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = infoMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.success
                        )
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = c.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, c.error.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                SelectionContainer {
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.error
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(errorMessage.orEmpty()))
                                            copiedError = true
                                        },
                                        modifier = Modifier.testTag("copy_auth_error_button")
                                    ) {
                                        Icon(
                                            imageVector = if (copiedError) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                                            contentDescription = "Copiar mensagem de erro",
                                            tint = c.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (copiedError) "Erro copiado!" else "Copiar erro",
                                            color = c.error,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onRememberMeChange(!rememberMe) }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = onRememberMeChange,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = c.primaryCtaBg,
                                    checkmarkColor = c.textOnPrimaryCta,
                                    uncheckedColor = c.textSecondary
                                ),
                                modifier = Modifier.testTag("remember_checkbox")
                            )
                            Text(
                                text = "Lembrar sessão",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = "Privacidade & LGPD",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.accentGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showPrivacyDialog = true }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("privacy_info_button")
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        LgpdPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
fun OnboardingLgpdScreen(
    uid: String,
    initialName: String,
    initialEmail: String,
    initialPhotoUrl: String?,
    isSaving: Boolean = false,
    serverError: String? = null,
    onSaveProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit = {}
) {
    val c = MaterialTheme.futureColors
    var fullName by remember { mutableStateOf(initialName) }
    var birthDate by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var guardianEmail by remember { mutableStateOf("") }
    var guardianConsent by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    var privacyAccepted by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showPolicy by remember { mutableStateOf(false) }

    val computedAge = remember(birthDate) { computeAgeYears(birthDate) }
    val isMinor = (computedAge ?: 18) < 18

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        PlanetaryArcBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FutureLogoWordmark(titleSize = 26.sp, subtitleSize = 8.sp, centered = true)
            Spacer(Modifier.height(20.dp))

            AnimatedEntrance {
                NeonBorderCard(
                    modifier = Modifier.widthIn(max = 520.dp),
                    brightBorder = true
                ) {
                    Text(
                        text = "Complete seu cadastro FUTURE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "A FUTURE atende alunos a partir dos 6 anos com proteção de dados (LGPD) e supervisão para menores.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )

                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nome completo") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Data de nascimento (DD/MM/AAAA ou AAAA-MM-DD)") },
                        placeholder = { Text("Ex: 20/05/2005 ou 2005-05-20") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_birthdate_input")
                    )

                    if (computedAge != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (computedAge < 6) {
                                "Idade calculada: $computedAge anos (mínimo 6 anos)."
                            } else if (isMinor) {
                                "Idade: $computedAge anos — Conta assistida por responsável legal (LGPD)."
                            } else {
                                "Idade: $computedAge anos — Conta adulto."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (computedAge < 6) c.error else c.accentGlow
                        )
                    }

                    if (isMinor && computedAge != null && computedAge >= 6) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            color = c.surfaceGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.32f else 0.80f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Proteção de menores",
                                        tint = c.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Autorização do Responsável (Menor de 18 anos)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.textPrimary
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = guardianName,
                                    onValueChange = { guardianName = it },
                                    label = { Text("Nome completo do responsável") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = guardianEmail,
                                    onValueChange = { guardianEmail = it },
                                    label = { Text("E-mail do responsável") },
                                    singleLine = true,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { guardianConsent = !guardianConsent }
                                ) {
                                    Checkbox(
                                        checked = guardianConsent,
                                        onCheckedChange = { guardianConsent = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = c.primaryCtaBg,
                                            checkmarkColor = c.textOnPrimaryCta
                                        )
                                    )
                                    Text(
                                        text = "Sou o responsável legal e autorizo o uso educacional e eventuais compras supervisionadas.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { termsAccepted = !termsAccepted }
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = c.primaryCtaBg, checkmarkColor = c.textOnPrimaryCta),
                            modifier = Modifier.testTag("onboarding_terms_checkbox")
                        )
                        Text(
                            text = "Li e aceito os Termos de Uso da FUTURE.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { privacyAccepted = !privacyAccepted }
                    ) {
                        Checkbox(
                            checked = privacyAccepted,
                            onCheckedChange = { privacyAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = c.primaryCtaBg, checkmarkColor = c.textOnPrimaryCta),
                            modifier = Modifier.testTag("onboarding_privacy_checkbox")
                        )
                        Text(
                            text = "Aceito a Política de Privacidade (LGPD).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }

                    TextButton(onClick = { showPolicy = true }) {
                        Text("Ler Política de Privacidade e Termos completos", color = c.textSecondary)
                    }

                    val displayedError = errorText ?: serverError
                    if (displayedError != null) {
                        Text(
                            text = displayedError,
                            color = c.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(8.dp))

                    FuturePrimaryButton(
                        text = "Concluir Cadastro",
                        isLoading = isSaving,
                        leadingIcon = {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        onClick = {
                            val cleanName = fullName.trim().take(120)
                            val normalizedDate = normalizeBirthDateIso(birthDate)
                            val age = normalizedDate?.let { computeAgeYears(it) }
                            when {
                                cleanName.length < 2 -> errorText = "Informe seu nome completo."
                                normalizedDate == null || age == null -> errorText = "Data inválida. Use DD/MM/AAAA ou AAAA-MM-DD (ex: 15/09/2008)."
                                age < 6 -> errorText = "A plataforma atende alunos a partir dos 6 anos."
                                isMinor && (guardianName.trim().length < 2 || !guardianEmail.contains("@")) ->
                                    errorText = "Para menores de 18 anos, informe nome e e-mail do responsável."
                                isMinor && !guardianConsent ->
                                    errorText = "É necessário marcar a autorização do responsável legal."
                                !termsAccepted || !privacyAccepted ->
                                    errorText = "Aceite os Termos de Uso e a Política de Privacidade para continuar."
                                else -> {
                                    errorText = null
                                    onSaveProfile(
                                        UserProfile(
                                            userId = uid,
                                            fullName = cleanName,
                                            email = initialEmail.trim().take(160).ifBlank { "aluno@future.edu.br" },
                                            photoUrl = initialPhotoUrl?.trim()?.take(600),
                                            birthDate = normalizedDate,
                                            ageYears = age.toLong().coerceIn(6L, 120L),
                                            minorAccount = isMinor,
                                            guardianName = if (isMinor) guardianName.trim().take(120) else null,
                                            guardianEmail = if (isMinor) guardianEmail.trim().take(160) else null,
                                            guardianConsentAccepted = !isMinor || guardianConsent,
                                            termsAccepted = true,
                                            privacyAccepted = true
                                        )
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("onboarding_submit_button")
                    )

                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = onSignOut,
                        enabled = !isSaving,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Trocar conta", color = c.textSecondary)
                    }
                }
            }
        }
    }

    if (showPolicy) {
        LgpdPolicyDialog(onDismiss = { showPolicy = false })
    }
}

@Composable
fun LgpdPolicyDialog(
    onDismiss: () -> Unit,
    publicWebUrl: String = "https://future-3ccdc.web.app"
) {
    val c = MaterialTheme.futureColors
    val uriHandler = LocalUriHandler.current
    val privacyUrl = "${publicWebUrl.trim().trimEnd('/').ifBlank { "https://future-3ccdc.web.app" }}/privacidade.html"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surfaceElevated,
        titleContentColor = c.textPrimary,
        textContentColor = c.textSecondary,
        title = { Text("Política de Privacidade, LGPD e Proteção de Menores") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "1. Minimização de Dados: Coletamos apenas nome, e-mail, data de nascimento e dados pedagógicos estritamente necessários.\n\n" +
                        "2. Proteção a Crianças e Adolescentes (6+ anos): Menores de 18 anos exigem autorização de responsável legal e não podem concluir compras sem consentimento ativo.\n\n" +
                        "3. Segurança Financeira: Nunca armazenamos números completos de cartões de crédito. Pagamentos PIX, Cartão e Boleto são processados pelo gateway configurado.\n\n" +
                        "4. Direitos LGPD: Você pode visualizar, corrigir ou excluir seus dados pessoais a qualquer momento na aba Perfil."
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { runCatching { uriHandler.openUri(privacyUrl) } }) {
                Text("Abrir na Web", color = c.accentGlow)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Entendi", color = c.textPrimary)
            }
        }
    )
}

@Composable
fun futureTextFieldColors(): androidx.compose.material3.TextFieldColors {
    val c = MaterialTheme.futureColors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = c.textPrimary,
        unfocusedTextColor = c.textPrimary,
        focusedBorderColor = c.borderBright,
        unfocusedBorderColor = c.borderSubtle,
        focusedLabelColor = c.textPrimary,
        unfocusedLabelColor = c.textSecondary,
        focusedPlaceholderColor = c.textMuted,
        unfocusedPlaceholderColor = c.textMuted,
        focusedContainerColor = c.surfaceGlass.copy(alpha = if (c.isDark) 0.85f else 0.72f),
        unfocusedContainerColor = c.surfaceGlass.copy(alpha = if (c.isDark) 0.62f else 0.48f),
        cursorColor = c.textPrimary
    )
}

