/**
 * 协议与政策类型枚举
 *
 * 该文件定义了应用中需要展示的法律文本类型，
 * 用于 TermsScreen 中根据类型渲染不同的协议/政策内容。
 *
 * 枚举值说明：
 * - USER_AGREEMENT: 用户协议
 * - PRIVACY_POLICY: 隐私政策
 * - TERMS_OF_SERVICE: 用户协议别名（companion object 中的兼容别名）
 */
package com.bookmate.app.ui.screens

enum class TermsType {
    /** 用户协议 */
    USER_AGREEMENT,
    /** 隐私政策 */
    PRIVACY_POLICY;

    companion object {
        /** 用户协议的别名，保留以兼容旧代码引用 */
        val TERMS_OF_SERVICE = USER_AGREEMENT
    }
}
