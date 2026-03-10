package com.github.oxc.project.oxcintellijplugin.oxfmt.codeStyle

import com.github.oxc.project.oxcintellijplugin.oxfmt.OxfmtBundle
import com.github.oxc.project.oxcintellijplugin.oxfmt.settings.OxfmtConfigurable
import com.github.oxc.project.oxcintellijplugin.oxfmt.settings.OxfmtSettings
import com.intellij.application.options.codeStyle.properties.AbstractCodeStylePropertyMapper
import com.intellij.application.options.codeStyle.properties.GeneralCodeStylePropertyMapper
import com.intellij.ide.DataManager
import com.intellij.lang.javascript.formatter.JSCodeStyleSettings
import com.intellij.lang.typescript.formatter.TypeScriptCodeStyleSettings
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.options.ex.ConfigurableWrapper
import com.intellij.openapi.options.ex.Settings
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiFile
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.psi.codeStyle.LanguageCodeStyleSettingsProvider
import com.intellij.psi.codeStyle.modifier.CodeStyleSettingsModifier
import com.intellij.psi.codeStyle.modifier.CodeStyleStatusBarUIContributor
import com.intellij.psi.codeStyle.modifier.TransientCodeStyleSettings
import com.intellij.util.application
import java.util.function.Consumer

private val LOG: Logger
    get() = logger<OxfmtCodeStyleSettingsModifier>()

internal class OxfmtCodeStyleSettingsModifier : CodeStyleSettingsModifier {
    override fun modifySettings(settings: TransientCodeStyleSettings, psiFile: PsiFile): Boolean {
        val project = psiFile.project
        val file = psiFile.virtualFile

        if (!application.isReadAccessAllowed) return false
        if (project.isDisposed) return false

        val oxfmtSettings = OxfmtSettings.getInstance(project)
        if (!oxfmtSettings.codeStyleSettingsModifierEnabled) return false
        if (!oxfmtSettings.fileSupported(file)) return false

        return doModifySettings(settings, psiFile)
    }

    override fun mayOverrideSettingsOf(project: Project): Boolean {
        return OxfmtSettings.getInstance(project).codeStyleSettingsModifierEnabled
    }

    override fun getDisablingFunction(project: Project): Consumer<CodeStyleSettings?> {
        return Consumer { _ ->
            OxfmtSettings.getInstance(project).state.codeStyleSettingsModifierEnabled = false
            DataManager.getInstance().dataContextFromFocusAsync.then { dataContext ->
                val settings = Settings.KEY.getData(dataContext) ?: return@then
                val configurable = settings.getConfigurableWithInitializedUiComponent(
                    OxfmtConfigurable.CONFIGURABLE_ID, false
                ) ?: return@then
                val unwrapped = (configurable as? ConfigurableWrapper)?.rawConfigurable ?: configurable
                val oxfmtConfigurable = unwrapped as? OxfmtConfigurable ?: return@then
                oxfmtConfigurable.uncheckCodeStyleModifierCheckBox()
            }
        }
    }

    override fun getName(): String = OxfmtBundle.message("oxfmt.code.style.display.name")

    override fun getStatusBarUiContributor(transientSettings: TransientCodeStyleSettings): CodeStyleStatusBarUIContributor {
        return OxfmtCodeStyleStatusBarUIContributor()
    }

    private fun doModifySettings(settings: TransientCodeStyleSettings, psiFile: PsiFile): Boolean {
        val filePath = psiFile.virtualFile?.path ?: return false
        val config = OxfmtConfig.resolveForFile(filePath)

        val changedBasic = applyBasicMappings(settings, config)

        var changedAdvanced = false
        for (configurator in getAdvancedConfigurators()) {
            if (!configurator.isApplied(settings, psiFile, config)) {
                configurator.applySettings(settings, psiFile, config)
                changedAdvanced = true
            }
        }

        if (changedBasic || changedAdvanced) {
            LOG.debug { "Modified for ${psiFile.name}" }
            return true
        }
        LOG.debug { "No changes for ${psiFile.name}" }
        return false
    }

    private fun getAdvancedConfigurators(): List<OxfmtCodeStyleConfigurator> {
        return listOf(
            OxfmtJsCodeStyleConfigurator(TypeScriptCodeStyleSettings::class.java),
            OxfmtJsCodeStyleConfigurator(JSCodeStyleSettings::class.java),
        )
    }

    private fun applyBasicMappings(settings: TransientCodeStyleSettings, config: OxfmtConfig): Boolean {
        var changed = false

        val basicPropertyMap = mapOf(
            "indent_size" to config.tabWidth.toString(),
            "tab_width" to config.tabWidth.toString(),
            "continuation_indent_size" to config.tabWidth.toString(),
            "indent_style" to if (config.useTabs) "tab" else "space",
            "visual_guides" to config.printWidth.toString(),
        )

        getAllMappers(settings).forEach { mapper ->
            for ((propertyName, value) in basicPropertyMap) {
                mapper.getAccessor(propertyName)?.let {
                    changed = changed or it.setFromString(value)
                }
            }

            mapper.getAccessor("end_of_line")?.let { accessor ->
                config.lineSeparator?.let { lineSep ->
                    changed = changed or accessor.setFromString(StringUtil.toLowerCase(lineSep.name))
                }
            }
        }

        return changed
    }

    private fun getAllMappers(
        settings: TransientCodeStyleSettings,
    ): Collection<AbstractCodeStylePropertyMapper> {
        return buildSet {
            addAll(LanguageCodeStyleSettingsProvider.getAllProviders().map { it.getPropertyMapper(settings) })
            add(GeneralCodeStylePropertyMapper(settings))
        }
    }
}
