package com.github.oxc.project.oxcintellijplugin.oxfmt.codeStyle

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.intellij.openapi.diagnostic.logger
import com.intellij.util.LineSeparator
import java.io.File
import java.io.StringReader

data class OxfmtConfig(
    val tabWidth: Int = 2,
    val useTabs: Boolean = false,
    val printWidth: Int = 100,
    val singleQuote: Boolean = false,
    val semi: Boolean = true,
    val bracketSpacing: Boolean = true,
    val trailingComma: TrailingCommaOption = TrailingCommaOption.all,
    val lineSeparator: LineSeparator? = LineSeparator.LF,
) {
    enum class TrailingCommaOption {
        none, all, es5
    }

    companion object {
        private val LOG = logger<OxfmtConfig>()
        val DEFAULT = OxfmtConfig()
        private val CONFIG_FILE_NAMES = listOf(".oxfmtrc.json", ".oxfmtrc.jsonc")

        fun resolveForFile(filePath: String): OxfmtConfig {
            var dir = File(filePath).parentFile
            while (dir != null) {
                for (configName in CONFIG_FILE_NAMES) {
                    val configFile = File(dir, configName)
                    if (configFile.isFile) {
                        return parseConfigFile(configFile)
                    }
                }
                dir = dir.parentFile
            }
            return DEFAULT
        }

        private fun parseConfigFile(file: File): OxfmtConfig {
            return try {
                val content = file.readText(Charsets.UTF_8)
                val reader = JsonReader(StringReader(content))
                @Suppress("DEPRECATION")
                reader.isLenient = true
                val jsonElement = JsonParser.parseReader(reader)
                if (!jsonElement.isJsonObject) return DEFAULT
                parseFromJson(jsonElement.asJsonObject)
            } catch (e: Exception) {
                LOG.warn("Failed to parse oxfmt config: ${file.path}", e)
                DEFAULT
            }
        }

        private fun parseFromJson(obj: JsonObject): OxfmtConfig {
            return OxfmtConfig(
                tabWidth = obj.getInt("tabWidth", DEFAULT.tabWidth),
                useTabs = obj.getBoolean("useTabs", DEFAULT.useTabs),
                printWidth = obj.getInt("printWidth", DEFAULT.printWidth),
                singleQuote = obj.getBoolean("singleQuote", DEFAULT.singleQuote),
                semi = obj.getBoolean("semi", DEFAULT.semi),
                bracketSpacing = obj.getBoolean("bracketSpacing", DEFAULT.bracketSpacing),
                trailingComma = obj.getString("trailingComma")?.let { parseTrailingComma(it) }
                    ?: DEFAULT.trailingComma,
                lineSeparator = obj.getString("endOfLine")?.let { parseLineSeparator(it) }
                    ?: DEFAULT.lineSeparator,
            )
        }

        private fun JsonObject.getInt(key: String, default: Int): Int {
            val element = get(key) ?: return default
            return try {
                element.asInt
            } catch (_: Exception) {
                default
            }
        }

        private fun JsonObject.getBoolean(key: String, default: Boolean): Boolean {
            val element = get(key) ?: return default
            return try {
                element.asBoolean
            } catch (_: Exception) {
                default
            }
        }

        private fun JsonObject.getString(key: String): String? {
            val element = get(key) ?: return null
            return try {
                element.asString
            } catch (_: Exception) {
                null
            }
        }

        private fun parseTrailingComma(value: String): TrailingCommaOption? {
            return try {
                TrailingCommaOption.valueOf(value)
            } catch (_: Exception) {
                null
            }
        }

        private fun parseLineSeparator(value: String): LineSeparator? {
            return when (value.lowercase()) {
                "lf" -> LineSeparator.LF
                "crlf" -> LineSeparator.CRLF
                "cr" -> LineSeparator.CR
                else -> null
            }
        }
    }
}
