package com.bytedance.android.plugin.internal

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ApplicationVariant
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider

/**
 * 取这个变体最终（已签名）的 AAB 文件。
 * 用 AGP 公开的 Artifacts 接口，不再反射 FinalizeBundleTask 的内部字段，AGP 8、AGP 9 通用。
 * 返回的是 Provider，只在任务执行时才取值，同时自带「先等 AAB 产出」的任务依赖。
 */
internal fun getBundleFile(variant: ApplicationVariant): Provider<RegularFile> {
    return variant.artifacts.get(SingleArtifact.BUNDLE)
}
