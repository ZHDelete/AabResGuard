package com.bytedance.android.plugin

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ApplicationVariant
import com.bytedance.android.plugin.extensions.AabResGuardExtension
import com.bytedance.android.plugin.tasks.AabResGuardTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Created by YangJing on 2019/10/15 .
 * Email: yangjing.yeoh@bytedance.com
 *
 * 只用 AGP 的公开接口（AndroidComponentsExtension / Variant / Artifacts / DSL），
 * 不再强转旧的 AppExtension：AGP 9 里 android 扩展已经不是 AppExtension，强转会直接抛 ClassCastException。
 * 公开接口 AGP 7.0 起就有，所以 AGP 8 和 AGP 9 都能用同一套代码。
 */
class AabResGuardPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        checkApplicationPlugin(project)
        project.extensions.create("aabResGuard", AabResGuardExtension::class.java)

        val androidComponents = project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
        androidComponents.onVariants { variant ->
            createAabResGuardTask(project, variant)
        }
    }

    private fun createAabResGuardTask(project: Project, variant: ApplicationVariant) {
        val variantName = variant.name.replaceFirstChar { it.uppercase() }
        val bundleTaskName = "bundle$variantName"
        val bundlePackageTaskName = "package${variantName}Bundle"
        // AGP-4.0.0-alpha07 起由 FinalizeBundleTask 给 bundle 签名，它在 PackageBundleTask 之后执行
        val finalizeBundleTaskName = "sign${variantName}Bundle"

        val aabResGuardTask = project.tasks.register("aabresguard$variantName", AabResGuardTask::class.java) {
            it.setVariantScope(variant)
            // 等到真正算任务依赖时才按名字去找这两个任务（onVariants 回调时它们还没注册）
            it.dependsOn(project.provider {
                listOfNotNull(
                    project.tasks.findByName(bundlePackageTaskName),
                    project.tasks.findByName(finalizeBundleTaskName)
                )
            })
        }

        // bundle<Variant> 也是后注册的，按名字懒匹配，让它在 AAB 产出后再跑混淆
        project.tasks.configureEach { task ->
            if (task.name == bundleTaskName) {
                task.dependsOn(aabResGuardTask)
            }
        }
    }

    private fun checkApplicationPlugin(project: Project) {
        if (!project.plugins.hasPlugin("com.android.application")) {
            throw GradleException("Android Application plugin required")
        }
    }
}
