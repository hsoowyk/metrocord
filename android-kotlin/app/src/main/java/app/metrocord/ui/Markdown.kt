package app.metrocord.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.metrocord.Client
import app.metrocord.data.Emoji
import coil3.compose.AsyncImage
import java.text.DateFormat
import java.util.Date

/** Tabela de emojis unicode (dados do gemoji, MIT) carregada sob demanda dos assets. */
object Emojis {
    class E(val name: String, val glyph: String, val tags: String)
    private var list: List<E>? = null
    fun all(ctx: Context): List<E> = list ?: ctx.assets.open("emoji.tsv").bufferedReader().readLines().mapNotNull {
        val p = it.split('\t'); if (p.size >= 2) E(p[0], p[1], p.getOrElse(2) { "" }) else null
    }.also { list = it }

    fun byName(ctx: Context, n: String) = all(ctx).firstOrNull { it.name == n }?.glyph

    fun search(ctx: Context, q: String, limit: Int = 40): List<E> {
        val ql = q.lowercase()
        val starts = all(ctx).filter { it.name.startsWith(ql) }
        val contains = if (ql.length >= 2) all(ctx).filter { !it.name.startsWith(ql) && (it.name.contains(ql) || it.tags.contains(ql)) } else emptyList()
        return (starts + contains).distinctBy { it.glyph }.take(limit)
    }

    /** Categorias aproximadas na ordem do gemoji. */
    val categories = listOf(
        "Pessoas" to "grinning", "Natureza" to "monkey_face", "Comida" to "grapes", "Atividades" to "jack_o_lantern",
        "Viagem" to "earth_africa", "Objetos" to "eyeglasses", "Símbolos" to "heart", "Bandeiras" to "checkered_flag",
    )
}

/** Contexto necessário para resolver menções e emojis ao renderizar markdown. */
@Immutable
data class MdContext(val guildId: Long?, val onUser: (Long) -> Unit = {}, val onChannel: (Long) -> Unit = {}, val onLink: (String) -> Unit = {})

private sealed interface Block {
    data class Para(val text: String) : Block
    data class Code(val lang: String, val code: String) : Block
    data class Quote(val blocks: List<Block>) : Block
    data class Heading(val level: Int, val text: String) : Block
    data class Sub(val text: String) : Block
    data class Item(val bullet: String, val depth: Int, val text: String) : Block
}

private fun parseBlocks(src: String): List<Block> {
    val out = ArrayList<Block>()
    val lines = src.split('\n')
    var i = 0
    val para = StringBuilder()
    fun flush() { if (para.isNotEmpty()) { out.add(Block.Para(para.toString().trimEnd('\n'))); para.clear() } }
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            // Bloco de código: pode começar e terminar na mesma linha.
            val rest = trimmed.removePrefix("```")
            val endSame = rest.indexOf("```")
            if (endSame >= 0) {
                flush(); out.add(Block.Code("", rest.substring(0, endSame)))
                val after = rest.substring(endSame + 3)
                if (after.isNotBlank()) para.append(after).append('\n')
                i++; continue
            }
            val lang = rest.trim().takeIf { it.matches(Regex("[\\w+#.-]{1,20}")) } ?: ""
            val code = StringBuilder(if (lang.isEmpty() && rest.isNotBlank()) rest + "\n" else "")
            var j = i + 1; var closed = false
            while (j < lines.size) {
                val l = lines[j]
                val e = l.indexOf("```")
                if (e >= 0) { code.append(l.substring(0, e)); closed = true; val after = l.substring(e + 3); if (after.isNotBlank()) lines.toMutableList(); break }
                code.append(l).append('\n'); j++
            }
            if (closed) { flush(); out.add(Block.Code(lang, code.toString().trimEnd('\n'))); i = j + 1; continue }
        }
        when {
            trimmed.startsWith(">>> ") || trimmed == ">>>" -> {
                flush(); val rest = (listOf(trimmed.removePrefix(">>>").removePrefix(" ")) + lines.drop(i + 1)).joinToString("\n")
                out.add(Block.Quote(parseBlocks(rest))); return out
            }
            line.startsWith("> ") || line == ">" -> {
                flush()
                val q = StringBuilder()
                while (i < lines.size && (lines[i].startsWith("> ") || lines[i] == ">")) { q.append(lines[i].removePrefix(">").removePrefix(" ")).append('\n'); i++ }
                out.add(Block.Quote(parseBlocks(q.toString().trimEnd('\n')))); continue
            }
            Regex("^(#{1,3}) (.+)").find(line) != null -> {
                flush(); val m = Regex("^(#{1,3}) (.+)").find(line)!!
                out.add(Block.Heading(m.groupValues[1].length, m.groupValues[2]))
            }
            line.startsWith("-# ") -> { flush(); out.add(Block.Sub(line.removePrefix("-# "))) }
            Regex("^(\\s*)([-*]|\\d{1,3}\\.) (.+)").matches(line) -> {
                flush(); val m = Regex("^(\\s*)([-*]|\\d{1,3}\\.) (.+)").find(line)!!
                val b = m.groupValues[2]
                out.add(Block.Item(if (b == "-" || b == "*") "•" else b, m.groupValues[1].length / 2, m.groupValues[3]))
            }
            else -> para.append(line).append('\n')
        }
        i++
    }
    flush()
    return out
}

/** Converte o markdown inline do Discord em AnnotatedString (com emojis como conteúdo inline). */
private class InlineBuilder(val md: MdContext, val ctx: MdTheme, val revealed: MutableMap<Int, Boolean>) {
    val emojis = HashMap<String, Emoji>()
    var spoilerSeq = 0

    fun build(src: String): AnnotatedString = buildAnnotatedString { parse(src, this) }

    private fun parse(s: String, b: AnnotatedString.Builder) {
        var i = 0
        val plain = StringBuilder()
        fun flush() { if (plain.isNotEmpty()) { b.append(plain.toString()); plain.clear() } }
        while (i < s.length) {
            val c = s[i]
            val rest = s.substring(i)
            // Escape
            if (c == '\\' && i + 1 < s.length && !s[i + 1].isLetterOrDigit() && !s[i + 1].isWhitespace()) { plain.append(s[i + 1]); i += 2; continue }
            // Código inline
            if (c == '`') {
                val ticks = if (rest.startsWith("``")) "``" else "`"
                val end = s.indexOf(ticks, i + ticks.length)
                if (end > i + ticks.length - 1 && end > i) {
                    flush()
                    b.withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = ctx.codeBg, fontSize = 0.88.em)) { append(s.substring(i + ticks.length, end).trim().ifEmpty { " " }) }
                    i = end + ticks.length; continue
                }
            }
            if (c == '<') {
                val m = TOKEN.find(rest)
                if (m != null && m.range.first == 0) {
                    flush(); token(m, b); i += m.value.length; continue
                }
            }
            if (c == 'h' && (rest.startsWith("https://") || rest.startsWith("http://"))) {
                val m = URL.find(rest)
                if (m != null && m.range.first == 0) {
                    flush()
                    var url = m.value
                    while (url.isNotEmpty() && url.last() in ".,:;!?)\"'" && !(url.last() == ')' && url.count { it == '(' } >= url.count { it == ')' })) url = url.dropLast(1)
                    link(url, url, b); i += url.length; continue
                }
            }
            if (c == '[') {
                val m = MASKED.find(rest)
                if (m != null && m.range.first == 0) {
                    flush()
                    b.withLink(LinkAnnotation.Clickable(m.groupValues[2], TextLinkStyles(SpanStyle(color = ctx.link))) { md.onLink(m.groupValues[2]) }) {
                        parse(m.groupValues[1], this)
                    }
                    i += m.value.length; continue
                }
            }
            if (c == '@' && (rest.startsWith("@everyone") || rest.startsWith("@here"))) {
                flush(); val w = if (rest.startsWith("@everyone")) "@everyone" else "@here"
                b.withStyle(SpanStyle(color = ctx.mention, background = ctx.mentionBg, fontWeight = FontWeight.Medium)) { append(w) }
                i += w.length; continue
            }
            val delim = DELIMS.firstOrNull { rest.startsWith(it.first) }
            if (delim != null) {
                val (d, style) = delim
                val end = findClose(s, i + d.length, d)
                if (end > i + d.length) {
                    flush()
                    val inner = s.substring(i + d.length, end)
                    if (d == "||") spoiler(inner, b)
                    else b.withStyle(style(ctx)) { parse(inner, this) }
                    i = end + d.length; continue
                }
            }
            plain.append(c); i++
        }
        flush()
    }

    private fun findClose(s: String, from: Int, d: String): Int {
        var j = from
        while (j < s.length) {
            val k = s.indexOf(d, j)
            if (k < 0) return -1
            // Para * e _ simples, não fechar em ** / __.
            if (d.length == 1 && k + 1 < s.length && s[k + 1] == d[0]) { j = k + 2; continue }
            if (d == "_" && k + 1 < s.length && s[k + 1].isLetterOrDigit()) { j = k + 1; continue }
            if (k > 0 && s[k - 1] == '\\') { j = k + 1; continue }
            return k
        }
        return -1
    }

    private fun spoiler(inner: String, b: AnnotatedString.Builder) {
        val id = spoilerSeq++
        val shown = revealed[id] == true
        if (shown) b.withStyle(SpanStyle(background = ctx.spoilerShown)) { parse(inner, this) }
        else b.withLink(LinkAnnotation.Clickable("spoiler$id") { revealed[id] = true }) {
            withStyle(SpanStyle(color = ctx.spoiler, background = ctx.spoiler)) { append(inner.replace(Regex("<a?:(\\w+):\\d+>"), ":$1:")) }
        }
    }

    private fun link(text: String, url: String, b: AnnotatedString.Builder) {
        b.withLink(LinkAnnotation.Clickable(url, TextLinkStyles(SpanStyle(color = ctx.link))) { md.onLink(url) }) { append(text) }
    }

    private fun token(m: MatchResult, b: AnnotatedString.Builder) {
        val v = m.value
        val store = Client.store
        when {
            v.startsWith("<@&") -> {
                val id = v.drop(3).dropLast(1).toLongOrNull() ?: 0
                val role = md.guildId?.let { store.roles[it]?.get(id) }
                val col = role?.color?.takeIf { it != 0 }?.toColor() ?: ctx.mention
                b.withStyle(SpanStyle(color = col, background = col.copy(alpha = 0.15f), fontWeight = FontWeight.Medium)) { append("@${role?.name ?: "cargo-desconhecido"}") }
            }
            v.startsWith("<@") -> {
                val id = v.trimStart('<', '@', '!').dropLast(1).toLongOrNull() ?: 0
                val name = store.displayName(id, md.guildId)
                b.withLink(LinkAnnotation.Clickable("user$id") { md.onUser(id) }) {
                    withStyle(SpanStyle(color = ctx.mention, background = ctx.mentionBg, fontWeight = FontWeight.Medium)) { append("@$name") }
                }
            }
            v.startsWith("<#") -> {
                val id = v.drop(2).dropLast(1).toLongOrNull() ?: 0
                val ch = store.channels[id]
                b.withLink(LinkAnnotation.Clickable("ch$id") { md.onChannel(id) }) {
                    withStyle(SpanStyle(color = ctx.mention, background = ctx.mentionBg, fontWeight = FontWeight.Medium)) { append("#${ch?.let { store.channelName(it) } ?: "canal-desconhecido"}") }
                }
            }
            v.startsWith("<id:") -> b.withStyle(SpanStyle(color = ctx.mention, background = ctx.mentionBg)) {
                append(when (v.drop(4).dropLast(1)) { "customize" -> "Canais e cargos"; "browse" -> "Explorar canais"; "guide" -> "Guia do servidor"; else -> "Canal" })
            }
            v.startsWith("</") -> {
                val name = v.drop(2).substringBefore(':')
                b.withStyle(SpanStyle(color = ctx.mention, background = ctx.mentionBg, fontWeight = FontWeight.Medium)) { append("/$name") }
            }
            v.startsWith("<t:") -> {
                val p = v.drop(3).dropLast(1).split(':')
                val ms = (p[0].toLongOrNull() ?: 0) * 1000
                val style = p.getOrNull(1) ?: "f"
                val d = Date(ms)
                val text = when (style) {
                    "t" -> DateFormat.getTimeInstance(DateFormat.SHORT).format(d)
                    "T" -> DateFormat.getTimeInstance(DateFormat.MEDIUM).format(d)
                    "d" -> DateFormat.getDateInstance(DateFormat.SHORT).format(d)
                    "D" -> DateFormat.getDateInstance(DateFormat.LONG).format(d)
                    "F" -> DateFormat.getDateTimeInstance(DateFormat.FULL, DateFormat.SHORT).format(d)
                    "R" -> relative(ms)
                    else -> DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(d)
                }
                b.withStyle(SpanStyle(background = ctx.codeBg)) { append(text) }
            }
            v.startsWith("<a:") || v.startsWith("<:") -> {
                val p = v.trim('<', '>').split(':')
                val e = Emoji(p.getOrNull(2)?.toLongOrNull(), p.getOrNull(1) ?: "?", p[0] == "a")
                val key = "e${e.id}${if (e.animated) "a" else ""}"
                emojis[key] = e
                b.appendInlineContent(key, ":${e.name}:")
            }
            v.startsWith("<http") -> { val url = v.trim('<', '>'); link(url, url, b) }
            else -> b.append(v)
        }
    }

    companion object {
        val TOKEN = Regex("^<(?:@[!&]?\\d+|#\\d+|a?:\\w+:\\d+|t:-?\\d+(?::[tTdDfFR])?|/[\\w -]+:\\d+|id:\\w+|https?://[^\\s>]+)>")
        val URL = Regex("^https?://[^\\s<]+")
        val MASKED = Regex("^\\[([^\\]\\n]+)]\\(<?(https?://[^\\s)>]+)>?\\)")
        val DELIMS: List<Pair<String, (MdTheme) -> SpanStyle>> = listOf(
            "***" to { _ -> SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic) },
            "**" to { _ -> SpanStyle(fontWeight = FontWeight.Bold) },
            "__" to { _ -> SpanStyle(textDecoration = TextDecoration.Underline) },
            "~~" to { _ -> SpanStyle(textDecoration = TextDecoration.LineThrough) },
            "||" to { _ -> SpanStyle() },
            "*" to { _ -> SpanStyle(fontStyle = FontStyle.Italic) },
            "_" to { _ -> SpanStyle(fontStyle = FontStyle.Italic) },
        )
    }
}

@Immutable
data class MdTheme(val link: Color, val mention: Color, val mentionBg: Color, val codeBg: Color, val spoiler: Color, val spoilerShown: Color)

@Composable
fun mdTheme(): MdTheme {
    val cs = MaterialTheme.colorScheme
    return remember(cs) {
        MdTheme(cs.primary, cs.primary, cs.primary.copy(alpha = 0.14f), cs.surfaceContainerHighest, cs.onSurfaceVariant, cs.surfaceContainerHighest)
    }
}

private val EMOJI_ONLY = Regex("^(?:\\s|<a?:\\w+:\\d+>|\\p{So}|\\p{Sk}|\\p{Cs}|\\u200d|\\ufe0f|[\\u20e3\\u2600-\\u27bf]|[\\uD83C-\\uDBFF\\uDC00-\\uDFFF])+$")

/** Renderiza markdown do Discord (blocos e inline). */
@Composable
fun Markdown(
    text: String,
    md: MdContext,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = MaterialTheme.typography.bodyLarge.fontSize,
    maxLines: Int = Int.MAX_VALUE,
) {
    val theme = mdTheme()
    val revealed = remember(text) { mutableStateMapOf<Int, Boolean>() }
    val blocks = remember(text) { parseBlocks(text) }
    val jumbo = remember(text) { text.length < 200 && EMOJI_ONLY.matches(text) && Regex("<a?:\\w+:\\d+>|\\p{So}|[\\uD83C-\\uDBFF]").findAll(text).count() <= 27 }
    val scale = Client.prefs.fontScale
    val base = fontSize * scale
    Column(modifier) {
        val builder = InlineBuilder(md, theme, revealed)
        RenderBlocks(blocks, builder, color, base, maxLines, jumbo)
    }
}

@Composable
private fun RenderBlocks(blocks: List<Block>, builder: InlineBuilder, color: Color, size: TextUnit, maxLines: Int, jumbo: Boolean) {
    for (b in blocks) when (b) {
        is Block.Para -> InlineText(b.text, builder, color, size, maxLines, jumbo)
        is Block.Heading -> InlineText(b.text, builder, color, size * when (b.level) { 1 -> 1.5f; 2 -> 1.3f; else -> 1.15f }, maxLines, false, FontWeight.Bold)
        is Block.Sub -> InlineText(b.text, builder, MaterialTheme.colorScheme.onSurfaceVariant, size * 0.8f, maxLines, false)
        is Block.Item -> Row(Modifier.padding(start = (8 + b.depth * 14).dp)) {
            Text(b.bullet + " ", color = color, fontSize = size)
            InlineText(b.text, builder, color, size, maxLines, false)
        }
        is Block.Code -> Box(
            Modifier.padding(vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest).horizontalScroll(rememberScrollState()).padding(10.dp)
        ) { Text(highlight(b.code, b.lang), fontFamily = FontFamily.Monospace, fontSize = size * 0.85f, color = color) }
        is Block.Quote -> Row(Modifier.padding(vertical = 2.dp).height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.outlineVariant))
            Column(Modifier.padding(start = 10.dp)) { RenderBlocks(b.blocks, builder, color, size, maxLines, false) }
        }
    }
}

@Composable
private fun InlineText(src: String, builder: InlineBuilder, color: Color, size: TextUnit, maxLines: Int, jumbo: Boolean, weight: FontWeight? = null) {
    val text = builder.build(src)
    val emojiSize = if (jumbo) 2.6.em else 1.35.em
    val inline = builder.emojis.mapValues { (_, e) ->
        InlineTextContent(Placeholder(emojiSize, emojiSize, PlaceholderVerticalAlign.TextCenter)) {
            AsyncImage(
                e.url?.let { if (!Client.prefs.animate) it.replace(".gif", ".webp") else it }, e.name,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    Text(
        text, inlineContent = inline, color = color, fontSize = if (jumbo) size * 2f else size, fontWeight = weight,
        maxLines = maxLines, lineHeight = if (jumbo) size * 2.6f else size * 1.4f,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    )
}

/** Realce de sintaxe mínimo: comentários, strings, números e palavras-chave comuns. */
private val KEYWORDS = setOf(
    "fun", "val", "var", "class", "object", "if", "else", "for", "while", "return", "import", "package", "def", "function", "const", "let",
    "public", "private", "static", "void", "int", "new", "true", "false", "null", "None", "True", "False", "fn", "pub", "use", "struct", "impl",
    "async", "await", "from", "try", "catch", "except", "match", "when", "in", "is", "interface", "enum", "type", "export", "self", "this",
)
private val TOKENS = Regex("(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|\\b\\d+(?:\\.\\d+)?\\b|\\b[A-Za-z_]\\w*\\b)")

@Composable
private fun highlight(code: String, lang: String): AnnotatedString {
    val cs = MaterialTheme.colorScheme
    return remember(code, lang, cs) {
        if (lang.isEmpty() || code.length > 20_000) return@remember AnnotatedString(code)
        val hashComments = lang in setOf("py", "python", "sh", "bash", "rb", "ruby", "yaml", "yml", "toml")
        buildAnnotatedString {
            var last = 0
            for (m in TOKENS.findAll(code)) {
                append(code.substring(last, m.range.first))
                val t = m.value
                val style = when {
                    t.startsWith("//") || t.startsWith("/*") -> SpanStyle(color = cs.outline, fontStyle = FontStyle.Italic)
                    t.startsWith("#") -> if (hashComments) SpanStyle(color = cs.outline, fontStyle = FontStyle.Italic) else null
                    t.startsWith("\"") || t.startsWith("'") -> SpanStyle(color = cs.tertiary)
                    t[0].isDigit() -> SpanStyle(color = cs.secondary)
                    t in KEYWORDS -> SpanStyle(color = cs.primary, fontWeight = FontWeight.Bold)
                    else -> null
                }
                if (style != null) withStyle(style) { append(t) } else append(t)
                last = m.range.last + 1
            }
            append(code.substring(last))
        }
    }
}

/** Texto curto sem formatação (para prévias), trocando menções por nomes. */
fun plainPreview(text: String, guildId: Long?): String {
    val s = Client.store
    return text
        .replace(Regex("<@!?(\\d+)>")) { "@" + s.displayName(it.groupValues[1].toLong(), guildId) }
        .replace(Regex("<@&(\\d+)>")) { "@" + (guildId?.let { g -> s.roles[g]?.get(it.groupValues[1].toLong())?.name } ?: "cargo") }
        .replace(Regex("<#(\\d+)>")) { "#" + (s.channels[it.groupValues[1].toLong()]?.name ?: "canal") }
        .replace(Regex("<a?:(\\w+):\\d+>"), ":$1:")
        .replace(Regex("\\|\\|.+?\\|\\|"), "▒▒▒▒")
        .replace(Regex("[*_~`]{1,3}"), "")
        .replace('\n', ' ')
}
