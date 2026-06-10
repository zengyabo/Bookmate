/**
 * API 客户端单例
 *
 * 基于 OkHttp + Retrofit 封装的网络请求客户端。
 * 负责统一的 HTTP 客户端配置和 API Service 实例管理。
 *
 * 核心职责：
 * - 管理统一的 OkHttp 配置（超时、拦截器、日志）
 * - 自动在所有请求中附加 JWT 认证令牌（通过拦截器）
 * - 缓存 ApiService 实例，避免重复创建 Retrofit
 * - 支持运行时切换服务器地址（ServerConfig.BASE_URL 变化时自动重建）
 *
 * 使用方式：
 *   ApiClient.authToken = "xxx"  // 登录后设置 token
 *   val result = ApiClient.api.login(request)  // 调用任意 API
 */
package com.bookmate.app.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    /**
     * JWT 认证令牌
     *
     * 登录成功后由 AuthViewModel 设置，后续所有请求都会自动携带。
     * 设为 null 时请求将不包含 Authorization 头。
     */
    var authToken: String? = null

    /**
     * HTTP 日志拦截器
     *
     * 在 Logcat 中输出完整的请求/响应体，便于调试。
     * 生产环境应降级为 Level.HEADERS 或 Level.NONE 以减少日志量。
     */
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    /**
     * 认证拦截器
     *
     * 在每个 HTTP 请求发送前自动附加 Authorization: Bearer <token> 头。
     * 如果 authToken 为空（未登录状态），则不添加该头部。
     */
    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = authToken
        if (token != null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }.let { chain.proceed(it) }
    }

    /**
     * 全局 OkHttp 客户端
     *
     * 配置了合理的超时时间和拦截器链：
     *   - 连接超时 15 秒（建立 TCP 连接的最长等待时间）
     *   - 读取超时 30 秒（等待服务端响应的最长时间）
     *   - 写入超时 30 秒（上传大数据的最长时间）
     */
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .build()

    /** 缓存的服务器地址，用于检测地址是否变化 */
    @Volatile
    private var cachedBaseUrl: String = ""
    /** 缓存的 ApiService 实例，避免重复创建 Retrofit 开销 */
    @Volatile
    private var cachedApi: ApiService? = null

    /**
     * 创建 ApiService 实例
     *
     * 根据给定的 baseUrl 构建 Retrofit 实例并创建 ApiService 代理。
     * 使用 Gson 作为 JSON 转换器，与后端 Spring Boot 默认序列化兼容。
     */
    private fun createApi(baseUrl: String): ApiService {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    /**
     * 获取 ApiService 代理实例
     *
     * 使用双重检查锁定（DCL）模式的延迟缓存：
     *   - 首次调用时创建 Retrofit 实例
     *   - 复用相同 baseUrl 的已有实例
     *   - baseUrl 变更时自动重建
     *
     * 外层 Volatile 读取用于快速路径（多数情况的缓存命中），
     * 内层 synchronized 确保创建过程线程安全。
     */
    val api: ApiService
        get() {
            val url = ServerConfig.BASE_URL
            val cached = cachedApi
            // 快速路径：地址未变且缓存存在，直接返回
            if (cached != null && cachedBaseUrl == url) return cached
            synchronized(this) {
                // 双重检查：防止在进入同步块时已有其他线程完成了创建
                if (cachedBaseUrl == url) {
                    cachedApi?.let { return it }
                }
                cachedBaseUrl = url
                return createApi(url).also { cachedApi = it }
            }
        }
}
