package com.mangotini.willow.text

import android.content.Context
import com.mangotini.willow.R
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** Resolves string resources for code that has no Compose context (domain rules, notifications, reports). */
interface StringResolver {
    fun string(id: Int, args: Array<out Any?>): String
    fun plural(id: Int, quantity: Int, args: Array<out Any?>): String
}

/**
 * Central lookup for text that is built outside composables.
 *
 * On Android the resolver reads the resources of the current app language. On the plain JVM
 * (unit tests) it reads the English strings straight from the XML files in res/values, so rules can be
 * tested without Android and keep the same English wording.
 */
object AppStrings {

    @Volatile
    var resolver: StringResolver = JvmEnglishResolver

    fun get(id: Int, vararg args: Any?): String = resolver.string(id, args)

    fun plural(id: Int, quantity: Int, vararg args: Any?): String = resolver.plural(id, quantity, args)

    /** Uses the app context's resources, following the language chosen in Settings. */
    fun useAndroid(context: Context) {
        resolver = AndroidResolver(context.applicationContext)
    }
}

class AndroidResolver(private val base: Context) : StringResolver {

    private fun resources() = AppLanguage.localized(base).resources

    override fun string(id: Int, args: Array<out Any?>): String =
        if (args.isEmpty()) resources().getString(id) else resources().getString(id, *args)

    override fun plural(id: Int, quantity: Int, args: Array<out Any?>): String =
        resources().getQuantityString(id, quantity, *args)
}

/** English resolver for JVM unit tests. Parses the XML files in res/values and maps resource names to ids. */
object JvmEnglishResolver : StringResolver {

    private val values: Map<String, String> by lazy { load().first }
    private val plurals: Map<String, Map<String, String>> by lazy { load().second }
    private val idToName: Map<Int, String> by lazy {
        R.string::class.java.declaredFields
            .filter { it.type == Int::class.javaPrimitiveType }
            .associate { field -> field.getInt(null) to field.name }
    }
    private val pluralIdToName: Map<Int, String> by lazy {
        R.plurals::class.java.declaredFields
            .filter { it.type == Int::class.javaPrimitiveType }
            .associate { field -> field.getInt(null) to field.name }
    }

    private fun resDir(): File? {
        val candidates = listOf(
            File("src/main/res/values"),
            File("app/src/main/res/values")
        )
        return candidates.firstOrNull { it.isDirectory }
    }

    private fun load(): Pair<Map<String, String>, Map<String, Map<String, String>>> {
        val strings = LinkedHashMap<String, String>()
        val pluralMap = LinkedHashMap<String, Map<String, String>>()
        val dir = resDir() ?: return strings to pluralMap
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }?.sortedBy { it.name } ?: return strings to pluralMap
        for (file in files) {
            val doc = runCatching { builder.parse(file) }.getOrNull() ?: continue
            val root = doc.documentElement ?: continue
            val children = root.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i) as? Element ?: continue
                when (node.tagName) {
                    "string" -> {
                        val name = node.getAttribute("name")
                        if (name.isNotEmpty()) strings[name] = unescape(node.textContent.trim())
                    }
                    "plurals" -> {
                        val name = node.getAttribute("name")
                        if (name.isEmpty()) continue
                        val forms = LinkedHashMap<String, String>()
                        val items = node.getElementsByTagName("item")
                        for (j in 0 until items.length) {
                            val item = items.item(j) as Element
                            forms[item.getAttribute("quantity")] = unescape(item.textContent.trim())
                        }
                        pluralMap[name] = forms
                    }
                }
            }
        }
        return strings to pluralMap
    }

    private fun unescape(text: String): String {
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch == '\\' && i + 1 < text.length) {
                when (val next = text[i + 1]) {
                    '\'' -> out.append('\'')
                    '"' -> out.append('"')
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    '\\' -> out.append('\\')
                    '@', '?' -> out.append(next)
                    else -> { out.append('\\'); out.append(next) }
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    private fun nameFor(id: Int): String? = idToName[id]

    private fun format(template: String, args: Array<out Any?>): String =
        if (args.isEmpty()) template else String.format(Locale.getDefault(), template, *args)

    override fun string(id: Int, args: Array<out Any?>): String {
        val name = nameFor(id) ?: return "?string:$id?"
        val template = values[name] ?: return "?$name?"
        return format(template, args)
    }

    override fun plural(id: Int, quantity: Int, args: Array<out Any?>): String {
        val name = pluralIdToName[id] ?: return "?plurals:$id?"
        val forms = plurals[name] ?: return "?$name?"
        val form = when {
            quantity == 1 -> forms["one"] ?: forms["other"]
            else -> forms["other"]
        }
        return format(form ?: "?$name?", args)
    }
}
