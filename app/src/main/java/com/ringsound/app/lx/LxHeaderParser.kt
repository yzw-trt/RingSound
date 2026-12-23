package com.ringsound.app.lx

data class LxScriptHeader(
    val name: String,
    val description: String = "",
    val version: String = "",
    val author: String = "",
    val homepage: String = "",
)

object LxHeaderParser {
    private val tag = Regex("""@(\w+)\s+(.+)""")

    fun parse(script: String): LxScriptHeader {
        val head = script.take(4000)
        val values = mutableMapOf<String, String>()
        head.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("*").trim()
            val match = tag.find(line) ?: return@forEach
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2].trim().trimEnd('*', '/').trim()
            if (value.isNotEmpty() && key !in values) values[key] = value
        }
        val name = values["name"].orEmpty()
        return LxScriptHeader(
            name = name,
            description = values["description"].orEmpty(),
            version = values["version"].orEmpty(),
            author = values["author"].orEmpty(),
            homepage = values["homepage"].orEmpty(),
        )
    }

    fun looksLikeLxScript(script: String): Boolean {
        if (script.isBlank()) return false
        val header = parse(script)
        if (header.name.isBlank()) return false
        return script.contains("globalThis.lx") ||
            script.contains("EVENT_NAMES") ||
            script.contains("lx.on") ||
            script.contains("currentScriptInfo")
    }
}
