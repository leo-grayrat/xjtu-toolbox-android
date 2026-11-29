package com.xjtu.toolbox.platform

import java.util.Base64
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 共享 URL-safe Base64 的规范编码与 JDK URL 编解码器互通。 */
class UrlSafeBase64JvmTest {

    @Test
    fun `编码与 java util Base64 的 URL 编码器逐字节相同`() {
        val random = Random(20261015)
        val samples = buildList {
            add(ByteArray(0))
            for (size in 1..40) add(ByteArray(size) { it.toByte() })
            add(ByteArray(300) { (it % 256).toByte() })
            add(ByteArray(1024) { random.nextInt(256).toByte() })
            // URL-safe 字母表里才有 - 与 _ 的那几种字节
            add(byteArrayOf(0xFB.toByte(), 0xFF.toByte()))
            add(byteArrayOf(0xFB.toByte(), 0xFF.toByte(), 0xBF.toByte()))
        }
        for (bytes in samples) {
            assertEquals(
                Base64.getUrlEncoder().withoutPadding().encodeToString(bytes),
                base64UrlEncode(bytes),
                "编码不一致（${bytes.size} 字节）",
            )
        }
        assertEquals("-_8", base64UrlEncode(byteArrayOf(0xFB.toByte(), 0xFF.toByte())))
        assertTrue(base64UrlEncode(ByteArray(64)).none { it == '=' }, "编码不该留填充")
    }

    @Test
    fun `解码：合法输入与 java util Base64 同结果`() {
        val random = Random(20261015)
        val samples = buildList {
            add(ByteArray(0))
            for (size in 1..40) add(ByteArray(size) { (it * 7).toByte() })
            add(ByteArray(512) { random.nextInt(256).toByte() })
        }
        for (bytes in samples) {
            val unpadded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
            val padded = Base64.getUrlEncoder().encodeToString(bytes)
            assertContentEquals(bytes, base64UrlDecode(unpadded), "无填充那条解不回来")
            assertContentEquals(bytes, base64UrlDecode(padded), "带填充那条解不回来")
        }
    }

    @Test
    fun `规范编码和非法字符与 java util Base64 一致`() {
        // 带填充 / 不带填充 / 长度 % 4 == 1 / 中间出现填充 / 字母表外的字符。
        val tricky = listOf(
            "", "QQ", "QQ==", "QQ=", "Q", "QUI=", "QUI",
            "-_8", "a-b_", "AA", "AAA", "AAAA", "AAA=", "AA==",
            "AB==CD", "Q===", "====", "a b", "aa+aa", "aa/aa", "AA=A", "AA\n", "ＡＡ",
        )
        for (text in tricky) {
            val byJdk = runCatching { Base64.getUrlDecoder().decode(text) }.getOrNull()
            val decoded = base64UrlDecode(text)
            if (byJdk == null) {
                assertTrue(decoded == null, "JDK 拒了「$text」，这一份也该拒")
            } else {
                assertContentEquals(byJdk, decoded, "「$text」两边解出来的不一样")
            }
        }
    }
    @Test
    fun `拒绝非零填充位的非规范编码`() {
        // RFC 4648 §3.5：填充位必须为零。JDK 会忽略这些位，Kotlin 标准库会拒绝。
        // 旧版应用生成的规范分享码不受影响。
        for (text in listOf("QR", "QR==", "QUJ", "QUJ=", "AB", "AB==")) {
            assertTrue(runCatching { Base64.getUrlDecoder().decode(text) }.isSuccess)
            assertNull(base64UrlDecode(text), text)
        }
        assertContentEquals(byteArrayOf(65), base64UrlDecode("QQ"))
        assertContentEquals(byteArrayOf(65, 66), base64UrlDecode("QUI="))
    }
}
