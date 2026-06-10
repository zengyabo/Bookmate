/**
 * LoginScreen.kt — BookMate 登录页面
 *
 * 本文件实现了用户登录界面，是 App 的认证入口页面。
 * 包含账号密码输入、服务协议确认和登录操作。
 *
 * 页面结构（从上到下）：
 * 1. 品牌 Logo（渐变色 "B" 图标）
 * 2. App 名称 "Bookmate"（渐变色大字）
 * 3. Slogan 标语 "连系每一段阅读时光"
 * 4. "欢迎回来" 标题和副标题
 * 5. 登录表单卡片（账号输入、密码输入、忘记密码、错误提示）
 * 6. 服务协议复选框（含《用户协议》和《隐私政策》链接）
 * 7. 登录按钮（渐变色全宽按钮）
 * 8. 注册引导链接
 *
 * 设计理念：
 * - 采用居中布局 + 渐变文字的品牌标识，营造高级感
 * - 表单区域使用圆角卡片包裹，视觉聚焦
 * - 账号输入框带实时校验（最少 3 个字符）
 * - 密码输入框支持显示/隐藏切换
 * - 登录按钮在未同意协议或输入不完整时禁用
 * - 使用 FlowRow 实现协议文本的流式排版（自动换行）
 */

package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.ui.components.GradientButton
import com.bookmate.app.ui.components.GradientText
import com.bookmate.app.ui.theme.AppGradients

/**
 * 登录页面主组件
 *
 * 实现 BookMate 的用户登录界面，包含账号密码输入、协议确认、
 * 登录操作以及到注册/忘记密码页面的导航入口。
 *
 * @param loading         是否正在登录中（true 时按钮显示"登录中..."并禁用）
 * @param errorMessage    登录错误信息（如"账号或密码错误"），null 或空时隐藏
 * @param onLogin         登录回调，传入账号和密码
 * @param onForgotPassword 忘记密码回调，跳转到密码找回页面
 * @param onRegister      注册回调，跳转到注册页面
 * @param onTermsClick    点击《用户协议》链接的回调
 * @param onPrivacyClick  点击《隐私政策》链接的回调
 * @param modifier        可选的 Modifier
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    loading: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit,
    onTermsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // ── 表单状态 ──
    val account = remember { mutableStateOf("") }          // 账号输入
    val password = remember { mutableStateOf("") }         // 密码输入
    val agreeToTerms = remember { mutableStateOf(false) }  // 是否同意服务协议
    val showPassword = remember { mutableStateOf(false) }  // 是否显示密码明文
    val accountError = remember { mutableStateOf<String?>(null) }  // 账号输入错误信息

    /**
     * 账号实时校验
     * 非空且长度不足 3 个字符时显示错误提示
     */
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
            .verticalScroll(rememberScrollState())  // 纵向可滚动，适配小屏幕设备
            .padding(horizontal = 20.dp)
            .padding(top = 72.dp),  // 顶部留白让内容视觉居中
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── 品牌 Logo ──
        // 渐变色 "B" 字母，放在圆形背景中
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
        // ── App 名称 ──
        GradientText(
            text = "Bookmate",
            fontSize = 48.sp,
            gradientColors = AppGradients.Primary,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic
        )
        // ── Slogan 标语 ──
        Text("连系每一段阅读时光", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 18.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(28.dp))

        // ── 欢迎文案 ──
        Text("欢迎回来", style = MaterialTheme.typography.headlineMedium)
        Text("账号登录以继续您的阅读旅程", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
        Spacer(Modifier.height(20.dp))

        // ── 登录表单卡片 ──
        // 使用大圆角 + 表面色 + 阴影，视觉焦点突出
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // ── 账号输入字段 ──
                Text("账号", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    account.value,
                    {
                        account.value = it
                        validateAccount(it)  // 实时校验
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

                // ── 密码输入字段 ──
                // 支持密码明文/密文切换（右侧眼睛图标）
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

                // ── 忘记密码链接（右对齐） ──
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPassword, contentPadding = PaddingValues(0.dp)) {
                        Text("忘记密码？", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // ── 登录错误提示 ──
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                // ── 服务协议复选框 ──
                // 使用 FlowRow 实现协议文本的流式换行排版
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

                // ── 登录按钮 ──
                // 三个条件同时满足时才可点击：非加载中 + 账号非空 + 密码非空 + 同意协议
                GradientButton(
                    onClick = { onLogin(account.value, password.value) },
                    enabled = !loading && account.value.isNotBlank() && password.value.isNotBlank() && agreeToTerms.value,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (loading) "登录中..." else "登录", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

                // ── 注册引导链接 ──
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
