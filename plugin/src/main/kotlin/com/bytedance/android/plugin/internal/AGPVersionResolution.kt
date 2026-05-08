package com.bytedance.android.plugin.internal

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.initialization.dsl.ScriptHandler

internal fun getAGPVersion(project: Project): String {
    var agpVersion: String? = null
    for (artifact in project.rootProject.buildscript.configurations.getByName(ScriptHandler.CLASSPATH_CONFIGURATION)
            .resolvedConfiguration.resolvedArtifacts) {
        val identifier = artifact.id.componentIdentifier
        if (identifier is ModuleComponentIdentifier) {
            if (identifier.group == "com.android.tools.build" && identifier.module == "gradle") {
                agpVersion = identifier.version
            }
        }
    }
    if (agpVersion == null) {
        throw GradleException("get AGP version failed")
    }
    return agpVersion
}