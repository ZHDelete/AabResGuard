package com.bytedance.android.plugin.internal

import com.android.build.api.dsl.ApkSigningConfig
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationVariant
import com.bytedance.android.plugin.model.SigningConfig
import org.gradle.api.Project

/**
 * Created by YangJing on 2020/01/06 .
 * Email: yangjing.yeoh@bytedance.com
 *
 * 新版 Variant 接口里的 signingConfig 不暴露 keystore 路径和密码，
 * 所以从 DSL 里按「productFlavor 优先、否则 buildType」的顺序取，和 AGP 自己选签名配置的顺序一致。
 */
internal fun getSigningConfig(project: Project, variant: ApplicationVariant): SigningConfig {
    val android = project.extensions.getByType(ApplicationExtension::class.java)

    var dslConfig: ApkSigningConfig? = null
    for ((_, flavorName) in variant.productFlavors) {
        val flavorConfig = android.productFlavors.findByName(flavorName)?.signingConfig
        if (flavorConfig != null) {
            dslConfig = flavorConfig
            break
        }
    }
    if (dslConfig == null) {
        val buildType = variant.buildType
        if (buildType != null) {
            dslConfig = android.buildTypes.findByName(buildType)?.signingConfig
        }
    }
    return SigningConfig(dslConfig?.storeFile, dslConfig?.storePassword, dslConfig?.keyAlias, dslConfig?.keyPassword)
}
