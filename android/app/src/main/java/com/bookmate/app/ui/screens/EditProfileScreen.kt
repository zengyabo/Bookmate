/**
 * 编辑资料屏幕
 *
 * 该文件定义了 BookMate 应用中"编辑个人资料"功能的 UI 组件。
 * 用户可以修改昵称、个人简介、兴趣标签和头像。
 * 头像支持从系统相册选择图片。标签可以添加和删除。
 * 数据在本地修改，点击"保存"后才提交到服务器。
 */
package com.bookmate.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * 编辑个人资料主屏幕
 *
 * 提供头像选择、昵称输入、个人简介编辑和兴趣标签管理功能。
 * 所有修改在本地状态中暂存，点击顶栏"保存"按钮才触发回调将数据提交。
 *
 * @param currentName 当前昵称，用于初始化输入框
 * @param currentBio 当前个人简介，用于初始化输入框
 * @param currentTags 当前兴趣标签列表，用于初始化标签展示
 * @param currentAvatarUrl 当前头像 URL，用于显示现有头像（null 表示无头像）
 * @param onBack 返回上一页的回调
 * @param onSave 保存回调，参数为 (昵称, 简介, 标签列表, 新头像Uri/null)
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    currentName: String,
    currentBio: String,
    currentTags: List<String>,
    currentAvatarUrl: String? = null,
    onBack: () -> Unit,
    onSave: (String, String, List<String>, Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    // 本地编辑状态，用 remember(key) 确保在初始值变化时更新
    var name by remember(currentName) { mutableStateOf(currentName) }
    var bio by remember(currentBio) { mutableStateOf(currentBio) }
    var tags by remember(currentTags) { mutableStateOf(currentTags) }
    var newTag by remember { mutableStateOf("") }
    var showAddTagDialog by remember { mutableStateOf(false) }
    // 用户从相册选择的新头像 URI（null 表示未选择新头像）
    var selectedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    // 系统图片选择器 Launcher
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedAvatarUri = uri
    }

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部导航栏：标题 + 返回 + 保存按钮
        TopAppBar(
            title = { Text("编辑资料", fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
                TextButton(onClick = { onSave(name, bio, tags, selectedAvatarUri) }) {
                    Text("保存", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        )
        // 主内容区：可垂直滚动的表单
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 头像区域：圆形图片 + 底部相机图标
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 头像容器：可点击触发图片选择
                Box(Modifier.clickable { avatarPicker.launch("image/*") }) {
                    Box(
                        Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        // 优先显示新选择的图片，其次是现有头像 URL
                        val avatarModel = selectedAvatarUri ?: currentAvatarUrl?.takeIf { it.isNotBlank() }
                        if (avatarModel != null) {
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = "头像",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop // 裁剪填充
                            )
                        } else {
                            Icon(Icons.Outlined.Person, null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(50.dp))
                        }
                    }
                    // 右下角相机图标：提示可更换头像
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CameraAlt, null,
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(16.dp))
                    }
                }
                Text("点击更换头像", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable { avatarPicker.launch("image/*") })
            }

            // 表单卡片：昵称、简介、标签
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // 昵称输入
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("昵称", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("请输入昵称") },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.outline,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            singleLine = true
                        )
                    }

                    // 个人简介输入（多行，最多5行）
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("个人简介", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            placeholder = { Text("介绍一下自己吧") },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.outline,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            maxLines = 5
                        )
                    }

                    // 兴趣标签管理
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("兴趣标签", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { showAddTagDialog = true }) {
                                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("添加", fontSize = 12.sp)
                            }
                        }
                        // 标签芯片行：可水平滚动，点击 X 按钮删除
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEach { tag ->
                                AssistChip(
                                    onClick = { tags = tags - tag }, // 点击删除该标签
                                    label = { Text(tag, color = MaterialTheme.colorScheme.onSurface) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 添加标签对话框
    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            title = { Text("添加标签") },
            text = {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    placeholder = { Text("输入标签名称") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // 仅当标签非空且不重复时才添加
                        if (newTag.isNotBlank() && !tags.contains(newTag)) {
                            tags = tags + newTag
                            newTag = ""
                            showAddTagDialog = false
                        }
                    }
                ) { Text("添加") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false; newTag = "" }) {
                    Text("取消")
                }
            }
        )
    }
}
