/**
 * BookMate 社交阅读平台 —— Android 主入口
 *
 * 本文件是应用的唯一 Activity，同时也是整个 Compose UI 树的根节点。作为单 Activity 架构
 * 的入口，它承载了以下全部核心职责：
 *
 * 一、应用生命周期管理
 *   - onCreate 中初始化分析统计（AnalyticsTracker）、通知渠道（NotificationHelper）
 *   - 处理 Deep Link（深度链接）导航，如 bookmate://post/123、bookmate://book/456
 *   - 管理前后台切换，以便在后台时通过系统通知推送消息
 *
 * 二、全局状态管理
 *   - 用户登录态（token）的管理与持久化
 *   - 主题模式（暗黑/浅色）、字体大小、中英文字体切换等外观设置
 *   - AI 聊天消息的本地缓存与会话管理
 *   - 搜索历史的持久化
 *   - 离线阅读进度的本地存储与同步
 *
 * 三、导航路由
 *   - 通过 Tab 枚举定义所有页面路由
 *   - 管理页面栈（currentTab + previousTab）
 *   - 处理 Deep Link 跳转到帖子详情或书籍详情
 *
 * 四、ViewModel 工厂初始化
 *   - FeedViewModel：首页信息流（书籍推荐、书架、社区动态）
 *   - SearchViewModel：全局搜索
 *   - ProfileViewModel：个人中心
 *   - ReaderViewModel：阅读器
 *
 * 五、WebSocket 实时通信
 *   - 通知推送（新动态、系统通知）
 *   - 共读伙伴进度同步（buddy read progress）
 *
 * 六、AI 智能助手
 *   - 流式聊天（SSE streaming），带节流刷新 UI（60-80ms 间隔）
 *   - 聊天历史本地存储与服务端同步
 *   - 非流式兜底（stream 失败时回退到普通 chat 接口）
 *
 * 架构说明：
 *   - 采用 Jetpack Compose 声明式 UI，所有界面通过 @Composable 函数构建
 *   - 使用 Scaffold + BottomBar 实现底部导航（首页/书架/AI/发现/我的）
 *   - 阅读器以全屏覆盖层形式展示（不在 Scaffold 内）
 *   - 状态通过 remember + mutableStateOf 在 Composable 树中管理
 *   - ViewModel 通过 viewModel() 工厂模式创建，与 Compose 生命周期绑定
 */
package com.bookmate.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.SnackbarResult
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.app.ShareCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookmate.app.data.local.SessionStore
import com.bookmate.app.data.local.AnalyticsTracker
import com.bookmate.app.data.model.AiChatUi
import com.bookmate.app.data.remote.ApiClient
import com.bookmate.app.data.remote.ServerConfig
import com.bookmate.app.data.remote.NotificationHelper
import com.bookmate.app.data.remote.WebSocketManager
import com.bookmate.app.data.remote.SaveChatHistoryRequest
import com.bookmate.app.data.model.AiMessage
import com.bookmate.app.data.model.BookDetailUi
import com.bookmate.app.data.model.CommunityPostUi
import java.util.Base64
import org.json.JSONArray
import com.bookmate.app.data.repo.BookmateRepository
import com.bookmate.app.data.repo.DownloadManager
import com.bookmate.app.ui.screens.*
import com.bookmate.app.ui.screens.ShelfBookRef
import com.bookmate.app.ui.screens.TermsType
import com.bookmate.app.ui.theme.BookmateTheme
import com.bookmate.app.ui.viewmodel.FeedViewModel
import com.bookmate.app.ui.viewmodel.FeedViewModelFactory
import com.bookmate.app.ui.viewmodel.ProfileViewModel
import com.bookmate.app.ui.viewmodel.ProfileViewModelFactory
import com.bookmate.app.ui.viewmodel.ReaderViewModel
import com.bookmate.app.ui.viewmodel.ReaderViewModelFactory
import com.bookmate.app.ui.viewmodel.ReaderUiState
import com.bookmate.app.ui.viewmodel.SearchViewModel
import com.bookmate.app.ui.viewmodel.SearchViewModelFactory
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * BookMate 应用的主 Activity（单 Activity 架构）
 *
 * 整个应用只有一个 Activity，所有页面通过 Compose 的 Tab 导航切换。
 * 这是应用的入口点，负责：
 * - 初始化全局 SDK（AnalyticsTracker、NotificationHelper）
 * - 处理 Deep Link 深度链接（支持 bookmate:// 自定义 scheme 和 HTTP URL）
 * - 创建和管理所有 ViewModel
 * - 维护全局 UI 状态（token、主题、字体等）
 * - 连接 WebSocket 实时推送
 * - 管理离线阅读进度的本地存储与同步
 *
 * 页面架构：
 *   - 未登录：展示引导页、登录、注册、忘记密码等认证流程
 *   - 已登录 + 阅读器未打开：展示 Scaffold（底部导航 + 内容区）
 *   - 已登录 + 阅读器打开：全屏覆盖 ReaderScreen
 *   - 子页面（如帖子详情、搜索等）：覆盖在 Scaffold 上方，隐藏底部导航
 */
class MainActivity : ComponentActivity() {
    // 待处理的 Deep Link 帖子 ID（在登录前暂存，登录成功后消费）
    private var pendingDeepLinkPostId: Long? = null
    // 待处理的 Deep Link 书籍 ID（在登录前暂存，登录成功后消费）
    private var pendingDeepLinkBookId: Long? = null

    /**
     * Activity 创建入口
     *
     * 初始化顺序：
     * 1. 初始化 AnalyticsTracker（应用分析统计 SDK）
     * 2. 创建通知渠道（NotificationHelper.createChannels）
     * 3. 处理首次启动的 Deep Link
     * 4. 设置 Compose 内容：先展示闪屏，然后进入 AppRoot
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AnalyticsTracker.init(this)
        NotificationHelper.createChannels(this)
        processDeepLink(intent)
        setContent {
            val context = androidx.compose.ui.platform.LocalContext.current
            val store = remember { SessionStore(context) }
            var showSplash by remember { mutableStateOf(true) }
            var fontScale by remember { mutableStateOf(store.getFontScale()) }
            var useEnglishFont by remember { mutableStateOf(store.isUsingEnglishFont()) }
            var darkTheme by remember { mutableStateOf(store.isDarkMode()) }
            val activity = this@MainActivity

            if (showSplash) {
                SplashScreen(onFinished = { showSplash = false })
            } else {
            BookmateTheme(
                darkTheme = darkTheme,
                fontScale = fontScale,
                useEnglishFont = useEnglishFont
            ) {
                Surface(
                    Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    AppRoot(
                        activity = activity,
                        deepLinkPostId = pendingDeepLinkPostId,
                        deepLinkBookId = pendingDeepLinkBookId,
                        onDeepLinkConsumed = { pendingDeepLinkPostId = null; pendingDeepLinkBookId = null },
                        darkTheme = darkTheme,
                        fontScale = fontScale,
                        useEnglishFont = useEnglishFont,
                        onFontScaleChanged = {
                            fontScale = it
                            store.saveFontScale(it)
                        },
                        onFontLanguageChanged = { useEnglishFont = it; store.saveUseEnglishFont(it) },
                        onDarkModeChanged = { darkTheme = it; store.saveDarkMode(it) }
                    )
                }
            }
        }
    }
    }

    /**
     * 处理新的 Intent（如从通知栏点击进入或外部 Deep Link 唤醒）
     *
     * 当 Activity 已在栈顶时收到新的 Intent，onCreate 不会被再次调用，
     * 而是调用 onNewIntent。这里重新解析 Deep Link 以支持"热启动"导航。
     */
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        processDeepLink(intent)
    }

    /**
     * 解析 Deep Link 深度链接
     *
     * 支持的 URL 格式：
     * - bookmate://post/123 —— 跳转到帖子详情
     * - bookmate://book/456 —— 跳转到书籍详情
     * - http://host/post/123 —— HTTP URL 形式的帖子深度链接
     * - http://host/book/456 —— HTTP URL 形式的书籍深度链接
     *
     * 解析到的 ID 暂存到 pendingDeepLinkXxx 变量，
     * 等用户登录完成后在 LaunchedEffect 中消费。
     */
    private fun processDeepLink(intent: android.content.Intent) {
        val data = intent.data ?: return
        val rawPath = data.path ?: return
        when {
            // bookmate://post/123  or  http://[REDACTED-SERVER-IP]:8080/post/123
            data.host == "post" || rawPath.startsWith("/post/") -> {
                val id = rawPath.removePrefix("/post/").trim().toLongOrNull()
                if (id != null) pendingDeepLinkPostId = id
            }
            // bookmate://book/123  or  http://[REDACTED-SERVER-IP]:8080/book/123
            data.host == "book" || rawPath.startsWith("/book/") -> {
                val id = rawPath.removePrefix("/book/").trim().toLongOrNull()
                if (id != null) pendingDeepLinkBookId = id
            }
        }
    }
}

/**
 * 从设备 URI 上传头像图片到服务端
 *
 * 处理流程：
 * 1. 通过 ContentResolver 获取图片的 MIME 类型和扩展名
 * 2. 将图片内容读取为字节数组
 * 3. 使用 Base64 编码后上传到服务端
 * 4. 返回服务端生成的图片 URL
 *
 * @param context Android Context，用于访问 ContentResolver
 * @param repository 后端 API 数据仓库
 * @param uri 本地图片的 content:// URI
 * @return 上传成功返回图片 URL，失败返回 null
 */
private suspend fun uploadAvatarFromUri(
    context: android.content.Context,
    repository: BookmateRepository,
    uri: Uri
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val extension = when (mimeType) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
        val base64Data = Base64.getEncoder().encodeToString(bytes)
        repository.uploadImage("avatar_${System.currentTimeMillis()}.$extension", mimeType, base64Data)
    }.getOrNull()
}

/**
 * 认证流程路由（未登录状态的所有页面）
 *
 * 用户在未登录时只能访问这些页面，登录成功后跳转到主界面。
 * SHOW_ONBOARDING: 首次启动引导页
 * LOGIN: 登录页
 * FORGOT_PASSWORD: 忘记密码页
 * REGISTER: 注册页
 * TERMS_OF_SERVICE: 服务条款页
 * PRIVACY_POLICY: 隐私政策页
 */
enum class AuthRoute { SHOW_ONBOARDING, LOGIN, FORGOT_PASSWORD, REGISTER, TERMS_OF_SERVICE, PRIVACY_POLICY }

/**
 * 应用全局页面路由枚举
 *
 * 包含所有已登录状态下的页面（Tab），用于导航和底部栏高亮控制。
 *
 * 一级页面（有底部导航栏入口）：
 *   HOME, SHELF, AI, COMMUNITY, DETAIL, PROFILE
 *
 * 二级/三级页面（从一级页面进入，无底部导航栏）：
 *   MY_POSTS, MY_FAVORITES, MY_HISTORY, CREATE_POST,
 *   BOOK_LIST, SEARCH, POST_DETAIL, EDIT_PROFILE,
 *   BOOKMARKS_NOTES, AI_HISTORY, RECOMMEND_DETAIL, STATS_DETAIL, USER_PROFILE,
 *   NOTIFICATION, ACHIEVEMENTS, LEADERBOARD, BOOK_GROUPS, READING_CHALLENGES,
 *   OFFLINE_DOWNLOADS, ADMIN, FOLLOW_LIST, BATTLE, CONVERSATIONS, CHAT
 *
 * showMainScaffold 判定逻辑：只有一级页面（6个）+ BATTLE 才显示 Scaffold 底部导航栏。
 */
enum class Tab {
    HOME, SHELF, AI, COMMUNITY, DETAIL, PROFILE,
    MY_POSTS, MY_FAVORITES, MY_HISTORY, CREATE_POST,
    BOOK_LIST, SEARCH, POST_DETAIL, EDIT_PROFILE,
    BOOKMARKS_NOTES, AI_HISTORY, RECOMMEND_DETAIL, STATS_DETAIL, USER_PROFILE,
    NOTIFICATION, ACHIEVEMENTS, LEADERBOARD, BOOK_GROUPS, READING_CHALLENGES,
    OFFLINE_DOWNLOADS, ADMIN, FOLLOW_LIST, BATTLE, CONVERSATIONS, CHAT
}

/**
 * 应用的根 Composable 函数
 *
 * 这是整个 Compose UI 树的根节点，负责：
 *
 * 一、全局状态初始化
 *   - SessionStore、DownloadManager、BookmateRepository 单例创建
 *   - 四大 ViewModel 的创建与绑定
 *   - token 恢复（从本地存储读取，用于自动登录）
 *
 * 二、认证流程路由
 *   - 未登录时根据 authRoute 展示引导页、登录、注册、忘记密码等页面
 *   - 登录成功后设置 token、连接 WebSocket、注册 FCM Push Token
 *
 * 三、已登录主界面
 *   - 阅读器（全屏覆盖层）：打开时独占屏幕，不受 Scaffold 控制
 *   - Scaffold 模式（底部导航栏）：首页/书架/AI/发现/我的/Battle
 *   - 子页面模式（无底部导航栏）：帖子详情、搜索、个人资料编辑等
 *
 * 四、WebSocket 实时事件处理
 *   - 通知推送：前台的 Snackbar 提示 + 后台的系统通知
 *   - 共读伙伴进度更新
 *
 * 五、AI 助手集成
 *   - FAB 浮动按钮（可拖拽）+ 流式聊天
 *   - 聊天历史本地/远程双存储
 *   - 离线兜底（stream 失败时回退到普通接口）
 *
 * 六、弹窗管理
 *   - 外观设置（字体大小、中英文字体切换）
 *   - 修改密码、书架 AI 报告、创建小组/挑战、写书评、共读邀请、每日目标
 *
 * @param activity 主 Activity 引用，用于生命周期观察、系统分享等
 * @param deepLinkPostId 待跳转的深度链接帖子 ID
 * @param deepLinkBookId 待跳转的深度链接书籍 ID
 * @param onDeepLinkConsumed deepLink 消费后的回调（清除 pending 状态）
 * @param darkTheme 当前是否深色主题
 * @param fontScale 全局字体缩放比例
 * @param useEnglishFont 是否使用英文字体
 * @param onFontScaleChanged 字体缩放比例变化回调
 * @param onFontLanguageChanged 字体语言切换回调
 * @param onDarkModeChanged 深色模式切换回调
 */
@Composable
private fun AppRoot(
    activity: ComponentActivity,
    deepLinkPostId: Long? = null,
    deepLinkBookId: Long? = null,
    onDeepLinkConsumed: () -> Unit = {},
    darkTheme: Boolean,
    fontScale: Float,
    useEnglishFont: Boolean,
    onFontScaleChanged: (Float) -> Unit,
    onFontLanguageChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit
) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var previousTab by remember { mutableStateOf(Tab.HOME) }
    var selectedBookId by remember { mutableStateOf<Long?>(null) }
    var shelfListMode by remember { mutableStateOf(false) }
    var shelfRefreshKey by remember { mutableIntStateOf(0) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val downloadManager = remember { DownloadManager.getInstance(context) }
    val sessionStore = remember { SessionStore(context) }
    val repository = remember { BookmateRepository() }
    val scope = rememberCoroutineScope()

    var authRoute by remember {
        mutableStateOf(
            if (sessionStore.hasSeenOnboarding()) AuthRoute.LOGIN
            else AuthRoute.SHOW_ONBOARDING
        )
    }

    LaunchedEffect(Unit) {
        sessionStore.getServerAddress()?.let { ServerConfig.BASE_URL = it }
        sessionStore.getToken()?.let { ApiClient.authToken = it }
    }

    var token by remember { mutableStateOf(sessionStore.getToken()) }
    var loginLoading by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var aiMessages by remember { mutableStateOf(sessionStore.getAiMessages()) }
    var aiLoading by remember { mutableStateOf(false) }
    var addShelfLoading by remember { mutableStateOf(false) }
    var selectedPostId by remember { mutableStateOf<Long?>(null) }
    var deepLinkPost by remember { mutableStateOf<CommunityPostUi?>(null) }
    var selectedUserId by remember { mutableStateOf<Long?>(null) }

    // ===== Deep Link 深度链接处理 =====
    // 等待登录完成后消费暂存的 Deep Link，跳转到对应的帖子或书籍详情
    LaunchedEffect(deepLinkPostId, token) {
        val postId = deepLinkPostId ?: return@LaunchedEffect
        if (token.isNullOrBlank()) return@LaunchedEffect
        scope.launch {
            val fetched = repository.getPostById(postId)
            if (fetched != null) {
                deepLinkPost = fetched.toUi()
                selectedPostId = postId
                tab = Tab.POST_DETAIL
                onDeepLinkConsumed()
            }
        }
    }

    // Book deep link — navigates to book detail
    LaunchedEffect(deepLinkBookId, token) {
        val bookId = deepLinkBookId ?: return@LaunchedEffect
        if (token.isNullOrBlank()) return@LaunchedEffect
        scope.launch {
            selectedPostId = bookId
            tab = Tab.DETAIL
            onDeepLinkConsumed()
        }
    }

    var recommendType by remember { mutableIntStateOf(0) }
    var statsType by remember { mutableStateOf("") }
var selectedCategory by remember { mutableStateOf("全部") }
    var communityFeedMode by remember { mutableStateOf("推荐") }
    var activeAiSessionId by remember { mutableLongStateOf(0L) }
    var aiHistorySessions by remember { mutableStateOf<List<AiSessionUi>>(emptyList()) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showShelfSummaryDialog by remember { mutableStateOf(false) }
    var shelfSummaryResult by remember { mutableStateOf<String?>(null) }
    var shelfSummaryLoading by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCreateChallengeDialog by remember { mutableStateOf(false) }
    var showWriteReviewDialog by remember { mutableStateOf(false) }
    var showBuddyReadDialog by remember { mutableStateOf(false) }
    var pendingAiPrompt by remember { mutableStateOf<String?>(null) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var detailReviews by remember { mutableStateOf<List<com.bookmate.app.data.remote.ReviewDto>>(emptyList()) }
    var detailReviewStats by remember { mutableStateOf<com.bookmate.app.data.remote.ReviewStats?>(null) }
    var dailyStatsData by remember { mutableStateOf<List<com.bookmate.app.data.remote.DailyReadingItem>>(emptyList()) }
    var dailyCatData by remember { mutableStateOf<List<com.bookmate.app.data.remote.DailyReadingItem>>(emptyList()) }
    var dailyPeriodData by remember { mutableStateOf<List<com.bookmate.app.data.remote.DailyReadingItem>>(emptyList()) }
    var buddyPartnerProgress by remember { mutableStateOf<com.bookmate.app.data.remote.BuddyProgressDto?>(null) }
    var busyPostActions by remember { mutableStateOf(setOf<String>()) }
    var communityBookmarkedIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var likedPostIds by remember { mutableStateOf(sessionStore.getLikedPostIds().toSet()) }
    var busyShelfBookIds by remember { mutableStateOf(setOf<Long>()) }
    var searchHistory by remember { mutableStateOf(sessionStore.getSearchHistory()) }
var leaderboard by remember { mutableStateOf<List<com.bookmate.app.data.model.LeaderboardEntryDto>>(emptyList()) }
    var bookGroups by remember { mutableStateOf<List<com.bookmate.app.data.model.BookGroupDto>>(emptyList()) }
    var joinedGroupIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var challenges by remember { mutableStateOf<List<com.bookmate.app.data.model.ReadingChallengeDto>>(emptyList()) }
    var selectedChatPartnerId by remember { mutableStateOf(0L) }
    var selectedChatPartnerName by remember { mutableStateOf("") }
    var unreadMsgCount by remember { mutableStateOf(0L) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: FeedViewModel = viewModel(factory = FeedViewModelFactory(repository, sessionStore.getLocalReadingProgressMap()))
    val state by vm.uiState.collectAsStateWithLifecycle()

    val searchVm: SearchViewModel = viewModel(factory = SearchViewModelFactory(repository))
    val searchUiState by searchVm.uiState.collectAsStateWithLifecycle()

    val profileVm: ProfileViewModel = viewModel(factory = ProfileViewModelFactory(repository))
    val readerVm: ReaderViewModel = viewModel(factory = ReaderViewModelFactory(repository, downloadManager))
    val profileUiState by profileVm.uiState.collectAsStateWithLifecycle()

    val detail = remember(state.books, selectedBookId) {
        val first = state.books.firstOrNull { it.id == selectedBookId } ?: state.books.firstOrNull()
        BookDetailUi(
            id = first?.id ?: -1L,
            title = first?.title ?: "加载中...",
            author = first?.author ?: "——",
            coverUrl = first?.coverUrl ?: "",
            ratingLabel = if (first != null) "${first.rating} 分" else "——",
            readerLabel = if (first != null) "${first.readerCount} 人阅读" else "——",
            pageLabel = if (first != null) "${first.pageCount} 页" else "——",
            pageCount = first?.pageCount ?: 0,
            aiSummary = first?.description?.takeIf { it.isNotBlank() } ?: "暂无简介",
            category = first?.category ?: ""
        )
    }

    // ===== 认证流程：未登录状态的状态机路由 =====
    // 根据 authRoute 决定展示哪个认证页面
    if (token.isNullOrBlank()) {
        when (authRoute) {
            AuthRoute.SHOW_ONBOARDING -> OnboardingScreen(
                onGetStarted = {
                    sessionStore.setOnboardingSeen()
                    authRoute = AuthRoute.LOGIN
                }
            )
            AuthRoute.LOGIN -> {
                LoginScreen(
                    loading = loginLoading,
                    errorMessage = loginError,
                    onLogin = { account, password ->
                        scope.launch {
                            loginLoading = true
                            loginError = null
                            val user = repository.login(account, password)
                            if (!user?.token.isNullOrBlank()) {
                                profileVm.updateUser(user!!)
                                sessionStore.saveToken(user.token!!)
                                sessionStore.saveUserId(user.id)
                                token = user.token
                                ApiClient.authToken = user.token
                                WebSocketManager.connectNotifications(user.id, ServerConfig.BASE_URL)
                                // Register FCM push token
                                sessionStore.getFcmToken()?.let { fcmToken ->
                                    scope.launch {
                                        repository.registerFcmToken(user.id, fcmToken)
                                    }
                                }
                                if (user.role == "admin") tab = Tab.ADMIN
                            } else {
                                loginError = "登录失败，请检查账号密码"
                            }
                            loginLoading = false
                        }
                    },
                    onForgotPassword = { authRoute = AuthRoute.FORGOT_PASSWORD },
                    onRegister = { authRoute = AuthRoute.REGISTER },
                    onTermsClick = { authRoute = AuthRoute.TERMS_OF_SERVICE },
                    onPrivacyClick = { authRoute = AuthRoute.PRIVACY_POLICY }
                )
            }
            AuthRoute.FORGOT_PASSWORD -> {
                ForgotPasswordScreen(
                    onBack = { authRoute = AuthRoute.LOGIN },
                    loading = loginLoading,
                    message = loginError,
                    onSubmit = { username, account, newPassword ->
                        scope.launch {
                            loginLoading = true
                            loginError = null
                            val ok = repository.forgotPassword(username, account, newPassword)
                            loginError = if (ok) "密码重置成功，请使用新密码登录" else "重置失败，请检查用户名和账号"
                            loginLoading = false
                        }
                    }
                )
            }
            AuthRoute.REGISTER -> {
                RegisterScreen(
                    onBack = { authRoute = AuthRoute.LOGIN },
                    loading = loginLoading,
                    message = loginError,
                    onSubmit = { username, account, password ->
                        scope.launch {
                            loginLoading = true
                            loginError = null
                            val (user, error) = repository.register(username, account, password)
                            if (user?.token != null) {
                                profileVm.updateUser(user)
                                sessionStore.saveToken(user.token)
                                sessionStore.saveUserId(user.id)
                                token = user.token
                                ApiClient.authToken = user.token
                                WebSocketManager.connectNotifications(user.id, ServerConfig.BASE_URL)
                            } else {
                                loginError = error ?: "注册失败，请检查账号和密码"
                            }
                            loginLoading = false
                        }
                    }
                )
            }
            AuthRoute.TERMS_OF_SERVICE -> TermsScreen(
                type = TermsType.TERMS_OF_SERVICE,
                onBack = { authRoute = AuthRoute.LOGIN }
            )
            AuthRoute.PRIVACY_POLICY -> TermsScreen(
                type = TermsType.PRIVACY_POLICY,
                onBack = { authRoute = AuthRoute.LOGIN }
            )
        }
        return
    }

    val readerState by readerVm.uiState.collectAsStateWithLifecycle()

    // ===== 阅读器模块：全屏覆盖，独立于 Scaffold =====
    // 记录阅读器打开时间，用于计算实际阅读时长（替代硬编码的分钟数）
    var readerOpenTime by remember { mutableLongStateOf(0L) }
    var readerOpenPage by remember { mutableIntStateOf(0) }
    val readerSnackbarHostState = remember { SnackbarHostState() }

    if (readerState.isOpen && tab != Tab.BOOKMARKS_NOTES) {
        // Record reader open time when first opened
        if (readerOpenTime == 0L) {
            readerOpenTime = System.currentTimeMillis()
            readerOpenPage = readerState.item?.currentPage ?: 1
        }

        // 阅读器打开后自动加载内容
        LaunchedEffect(readerState.item) {
            if (readerState.item != null) readerVm.loadContent()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            ReaderScreen(
                onBack = {
                    // Read directly from ViewModel StateFlow for reliable latest progress
                    val item = readerVm.uiState.value.item
                    val totalPages = readerState.contentPages.size
                    val currentProgress = item?.progress ?: 0
                    val currentPage = item?.currentPage ?: 1
                    val elapsedMin = ((System.currentTimeMillis() - readerOpenTime) / 60000).toInt().coerceAtLeast(1)
                    scope.launch {
                        if (item != null) {
                            val uid = profileUiState.user?.id ?: 0L
                            // Update shelf in ViewModel immediately (don't call vm.refresh()
                            // here — it would overwrite the correct local state with stale
                            // server data before the server has committed the update).
                            vm.updateShelfItemProgress(item.bookId, currentProgress, currentPage)
                            sessionStore.saveLocalReadingProgress(item.bookId, currentProgress, currentPage)
                            repository.updateReadingProgress(uid, item.bookId, currentProgress, currentPage)
                            sessionStore.addReadingHistory(item.title, currentProgress, currentPage, totalPages.coerceAtLeast(1))
                            shelfRefreshKey++
                            repository.recordSession(uid, item.bookId, minutes = elapsedMin, pagesRead = (currentPage - readerOpenPage).coerceAtLeast(1))
                            WebSocketManager.sendBuddyProgress(item.bookId, uid, currentProgress, currentPage)
                            AnalyticsTracker.read(item.bookId, "reader_back", currentProgress, currentPage)
                        }
                        readerVm.close()
                        readerOpenTime = 0L
                        readerOpenPage = 0
                    }
                },
                title = readerState.item?.title ?: "标题",
                progress = readerState.item?.progress ?: 0,
                currentPage = readerState.item?.currentPage ?: 1,
                onProgressChange = { newProgress ->
                    readerVm.updateProgress(newProgress)
                    val updatedItem = readerVm.uiState.value.item ?: return@ReaderScreen
                    // Save locally synchronously — must survive app kill
                    sessionStore.saveLocalReadingProgress(updatedItem.bookId, updatedItem.progress, updatedItem.currentPage)
                    // Also keep FeedViewModel shelf in sync (in-memory backup)
                    vm.updateShelfItemProgress(updatedItem.bookId, updatedItem.progress, updatedItem.currentPage)
                    scope.launch {
                        val uid = profileUiState.user?.id ?: 0L
                        repository.updateReadingProgress(uid, updatedItem.bookId, updatedItem.progress, updatedItem.currentPage)
                        WebSocketManager.sendBuddyProgress(updatedItem.bookId, uid, updatedItem.progress, updatedItem.currentPage)
                    }
                },
                onShowBookmarks = {
                    tab = Tab.BOOKMARKS_NOTES
                },
                onAddBookmark = { page, content ->
                    scope.launch {
                        repository.createBookmarkNote(
                            profileUiState.user?.id ?: 0L,
                            readerState.item?.bookId ?: 0L,
                            readerState.item?.title,
                            content,
                            null,
                            page,
                            "bookmark"
                        )
                        readerSnackbarHostState.showSnackbar("书签添加成功")
                    }
                },
                onAddNote = { page, selectedText, note ->
                    scope.launch {
                        repository.createBookmarkNote(
                            profileUiState.user?.id ?: 0L,
                            readerState.item?.bookId ?: 0L,
                            readerState.item?.title,
                            selectedText,
                            note,
                            page,
                            "note"
                        )
                        readerSnackbarHostState.showSnackbar("笔记添加成功")
                    }
                },
                targetPage = readerState.targetPage,
                contentList = readerState.contentPages,
                isOffline = readerState.isOfflineMode,
                contentLoading = readerState.contentLoading,
                onRetry = { readerVm.retryLoad() },
                onFontScaleChanged = onFontScaleChanged
            )

            SnackbarHost(
                hostState = readerSnackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        return
    }

    // 判定是否显示主 Scaffold（底部导航栏）
    // 只有一级页面（首页/书架/AI/发现/详情/我的）和 Battle 页面显示底部导航栏
    val showMainScaffold = tab in setOf(
        Tab.HOME, Tab.SHELF, Tab.AI, Tab.COMMUNITY, Tab.DETAIL, Tab.PROFILE,
        Tab.BATTLE
    )

    // Redirect admin users to admin dashboard on first login
    var adminRedirectDone by remember { mutableStateOf(false) }
    LaunchedEffect(profileUiState.user?.id) {
        if (!adminRedirectDone && profileUiState.user != null) {
            adminRedirectDone = true
            if (profileUiState.user?.role == "admin") tab = Tab.ADMIN
        }
    }

    // ===== 自动登录与初始化 =====
    // 当 token 存在但用户信息未加载时，从本地存储恢复用户 ID 并加载资料
    LaunchedEffect(token, profileUiState.user) {
        if (!token.isNullOrBlank()) {
            if (profileUiState.user == null) {
                // 从本地存储的 token 和 userId 自动恢复登录态
                val userId = sessionStore.getUserId()
                if (userId > 0) {
                    profileVm.load(userId)
                }
            } else {
                val userId = profileUiState.user?.id ?: return@LaunchedEffect
                vm.setFeedMode("推荐", userId)
                repository.streamNotifications(userId) {
                    profileVm.loadNotifications(userId)
                }
                WebSocketManager.connectNotifications(userId, ServerConfig.BASE_URL)

                // 同步离线期间积累的本地阅读进度到服务端
                val localProgress = sessionStore.getLocalReadingProgressMap()
                if (localProgress.isNotEmpty()) {
                    val synced = repository.syncOfflineProgress(userId, localProgress)
                    if (synced) {
                        sessionStore.clearLocalReadingProgress()
                    }
                    // If sync failed, keep local progress as safety net for next restart
                }
            }
        }
    }

    // ===== 应用前后台状态监听 =====
    // 通过 LifecycleEventObserver 监听 ON_RESUME/ON_PAUSE 事件，
    // 用于在后台时通过系统通知推送消息，前台时通过 Snackbar 提示
    var isAppInForeground by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            isAppInForeground = when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> false
                else -> isAppInForeground
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    // ===== WebSocket 实时推送监听 =====
    // Listen for WebSocket notification events — show system push when backgrounded
    LaunchedEffect(isAppInForeground) {
        WebSocketManager.notificationEvents.collect { event ->
            val type = event["type"] as? String ?: return@collect
            val content = event["content"] as? String ?: ""
            when (type) {
                "new_post" -> {
                    profileVm.loadNotifications(profileUiState.user?.id ?: 0L)
                    if (!isAppInForeground) {
                        NotificationHelper.showPushNotification(
                            activity, "社区有新动态", content,
                            NotificationHelper.CHANNEL_NOTIFICATIONS
                        )
                    } else {
                        snackbarHostState.showSnackbar("社区有新动态")
                    }
                }
                "notification" -> {
                    profileVm.loadNotifications(profileUiState.user?.id ?: 0L)
                    if (!isAppInForeground && content.isNotBlank()) {
                        NotificationHelper.showPushNotification(
                            activity, "Bookmate", content,
                            NotificationHelper.CHANNEL_NOTIFICATIONS
                        )
                    }
                }
                else -> {
                    if (!isAppInForeground && content.isNotBlank()) {
                        NotificationHelper.showPushNotification(
                            activity, "Bookmate", content,
                            NotificationHelper.CHANNEL_NOTIFICATIONS
                        )
                    }
                }
            }
        }
    }

    // ===== 共读伙伴进度监听（WebSocket） =====
    // Listen for buddy read progress events
    LaunchedEffect(Unit) {
        WebSocketManager.buddyProgressEvents.collect { event ->
            val type = event["type"] as? String ?: return@collect
            when (type) {
                "progress_update" -> {
                    val partnerName = event["partnerUserId"]?.toString() ?: "伙伴"
                    val progress = (event["progress"] as? Number)?.toInt() ?: 0
                    snackbarHostState.showSnackbar("$partnerName 阅读进度: ${progress}%")
                }
            }
        }
    }

    // ===== 子页面路由（无底部导航栏的页面） =====
    // 包括个人信息相关（我的帖子/收藏/历史/书签笔记/离线下载/AI历史）、
    // 社区相关（发帖/搜索/帖子详情）、社交相关（通知/成就/排行榜/小组/挑战/用户资料）、
    // 编辑资料、统计详情、关注列表、管理员、对话列表、聊天等
    if (!showMainScaffold) {
        when (tab) {
            Tab.MY_POSTS -> MyPostsScreen(
                onBack = { tab = Tab.PROFILE },
                onEditPost = { id, content ->
                    scope.launch { repository.updatePost(id, content) }
                },
                onDeletePost = { id -> repository.deletePost(id) },
                loadUserPosts = { repository.getUserPosts(profileUiState.user?.id ?: 0L) },
                currentUserId = profileUiState.user?.id ?: 0L
            )
            Tab.MY_FAVORITES -> FavoritesScreen(
                onBack = { tab = Tab.PROFILE },
                loadItems = { repository.getFavorites(profileUiState.user?.id ?: 0L) },
                onDelete = { id -> repository.deleteFavorite(id) },
                onEdit = { id, title, note -> 
                    repository.updateFavorite(id, title, note.ifBlank { "收藏" }) != null 
                }
            )
            Tab.MY_HISTORY -> ReadingHistoryScreen(
                onBack = { tab = Tab.PROFILE },
                // 加载阅读历史：合并服务端数据与本地离线记录
                loadItems = {
                    val serverItems = repository.getHistory(profileUiState.user?.id ?: 0L)
                    // 合并本地离线阅读历史（即使用户无网络也能看到历史记录）
                    val localJson = sessionStore.getReadingHistoryJson()
                    val localItems = try {
                        val arr = org.json.JSONArray(localJson)
                        (0 until arr.length()).mapNotNull { i ->
                            val obj = arr.getJSONObject(i)
                            com.bookmate.app.data.model.ReadingHistoryDto(
                                id = -(i + 1).toLong(), // negative IDs for local-only entries
                                title = obj.optString("title", ""),
                                progress = obj.optString("progress", "")
                            )
                        }
                    } catch (_: Exception) { emptyList() }
                    // Server items take precedence; append local items not yet synced
                    val serverTitles = serverItems.map { it.title }.toSet()
                    serverItems + localItems.filter { it.title !in serverTitles }
                },
                onDelete = { id ->
                    if (id < 0) {
                        // Local-only entry: remove from local storage
                        val index = (-id - 1).toInt()
                        sessionStore.deleteReadingHistoryItem(index)
                    } else {
                        repository.deleteHistory(id)
                    }
                },
                onEdit = { id, title, progress -> 
                    repository.updateHistory(id, title, progress.ifBlank { "未读" }) != null 
                }
            )
            Tab.BOOKMARKS_NOTES -> BookmarksNotesScreen(
                onBack = { tab = Tab.PROFILE },
                onJumpToPage = { page ->
                    readerState.item?.let { readerVm.open(it, targetPage = page) }
                },
                loadBookmarksNotes = { repository.getBookmarkNotes(profileUiState.user?.id ?: 0L) },
                onDelete = { id -> repository.deleteBookmarkNote(id) },
                onExport = { md ->
                    ShareCompat.IntentBuilder(activity)
                        .setType("text/plain")
                        .setSubject("我的阅读笔记")
                        .setText(md)
                        .startChooser()
                }
            )
            Tab.OFFLINE_DOWNLOADS -> OfflineDownloadsScreen(
                downloadManager = downloadManager,
                shelf = state.shelf,
                onBack = { tab = Tab.PROFILE },
                onOpenReader = { item -> readerVm.open(item) },
                onDeleteBook = { bookId ->
                    downloadManager.deleteDownloadedBook(bookId)
                    scope.launch { vm.refresh() }
                }
            )
            // ===== AI 对话历史页面 =====
            // 合并远程对话记录和本地未同步的会话，按 ID 倒序排列
            Tab.AI_HISTORY -> {
                val userId = profileUiState.user?.id ?: 0L
                LaunchedEffect(Unit) {
                    val dtos = repository.getChatHistory(userId)
                    val remoteSessions = dtos.map { dto ->
                        val messagesJson = runCatching {
                            org.json.JSONArray(dto.messages)
                        }.getOrNull()
                        val lastMsg = if (messagesJson != null && messagesJson.length() > 0) {
                            messagesJson.getJSONObject(messagesJson.length() - 1).optString("text", "")
                        } else ""
                        AiSessionUi(
                            id = dto.sessionId.toLongOrNull() ?: dto.id,
                            title = dto.title ?: "对话",
                            lastMessage = lastMsg.take(50),
                            messageCount = messagesJson?.length() ?: 0,
                            updatedAt = dto.updatedAt.take(10)
                        )
                    }
                    // Merge with local sessions that aren't yet synced
                    val localSessions = sessionStore.getAiMessageSessions()
                    val remoteIds = remoteSessions.map { it.id }.toSet()
                    val mergedSessions = remoteSessions + localSessions.filter { it.id !in remoteIds }
                    aiHistorySessions = mergedSessions.sortedByDescending { it.id }
                }
                AiHistoryScreen(
                    sessions = aiHistorySessions,
                    onBack = { tab = Tab.AI },
                    onSessionClick = { sessionId ->
                        scope.launch {
                            val dto = repository.getChatSession(sessionId.toString(), userId)
                            if (dto != null) {
                                activeAiSessionId = sessionId
                                val msgs = runCatching {
                                    val arr = org.json.JSONArray(dto.messages)
                                    (0 until arr.length()).map { i ->
                                        val obj = arr.getJSONObject(i)
                                        AiChatUi(
                                            role = obj.optString("role", "user"),
                                            text = obj.optString("text", "")
                                        )
                                    }
                                }.getOrElse { emptyList() }
                                aiMessages = msgs
                                sessionStore.saveAiMessages(msgs)
                                tab = Tab.AI
                            } else {
                                // Fallback: load from local storage
                                val localMsgs = sessionStore.getAiSessionMessages(sessionId)
                                if (localMsgs.isNotEmpty()) {
                                    activeAiSessionId = sessionId
                                    aiMessages = localMsgs
                                    tab = Tab.AI
                                }
                            }
                        }
                    },
                    onDeleteSession = { sessionId ->
                        scope.launch {
                            repository.deleteChatHistory(sessionId.toString(), userId)
                            aiHistorySessions = aiHistorySessions.filter { it.id != sessionId }
                            if (activeAiSessionId == sessionId) {
                                activeAiSessionId = 0L
                                aiMessages = emptyList()
                            }
                        }
                    },
                    onNewSession = {
                        activeAiSessionId = System.currentTimeMillis()
                        aiMessages = emptyList()
                        sessionStore.saveAiMessages(emptyList())
                        tab = Tab.AI
                    }
                )
            }
            Tab.CREATE_POST -> CreatePostScreen(
                onBack = { tab = Tab.COMMUNITY },
                onPublish = { content, bookId ->
                    scope.launch {
                        val uid = profileUiState.user?.id ?: 0L
                        val uname = profileUiState.user?.username ?: "书友"
                        repository.createPost(content, userId = uid, bookId = bookId, authorName = uname)
                        repository.checkAchievements(uid)
                        AnalyticsTracker.post("create", contentLength = content.length)
                        vm.refresh()
                        tab = Tab.COMMUNITY
                    }
                },
                onUploadImage = { fileName, mimeType, base64Data, onResult ->
                    scope.launch {
                        val url = repository.uploadImage(fileName, mimeType, base64Data)
                        onResult(url)
                    }
                },
                onAiPolish = { raw, onResult ->
                    scope.launch {
                        val polished = repository.chat("请在不改变原意的前提下，润色下面这段社区动态，使其更自然、简洁、有感染力：\n$raw", emptyList())
                        onResult(polished)
                    }
                },
                shelfBooks = state.shelf.map { ShelfBookRef(display = "《${it.title}》", title = it.title, bookId = it.bookId) }
            )
            Tab.BOOK_LIST -> BookListScreen(
                books = state.books,
                onBack = { tab = Tab.HOME },
                onBookClick = {
                    selectedBookId = it.id
                    tab = Tab.DETAIL
                }
            )
            Tab.SEARCH -> SearchScreen(
                onBack = { tab = Tab.HOME },
                onSearch = { query ->
                    searchVm.search(query)
                    AnalyticsTracker.search(query, 0)
                },
                bookResults = searchUiState.bookResults,
                postResults = searchUiState.postResults,
                userResults = searchUiState.userResults,
                activeTab = searchUiState.activeTab,
                onTabChange = { searchVm.setTab(it) },
                loading = searchUiState.loading,
                onBookClick = {
                    selectedBookId = it.id
                    tab = Tab.DETAIL
                },
                onPostClick = {
                    selectedPostId = it.id
                    tab = Tab.POST_DETAIL
                },
                onUserClick = { user ->
                    selectedUserId = user.id
                    previousTab = tab
                    tab = Tab.USER_PROFILE
                },
                searchHistory = searchHistory,
                onSaveHistory = {
                    val current = sessionStore.getSearchHistory().toMutableList()
                    if (!current.contains(it)) {
                        current.add(0, it)
                        if (current.size > 20) current.removeAt(current.lastIndex)
                    }
                    sessionStore.saveSearchHistory(current)
                    searchHistory = current
                },
                onClearHistory = {
                    sessionStore.saveSearchHistory(emptyList())
                    searchHistory = emptyList()
                },
                hotSearches = state.books.take(5).map { it.title }
            )
            Tab.POST_DETAIL -> {
                val post = state.posts.firstOrNull { it.id == selectedPostId } ?: deepLinkPost?.takeIf { it.id == selectedPostId }
                if (post != null) {
                    PostDetailScreen(
                        postId = post.id,
                        author = post.author,
                        content = post.content,
                        aiSummary = post.aiSummary,
                        likes = post.likes,
                        comments = post.comments,
                        createdAt = post.createdAtLabel,
                        onBack = { tab = Tab.COMMUNITY },
                        isLiked = post.id in likedPostIds,
                        onLike = {
                            val key = "like_detail_${post.id}_${profileUiState.user?.id ?: 0L}"
                            if (busyPostActions.contains(key)) return@PostDetailScreen
                            scope.launch {
                                busyPostActions = busyPostActions + key
                                val isLiked = post.id in likedPostIds
                                val resp = if (isLiked) {
                                    repository.unlikePost(post.id, key)
                                } else {
                                    repository.likePost(post.id, key)
                                }
                                if (resp.success && resp.data != null) {
                                    likedPostIds = if (isLiked) likedPostIds - post.id
                                                   else likedPostIds + post.id
                                    sessionStore.saveLikedPostIds(likedPostIds.toList())
                                    vm.updatePostLikes(post.id, resp.data.likes)
                                } else {
                                    snackbarHostState.showSnackbar(resp.message)
                                }
                                busyPostActions = busyPostActions - key
                            }
                        },
                        onComment = { comment ->
                            scope.launch {
                                repository.commentPost(
                                    post.id,
                                    comment,
                                    profileUiState.user?.id,
                                    profileUiState.user?.username,
                                    "detail_comment_${post.id}_${System.currentTimeMillis()}"
                                )
                                vm.refresh()
                                snackbarHostState.showSnackbar("评论成功")
                            }
                        },
                        onReply = { commentId, reply ->
                            scope.launch {
                                repository.replyComment(commentId, reply, profileUiState.user?.id, profileUiState.user?.username)
                                vm.refresh()
                                snackbarHostState.showSnackbar("回复成功")
                            }
                        },
                        onBookmark = {
                            scope.launch {
                                val uid = profileUiState.user?.id ?: 0L
                                repository.bookmarkPost(post.id, uid)
                                snackbarHostState.showSnackbar("已收藏")
                            }
                        },
                        onShare = {
                            ShareCompat.IntentBuilder(activity)
                                .setType("text/plain")
                                .setSubject("书友社区动态")
                                .setText("${post.content.take(50)}...\n\n打开书友App查看详情：http://[REDACTED-SERVER-IP]:8080/post/${post.id}")
                                .setChooserTitle("分享到")
                                .startChooser()
                            scope.launch {
                                repository.sharePost(post.id)
                                snackbarHostState.showSnackbar("分享成功")
                            }
                        },
                        onCommentLike = { commentId, liked ->
                            scope.launch {
                                val uid = profileUiState.user?.id ?: 0L
                                val result = if (liked) {
                                    repository.unlikeComment(commentId, uid)
                                } else {
                                    repository.likeComment(commentId, uid)
                                }
                                if (result != null) {
                                    vm.refresh()
                                } else {
                                    snackbarHostState.showSnackbar(if (liked) "取消点赞失败" else "点赞失败")
                                }
                            }
                        },
                        loadComments = {
                            repository.getPostCommentTree(post.id).map { node ->
                                com.bookmate.app.ui.screens.CommentUi(
                                    id = node.comment.id,
                                    author = node.comment.authorName ?: "书友",
                                    content = node.comment.content,
                                    createdAt = node.comment.createdAt,
                                    likes = node.comment.likes,
                                    authorAvatarUrl = node.comment.authorAvatarUrl,
                                    replies = node.replies.map { r ->
                                        com.bookmate.app.ui.screens.CommentUi(
                                            id = r.id,
                                            author = r.authorName ?: "书友",
                                            content = r.content,
                                            createdAt = r.createdAt,
                                            likes = r.likes,
                                            authorAvatarUrl = r.authorAvatarUrl
                                        )
                                    }
                                )
                            }
                        },
                        bookId = post.bookId,
                        authorAvatarUrl = post.authorAvatarUrl,
                        bookTitle = if (post.bookId != null) {
                            state.books.firstOrNull { it.id == post.bookId }?.title
                        } else null,
                        onViewBook = { bookId ->
                            selectedBookId = bookId
                            tab = Tab.DETAIL
                        }
                    )
                }
            }
            Tab.NOTIFICATION -> NotificationScreen(
                notifications = profileUiState.notifications,
                unreadCount = profileUiState.unreadCount,
                onBack = { tab = Tab.PROFILE },
                onMarkAllRead = {
                    profileVm.markAllNotificationsRead(profileUiState.user?.id ?: 0L)
                },
                onMarkRead = { id ->
                    profileVm.markNotificationRead(id)
                },
                onDelete = { id ->
                    profileVm.deleteNotification(id)
                },
                onRefresh = {
                    profileVm.loadNotifications(profileUiState.user?.id ?: 0L)
                },
                onNotificationClick = { notification ->
                    when (notification.relatedType) {
                        "post" -> {
                            selectedPostId = notification.fromUserId?.let {
                                // relatedId would be the post id; use fromUserId as fallback
                                notification.fromUserId
                            }
                            // Try to find post by related info
                            vm.refresh()
                            tab = Tab.COMMUNITY
                        }
                        "follow" -> {
                            notification.fromUserId?.let { uid ->
                                selectedUserId = uid
                                previousTab = tab
                                tab = Tab.USER_PROFILE
                            }
                        }
                        "buddy", "buddy_request", "buddy_accepted" -> {
                            // 点击共读通知直接跳转到书籍详情页
                            notification.relatedId?.let { bookId ->
                                selectedBookId = bookId
                                vm.refresh()
                                tab = Tab.DETAIL
                            } ?: run {
                                tab = Tab.SHELF
                            }
                        }
                        "comment" -> {
                            // navigate to community to see the comment
                            vm.refresh()
                            tab = Tab.COMMUNITY
                        }
                        else -> {
                            // Default: try community
                            vm.refresh()
                            tab = Tab.COMMUNITY
                        }
                    }
                }
            )
            Tab.ACHIEVEMENTS -> {
                LaunchedEffect(Unit) {
                    repository.checkAchievements(profileUiState.user?.id ?: 0L)
                    profileVm.load(profileUiState.user?.id ?: 0L)
                }
                AchievementScreen(
                    achievements = profileUiState.achievements,
                    onBack = { tab = Tab.PROFILE },
                    totalBooks = profileUiState.stats?.totalBooksRead ?: 0,
                    totalMinutes = (profileUiState.stats?.totalMinutesRead ?: 0).toLong()
                )
            }
            Tab.LEADERBOARD -> LeaderboardScreen(
                entries = leaderboard,
                onBack = { tab = Tab.PROFILE }
            )
            Tab.BOOK_GROUPS -> {
                    LaunchedEffect(Unit) {
                        val uid = profileUiState.user?.id ?: 0L
                        if (uid > 0L && joinedGroupIds.isEmpty()) {
                            joinedGroupIds = repository.getJoinedGroupIds(uid).toSet()
                        }
                    }
                    BookGroupsScreen(
                        groups = bookGroups,
                        joinedGroupIds = joinedGroupIds,
                        onBack = { tab = Tab.PROFILE },
                        onJoinGroup = { groupId ->
                            val uid = profileUiState.user?.id ?: 0L
                            val isJoined = groupId in joinedGroupIds
                            if (isJoined) {
                                joinedGroupIds = joinedGroupIds - groupId
                                scope.launch {
                                    val ok = repository.leaveBookGroup(groupId, uid)
                                    snackbarHostState.showSnackbar(if (ok) "已退出小组" else "退出失败，请稍后重试")
                                    if (ok) bookGroups = repository.getBookGroups()
                                    else joinedGroupIds = joinedGroupIds + groupId
                                }
                            } else {
                                joinedGroupIds = joinedGroupIds + groupId
                                scope.launch {
                                    val ok = repository.joinBookGroup(groupId, uid)
                                    snackbarHostState.showSnackbar(if (ok) "已加入小组，可参与讨论和共读" else "加入失败，请稍后重试")
                                    if (ok) bookGroups = repository.getBookGroups()
                                    else joinedGroupIds = joinedGroupIds - groupId
                                }
                            }
                        },
                        onCreateGroup = { showCreateGroupDialog = true },
                        repository = repository,
                        userId = profileUiState.user?.id ?: 0L
                    )
                    // Inline create group dialog for non-scaffold path
                    if (showCreateGroupDialog) {
                        var groupName by remember { mutableStateOf("") }
                        var groupDesc by remember { mutableStateOf("") }
                        var groupBook by remember { mutableStateOf("") }
                        var groupLoading by remember { mutableStateOf(false) }
                        var groupError by remember { mutableStateOf<String?>(null) }
                        AlertDialog(
                            onDismissRequest = { showCreateGroupDialog = false },
                            title = { Text("创建读书小组") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("小组名称") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = groupDesc, onValueChange = { groupDesc = it }, label = { Text("小组简介") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                                    OutlinedTextField(value = groupBook, onValueChange = { groupBook = it }, label = { Text("共读书籍（选填）") }, modifier = Modifier.fillMaxWidth())
                                    groupError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        if (groupName.isBlank()) { groupError = "请输入小组名称"; return@TextButton }
                                        scope.launch {
                                            groupLoading = true
                                            val result = repository.createBookGroup(com.bookmate.app.data.remote.CreateBookGroupRequest(
                                                name = groupName.trim(), description = groupDesc.trim().ifBlank { null },
                                                coverUrl = null, currentBook = groupBook.trim().ifBlank { null },
                                                creatorId = profileUiState.user?.id
                                            ))
                                            groupLoading = false
                                            if (result != null) {
                                                showCreateGroupDialog = false
                                                snackbarHostState.showSnackbar("小组创建成功")
                                                bookGroups = repository.getBookGroups()
                                            } else { groupError = "创建失败，请稍后重试" }
                                        }
                                    },
                                    enabled = !groupLoading
                                ) { Text(if (groupLoading) "创建中..." else "创建") }
                            },
                            dismissButton = { TextButton(onClick = { showCreateGroupDialog = false }) { Text("取消") } }
                        )
                    }
                }
            Tab.READING_CHALLENGES -> {
                    ReadingChallengeScreen(
                        challenges = challenges,
                        onBack = { tab = Tab.PROFILE },
                        onCreateChallenge = { showCreateChallengeDialog = true },
                        repository = repository,
                        userId = profileUiState.user?.id ?: 0L,
                        onRefresh = {
                            scope.launch {
                                challenges = repository.getReadingChallenges(profileUiState.user?.id ?: 0L)
                            }
                        }
                    )
                    // Inline create challenge dialog for non-scaffold path
                    if (showCreateChallengeDialog) {
                        var ct by remember { mutableStateOf("") }
                        var cd by remember { mutableStateOf("") }
                        var challengeTarget by remember { mutableStateOf("") }
                        var cs by remember { mutableStateOf("") }
                        var ce by remember { mutableStateOf("") }
                        var ccat by remember { mutableStateOf("综合") }
                        var cl by remember { mutableStateOf(false) }
                        var challengeError by remember { mutableStateOf<String?>(null) }
                        AlertDialog(
                            onDismissRequest = { showCreateChallengeDialog = false },
                            title = { Text("发起阅读挑战") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                                    OutlinedTextField(value = ct, onValueChange = { ct = it }, label = { Text("挑战名称") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = cd, onValueChange = { cd = it }, label = { Text("挑战描述") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                                    OutlinedTextField(value = challengeTarget, onValueChange = { challengeTarget = it.filter { c -> c.isDigit() } }, label = { Text("目标阅读本数") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = cs, onValueChange = { cs = it }, label = { Text("开始日期 (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = ce, onValueChange = { ce = it }, label = { Text("结束日期 (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                                    Text("挑战类别", style = MaterialTheme.typography.labelMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("综合", "小说", "历史", "科幻", "哲学", "自定义").forEach { cat ->
                                            FilterChip(selected = ccat == cat, onClick = { ccat = cat }, label = { Text(cat, fontSize = 12.sp) })
                                        }
                                    }
                                    challengeError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    if (ct.isBlank()) { challengeError = "请输入挑战名称"; return@TextButton }
                                    val target = challengeTarget.toIntOrNull()
                                    if (target == null || target <= 0) { challengeError = "请输入有效的目标本数"; return@TextButton }
                                    if (cs.isBlank() || ce.isBlank()) { challengeError = "请输入开始和结束日期"; return@TextButton }
                                    scope.launch {
                                        cl = true
                                        val result = repository.createChallenge(com.bookmate.app.data.remote.CreateChallengeRequest(
                                            title = ct.trim(), description = cd.trim().ifBlank { null },
                                            targetBooks = target, startDate = cs.trim(), endDate = ce.trim(),
                                            category = ccat, creatorId = profileUiState.user?.id
                                        ))
                                        cl = false
                                        if (result != null) {
                                            showCreateChallengeDialog = false
                                            snackbarHostState.showSnackbar("挑战创建成功")
                                            challenges = repository.getReadingChallenges(profileUiState.user?.id ?: 0L)
                                        } else { challengeError = "创建失败，请稍后重试" }
                                    }
                                }, enabled = !cl) { Text(if (cl) "创建中..." else "创建") }
                            },
                            dismissButton = { TextButton(onClick = { showCreateChallengeDialog = false }) { Text("取消") } }
                        )
                    }
                }
            Tab.STATS_DETAIL -> StatsDetailScreen(
                type = statsType,
                stats = profileUiState.stats,
                onBack = { tab = Tab.PROFILE },
                dailyData = dailyStatsData,
                categoryData = dailyCatData,
                periodData = dailyPeriodData
            )
            Tab.FOLLOW_LIST -> FollowListScreen(
                userId = profileUiState.user?.id ?: 0L,
                onBack = { tab = Tab.PROFILE },
                onUserClick = { uid ->
                    selectedUserId = uid
                    previousTab = tab
                    tab = Tab.USER_PROFILE
                },
                onMessageClick = { partnerId, partnerName ->
                    selectedChatPartnerId = partnerId
                    selectedChatPartnerName = partnerName
                    previousTab = tab
                    tab = Tab.CHAT
                },
                loadFollowing = { repository.getFollowing(it) },
                loadFollowers = { repository.getFollowers(it) }
            )
            Tab.USER_PROFILE -> {
                val targetUid = selectedUserId
                if (targetUid != null && targetUid > 0L) {
                    UserProfileScreen(
                        userId = targetUid,
                        currentUserId = profileUiState.user?.id ?: 0L,
                        onBack = { tab = previousTab },
                        repository = repository,
                        onPostClick = { postId ->
                            selectedPostId = postId
                            previousTab = tab
                            tab = Tab.POST_DETAIL
                        },
                        onMessageClick = { partnerId, partnerName ->
                            selectedChatPartnerId = partnerId
                            selectedChatPartnerName = partnerName
                            previousTab = previousTab
                            tab = Tab.CHAT
                        }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        snackbarHostState.showSnackbar("用户信息不存在")
                        tab = Tab.FOLLOW_LIST
                    }
                }
            }
            Tab.RECOMMEND_DETAIL -> RecommendDetailScreen(
                type = recommendType,
                userId = profileUiState.user?.id ?: 0L,
                onBack = { tab = Tab.HOME },
                repository = repository
            )
            Tab.ADMIN -> AdminScreen(
                onBack = { tab = Tab.PROFILE },
                repository = repository,
                userId = profileUiState.user?.id ?: 0L
            )
            Tab.EDIT_PROFILE -> EditProfileScreen(
                currentName = profileUiState.user?.username ?: "",
                currentBio = profileUiState.user?.bio ?: "",
                currentTags = profileUiState.user?.tags?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                currentAvatarUrl = profileUiState.user?.avatarUrl,
                onBack = { tab = Tab.PROFILE },
                onSave = { name, bio, tags, avatarUri ->
                    scope.launch {
                        val userId = profileUiState.user?.id ?: 0L
                        val avatarUrl = avatarUri?.let { uri -> uploadAvatarFromUri(context, repository, uri) }
                        val tagsStr = tags.joinToString(",")
                        val updatedUser = repository.updateUserProfile(userId, name, avatarUrl, bio, tagsStr)
                        if (updatedUser != null) {
                            profileVm.updateUser(updatedUser)
                            snackbarHostState.showSnackbar("保存成功")
                            tab = Tab.PROFILE
                        } else {
                            snackbarHostState.showSnackbar("保存失败，请稍后重试")
                        }
                    }
                }
            )
            Tab.CONVERSATIONS -> ConversationListScreen(
                userId = profileUiState.user?.id ?: 0L,
                onBack = { tab = Tab.PROFILE },
                onChatClick = { partnerId, partnerName ->
                    selectedChatPartnerId = partnerId
                    selectedChatPartnerName = partnerName
                    tab = Tab.CHAT
                },
                repository = repository
            )
            Tab.CHAT -> ChatScreen(
                userId = profileUiState.user?.id ?: 0L,
                partnerId = selectedChatPartnerId,
                partnerName = selectedChatPartnerName,
                onBack = { tab = Tab.CONVERSATIONS },
                repository = repository
            )
            else -> Unit
        }
        return
    }

    // ===== AI 助手浮动按钮（可拖拽 FAB） =====
    // 初始展开显示"AI 助手"文字，3.5 秒后收缩为仅图标
    var aiFabExpanded by remember { mutableStateOf(true) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fabOffsetX = remember { androidx.compose.animation.core.Animatable(sessionStore.getAiFabOffsetX()) }
    val fabOffsetY = remember { androidx.compose.animation.core.Animatable(sessionStore.getAiFabOffsetY()) }

    LaunchedEffect(tab) {
        aiFabExpanded = true
        kotlinx.coroutines.delay(3500)
        aiFabExpanded = false
    }

    // ===== 外观设置弹窗 =====
    // 提供英文字体开关和字体大小调整入口
    if (showAppearanceDialog) {
        AlertDialog(
            onDismissRequest = { showAppearanceDialog = false },
            title = { Text("外观设置") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("英文字体")
                        var useEnglish by remember { mutableStateOf(sessionStore.isUsingEnglishFont()) }
                        Switch(
                            checked = useEnglish,
                            onCheckedChange = {
                                useEnglish = it
                                sessionStore.saveUseEnglishFont(it)
                                onFontLanguageChanged(it)
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showAppearanceDialog = false
                            showFontSizeDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("调整字体大小")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppearanceDialog = false }) { Text("取消") }
            }
        )
    }

    // ===== 字体设置弹窗 =====
    // 提供中英文字体切换开关和五档字体大小选择（特小/小/标准/大/特大）
    if (showFontSizeDialog) {
        var useEnglishFontLocal by remember { mutableStateOf(sessionStore.isUsingEnglishFont()) }
        var fontScaleLocal by remember { mutableStateOf(sessionStore.getFontScale()) }
        AlertDialog(
            onDismissRequest = { showFontSizeDialog = false },
            title = { Text("字体设置") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Font language toggle
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("中英文切换", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("英文使用Serif字体", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = useEnglishFontLocal,
                            onCheckedChange = {
                                useEnglishFontLocal = it
                                sessionStore.saveUseEnglishFont(it)
                                onFontLanguageChanged(it)
                            }
                        )
                    }

                    HorizontalDivider()

                    // Font scale presets
                    Text("字体大小", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    listOf(
                        "特小" to 0.8f,
                        "小" to 0.9f,
                        "标准" to 1.0f,
                        "大" to 1.15f,
                        "特大" to 1.3f
                    ).forEach { (label, value) ->
                        OutlinedButton(
                            onClick = {
                                fontScaleLocal = value
                                sessionStore.saveFontScale(value)
                                sessionStore.saveReaderFontSize(value * 18f)
                                onFontScaleChanged(value)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (kotlin.math.abs(fontScaleLocal - value) < 0.01f) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent
                            )
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(label)
                                Text("预览", fontSize = (14 * value).sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontSizeDialog = false }) { Text("完成") }
            }
        )
    }

    // ===== 修改密码弹窗 =====
    // 验证原密码、新密码一致性后提交修改
    if (showChangePasswordDialog) {
        var oldPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var changePwdLoading by remember { mutableStateOf(false) }
        var changePwdError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text("修改密码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPwd,
                        onValueChange = { oldPwd = it },
                        label = { Text("原密码") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it },
                        label = { Text("新密码") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it },
                        label = { Text("确认新密码") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    changePwdError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (oldPwd.isBlank() || newPwd.isBlank()) {
                            changePwdError = "请填写完整信息"
                            return@TextButton
                        }
                        if (newPwd.length < 6) {
                            changePwdError = "新密码长度至少6位"
                            return@TextButton
                        }
                        if (newPwd != confirmPwd) {
                            changePwdError = "两次输入的密码不一致"
                            return@TextButton
                        }
                        scope.launch {
                            changePwdLoading = true
                            val ok = repository.changePassword(
                                profileUiState.user?.account ?: "",
                                oldPwd,
                                newPwd
                            )
                            changePwdLoading = false
                            if (ok) {
                                showChangePasswordDialog = false
                                snackbarHostState.showSnackbar("密码修改成功")
                            } else {
                                changePwdError = "修改失败，请检查原密码"
                            }
                        }
                    },
                    enabled = !changePwdLoading
                ) { Text(if (changePwdLoading) "修改中..." else "确认修改") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) { Text("取消") }
            }
        )
    }

    // ===== AI 书架阅读报告弹窗 =====
    // 调用 AI 接口分析用户书架数据，生成个性化阅读报告
    if (showShelfSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showShelfSummaryDialog = false },
            title = { Text("AI 阅读报告") },
            text = {
                if (shelfSummaryLoading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("AI 正在分析你的书架...")
                    }
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            shelfSummaryResult ?: "生成失败，请稍后重试",
                            lineHeight = 24.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShelfSummaryDialog = false }) { Text("关闭") }
            }
        )
    }

    // ===== 创建读书小组弹窗 =====
    // 填写小组名称、简介、共读书籍后提交创建请求
    if (showCreateGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        var groupBook by remember { mutableStateOf("") }
        var groupLoading by remember { mutableStateOf(false) }
        var groupError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text("创建读书小组") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("小组名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("小组简介") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                    OutlinedTextField(
                        value = groupBook,
                        onValueChange = { groupBook = it },
                        label = { Text("共读书籍（选填）") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (groupError != null) {
                        Text(groupError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (groupName.isBlank()) {
                            groupError = "请输入小组名称"
                            return@TextButton
                        }
                        scope.launch {
                            groupLoading = true
                            val result = repository.createBookGroup(
                                com.bookmate.app.data.remote.CreateBookGroupRequest(
                                    name = groupName.trim(),
                                    description = groupDesc.trim().ifBlank { null },
                                    coverUrl = null,
                                    currentBook = groupBook.trim().ifBlank { null },
                                    creatorId = profileUiState.user?.id
                                )
                            )
                            groupLoading = false
                            if (result != null) {
                                showCreateGroupDialog = false
                                snackbarHostState.showSnackbar("小组创建成功")
                                bookGroups = repository.getBookGroups()
                            } else {
                                groupError = "创建失败，请稍后重试"
                            }
                        }
                    },
                    enabled = !groupLoading
                ) { Text(if (groupLoading) "创建中..." else "创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text("取消") }
            }
        )
    }

    // ===== 创建阅读挑战弹窗 =====
    // 填写挑战名称、描述、目标本数、日期范围、类别后提交创建请求
    if (showCreateChallengeDialog) {
        var challengeTitle by remember { mutableStateOf("") }
        var challengeDesc by remember { mutableStateOf("") }
        var challengeTarget by remember { mutableStateOf("") }
        var challengeStart by remember { mutableStateOf("") }
        var challengeEnd by remember { mutableStateOf("") }
        var challengeCategory by remember { mutableStateOf("综合") }
        var challengeLoading by remember { mutableStateOf(false) }
        var challengeError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreateChallengeDialog = false },
            title = { Text("发起阅读挑战") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = challengeTitle,
                        onValueChange = { challengeTitle = it },
                        label = { Text("挑战名称") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = challengeDesc,
                        onValueChange = { challengeDesc = it },
                        label = { Text("挑战描述") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                    OutlinedTextField(
                        value = challengeTarget,
                        onValueChange = { challengeTarget = it.filter { c -> c.isDigit() } },
                        label = { Text("目标阅读本数") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = challengeStart,
                        onValueChange = { challengeStart = it },
                        label = { Text("开始日期 (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = challengeEnd,
                        onValueChange = { challengeEnd = it },
                        label = { Text("结束日期 (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Category selector
                    Text("挑战类别", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("综合", "小说", "历史", "科幻", "哲学", "自定义").forEach { cat ->
                            FilterChip(
                                selected = challengeCategory == cat,
                                onClick = { challengeCategory = cat },
                                label = { Text(cat, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (challengeError != null) {
                        Text(challengeError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (challengeTitle.isBlank()) {
                            challengeError = "请输入挑战名称"
                            return@TextButton
                        }
                        val target = challengeTarget.toIntOrNull()
                        if (target == null || target <= 0) {
                            challengeError = "请输入有效的目标本数"
                            return@TextButton
                        }
                        if (challengeStart.isBlank() || challengeEnd.isBlank()) {
                            challengeError = "请输入开始和结束日期"
                            return@TextButton
                        }
                        scope.launch {
                            challengeLoading = true
                            val result = repository.createChallenge(
                                com.bookmate.app.data.remote.CreateChallengeRequest(
                                    title = challengeTitle.trim(),
                                    description = challengeDesc.trim().ifBlank { null },
                                    targetBooks = target,
                                    startDate = challengeStart.trim(),
                                    endDate = challengeEnd.trim(),
                                    category = challengeCategory,
                                    creatorId = profileUiState.user?.id
                                )
                            )
                            challengeLoading = false
                            if (result != null) {
                                showCreateChallengeDialog = false
                                snackbarHostState.showSnackbar("挑战创建成功")
                                challenges = repository.getReadingChallenges(profileUiState.user?.id ?: 0L)
                            } else {
                                challengeError = "创建失败，请稍后重试"
                            }
                        }
                    },
                    enabled = !challengeLoading
                ) { Text(if (challengeLoading) "创建中..." else "创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateChallengeDialog = false }) { Text("取消") }
            }
        )
    }

    // ===== 写书评弹窗 =====
    // 支持评星（1-5星）、输入书评内容、优点、不足、适合人群
    if (showWriteReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var content by remember { mutableStateOf("") }
        var pros by remember { mutableStateOf("") }
        var cons by remember { mutableStateOf("") }
        var suitableFor by remember { mutableStateOf("") }
        var reviewLoading by remember { mutableStateOf(false) }
        var reviewError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showWriteReviewDialog = false },
            title = { Text("写书评") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("评分：")
                        repeat(5) { i ->
                            IconButton(onClick = { rating = i + 1 }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    if (i < rating) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                    null, tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("书评内容") }, modifier = Modifier.fillMaxWidth(), maxLines = 5)
                    OutlinedTextField(value = pros, onValueChange = { pros = it }, label = { Text("优点") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cons, onValueChange = { cons = it }, label = { Text("不足") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = suitableFor, onValueChange = { suitableFor = it }, label = { Text("适合人群") }, modifier = Modifier.fillMaxWidth())
                    reviewError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (content.isBlank()) { reviewError = "请输入书评内容"; return@TextButton }
                    scope.launch {
                        reviewLoading = true
                        val result = repository.createReview(com.bookmate.app.data.remote.ReviewCreateRequest(
                            userId = profileUiState.user?.id ?: 0L,
                            bookId = detail.id,
                            rating = rating,
                            content = content.trim(),
                            pros = pros.trim().ifBlank { null },
                            cons = cons.trim().ifBlank { null },
                            suitableFor = suitableFor.trim().ifBlank { null }
                        ))
                        reviewLoading = false
                        if (result != null) {
                            showWriteReviewDialog = false
                            snackbarHostState.showSnackbar("书评发表成功")
                            detailReviews = repository.getBookReviews(detail.id)
                            detailReviewStats = repository.getBookReviewStats(detail.id)
                        } else {
                            reviewError = "发表失败，可能已评价过此书"
                        }
                    }
                }, enabled = !reviewLoading) { Text(if (reviewLoading) "发表中..." else "发表") }
            },
            dismissButton = { TextButton(onClick = { showWriteReviewDialog = false }) { Text("取消") } }
        )
    }

    // ===== 共读伙伴弹窗 =====
    // 显示待处理的共读邀请、已有的共读伙伴、当前书籍伙伴进度
    // 支持输入好友用户 ID 发送新的共读邀请
    if (showBuddyReadDialog) {
        var buddyUserId by remember { mutableStateOf("") }
        var buddyError by remember { mutableStateOf<String?>(null) }
        var myBuddies by remember { mutableStateOf<List<com.bookmate.app.data.remote.BuddyReadDto>>(emptyList()) }
        var pendingRequests by remember { mutableStateOf<List<com.bookmate.app.data.remote.BuddyReadDto>>(emptyList()) }
        LaunchedEffect(showBuddyReadDialog) {
            if (showBuddyReadDialog) {
                myBuddies = repository.getMyBuddies(profileUiState.user?.id ?: 0L)
                pendingRequests = repository.getPendingBuddyRequests(profileUiState.user?.id ?: 0L)
            }
        }
        AlertDialog(
            onDismissRequest = { showBuddyReadDialog = false },
            title = { Text("寻找共读伙伴") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    // 待处理的邀请（别人发给我的）
                    if (pendingRequests.isNotEmpty()) {
                        Text("待处理的邀请", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                        pendingRequests.forEach { request ->
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.PersonAdd, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${request.user1Name} 邀请你共读", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                            Text("《${request.bookTitle}》", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                repository.declineBuddy(request.id, profileUiState.user?.id ?: 0L)
                                                pendingRequests = repository.getPendingBuddyRequests(profileUiState.user?.id ?: 0L)
                                                myBuddies = repository.getMyBuddies(profileUiState.user?.id ?: 0L)
                                                snackbarHostState.showSnackbar("已拒绝")
                                            }
                                        }) { Text("拒绝", color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                        Button(onClick = {
                                            scope.launch {
                                                repository.acceptBuddy(request.id, profileUiState.user?.id ?: 0L)
                                                pendingRequests = repository.getPendingBuddyRequests(profileUiState.user?.id ?: 0L)
                                                myBuddies = repository.getMyBuddies(profileUiState.user?.id ?: 0L)
                                                snackbarHostState.showSnackbar("已接受！开始共读《${request.bookTitle}》")
                                            }
                                        }) { Text("接受", fontSize = 12.sp) }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(4.dp))
                    }

                    // 已有的共读伙伴
                    val acceptedBuddies = myBuddies.filter { it.status == "accepted" }
                    if (acceptedBuddies.isNotEmpty()) {
                        Text("我的共读伙伴", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        acceptedBuddies.forEach { buddy ->
                            val partnerName = if (buddy.user1Id == (profileUiState.user?.id ?: 0L)) buddy.user2Name else buddy.user1Name
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Person, null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(partnerName, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text("共读：《${buddy.bookTitle}》", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                    }

                    // 当前书籍的伙伴进度
                    buddyPartnerProgress?.let { progress ->
                        if (progress.progress > 0) {
                            Text("当前共读伙伴：${progress.username}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text("伙伴进度：${progress.progress}%（第${progress.currentPage}页）")
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                    }

                    Text("邀请新伙伴共读《${detail.title}》", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    OutlinedTextField(
                        value = buddyUserId,
                        onValueChange = { buddyUserId = it.filter { c -> c.isDigit() } },
                        label = { Text("输入好友的用户ID") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    buddyError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetId = buddyUserId.toLongOrNull()
                    if (targetId == null) { buddyError = "请输入有效ID"; return@TextButton }
                    scope.launch {
                        val result = repository.requestBuddy(com.bookmate.app.data.remote.BuddyRequest(
                            bookId = detail.id,
                            bookTitle = detail.title,
                            userId = profileUiState.user?.id ?: 0L,
                            targetUserId = targetId
                        ))
                        if (result != null) {
                            showBuddyReadDialog = false
                            snackbarHostState.showSnackbar("共读邀请已发送，等待对方接受")
                        } else {
                            buddyError = "邀请失败，可能已发送过或对方已是共读伙伴"
                        }
                    }
                }) { Text("发送邀请") }
            },
            dismissButton = { TextButton(onClick = { showBuddyReadDialog = false }) { Text("关闭") } }
        )
    }

    // ===== 每日阅读目标弹窗 =====
    // 设置每日阅读分钟数目标，展示今日已读时长和完成度进度条
    if (showDailyGoalDialog) {
        var goalMinutes by remember { mutableStateOf(sessionStore.getDailyGoalMinutes().toString()) }
        AlertDialog(
            onDismissRequest = { showDailyGoalDialog = false },
            title = { Text("每日阅读目标") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val todayMin = sessionStore.getTodayReadingMinutes()
                    Text("今日已读：$todayMin 分钟")
                    OutlinedTextField(
                        value = goalMinutes,
                        onValueChange = { goalMinutes = it.filter { c -> c.isDigit() } },
                        label = { Text("每日目标（分钟）") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    val goal = goalMinutes.toIntOrNull() ?: 30
                    val progress = if (goal > 0) (todayMin * 100 / goal).coerceAtMost(100) else 0
                    Text("完成度：$progress%")
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val goal = goalMinutes.toIntOrNull() ?: 30
                    sessionStore.saveDailyGoalMinutes(goal)
                    showDailyGoalDialog = false
                    scope.launch { snackbarHostState.showSnackbar("目标已设为每天${goal}分钟") }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showDailyGoalDialog = false }) { Text("取消") } }
        )
    }

    // ===== 主界面 Scaffold 模式（含底部导航栏） =====
    // 包含：首页、书架、AI、社区发现、书籍详情、个人中心、Battle 对决
    if (showMainScaffold) {
    BookmateTheme(darkTheme = darkTheme, fontScale = fontScale, useEnglishFont = useEnglishFont) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { BottomBar(tab) { tab = it } },
        floatingActionButton = {
            val scopeFab = rememberCoroutineScope()
            val fabScale by animateFloatAsState(targetValue = if (aiFabExpanded) 1f else 0.9f, animationSpec = tween(280), label = "fabScale")
            val fabAlpha by animateFloatAsState(targetValue = if (aiFabExpanded) 1f else 0.95f, animationSpec = tween(280), label = "fabAlpha")
            ExtendedFloatingActionButton(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = fabScale
                        scaleY = fabScale
                        alpha = fabAlpha
                    }
                    .offset { IntOffset(fabOffsetX.value.roundToInt(), fabOffsetY.value.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                scopeFab.launch {
                                    val edge = with(density) { 88.dp.toPx() }
                                    val targetX = if (fabOffsetX.value >= 0f) edge else -edge
                                    val targetY = fabOffsetY.value.coerceIn(with(density) { (-280).dp.toPx() }, with(density) { 88.dp.toPx() })
                                    fabOffsetX.animateTo(targetX, animationSpec = tween(durationMillis = 320))
                                    fabOffsetY.animateTo(targetY, animationSpec = tween(durationMillis = 320))
                                    sessionStore.saveAiFabOffset(fabOffsetX.value, fabOffsetY.value)
                                }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            scopeFab.launch {
                                val xBound = with(density) { 0.33f * 360.dp.toPx() }
                                fabOffsetX.snapTo((fabOffsetX.value + dragAmount.x).coerceIn(-xBound, xBound))
                                fabOffsetY.snapTo((fabOffsetY.value + dragAmount.y).coerceIn(with(density) { (-300).dp.toPx() }, with(density) { 100.dp.toPx() }))
                            }
                        }
                    },
                onClick = {
                    aiFabExpanded = true
                    tab = Tab.AI
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Outlined.SmartToy, null, tint = MaterialTheme.colorScheme.onPrimary) },
                text = { if (aiFabExpanded) Text("AI 助手") }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { p ->
        Box(Modifier.padding(p)) {
            Crossfade(targetState = tab, animationSpec = tween(300), label = "tab") { currentTab ->
            when (currentTab) {
                // ===== 首页：推荐书籍列表 =====
                // 支持按分类筛选（全部/科幻/文学/历史/哲学 + 动态分类）
                Tab.HOME -> {
                    val baseCategories = listOf("全部", "科幻", "文学", "历史", "哲学")
                    val categories = remember(state.books) {
                        val bookCats = state.books.map { it.category }.filter { it.isNotBlank() }.distinct()
                        (baseCategories + bookCats).distinct()
                    }
                    val filteredBooks = if (selectedCategory == "全部") {
                        state.books
                    } else {
                        state.books.filter { it.category == selectedCategory }
                    }
                    HomeScreen(
                        books = filteredBooks,
                        loading = state.loading,
                        isRefreshing = state.loading && state.books.isNotEmpty(),
                        onRefresh = { vm.refresh() },
                        selectedCategory = selectedCategory,
                        categories = categories,
                        onBookClick = {
                            selectedBookId = it.id
                            tab = Tab.DETAIL
                        },
                        onViewAll = {
                            tab = Tab.BOOK_LIST
                        },
                        onSearchClick = { tab = Tab.SEARCH },
                        onNotifications = {
                            profileVm.loadNotifications(profileUiState.user?.id ?: 0L)
                            tab = Tab.NOTIFICATION
                        },
                        onRecommendClick = { idx ->
                            recommendType = idx
                            val prompt = when (idx) {
                                0 -> "请根据当前热门书单，推荐 3 本适合我阅读的书，并给出理由。"
                                1 -> "请分析我的阅读偏好，并给出下一本推荐。"
                                else -> "请给我 5 个当前热门阅读话题，并各用一句话说明。"
                            }
                            aiMessages = aiMessages + AiChatUi("user", prompt)
                            tab = Tab.RECOMMEND_DETAIL
                        },
                        onFavoriteClick = { book ->
                            scope.launch { snackbarHostState.showSnackbar("收藏成功:${book.title}") }
                        },
                        onCategoryClick = { category ->
                            selectedCategory = category
                        },
                        onBattleClick = { tab = Tab.BATTLE }
                    )
                }

                // ===== 书架页面 =====
                // 展示用户正在阅读和已收藏的书籍，支持列表/网格模式切换
                Tab.SHELF -> {
                    // 合并本地离线阅读进度与服务端书架数据
                    // 策略：本地进度高于服务端进度时，使用本地进度，防止网络延迟导致的进度回退
                    val localProgressMap = remember(shelfRefreshKey) { sessionStore.getLocalReadingProgressMap() }
                    val mergedShelf = remember(state.shelf, shelfRefreshKey) {
                        if (localProgressMap.isEmpty()) state.shelf
                        else state.shelf.map { item ->
                            val local = localProgressMap[item.bookId]
                            if (local != null) {
                                val (localProgress, localPage, _) = local
                                if (localProgress > item.progress) item.copy(progress = localProgress, currentPage = localPage)
                                else item
                            } else item
                        }
                    }
                    ShelfScreen(
                    shelf = mergedShelf,
                    loading = state.loading,
                    isRefreshing = state.loading && state.shelf.isNotEmpty(),
                    onRefresh = { vm.refresh(); shelfRefreshKey++ },
                    listMode = shelfListMode,
                    onToggleMode = { shelfListMode = !shelfListMode },
                    onStartReader = { item ->
                        val target = item ?: state.shelf.firstOrNull() ?: return@ShelfScreen
                        readerVm.open(target)
                    },
                    onBookClick = {
                        selectedBookId = it.bookId
                        tab = Tab.DETAIL
                    },
                    onRemoveBook = { bookId ->
                        if (busyShelfBookIds.contains(bookId)) return@ShelfScreen
                        scope.launch {
                            val removedItem = state.shelf.firstOrNull { it.bookId == bookId }
                            busyShelfBookIds = busyShelfBookIds + bookId
                            // Optimistic: remove from UI immediately
                            vm.removeShelfItem(bookId)
                            val ok = repository.removeFromBookshelf(bookId)
                            if (!ok) {
                                vm.refresh()
                                snackbarHostState.showSnackbar("移除失败，请重试")
                            } else {
                                val result = snackbarHostState.showSnackbar(
                                    message = "已从书架移除",
                                    actionLabel = "撤销",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed && removedItem != null) {
                                    scope.launch {
                                        val restoredBook = com.bookmate.app.data.model.BookDto(
                                            id = removedItem.bookId,
                                            title = removedItem.title,
                                            author = "",
                                            coverUrl = removedItem.coverUrl,
                                            description = "",
                                            category = "",
                                            rating = 0.0,
                                            pageCount = 0,
                                            readerCount = 0
                                        )
                                        repository.addToBookshelf(profileUiState.user?.id ?: sessionStore.getUserId(), restoredBook)
                                        vm.refresh()
                                        snackbarHostState.showSnackbar("已恢复到书架")
                                    }
                                }
                            }
                            busyShelfBookIds = busyShelfBookIds - bookId
                        }
                    },
                    onAddBook = {
                        tab = Tab.SEARCH
                    }
                )

                } // end Tab.SHELF block

                // ===== AI 助手页面（流式聊天） =====
                Tab.AI -> {
                    // 处理从书籍详情页等外部模块传入的预设 prompt
                    LaunchedEffect(pendingAiPrompt) {
                        val prompt = pendingAiPrompt ?: return@LaunchedEffect
                        pendingAiPrompt = null
                        if (prompt.isNotBlank() && !aiLoading) {
                            aiMessages = aiMessages + AiChatUi("user", prompt)
                            aiLoading = true
                            aiMessages = aiMessages + AiChatUi("assistant", "")
                            val history = aiMessages.takeLast(12).map { AiMessage(role = it.role, content = it.text) }
                            var streamResult: String? = null
                            try {
                                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                                    val fullText = StringBuilder()
                                    var lastFlush = System.currentTimeMillis()
                                    val result = repository.chatStream(prompt, history) { delta ->
                                        fullText.append(delta)
                                        val now = System.currentTimeMillis()
                                        if (now - lastFlush >= 80) {
                                            lastFlush = now
                                            val currentText = fullText.toString()
                                            scope.launch {
                                                val idx = aiMessages.lastIndex
                                                if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                    val updated = aiMessages.toMutableList()
                                                    updated[idx] = updated[idx].copy(text = currentText)
                                                    aiMessages = updated
                                                }
                                            }
                                        }
                                    }
                                    streamResult = result
                                    val finalText = fullText.toString()
                                    if (finalText.isNotEmpty()) {
                                        scope.launch {
                                            val idx = aiMessages.lastIndex
                                            if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                val updated = aiMessages.toMutableList()
                                                updated[idx] = updated[idx].copy(text = finalText)
                                                aiMessages = updated
                                            }
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                                streamResult = null
                            }
                            if (streamResult.isNullOrBlank()) {
                                val fallback = withContext(kotlinx.coroutines.NonCancellable) { repository.chat(prompt, history) }
                                val idx = aiMessages.lastIndex
                                if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                    val updated = aiMessages.toMutableList()
                                    updated[idx] = updated[idx].copy(text = fallback?.takeIf { !it.contains("AI 调用失败") && !it.contains("Call Failed") } ?: "关于《${detail.title}》，我建议你可以从这几个方面入手：1）了解作者${detail.author}的创作背景 2）关注书中的核心主题 3）思考与其他同类作品的比较。具体问题可以继续问我。")
                                    aiMessages = updated
                                }
                            }
                            if (activeAiSessionId == 0L) activeAiSessionId = System.currentTimeMillis()
                            sessionStore.saveAiMessages(aiMessages)
                            sessionStore.saveAiSessionMessages(activeAiSessionId, aiMessages)
                            sessionStore.upsertAiSession(
                                AiSessionUi(
                                    id = activeAiSessionId,
                                    title = prompt.take(20),
                                    lastMessage = aiMessages.lastOrNull()?.text ?: "",
                                    messageCount = aiMessages.size,
                                    updatedAt = java.time.LocalDateTime.now().toString()
                                )
                            )
                            scope.launch {
                                val uid = profileUiState.user?.id ?: 0L
                                val json = org.json.JSONArray().apply {
                                    aiMessages.forEach { msg ->
                                        put(org.json.JSONObject().apply {
                                            put("role", msg.role)
                                            put("text", msg.text)
                                        })
                                    }
                                }.toString()
                                repository.saveChatHistory(
                                    SaveChatHistoryRequest(uid, activeAiSessionId.toString(),
                                        prompt.take(20), json)
                                )
                            }
                            aiLoading = false
                        }
                    }
                    AiScreen(
                    messages = aiMessages,
                    loading = aiLoading,
                    onSend = { msg ->
                        if (!aiLoading) {
                            scope.launch {
                                aiMessages = aiMessages + AiChatUi("user", msg)
                                AnalyticsTracker.ai("send", promptLength = msg.length)
                                aiLoading = true
                                aiMessages = aiMessages + AiChatUi("assistant", "")
                                val history = aiMessages.takeLast(12).map { AiMessage(role = it.role, content = it.text) }
                                var streamResult: String? = null
                                try {
                                    withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                                        val batchBuffer = StringBuilder()
                                        var lastFlush = System.currentTimeMillis()
                                        val result = repository.chatStream(msg, history) { delta ->
                                            batchBuffer.append(delta)
                                            val now = System.currentTimeMillis()
                                            if (now - lastFlush >= 60 || batchBuffer.length > 80) {
                                                val chunk = batchBuffer.toString()
                                                batchBuffer.clear()
                                                lastFlush = now
                                                scope.launch {
                                                    val idx = aiMessages.lastIndex
                                                    if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                        val updated = aiMessages.toMutableList()
                                                        updated[idx] = updated[idx].copy(text = updated[idx].text + chunk)
                                                        aiMessages = updated
                                                    }
                                                }
                                            }
                                        }
                                        streamResult = result
                                        val remainder = batchBuffer.toString()
                                        if (remainder.isNotEmpty()) {
                                            scope.launch {
                                                val idx = aiMessages.lastIndex
                                                if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                    val updated = aiMessages.toMutableList()
                                                    updated[idx] = updated[idx].copy(text = updated[idx].text + remainder)
                                                    aiMessages = updated
                                                }
                                            }
                                        }
                                    }
                                } catch (_: Exception) {
                                    streamResult = null
                                }
                                if (streamResult.isNullOrBlank()) {
                                    val fallback = withContext(kotlinx.coroutines.NonCancellable) { repository.chat(msg, history) }
                                    val idx = aiMessages.lastIndex
                                    if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                        val updated = aiMessages.toMutableList()
                                        updated[idx] = updated[idx].copy(text = fallback?.takeIf { !it.contains("AI 调用失败") && !it.contains("Call Failed") } ?: "AI 服务暂时连接失败，我先给你一个离线建议：可以从书名、人物关系、核心冲突和你最有感触的句子入手继续提问。稍后网络恢复后我会给出更完整的智能回答。")
                                        aiMessages = updated
                                    }
                                }
                                if (activeAiSessionId == 0L) activeAiSessionId = System.currentTimeMillis()
                                sessionStore.saveAiMessages(aiMessages)
                                sessionStore.saveAiSessionMessages(activeAiSessionId, aiMessages)
                                sessionStore.upsertAiSession(
                                    AiSessionUi(
                                        id = activeAiSessionId,
                                        title = aiMessages.firstOrNull { it.role == "user" }?.text?.take(20) ?: "新对话",
                                        lastMessage = aiMessages.lastOrNull()?.text ?: "",
                                        messageCount = aiMessages.size,
                                        updatedAt = java.time.LocalDateTime.now().toString()
                                    )
                                )
                                scope.launch {
                                    val uid = profileUiState.user?.id ?: 0L
                                    val json = org.json.JSONArray().apply {
                                        aiMessages.forEach { msg ->
                                            put(org.json.JSONObject().apply {
                                                put("role", msg.role)
                                                put("text", msg.text)
                                            })
                                        }
                                    }.toString()
                                    repository.saveChatHistory(
                                        SaveChatHistoryRequest(uid, activeAiSessionId.toString(),
                                            aiMessages.firstOrNull { it.role == "user" }?.text?.take(20) ?: "新对话", json)
                                    )
                                }
                                aiLoading = false
                            }
                        }
                    },
                    onQuickAction = { prompt ->
                        if (!aiLoading) {
                            scope.launch {
                                aiMessages = aiMessages + AiChatUi("user", prompt)
                                AnalyticsTracker.ai("quick_action", promptLength = prompt.length)
                                aiLoading = true
                                aiMessages = aiMessages + AiChatUi("assistant", "")
                                val history = aiMessages.takeLast(12).map { AiMessage(role = it.role, content = it.text) }
                                var streamResult: String? = null
                                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                                    val batchBuffer = StringBuilder()
                                    var lastFlush = System.currentTimeMillis()
                                    val result = repository.chatStream(prompt, history) { delta ->
                                        batchBuffer.append(delta)
                                        val now = System.currentTimeMillis()
                                        if (now - lastFlush >= 60 || batchBuffer.length > 80) {
                                            val chunk = batchBuffer.toString()
                                            batchBuffer.clear()
                                            lastFlush = now
                                            scope.launch {
                                                val idx = aiMessages.lastIndex
                                                if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                    val updated = aiMessages.toMutableList()
                                                    updated[idx] = updated[idx].copy(text = updated[idx].text + chunk)
                                                    aiMessages = updated
                                                }
                                            }
                                        }
                                    }
                                    streamResult = result
                                    val remainder = batchBuffer.toString()
                                    if (remainder.isNotEmpty()) {
                                        scope.launch {
                                            val idx = aiMessages.lastIndex
                                            if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                                val updated = aiMessages.toMutableList()
                                                updated[idx] = updated[idx].copy(text = updated[idx].text + remainder)
                                                aiMessages = updated
                                            }
                                        }
                                    }
                                }
                                if (streamResult.isNullOrBlank()) {
                                    val fallback = repository.chat(prompt, history)
                                    val idx = aiMessages.lastIndex
                                    if (idx >= 0 && aiMessages[idx].role == "assistant") {
                                        val updated = aiMessages.toMutableList()
                                        updated[idx] = updated[idx].copy(text = fallback ?: "网络异常，请稍后重试")
                                        aiMessages = updated
                                    }
                                }
                                if (activeAiSessionId == 0L) activeAiSessionId = System.currentTimeMillis()
                                sessionStore.saveAiMessages(aiMessages)
                                sessionStore.saveAiSessionMessages(activeAiSessionId, aiMessages)
                                sessionStore.upsertAiSession(
                                    AiSessionUi(
                                        id = activeAiSessionId,
                                        title = aiMessages.firstOrNull { it.role == "user" }?.text?.take(20) ?: "新对话",
                                        lastMessage = aiMessages.lastOrNull()?.text ?: "",
                                        messageCount = aiMessages.size,
                                        updatedAt = java.time.LocalDateTime.now().toString()
                                    )
                                )
                                scope.launch {
                                    val uid = profileUiState.user?.id ?: 0L
                                    val json = org.json.JSONArray().apply {
                                        aiMessages.forEach { msg ->
                                            put(org.json.JSONObject().apply {
                                                put("role", msg.role)
                                                put("text", msg.text)
                                            })
                                        }
                                    }.toString()
                                    repository.saveChatHistory(
                                        SaveChatHistoryRequest(uid, activeAiSessionId.toString(),
                                            aiMessages.firstOrNull { it.role == "user" }?.text?.take(20) ?: "新对话", json)
                                    )
                                }
                                aiLoading = false
                            }
                        }
                    },
                    onShowHistory = { tab = Tab.AI_HISTORY },
                    onClearHistory = {
                        sessionStore.saveAiMessages(emptyList())
                        aiMessages = emptyList()
                        scope.launch { snackbarHostState.showSnackbar("聊天记录已清空") }
                    }
                )
                }

                // ===== 社区发现页面 =====
                Tab.COMMUNITY -> {
                    // 加载用户已收藏的帖子 ID 列表，用于在列表中显示收藏状态
                    LaunchedEffect(Unit) {
                        val uid = profileUiState.user?.id ?: 0L
                        if (uid > 0) {
                            communityBookmarkedIds = repository.getBookmarkedPostIds(uid)
                        }
                    }
                    CommunityScreen(
                    posts = state.posts,
                    loading = state.postsLoading,
                    errorMessage = state.postsError,
                    onRefresh = { vm.refresh() },
                    onLoadMore = { vm.loadMorePosts() },
                    hasMore = state.postsHasNext,
                    feedMode = communityFeedMode,
                    onFeedModeChange = { mode ->
                        communityFeedMode = mode
                        vm.setFeedMode(mode, profileUiState.user?.id ?: 0L)
                    },
                    onCreatePost = { tab = Tab.CREATE_POST },
                    currentUserId = profileUiState.user?.id ?: 0L,
                    repository = repository,
                    onFollowUser = { targetId ->
                        repository.followUser(profileUiState.user?.id ?: 0L, targetId)
                    },
                    onUnfollowUser = { targetId ->
                        repository.unfollowUser(profileUiState.user?.id ?: 0L, targetId)
                    },
                    onLikePost = { postId ->
                        val key = "like_${profileUiState.user?.id ?: 0L}_$postId"
                        if (busyPostActions.contains(key)) return@CommunityScreen
                        scope.launch {
                            busyPostActions = busyPostActions + key
                            val isLiked = postId in likedPostIds
                            val resp = if (isLiked) {
                                repository.unlikePost(postId, key)
                            } else {
                                repository.likePost(postId, key)
                            }
                            if (resp.success && resp.data != null) {
                                likedPostIds = if (isLiked) likedPostIds - postId
                                               else likedPostIds + postId
                                sessionStore.saveLikedPostIds(likedPostIds.toList())
                                vm.updatePostLikes(postId, resp.data.likes)
                                snackbarHostState.showSnackbar(if (isLiked) "已取消点赞" else "已点赞")
                            } else {
                                snackbarHostState.showSnackbar(resp.message)
                            }
                            busyPostActions = busyPostActions - key
                        }
                    },
                    onCommentPost = { postId, comment ->
                        val actionKey = "comment_${postId}_${System.currentTimeMillis()}"
                        if (busyPostActions.contains("busy_comment_$postId")) return@CommunityScreen
                        scope.launch {
                            busyPostActions = busyPostActions + "busy_comment_$postId"
                            val result = repository.commentPost(
                                postId,
                                comment,
                                profileUiState.user?.id,
                                profileUiState.user?.username,
                                actionKey
                            )
                            vm.refresh()
                            val message = if (result != null) "评论成功" else "评论失败，请重试"
                            snackbarHostState.showSnackbar(message)
                            busyPostActions = busyPostActions - "busy_comment_$postId"
                        }
                    },
                    onBookmarkPost = { postId ->
                        val key = "bookmark_$postId"
                        if (busyPostActions.contains(key)) return@CommunityScreen
                        scope.launch {
                            busyPostActions = busyPostActions + key
                            val userId = profileUiState.user?.id ?: 0L
                            val ok = repository.bookmarkPost(postId, userId, key)
                            val message = if (ok) "已收藏" else "收藏失败，请重试"
                            snackbarHostState.showSnackbar(message)
                            busyPostActions = busyPostActions - key
                        }
                    },
                    onUnbookmarkPost = { postId ->
                        scope.launch {
                            val userId = profileUiState.user?.id ?: 0L
                            val ok = repository.unbookmarkPost(postId, userId)
                            if (ok) {
                                communityBookmarkedIds = communityBookmarkedIds - postId
                            }
                        }
                    },
                    bookmarkedPostIds = communityBookmarkedIds,
                    likedPostIds = likedPostIds,
                    onSharePost = { postId ->
                        val key = "share_$postId"
                        if (busyPostActions.contains(key)) return@CommunityScreen
                        scope.launch {
                            busyPostActions = busyPostActions + key
                            val ok = repository.sharePost(postId, key)
                            val message = if (ok) "分享成功" else "分享失败，请重试"
                            snackbarHostState.showSnackbar(message)
                            busyPostActions = busyPostActions - key
                        }
                        val post = state.posts.firstOrNull { it.id == postId }
                        ShareCompat.IntentBuilder(activity)
                            .setType("text/plain")
                            .setSubject("书友社区动态")
                            .setText("${post?.content?.take(50) ?: ""}...\n\n打开书友App查看详情：http://[REDACTED-SERVER-IP]:8080/post/$postId")
                            .setChooserTitle("分享到")
                            .startChooser()
                    },
                    onReportPost = { postId, reason ->
                        scope.launch {
                            val userId = profileUiState.user?.id ?: 0L
                            val ok = repository.reportPost(postId, userId, reason)
                            val message = if (ok) "举报已提交，我们会尽快处理" else "举报失败，请重试"
                            snackbarHostState.showSnackbar(message)
                        }
                    },
                    onPostClick = { postId ->
                        selectedPostId = postId
                        tab = Tab.POST_DETAIL
                    }
                )
                }

                // ===== 书籍详情页面 =====
                Tab.DETAIL -> {
                    // 加载书评、书评统计、共读伙伴进度
                    LaunchedEffect(detail.id) {
                        if (detail.id > 0) {
                            detailReviews = repository.getBookReviews(detail.id)
                            detailReviewStats = repository.getBookReviewStats(detail.id)
                            buddyPartnerProgress = repository.getPartnerProgress(detail.id, profileUiState.user?.id ?: 0L)
                        }
                    }
                    var aiSummaryText by remember { mutableStateOf(detail.aiSummary) }
                    var aiSummaryLoading by remember { mutableStateOf(false) }
                    LaunchedEffect(detail.id) { aiSummaryText = detail.aiSummary }
                    DetailScreen(
                        detail = detail.copy(aiSummary = aiSummaryText),
                        onBack = { tab = Tab.HOME },
                        onStartReader = {
                            val existing = state.shelf.firstOrNull { it.bookId == detail.id }
                            if (existing != null) {
                                readerVm.open(existing)
                            } else {
                                val book = state.books.firstOrNull { it.id == detail.id }
                                val item = com.bookmate.app.data.model.BookshelfItemDto(
                                    userId = profileUiState.user?.id ?: 0L,
                                    bookId = detail.id,
                                    title = detail.title,
                                    coverUrl = detail.coverUrl,
                                    progress = 0,
                                    currentPage = 1,
                                    status = "reading"
                                )
                                readerVm.open(item)
                                scope.launch {
                                    if (book != null) {
                                        repository.addToBookshelf(profileUiState.user?.id ?: 0L, book)
                                        vm.refresh()
                                    }
                                }
                            }
                        },
                        onAddToShelf = {
                            if (!addShelfLoading) {
                                scope.launch {
                                    addShelfLoading = true
                                    val ok = detail.id > 0 && state.books.firstOrNull { it.id == detail.id }?.let { repository.addToBookshelf(profileUiState.user?.id ?: 0L, it) } == true
                                    if (ok) vm.refresh()
                                    snackbarHostState.showSnackbar(if (ok) "已加入书架" else "添加失败，请重试")
                                    addShelfLoading = false
                                }
                            }
                        },
                        onOpenAi = {
                            pendingAiPrompt = "我想了解《${detail.title}》这本书，作者是${detail.author}。请给我介绍一下这本书的主要内容、主题和阅读价值。"
                            tab = Tab.AI
                        },
                        onShare = {
                            ShareCompat.IntentBuilder(activity)
                                .setType("text/plain")
                                .setSubject("推荐书籍：${detail.title}")
                                .setText("我正在看《${detail.title}》，作者：${detail.author}\n\n你也来看看吧！\nhttp://[REDACTED-SERVER-IP]:8080/book/${detail.id}")
                                .setChooserTitle("分享到")
                                .startChooser()
                        },
                        onDownload = {
                            scope.launch {
                                val bookId = detail.id
                                if (bookId > 0 && !downloadManager.isBookDownloaded(bookId)) {
                                    snackbarHostState.showSnackbar("正在下载《${detail.title}》...")
                                    val content = repository.getBookContent(bookId)
                                    if (content.isNotEmpty()) {
                                        downloadManager.saveDownloadedBook(bookId, detail.title, content)
                                        snackbarHostState.showSnackbar("《${detail.title}》已下载（${content.size}页），可离线阅读")
                                    } else {
                                        // fallback: store at least what we have
                                        val fallback = listOf(
                                            "《${detail.title}》—— ${detail.author}",
                                            detail.aiSummary,
                                            "（内容加载失败，请联网后重试下载）"
                                        )
                                        downloadManager.saveDownloadedBook(bookId, detail.title, fallback)
                                        snackbarHostState.showSnackbar("下载失败，请稍后重试")
                                    }
                                }
                            }
                        },
                        isDownloaded = detail.id > 0 && downloadManager.isBookDownloaded(detail.id),
                        isInShelf = state.shelf.any { it.bookId == detail.id },
                        addShelfLoading = addShelfLoading,
                        onWriteReview = { showWriteReviewDialog = true },
                        onBuddyRead = { showBuddyReadDialog = true },
                        reviews = detailReviews,
                        reviewStats = detailReviewStats,
                        onRegenerateSummary = {
                            scope.launch {
                                if (detail.id <= 0) return@launch
                                aiSummaryLoading = true
                                val result = repository.bookSummary(detail.id)
                                if (result != null) {
                                    aiSummaryText = result
                                } else {
                                    snackbarHostState.showSnackbar("AI摘要生成失败，请稍后重试")
                                }
                                aiSummaryLoading = false
                            }
                        },
                        aiSummaryLoading = aiSummaryLoading,
                        onGenerateReview = { style ->
                            scope.launch {
                                if (detail.id <= 0) return@launch
                                aiSummaryLoading = true
                                val result = repository.bookReview(detail.id, style)
                                if (result != null) {
                                    aiSummaryText = "[${style}风格书评]\n\n$result"
                                }
                                aiSummaryLoading = false
                            }
                        }
                    )
                }

                Tab.PROFILE -> {
                    LaunchedEffect(Unit) {
                        if (profileUiState.stats == null || profileUiState.achievements.isEmpty()) {
                            profileVm.load(profileUiState.user?.id ?: 0L)
                        }
                    }
                    val profileStats = remember(profileUiState.stats) { profileUiState.stats }
                    val profileHours = (profileStats?.totalMinutesRead ?: 0) / 60
                    val profileBooks = profileStats?.totalBooksRead ?: 0
                    val profileWords = (profileStats?.totalPagesRead ?: 0) * 500L
                    ProfileScreen(
                    onLogout = {
                        token = null
                        ApiClient.authToken = null
                        sessionStore.clearToken()
                        aiMessages = emptyList()
                        WebSocketManager.disconnectAll()
                        tab = Tab.HOME
                    },
                    onMyPosts = { tab = Tab.MY_POSTS },
                    onMyFavorites = { tab = Tab.MY_FAVORITES },
                    onMyHistory = { tab = Tab.MY_HISTORY },
                    onBookmarksNotes = { tab = Tab.BOOKMARKS_NOTES },
                    onOfflineDownloads = { tab = Tab.OFFLINE_DOWNLOADS },
                    onChangeFontSize = {
                        showAppearanceDialog = true
                    },
                    onClearCache = {
                        scope.launch {
                            sessionStore.saveAiMessages(emptyList())
                            aiMessages = emptyList()
                            snackbarHostState.showSnackbar("缓存已清除")
                        }
                    },
                    onEditProfile = { tab = Tab.EDIT_PROFILE },
                    onStatClick = { label ->
                        scope.launch {
                            try {
                                statsType = label
                                val uid = profileUiState.user?.id ?: 0L
                                val statsData = repository.getDailyReadingStats(uid)
                                dailyStatsData = statsData.daily
                                dailyCatData = statsData.categories
                                dailyPeriodData = statsData.timePeriods
                                tab = Tab.STATS_DETAIL
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("加载统计失败: ${e.message}")
                            }
                        }
                    },
                    onViewAllRecommendations = {
                        recommendType = 0
                        tab = Tab.RECOMMEND_DETAIL
                    },
                    isDarkMode = darkTheme,
                    onDarkModeChanged = { onDarkModeChanged(it) },
                    onNotifications = {
                        profileVm.loadNotifications(profileUiState.user?.id ?: 0L)
                        tab = Tab.NOTIFICATION
                    },
                    notificationCount = profileUiState.unreadCount,
                    onAchievements = {
                        scope.launch {
                            profileVm.load(profileUiState.user?.id ?: 0L)
                            tab = Tab.ACHIEVEMENTS
                        }
                    },
                    onLeaderboard = {
                        scope.launch {
                            leaderboard = repository.getLeaderboard()
                            tab = Tab.LEADERBOARD
                        }
                    },
                    onBookGroups = {
                        scope.launch {
                            bookGroups = repository.getBookGroups()
                            tab = Tab.BOOK_GROUPS
                        }
                    },
                    onReadingChallenge = {
                        scope.launch {
                            challenges = repository.getReadingChallenges(profileUiState.user?.id ?: 0L)
                            tab = Tab.READING_CHALLENGES
                        }
                    },
                    onFollowing = {
                        tab = Tab.FOLLOW_LIST
                    },
                    onMessages = { tab = Tab.CONVERSATIONS },
                    messageUnread = unreadMsgCount,
                    onChangePassword = { showChangePasswordDialog = true },
                    onShelfSummary = {
                        scope.launch {
                            showShelfSummaryDialog = true
                            shelfSummaryLoading = true
                            shelfSummaryResult = null
                            val shelfBooks = state.shelf
                            val currentShelfCount = shelfBooks.size
                            val readingCount = shelfBooks.count { it.status == "reading" }
                            val finishedCount = shelfBooks.count { it.status == "finished" }
                            val shelfInfo = "当前书架共有 $currentShelfCount 本书（在读 $readingCount 本，已读完 $finishedCount 本）。"
                            val result = repository.getShelfSummary(profileUiState.user?.id ?: 0L)
                            shelfSummaryResult = if (result != null) {
                                "$shelfInfo\n\n$result"
                            } else {
                                "$shelfInfo\n\nAI 服务暂时不可用，请稍后重试。"
                            }
                            shelfSummaryLoading = false
                        }
                    },
                    cacheSize = remember {
                        val cacheDir = context.cacheDir
                        val totalBytes = cacheDir.walkTopDown().sumOf { it.length() }
                        when {
                            totalBytes < 1024 -> "${totalBytes} B"
                            totalBytes < 1024 * 1024 -> "${totalBytes / 1024} KB"
                            else -> "%.1f MB".format(totalBytes / (1024.0 * 1024.0))
                        }
                    },
                    userId = profileUiState.user?.id ?: 0L,
                    username = profileUiState.user?.username ?: "书友",
                    avatarUrl = profileUiState.user?.avatarUrl,
                    tags = profileUiState.user?.tags?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                    totalHours = profileHours,
                    totalBooks = profileBooks,
                    totalWords = profileWords,
                    badges = profileUiState.achievements,
                    onAdmin = { tab = Tab.ADMIN },
                    isAdmin = profileUiState.user?.role == "admin"
                )
                }

                Tab.EDIT_PROFILE -> EditProfileScreen(
                        currentName = profileUiState.user?.username ?: "",
                        currentBio = profileUiState.user?.bio ?: "",
                        currentTags = profileUiState.user?.tags?.split(",")?.filter { it.isNotBlank() } ?: emptyList(),
                        currentAvatarUrl = profileUiState.user?.avatarUrl,
                        onBack = { tab = Tab.PROFILE },
                        onSave = { name, bio, tags, avatarUri ->
                            scope.launch {
                                val userId = profileUiState.user?.id ?: 0L
                                val avatarUrl = avatarUri?.let { uri -> uploadAvatarFromUri(context, repository, uri) }
                                val tagsStr = tags.joinToString(",")
                                val updatedUser = repository.updateUserProfile(userId, name, avatarUrl, bio, tagsStr)
                                if (updatedUser != null) {
                                    profileVm.updateUser(updatedUser)
                                    snackbarHostState.showSnackbar("保存成功")
                                    tab = Tab.PROFILE
                                } else {
                                    snackbarHostState.showSnackbar("保存失败，请稍后重试")
                                }
                            }
                        }
                    )

                Tab.RECOMMEND_DETAIL -> RecommendDetailScreen(
                    type = recommendType,
                    userId = profileUiState.user?.id ?: 0L,
                    onBack = { tab = Tab.HOME },
                    repository = repository
                )

                Tab.STATS_DETAIL -> StatsDetailScreen(
                    type = statsType,
                    stats = profileUiState.stats,
                    onBack = { tab = Tab.PROFILE },
                    dailyData = dailyStatsData,
                    categoryData = dailyCatData,
                    periodData = dailyPeriodData
                )

                Tab.FOLLOW_LIST -> FollowListScreen(
                    userId = profileUiState.user?.id ?: 0L,
                    onBack = { tab = Tab.PROFILE },
                    onUserClick = { uid ->
                        selectedUserId = uid
                        previousTab = tab
                        tab = Tab.USER_PROFILE
                    },
                    onMessageClick = { partnerId, partnerName ->
                        selectedChatPartnerId = partnerId
                        selectedChatPartnerName = partnerName
                        tab = Tab.CHAT
                    },
                    loadFollowing = { repository.getFollowing(it) },
                    loadFollowers = { repository.getFollowers(it) }
                )

                Tab.USER_PROFILE -> {
                    val targetUid = selectedUserId
                    if (targetUid != null && targetUid > 0L) {
                        UserProfileScreen(
                            userId = targetUid,
                            currentUserId = profileUiState.user?.id ?: 0L,
                            onBack = { tab = previousTab },
                            repository = repository,
                            onPostClick = { postId ->
                                selectedPostId = postId
                                tab = Tab.POST_DETAIL
                            },
                            onMessageClick = { partnerId, partnerName ->
                                selectedChatPartnerId = partnerId
                                selectedChatPartnerName = partnerName
                                tab = Tab.CHAT
                            }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            snackbarHostState.showSnackbar("用户信息不存在")
                            tab = Tab.FOLLOW_LIST
                        }
                    }
                }

                Tab.BATTLE -> {
                    var battleData by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
                    var battleLoading by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        battleLoading = true
                        battleData = repository.getCurrentBattles()
                        battleLoading = false
                    }
                    BookBattleScreen(
                        battles = battleData.map { mapToBattleUi(it) },
                        loading = battleLoading,
                        onBack = { tab = Tab.HOME },
                        onVote = { battleId, side ->
                            scope.launch {
                                try {
                                    val result = repository.voteBattle(battleId, side)
                                    if (result != null) {
                                        battleData = repository.getCurrentBattles()
                                        snackbarHostState.showSnackbar("投票成功！")
                                    } else {
                                        snackbarHostState.showSnackbar("投票失败，请稍后重试")
                                    }
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("投票异常: ${e.message}")
                                }
                            }
                        },
                        onRefresh = {
                            scope.launch {
                                battleLoading = true
                                battleData = repository.refreshBattles()
                                battleLoading = false
                            }
                        }
                    )
                }

                else -> Unit
            }
            }

            // Stats dialog removed — StatsDetailScreen handles stat display
        }
    }
    } // closes if (showMainScaffold)
    }
}

/**
 * 启动闪屏页
 *
 * 显示应用 Logo、名称和 Slogan，持续 2 秒后自动消失进入主流程。
 * 背景色为品牌主色 (#C56A3C)，文字和图标为白色。
 *
 * @param onFinished 闪屏结束后的回调，用于将 showSplash 设为 false
 */
@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        kotlinx.coroutines.delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .background(Color(0xFFC56A3C)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(88.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Bookmate",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                fontFamily = FontFamily.Default
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "连系每一段阅读时光",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * 底部导航栏
 *
 * 包含五个一级导航项：
 * - 首页（Home）：书籍推荐、分类浏览
 * - 书架（Shelf）：正在阅读和已收藏的书籍
 * - AI（SmartToy）：AI 智能助手聊天
 * - 发现（Groups）：社区动态
 * - 我的（Person）：个人中心
 *
 * 通过 selected 属性高亮当前选中的导航项。
 *
 * @param tab 当前激活的 Tab
 * @param onTab Tab 切换回调
 */
@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(
            selected = tab == Tab.HOME,
            onClick = { onTab(Tab.HOME) },
            icon = { Icon(Icons.Outlined.Home, null) },
            label = { Text("首页") }
        )
        NavigationBarItem(
            selected = tab == Tab.SHELF,
            onClick = { onTab(Tab.SHELF) },
            icon = { Icon(Icons.Outlined.AutoStories, null) },
            label = { Text("书架") }
        )
        NavigationBarItem(
            selected = tab == Tab.AI,
            onClick = { onTab(Tab.AI) },
            icon = { Icon(Icons.Outlined.SmartToy, null) },
            label = { Text("AI") }
        )
        NavigationBarItem(
            selected = tab == Tab.COMMUNITY,
            onClick = { onTab(Tab.COMMUNITY) },
            icon = { Icon(Icons.Outlined.Groups, null) },
            label = { Text("发现") }
        )
        NavigationBarItem(
            selected = tab == Tab.PROFILE,
            onClick = { onTab(Tab.PROFILE) },
            icon = { Icon(Icons.Outlined.Person, null) },
            label = { Text("我的") }
        )
    }
}

/**
 * 将服务端返回的书籍对战原始 Map 数据转换为 UI 模型 BattleUi
 *
 * 书籍对战（Book Battle）功能允许两本书进行"对决"，用户可以投票选择喜欢的书。
 * 此函数处理 Map 到强类型数据类的转换，并对缺失字段提供默认值。
 *
 * @param map 服务端返回的原始数据 Map（可能是 JSON 反序列化的结果）
 * @return 转换后的 BattleUi 数据类实例
 */
private fun mapToBattleUi(map: Map<String, Any>): BattleUi {
    return BattleUi(
        id = (map["id"] as? Number)?.toLong() ?: 0L,
        title = map["title"] as? String ?: "",
        votesA = (map["votesA"] as? Number)?.toInt() ?: 0,
        votesB = (map["votesB"] as? Number)?.toInt() ?: 0,
        percentA = (map["percentA"] as? Number)?.toInt() ?: 50,
        percentB = (map["percentB"] as? Number)?.toInt() ?: 50,
        totalVotes = (map["totalVotes"] as? Number)?.toInt() ?: 0,
        bookATitle = map["bookATitle"] as? String ?: "",
        bookAAuthor = map["bookAAuthor"] as? String ?: "",
        bookACoverUrl = map["bookACoverUrl"] as? String ?: "",
        bookBTitle = map["bookBTitle"] as? String ?: "",
        bookBAuthor = map["bookBAuthor"] as? String ?: "",
        bookBCoverUrl = map["bookBCoverUrl"] as? String ?: "",
        active = map["active"] as? Boolean ?: true,
        myVote = map["myVote"] as? String
    )
}