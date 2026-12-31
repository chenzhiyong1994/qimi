package com.localpasswordmanager.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 仅凭名称在本机选取装饰图形。图形不代表网站、应用身份或可信关系，不增加读屏内容。 */
@Composable
internal fun AccountArtwork(title: String, size: Dp = 52.dp) {
    val mark = remember(title) {
        categories.firstOrNull { (pattern, _) -> pattern.containsMatchIn(title) }?.second
            ?: abstractMarks[Math.floorMod(title.hashCode(), abstractMarks.size)]
    }
    val dark = isSystemInDarkTheme()
    Canvas(Modifier.size(size)) {
        val bounds = this.size
        val edge = bounds.minDimension
        val factor = edge / 56f
        withTransform({
            translate((bounds.width - edge) / 2f, (bounds.height - edge) / 2f)
            scale(factor, factor, pivot = Offset.Zero)
        }) {
            drawRoundRect(mark.surface(dark), size = Size(56f, 56f), cornerRadius = CornerRadius(17f))
            mark.layers.forEach { drawPath(it.path, it.ink(dark), style = it.style) }
        }
    }
}

private class Ink(day: Int, night: Int = day) {
    private val light = Color(day or (0xFF shl 24))
    private val dark = Color(night or (0xFF shl 24))
    operator fun invoke(isDark: Boolean) = if (isDark) dark else light
}

private class TilePalette(val surface: Ink, val deep: Ink, val mid: Ink, val bright: Ink)
private class TileMark(val surface: Ink, vararg val layers: TileLayer)

private class TileLayer(val ink: Ink, data: String, stroke: Float = 0f) {
    // 只缓存下方固定矢量。相同图形在列表和详情复用，与用户输入无关。
    val path by lazy { PathParser().parsePathString(data).toPath() }
    val style = if (stroke == 0f) Fill else Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

private val blue = TilePalette(
    Ink(0xE8F0FF, 0x192E54), Ink(0x1E57F6, 0x477AFE), Ink(0x3372FE, 0x638FFF), Ink(0x629DFF, 0x91BBFF),
)
private val coral = TilePalette(
    Ink(0xFFEEEA, 0x482926), Ink(0xDE493B, 0xEC6355), Ink(0xFF7961, 0xFF8D7A), Ink(0xFFAF92, 0xFFC3A8),
)
private val violet = TilePalette(
    Ink(0xEFE9FF, 0x322650), Ink(0x6B43EB, 0x956FFF), Ink(0x8754FA, 0xAC8AFF), Ink(0xA07CFF, 0xC9ACFF),
)
private val teal = TilePalette(
    Ink(0xE0F8F3, 0x123C3B), Ink(0x067E7F, 0x18AAA4), Ink(0x13B59F, 0x3AD1BA), Ink(0x5ADBBD, 0x81EDCF),
)
private val amber = TilePalette(
    Ink(0xFFF2DC, 0x453220), Ink(0xFC6F13, 0xFA892F), Ink(0xFF8819, 0xFFA34B), Ink(0xFFBE4E, 0xFFD176),
)
private val pink = TilePalette(
    Ink(0xFDE8F1, 0x472338), Ink(0xD42C73, 0xFC529D), Ink(0xF25992, 0xFF7DB3), Ink(0xFE90B4, 0xFFADCB),
)
private val white = Ink(0xFFFFFF)

// 英文按完整词段匹配，避免把 network 当作 work。更具体的类别排在通用办公词之前。
private fun category(chinese: String, english: String, mark: TileMark) =
    Regex("$chinese|(?<![a-z])(?:$english)(?![a-z])", RegexOption.IGNORE_CASE) to mark

private val categories = listOf(
    category("邮箱|邮件|信箱|收件", "mail|email|webmail|mailbox|inbox", TileMark(
        blue.surface,
        TileLayer(blue.deep, "M10 20.8a5.4 5.4 0 0 1 5.4-5.4h25.2a5.4 5.4 0 0 1 5.4 5.4v14.4a5.4 5.4 0 0 1-5.4 5.4H15.4a5.4 5.4 0 0 1-5.4-5.4Z"),
        TileLayer(blue.mid, "M11.3 38.75 23 27.8l5 3.5 5-3.5 11.7 10.95a5.35 5.35 0 0 1-4.1 1.85H15.4a5.35 5.35 0 0 1-4.1-1.85Z"),
        TileLayer(blue.bright, "M10.25 19.5q1.05-4.1 5.15-4.1h25.2q4.1 0 5.15 4.1L31 30.15q-3 2.4-6 0Z"),
        TileLayer(Ink(0xEFF6FF), "M10.2 19.6 24.8 30.25q3.2 2.4 6.4 0L45.8 19.6", 2.45f),
    )),
    category("工作室|设计|创意|美术|画室", "studio|design|creative|art", TileMark(
        Ink(0x171B26, 0x384358),
        TileLayer(white, "M8.8 40 20.8 16H28.3L16.3 40ZM19.9 40 31.9 16H39.4L27.4 40ZM30.85 40 40.15 21.4 47.2 40Z"),
    )),
    category("笔记|灵感|便签|备忘|日记", "notes?|memo|journal|ideas?", TileMark(
        violet.surface,
        TileLayer(violet.mid, "M28 9Q28 28 47 28Q28 28 28 47Q28 28 9 28Q28 28 28 9Z"),
        TileLayer(violet.deep, "M28 9Q28 28 47 28H28Z"),
        TileLayer(violet.mid, "M47 28Q28 28 28 47V28Z"),
        TileLayer(violet.bright, "M28 47Q28 28 9 28H28Z"),
        TileLayer(Ink(0x7240FA, 0x9165FF), "M9 28Q28 28 28 9V28Z"),
        TileLayer(Ink(0x936CFF, 0xC4ABFF), "M36.4 15.5a3.6 3.6 0 1 1 7.2 0a3.6 3.6 0 1 1-7.2 0Z"),
    )),
    category("相册|照片|摄影|图片|旅行|旅游|出行", "photos?|album|gallery|travel|trip|camera", TileMark(
        teal.surface,
        TileLayer(Ink(0xFFBC42), "M29.8 18.6a5.5 5.5 0 1 1 11 0a5.5 5.5 0 1 1-11 0Z"),
        TileLayer(teal.mid, "M8.8 39.2 20.7 17a2.9 2.9 0 0 1 5.2 0l11.9 22.2Z"),
        TileLayer(teal.deep, "M21.7 39.2 33 25.3a2.6 2.6 0 0 1 4.2 0l10 13.9Z"),
        TileLayer(Ink(0x04535B, 0x0E8386), "M21.7 39.2 31.4 27.3 37.8 39.2Z"),
    )),
    category("书签|收藏|阅读|读书|书架", "bookmarks?|favorites?|reader|reading|books?", TileMark(
        amber.surface,
        TileLayer(amber.bright, "M26 12h11a4 4 0 0 1 4 4v23l-9-5.9-10 5.9V16a4 4 0 0 1 4-4Z"),
        TileLayer(amber.mid, "M18 16h12a4 4 0 0 1 4 4v24l-10-6.3L14 44V20a4 4 0 0 1 4-4Z"),
        TileLayer(amber.deep, "M22 16h8a4 4 0 0 1 4 4v14.4l-2-1.3-10 5.9Z"),
    )),
    category("聊天|社交|通讯|社区|论坛|私信", "chat|social|messages?|forum|community", TileMark(
        teal.surface,
        TileLayer(teal.deep, "M46 30a13 12 0 1 0-13 12q3 0 5-1l6 3-1-7q3-3 3-7Z"),
        TileLayer(teal.mid, "M10 24a14 12 0 1 1 14 12q-3 0-5-1l-7 4 1-8q-3-3-3-7Z"),
        TileLayer(white, "M18 24h.1M24 24h.1M30 24h.1", 3.4f),
    )),
    category("开发|代码|编程|仓库|服务器|运维", "dev|developer|code|coding|git|repo|server|hosting", TileMark(
        blue.surface,
        TileLayer(blue.deep, "M19 20 11 28 19 36M37 20 45 28 37 36", 4.5f),
        TileLayer(blue.bright, "M31.5 14 24.5 42", 4.5f),
    )),
    category("游戏|电玩|电竞|主机", "games?|gaming|arcade|console|esports", TileMark(
        violet.surface,
        TileLayer(violet.deep, "M21 16Q13 15 11 26L9 35Q8 42 14 42Q17 42 22 35H34Q39 42 42 42Q48 42 47 35L45 26Q43 15 35 16Z"),
        TileLayer(violet.mid, "M21 16H35A9.5 9.5 0 0 1 35 35H21A9.5 9.5 0 0 1 21 16Z"),
        TileLayer(white, "M16 25.5H24M20 21.5V29.5", 2.7f),
        TileLayer(white, "M33.5 27.5h.1M38.5 23.5h.1", 3.5f),
    )),
    category("^云$|网盘|云盘|云端|云空间|云服务|私有云|存储|同步|备份", "cloud|drive|storage|backup|sync", TileMark(
        blue.surface,
        TileLayer(blue.bright, "M18 40a9 9 0 0 1-2-17.8A12.5 12.5 0 0 1 40 24a8 8 0 0 1-1 16Z"),
        TileLayer(blue.deep, "M18 40a9 9 0 1 1 9-9q0 9 11 9Z"),
        TileLayer(blue.mid, "M18 40Q25 40 30 31Q34 24 39 24a8 8 0 0 1 0 16Z"),
    )),
    category("购物|商店|商城|电商|商场|超市", "shop|shopping|store|market|mall|retail", TileMark(
        coral.surface,
        TileLayer(coral.deep, "M21 23v-5a7 7 0 0 1 14 0v5", 3.4f),
        TileLayer(coral.mid, "M13.5 20H42.5L44.5 40Q45 44 40 44H16Q11 44 11.5 40Z"),
        TileLayer(coral.deep, "M13.5 20 40 44H16Q11 44 11.5 40Z"),
        TileLayer(white, "M21 24h.1M35 24h.1", 3f),
    )),
    category("支付|银行|钱包|信用卡|金融|理财", "pay|payments?|bank|finance|wallet|credit", TileMark(
        teal.surface,
        TileLayer(teal.bright, "M11 21Q10 17 14 16L36 11Q40 10 41 14L45 31 15 38Z"),
        TileLayer(teal.deep, "M15 19H41Q46 19 46 24V37Q46 42 41 42H15Q10 42 10 37V24Q10 19 15 19Z"),
        TileLayer(teal.mid, "M10 25H46V30H10Z"),
        TileLayer(white, "M17 35.5h7", 2.6f),
    )),
    category("音乐|音频|播客|听歌|电台", "music|audio|podcasts?|sound|radio", TileMark(
        pink.surface,
        TileLayer(pink.deep, "M13 25v6M43 25v6", 5f),
        TileLayer(pink.mid, "M20.5 17v22M35.5 20v16", 5f),
        TileLayer(pink.bright, "M28 12v32", 5f),
    )),
    category("视频|电影|影视|直播|影院", "videos?|movies?|film|stream|tv", TileMark(
        violet.surface,
        TileLayer(violet.bright, "M25 16Q25 12 29 14L46 26Q49 28 46 30L29 42Q25 44 25 40Z"),
        TileLayer(violet.mid, "M12 16Q12 12 16 14L33 26Q36 28 33 30L16 42Q12 44 12 40Z"),
        TileLayer(violet.deep, "M25 20.35 33 26Q36 28 33 30L25 35.65Z"),
    )),
    category("学习|课程|教育|学校|校园|课堂|大学|考试", "study|learn|learning|school|campus|course|college|education", TileMark(
        blue.surface,
        TileLayer(blue.deep, "M10 17H46V40Q35 39 28 43Q21 39 10 40Z"),
        TileLayer(blue.bright, "M12 13Q22 13 28 18V39Q22 35 12 35Z"),
        TileLayer(blue.mid, "M44 13Q34 13 28 18V39Q34 35 44 35Z"),
    )),
    category("工作|公司|办公|企业|团队|协作|项目", "work|workspace|office|company|team|business|project", TileMark(
        coral.surface,
        TileLayer(coral.deep, "M27 24.95Q28 24.45 29 24.95L45.4 33.25Q46.8 34.4 45.4 35.55L29 44Q28 44.5 27 44L10.6 35.55Q9.2 34.4 10.6 33.25Z"),
        TileLayer(coral.mid, "M27 18.15Q28 17.65 29 18.15L45.4 26.45Q46.8 27.6 45.4 28.75L29 37.2Q28 37.7 27 37.2L10.6 28.75Q9.2 27.6 10.6 26.45Z"),
        TileLayer(coral.bright, "M27 11.35Q28 10.85 29 11.35L45.4 19.65Q46.8 20.8 45.4 21.95L29 30.4Q28 30.9 27 30.4L10.6 21.95Q9.2 20.8 10.6 19.65Z"),
    )),
)

// 不推测未知条目的归属。色系和几何轮廓只根据名称稳定选取，不写入密码库。
private val abstractMarks = listOf(blue, teal, amber, violet, coral, pink).flatMap { palette ->
    listOf(
        TileMark(
            palette.surface,
            TileLayer(palette.deep, "M12 20 28 28V45L12 36Z"),
            TileLayer(palette.mid, "M44 20 28 28V45L44 36Z"),
            TileLayer(palette.bright, "M12 20 28 11 44 20 28 29Z"),
        ),
        TileMark(
            palette.surface,
            TileLayer(palette.bright, "M11 28Q11 11 28 11V28ZM45 28Q45 45 28 45V28Z"),
            TileLayer(palette.mid, "M28 11Q45 11 45 28H28ZM28 45Q11 45 11 28H28Z"),
            TileLayer(palette.deep, "M21 28a7 7 0 1 1 14 0a7 7 0 1 1-14 0Z"),
        ),
        TileMark(
            palette.surface,
            TileLayer(palette.bright, "M16 27 27 16", 10f),
            TileLayer(palette.mid, "M19 37 37 19", 10f),
            TileLayer(palette.deep, "M29 40 40 29", 10f),
        ),
    )
}
