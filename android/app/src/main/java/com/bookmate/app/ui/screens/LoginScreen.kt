package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.theme.AppGradients

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    loading: Boolean,
    errorMessage: String?,
    captcha: com.bookmate.app.data.model.CaptchaChallengeDto?,
    captchaLoading: Boolean,
    captchaError: String?,
    onRefreshCaptcha: () -> Unit,
    onLogin: (String, String, String, String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit,
    onTermsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val account = remember { mutableStateOf("") }
    val password = remember { mutableStateOf("") }
    val agreeToTerms = remember { mutableStateOf(false) }
    val showPassword = remember { mutableStateOf(false) }
    val accountError = remember { mutableStateOf<String?>(null) }
    val captchaCode = remember { mutableStateOf("") }
    val captchaId = remember { mutableStateOf(captcha?.captchaId.orEmpty()) }
    val captchaToken = remember { mutableStateOf(captcha?.captchaToken.orEmpty()) }

    fun validateAccount(value: String) {
        accountError.value = if (value.isNotBlank() && value.trim().length < 3) {
            "账号至少需要3个字符"
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            GradientText(
                text = "B",
                fontSize = 40.sp,
                gradientColors = AppGradients.Primary,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic
            )
        }
        Spacer(Modifier.height(20.dp))
        GradientText(
            text = "Bookmate",
            fontSize = 48.sp,
            gradientColors = AppGradients.Primary,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic
        )
        Text("连系每一段阅读时光", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 18.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(28.dp))

                Text("欢迎回来", style = MaterialTheme.typography.headlineMedium)
        Text("账号登录以继续您的阅读旅程", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
        Spacer(Modifier.height(20.dp))

        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("账号", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    account.value,
                    { 
                        account.value = it
                        validateAccount(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Outlined.Person, null) },
                    placeholder = { Text("请输入账号") },
                    isError = accountError.value != null,
                    supportingText = { accountError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                        errorBorderColor = MaterialTheme.colorScheme.error
                    )
                )

                Text("密码", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    password.value,
                    { password.value = it },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                    placeholder = { Text("请输入您的密码") },
                    visualTransformation = if (showPassword.value) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword.value = !showPassword.value }) {
                            Icon(
                                if (showPassword.value) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPassword, contentPadding = PaddingValues(0.dp)) {
                        Text("忘记密码？", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Checkbox(
                        checked = agreeToTerms.value,
                        onCheckedChange = { agreeToTerms.value = it }
                    )
                    Text("我已阅读并同意", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
                    TextButton(onClick = onTermsClick, contentPadding = PaddingValues(0.dp)) {
                        Text("《用户协议》", style = MaterialTheme.typography.labelSmall)
                    }
                    Text("和", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
                    TextButton(onClick = onPrivacyClick, contentPadding = PaddingValues(0.dp)) {
                        Text("《隐私政策》", style = MaterialTheme.typography.labelSmall)
                    }
                }

                LaunchedEffect(captcha?.captchaId) {
                    captchaId.value = captcha?.captchaId.orEmpty()
                    captchaToken.value = captcha?.captchaToken.orEmpty()
                    captchaCode.value = ""
                }

                if (captcha != null) {
                    com.bookmate.app.ui.screens.SliderCaptcha(
                        captcha = captcha,
                        captchaCode = captchaCode.value,
                        onCaptchaCodeChange = { captchaCode.value = it },
                        onRefreshCaptcha = onRefreshCaptcha,
                        captchaLoading = captchaLoading,
                        captchaError = captchaError,
                        onCaptchaVerified = { offset ->
                            captchaId.value = captcha.captchaId
                            captchaToken.value = captcha.captchaToken
                            captchaCode.value = offset.toInt().toString()
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                }

                GradientButton(
                    onClick = { onLogin(account.value, password.value, captchaId.value, captchaToken.value, captchaCode.value) },
                    enabled = !loading && account.value.isNotBlank() && password.value.isNotBlank() && agreeToTerms.value && captchaId.value.isNotBlank() && captchaToken.value.isNotBlank() && captchaCode.value.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (loading) "登录中..." else "登录", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("新用户？", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = onRegister, contentPadding = PaddingValues(0.dp)) {
                        Text("立即注册", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}



