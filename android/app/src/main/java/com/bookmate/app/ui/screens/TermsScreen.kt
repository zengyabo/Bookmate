package com.bookmate.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(
    type: TermsType,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    when (type) {
                        TermsType.USER_AGREEMENT -> "用户协议"
                        TermsType.PRIVACY_POLICY -> "隐私政策"
                    }
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = when (type) {
                    TermsType.USER_AGREEMENT -> """
                        用户协议

                        1. 服务条款
                        欢迎使用 Bookmate 阅读应用。使用本应用即表示您同意遵守以下条款。

                        2. 账号注册
                        您需要提供真实的账号进行注册，并对账号安全负责。

                        3. 内容使用
                        应用内的书籍内容仅供个人阅读使用，不得用于商业目的。

                        4. 社区规范
                        用户在社区发布的内容需遵守法律法规，不得发布违法或不当内容。

                        5. 隐私保护
                        我们重视您的隐私保护，详情请参阅隐私政策。

                        6. 服务变更
                        我们保留随时修改或终止服务的权利。

                        7. 免责声明
                        应用按"现状"提供，我们不对服务的适用性作任何担保。
                    """.trimIndent()
                    TermsType.PRIVACY_POLICY -> """
                        隐私政策

                        1. 信息收集
                        我们收集您注册时提供的账号以及阅读行为数据。

                        2. 信息使用
                        收集的信息用于提供个性化推荐和改善服务体验。

                        3. 信息存储
                        您的数据存储在安全的服务器上，我们采取合理的安全措施保护数据。

                        4. 信息共享
                        未经您同意，我们不会向第三方共享您的个人信息。

                        5. Cookie 使用
                        我们使用 Cookie 来维护您的登录状态和偏好设置。

                        6. 数据删除
                        您可以随时联系我们删除您的个人数据。

                        7. 政策更新
                        我们可能会不时更新本政策，重大变更会通知您。
                    """.trimIndent()
                },
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
