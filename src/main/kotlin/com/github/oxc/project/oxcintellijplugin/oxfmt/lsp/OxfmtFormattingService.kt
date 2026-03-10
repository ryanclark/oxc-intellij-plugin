package com.github.oxc.project.oxcintellijplugin.oxfmt.lsp

import com.github.oxc.project.oxcintellijplugin.oxfmt.services.OxfmtServerService
import com.github.oxc.project.oxcintellijplugin.oxfmt.settings.OxfmtSettings
import com.intellij.formatting.FormattingContext
import com.intellij.formatting.service.AsyncDocumentFormattingService
import com.intellij.formatting.service.AsyncFormattingRequest
import com.intellij.formatting.service.FormattingService
import com.intellij.lang.javascript.imports.JSModuleImportOptimizerBase
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import kotlinx.coroutines.runBlocking
import java.util.concurrent.CountDownLatch

class OxfmtFormattingService : AsyncDocumentFormattingService() {

    override fun getFeatures(): Set<FormattingService.Feature> = setOf(
        FormattingService.Feature.FORMAT_FRAGMENTS,
    )

    override fun canFormat(file: PsiFile): Boolean {
        val virtualFile = file.virtualFile ?: return false
        val settings = OxfmtSettings.getInstance(file.project)
        return settings.runOnReformat && settings.fileSupported(virtualFile)
    }

    override fun getName(): String = "Oxfmt"
    override fun getNotificationGroupId(): String = "Oxc"

    override fun prepareForFormatting(document: Document, formattingContext: FormattingContext) = Unit

    override fun createFormattingTask(request: AsyncFormattingRequest): FormattingTask? {
        val context = request.context
        val project = context.project
        val file = context.containingFile
        val virtualFile = context.virtualFile ?: return null

        val formatterLatch = CountDownLatch(1)
        file.putUserData(JSModuleImportOptimizerBase.COUNTDOWN_LATCH_KEY, formatterLatch)

        return OxfmtFormattingTask(request, project, virtualFile, formatterLatch)
    }

    private class OxfmtFormattingTask(
        private val request: AsyncFormattingRequest,
        private val project: Project,
        private val virtualFile: VirtualFile,
        private val formatterLatch: CountDownLatch,
    ) : FormattingTask {
        @Volatile
        private var cancelled = false

        override fun isRunUnderProgress(): Boolean = true

        override fun cancel(): Boolean {
            cancelled = true
            return true
        }

        override fun run() {
            try {
                val document = ReadAction.compute<Document?, RuntimeException> {
                    FileDocumentManager.getInstance().getDocument(virtualFile)
                } ?: return

                if (cancelled) return

                runBlocking {
                    OxfmtServerService.getInstance(project).fixAll(virtualFile, document)
                }
            } finally {
                request.onTextReady(null)
                formatterLatch.countDown()
            }
        }
    }
}
