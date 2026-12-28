package com.tvflyshare.app.caradapt

import com.tvflyshare.app.settings.CarAdaptConfig
import com.tvflyshare.app.settings.formatCarAdaptCodePercent
import java.util.Locale

/**
 * "显示信息"页的短码编解码。
 *
 * 用途：车机多不联网、无社交应用，用户用手机拍下屏幕上的二维码 / 文字，
 * 开发者侧扫码即可还原这台设备的屏幕参数、系统上报边距与用户校准值。
 * 只在本地生成，不联网、不含账号/串号/位置/文件名等个人信息。
 *
 * 格式（竖线分隔，字段顺序固定）：
 *   FSC1 | 型号 | 宽x高 | 密度dpi | L/P | 系统上报 左,上,右,下(px) | 校准 左,上,右,下(%) | 字体缩放 | 版本号 | yyyyMMdd | 校验
 * 校验 = 前缀到日期整段的字符码之和 mod 256，两位大写十六进制。
 */
object CarAdaptCodec {
    const val PREFIX = "FSC1"
    const val FIELD_SEPARATOR = "|"

    data class Snapshot(
        val model: String,
        val widthPx: Int,
        val heightPx: Int,
        val densityDpi: Int,
        val orientation: String,
        val systemLeft: Int,
        val systemTop: Int,
        val systemRight: Int,
        val systemBottom: Int,
        val config: CarAdaptConfig,
        val fontScale: Float,
        val versionName: String,
        val date: String
    )

    fun sanitizeModel(raw: String): String {
        val cleaned = raw.trim()
            .replace('|', '_')
            .replace(Regex("\\s+"), "_")
            .filter { it.code in 0x20..0x7E || it.code > 0x7F }
        return cleaned.take(20).ifEmpty { "UNKNOWN" }
    }

    fun checksum(payload: String): String {
        val sum = payload.sumOf { it.code } and 0xFF
        return String.format(Locale.US, "%02X", sum)
    }

    fun buildCode(s: Snapshot): String {
        val payload = listOf(
            PREFIX,
            sanitizeModel(s.model),
            "${s.widthPx}x${s.heightPx}",
            s.densityDpi.toString(),
            s.orientation,
            listOf(s.systemLeft, s.systemTop, s.systemRight, s.systemBottom).joinToString(","),
            listOf(
                formatCarAdaptCodePercent(s.config.leftPercent),
                formatCarAdaptCodePercent(s.config.topPercent),
                formatCarAdaptCodePercent(s.config.rightPercent),
                formatCarAdaptCodePercent(s.config.bottomPercent)
            ).joinToString(","),
            String.format(Locale.US, "%.2f", s.fontScale),
            s.versionName,
            s.date
        ).joinToString(FIELD_SEPARATOR)
        return payload + FIELD_SEPARATOR + checksum(payload)
    }

    /** 开发者侧校验 / 解析用；校验失败返回 null。 */
    fun parseCode(code: String): Snapshot? {
        val trimmed = code.trim()
        val sepIndex = trimmed.lastIndexOf(FIELD_SEPARATOR)
        if (sepIndex <= 0) return null
        val payload = trimmed.substring(0, sepIndex)
        val checksum = trimmed.substring(sepIndex + 1)
        if (!checksum.equals(checksum(payload), ignoreCase = true)) return null
        val parts = payload.split(FIELD_SEPARATOR)
        if (parts.size != 10 || parts[0] != PREFIX) return null
        return runCatching {
            val size = parts[2].split("x")
            val sys = parts[5].split(",").map { it.toInt() }
            val usr = parts[6].split(",").map { it.toFloat() }
            if (size.size != 2 || sys.size != 4 || usr.size != 4) return null
            Snapshot(
                model = parts[1],
                widthPx = size[0].toInt(),
                heightPx = size[1].toInt(),
                densityDpi = parts[3].toInt(),
                orientation = parts[4],
                systemLeft = sys[0],
                systemTop = sys[1],
                systemRight = sys[2],
                systemBottom = sys[3],
                config = CarAdaptConfig(
                    enabled = true,
                    leftPercent = usr[0],
                    topPercent = usr[1],
                    rightPercent = usr[2],
                    bottomPercent = usr[3]
                ),
                fontScale = parts[7].toFloat(),
                versionName = parts[8],
                date = parts[9]
            )
        }.getOrNull()
    }
}
