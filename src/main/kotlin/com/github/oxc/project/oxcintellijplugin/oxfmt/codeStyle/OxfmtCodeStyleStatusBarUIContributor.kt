package com.github.oxc.project.oxcintellijplugin.oxfmt.codeStyle

import com.github.oxc.project.oxcintellijplugin.oxfmt.OxfmtBundle
import com.github.oxc.project.oxcintellijplugin.oxfmt.settings.OxfmtConfigurable
import com.github.oxc.project.oxcintellijplugin.oxfmt.settings.OxfmtSettings
import com.intellij.application.options.CodeStyle
import com.intellij.ide.actions.ShowSettingsUtilImpl
import com.intellij.notification.Notification
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.NlsContexts
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiFile
import com.intellij.psi.codeStyle.CodeStyleSettingsManager
import com.intellij.psi.codeStyle.CommonCodeStyleSettings
import com.intellij.psi.codeStyle.IndentStatusBarUIContributor
import com.intellij.psi.codeStyle.modifier.CodeStyleStatusBarUIContributor

internal class OxfmtCodeStyleStatusBarUIContributor : CodeStyleStatusBarUIContributor {
    private var indentOptions: CommonCodeStyleSettings.IndentOptions? = null

    override fun areActionsAvailable(file: VirtualFile): Boolean = true

    override fun getActionGroupTitle(): @NlsContexts.PopupTitle String =
        OxfmtBundle.message("oxfmt.code.style.display.name")

    override fun getActions(file: PsiFile): Array<out AnAction?> {
        return arrayOf(OpenSettingsDialogAction())
    }

    override fun getTooltip(): String? {
        val options = indentOptions ?: return null
        return IndentStatusBarUIContributor.createTooltip(
            IndentStatusBarUIContributor.getIndentInfo(options),
            actionGroupTitle
        )
    }

    override fun createDisableAction(project: Project): AnAction =
        createDisableCodeStyleModifierAction(project)

    override fun getStatusText(psiFile: PsiFile): @NlsContexts.StatusBarText String {
        val options = CodeStyle.getSettings(psiFile).getIndentOptions(psiFile.fileType)
        indentOptions = options
        return IndentStatusBarUIContributor.getIndentInfo(options)
    }

    private fun createDisableCodeStyleModifierAction(project: Project): AnAction {
        return DumbAwareAction.create(OxfmtBundle.message("oxfmt.action.disable.for.project.label")) { _ ->
            OxfmtSettings.getInstance(project).state.codeStyleSettingsModifierEnabled = false
            CodeStyleSettingsManager.getInstance(project).notifyCodeStyleSettingsChanged()

            NotificationGroupManager.getInstance().getNotificationGroup("Oxc")
                .createNotification(
                    OxfmtBundle.message("oxfmt.name"),
                    OxfmtBundle.message("oxfmt.notification.code.style.modifier.disabled"),
                    NotificationType.INFORMATION
                ).apply {
                    addActions(
                        listOf(
                            ReEnableAction(project, this),
                            OpenSettingsDialogAction(),
                        )
                    )
                    notify(project)
                }
        }
    }

    private class ReEnableAction(
        private val project: Project,
        private val notification: Notification,
    ) : DumbAwareAction(OxfmtBundle.message("oxfmt.action.reenable.label")) {
        override fun actionPerformed(e: AnActionEvent) {
            OxfmtSettings.getInstance(project).state.codeStyleSettingsModifierEnabled = true
            CodeStyleSettingsManager.getInstance(project).notifyCodeStyleSettingsChanged()
            notification.expire()
        }
    }

    private class OpenSettingsDialogAction : DumbAwareAction(
        OxfmtBundle.message("oxfmt.action.open.settings.label")
    ) {
        override fun actionPerformed(e: AnActionEvent) {
            ShowSettingsUtilImpl.showSettingsDialog(e.project, OxfmtConfigurable.CONFIGURABLE_ID, "Oxfmt")
        }
    }
}
