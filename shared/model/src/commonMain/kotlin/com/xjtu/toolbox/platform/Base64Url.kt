package com.xjtu.toolbox.platform

import kotlin.io.encoding.Base64

private val urlSafeBase64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

/** URL-safe Base64 编码，不添加填充字符。三端共用 Kotlin 标准库。 */
fun base64UrlEncode(bytes: ByteArray): String = urlSafeBase64.encode(bytes)

/** 接受规范的带填充及无填充编码，非法输入返回 null。 */
fun base64UrlDecode(text: String): ByteArray? = try {
    urlSafeBase64.decode(text)
} catch (_: IllegalArgumentException) {
    null
}

val base64Available: Boolean = true
