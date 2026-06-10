/**
 * 服务器配置单例
 *
 * 管理后端 API 服务器的基础 URL 地址。
 * 设计为可变属性，以便在应用中支持手动切换服务器地址（如开发/测试/生产环境切换）。
 * SessionStore 中保存的服务器地址在应用启动时加载到这里。
 */
package com.bookmate.app.data.remote

object ServerConfig {
    /**
     * 后端 API 基础 URL
     *
     * 默认指向生产服务器。当用户在设置中修改服务器地址时，此值会被更新。
     * [ApiClient] 在下次获取 api 实例时会检测到地址变化并自动重建 Retrofit。
     *
     * 注意：必须以 "/" 结尾，Retrofit 要求 baseUrl 以斜杠结束。
     */
    var BASE_URL = "http://[REDACTED-SERVER-IP]:8080/"
}
