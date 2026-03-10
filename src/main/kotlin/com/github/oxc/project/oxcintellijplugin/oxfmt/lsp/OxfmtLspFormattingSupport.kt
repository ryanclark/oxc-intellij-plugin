package com.github.oxc.project.oxcintellijplugin.oxfmt.lsp

import com.intellij.openapi.vfs.VirtualFile
import com.intellij.platform.lsp.api.customization.LspFormattingSupport

class OxfmtLspFormattingSupport : LspFormattingSupport() {

    override fun shouldFormatThisFileExclusivelyByServer(file: VirtualFile,
        ideCanFormatThisFileItself: Boolean,
        serverExplicitlyWantsToFormatThisFile: Boolean): Boolean {
        // Formatting is handled by OxfmtFormattingService which declares OPTIMIZE_IMPORTS
        // to prevent the IDE from running its own import optimization after formatting.
        return false
    }
}
