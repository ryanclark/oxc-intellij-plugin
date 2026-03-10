package com.github.oxc.project.oxcintellijplugin.oxfmt.codeStyle

import com.intellij.lang.javascript.formatter.JSCodeStyleSettings
import com.intellij.psi.PsiFile
import com.intellij.psi.codeStyle.CodeStyleSettings

internal class OxfmtJsCodeStyleConfigurator<T : JSCodeStyleSettings>(
    private val customSettingsClass: Class<T>,
) : OxfmtCodeStyleConfigurator {
    override fun applySettings(settings: CodeStyleSettings, psiFile: PsiFile, config: OxfmtConfig) {
        settings.getCustomSettings(customSettingsClass).apply {
            USE_DOUBLE_QUOTES = !config.singleQuote
            USE_SEMICOLON_AFTER_STATEMENT = config.semi
            SPACES_WITHIN_OBJECT_LITERAL_BRACES = config.bracketSpacing
            SPACES_WITHIN_OBJECT_TYPE_BRACES = config.bracketSpacing
            SPACES_WITHIN_IMPORTS = config.bracketSpacing
            ENFORCE_TRAILING_COMMA = convertTrailingCommaOption(config.trailingComma)

            FORCE_QUOTE_STYlE = true
            FORCE_SEMICOLON_STYLE = true
            SPACE_BEFORE_FUNCTION_LEFT_PARENTH = false
        }
    }

    override fun isApplied(settings: CodeStyleSettings, psiFile: PsiFile, config: OxfmtConfig): Boolean {
        val customSettings = settings.getCustomSettings(customSettingsClass)

        return customSettings.USE_DOUBLE_QUOTES == !config.singleQuote &&
                customSettings.USE_SEMICOLON_AFTER_STATEMENT == config.semi &&
                customSettings.SPACES_WITHIN_OBJECT_LITERAL_BRACES == config.bracketSpacing &&
                customSettings.SPACES_WITHIN_OBJECT_TYPE_BRACES == config.bracketSpacing &&
                customSettings.SPACES_WITHIN_IMPORTS == config.bracketSpacing &&
                customSettings.ENFORCE_TRAILING_COMMA == convertTrailingCommaOption(config.trailingComma) &&
                customSettings.FORCE_QUOTE_STYlE &&
                customSettings.FORCE_SEMICOLON_STYLE &&
                !customSettings.SPACE_BEFORE_FUNCTION_LEFT_PARENTH
    }
}

private fun convertTrailingCommaOption(option: OxfmtConfig.TrailingCommaOption): JSCodeStyleSettings.TrailingCommaOption {
    return when (option) {
        OxfmtConfig.TrailingCommaOption.none -> JSCodeStyleSettings.TrailingCommaOption.Remove
        OxfmtConfig.TrailingCommaOption.es5,
        OxfmtConfig.TrailingCommaOption.all,
        -> JSCodeStyleSettings.TrailingCommaOption.WhenMultiline
    }
}
