/**
 * 认证（Auth）相关数据模型
 *
 * 该文件定义了用户认证流程（登录、注册、找回密码）中使用的所有数据类。
 * 包括通用的 API 响应包装类（适用于整个应用的 HTTP 响应），
 * 以及用户信息、登录/注册/找回密码的请求体。
 */
package com.bookmate.app.data.model

/**
 * 通用 API 响应包装类
 *
 * 后端所有 HTTP 接口的统一响应格式，用于判断请求是否成功及获取业务数据。
 * 泛型参数 T 表示具体业务数据的类型，如 [UserDto]、[BookDto] 等。
 *
 * @param T 响应数据的类型
 * @property success 请求是否成功（业务层面，非 HTTP 状态码）
 * @property data 成功时携带的业务数据，失败时为 null
 * @property message 失败时的错误提示信息，成功时可为空
 */
data class ApiResponse<T>(
    val success: Boolean,
    val data: T?,
    val message: String
)

/**
 * 用户信息传输对象
 *
 * 服务端返回的用户完整信息，涵盖个人资料、认证令牌和角色权限。
 * 大部分字段为可空类型，以适应不同接口返回的数据粒度差异
 * （如登录接口返回 token，而查看他人主页时不返回 token）。
 *
 * @property id 用户唯一标识
 * @property username 用户昵称/用户名
 * @property account 登录账号（邮箱或手机号），仅用户本人查看时返回
 * @property avatarUrl 头像图片 URL，可为空表示使用默认头像
 * @property bio 个人简介/签名
 * @property token JWT 认证令牌，登录/注册成功后返回，用于后续请求鉴权
 * @property tags 用户兴趣标签，以逗号分隔的字符串形式存储，如 "科幻,推理,文学"
 * @property role 用户角色，如 "user"（普通用户）、"admin"（管理员）
 */
data class UserDto(
    val id: Long,
    val username: String,
    val account: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val token: String? = null,
    val tags: String? = null,
    val role: String? = null
)

/**
 * 登录请求体
 *
 * 用户登录时发送给后端的认证信息。
 * 使用 account（账号）而非 username，支持邮箱和手机号等多种登录方式。
 *
 * @property account 登录账号，可以是邮箱或手机号
 * @property password 明文密码，传输层由 HTTPS 加密保护
 */
data class LoginRequest(
    val account: String,
    val password: String
)

/**
 * 注册请求体
 *
 * 新用户注册时提交的账户信息。
 * 同时包含用户名和账号，前者用于展示，后者用于登录认证。
 *
 * @property username 用户昵称，对所有人可见
 * @property account 登录账号，可以是邮箱或手机号，需全局唯一
 * @property password 登录密码
 */
data class RegisterRequest(
    val username: String,
    val account: String,
    val password: String
)

/**
 * 找回密码请求体
 *
 * 用户忘记密码后申请重置时提交的信息。
 * 需要同时验证用户名和账号，确保是账户持有者本人操作。
 *
 * @property username 用户昵称，用于身份核验
 * @property account 登录账号，用于定位账户
 * @property newPassword 新设置的密码
 */
data class ForgotPasswordRequest(
    val username: String,
    val account: String,
    val newPassword: String
)
