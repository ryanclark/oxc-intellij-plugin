package com.github.oxc.project.oxcintellijplugin.oxfmt.codeStyle

import com.intellij.psi.PsiFile
import com.intellij.psi.codeStyle.CodeStyleSettings

internal interface OxfmtCodeStyleConfigurator {
    fun applySettings(settings: CodeStyleSettings, psiFile: PsiFile, config: OxfmtConfig)
    fun isApplied(settings: CodeStyleSettings, psiFile: PsiFile, config: OxfmtConfig): Boolean
}
