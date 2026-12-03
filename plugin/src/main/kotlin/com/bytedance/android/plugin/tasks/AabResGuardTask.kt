package com.bytedance.android.plugin.tasks

import com.android.build.api.variant.ApplicationVariant
import com.bytedance.android.aabresguard.commands.ObfuscateBundleCommand
import com.bytedance.android.plugin.extensions.AabResGuardExtension
import com.bytedance.android.plugin.internal.getBundleFile
import com.bytedance.android.plugin.internal.getSigningConfig
import com.bytedance.android.plugin.model.SigningConfig
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.nio.file.Path

/**
 * Created by YangJing on 2019/10/15 .
 * Email: yangjing.yeoh@bytedance.com
 */
open class AabResGuardTask : DefaultTask() {

    @get:Internal
    private lateinit var variant: ApplicationVariant
    @get:Internal
    lateinit var signingConfig: SigningConfig
    @get:Internal
    var aabResGuard: AabResGuardExtension = project.extensions.getByName("aabResGuard") as AabResGuardExtension
    @get:Internal
    private lateinit var bundleFileProvider: Provider<RegularFile>
    @get:Internal
    private lateinit var bundlePath: Path
    @get:Internal
    private lateinit var obfuscatedBundlePath: Path

    init {
        description = "Assemble resource proguard for bundle file"
        group = "bundle"
        outputs.upToDateWhen { false }
        // 本任务持有 AGP 的 Variant 对象和 project 引用，序列化不了。声明后 Gradle 会对含本任务的这次构建自动关掉配置缓存，其余构建不受影响
        notCompatibleWithConfigurationCache("AabResGuardTask holds AGP Variant and Project references")
    }

    fun setVariantScope(variant: ApplicationVariant) {
        this.variant = variant
        // 只记下 Provider，任务执行时才取值；同时让本任务自动依赖「产出已签名 AAB」的那个任务
        bundleFileProvider = getBundleFile(variant)
        dependsOn(bundleFileProvider)
    }

    @Internal
    fun getObfuscatedBundlePath(): Path {
        return obfuscatedBundlePath
    }

    @TaskAction
    fun obfuscateBundle() {
        // 混淆后的文件和原始 AAB 放在同一个目录。obfuscatedBundleFileName 要等用户配完扩展才有值，所以在执行时才算
        bundlePath = bundleFileProvider.get().asFile.toPath()
        obfuscatedBundlePath = File(bundlePath.toFile().parentFile, aabResGuard.obfuscatedBundleFileName).toPath()
        println(aabResGuard.toString())
        // init signing config
        signingConfig = getSigningConfig(project, variant)
        printSignConfiguration()

        prepareUnusedFile()

        val command = ObfuscateBundleCommand.builder()
                .setEnableObfuscate(aabResGuard.enableObfuscate)
                .setBundlePath(bundlePath)
                .setOutputPath(obfuscatedBundlePath)
                .setMergeDuplicatedResources(aabResGuard.mergeDuplicatedRes)
                .setWhiteList(aabResGuard.whiteList)
                .setFilterFile(aabResGuard.enableFilterFiles)
                .setFileFilterRules(aabResGuard.filterList)
                .setRemoveStr(aabResGuard.enableFilterStrings)
                .setUnusedStrPath(aabResGuard.unusedStringPath)
                .setLanguageWhiteList(aabResGuard.languageWhiteList)
        if (aabResGuard.mappingFile != null) {
            command.setMappingPath(aabResGuard.mappingFile)
        }

        if (signingConfig.storeFile != null && signingConfig.storeFile!!.exists()) {
            command.setStoreFile(signingConfig.storeFile!!.toPath())
                    .setKeyAlias(signingConfig.keyAlias)
                    .setKeyPassword(signingConfig.keyPassword)
                    .setStorePassword(signingConfig.storePassword)
        }
        command.build().execute()
    }

    private fun prepareUnusedFile() {
        val simpleName = variant.name.replace("Release", "")
        val name = simpleName[0].lowercaseChar() + simpleName.substring(1)
        val resourcePath = "${project.layout.buildDirectory.get().asFile}/outputs/mapping/$name/release/unused.txt"
        val usedFile = File(resourcePath)
        if (usedFile.exists()) {
            println("find unused.txt : ${usedFile.absolutePath}")
            if (aabResGuard.enableFilterStrings) {
                if (aabResGuard.unusedStringPath == null || aabResGuard.unusedStringPath!!.isBlank()) {
                    aabResGuard.unusedStringPath = usedFile.absolutePath
                    println("replace unused.txt!")
                }
            }
        } else {
            println("not exists unused.txt : ${usedFile.absolutePath}\n" +
                    "use default path : ${aabResGuard.unusedStringPath}")
        }
    }

    private fun printSignConfiguration() {
        println("-------------- sign configuration --------------")
        println("\tstoreFile : ${signingConfig.storeFile}")
        println("\tkeyPassword : ${encrypt(signingConfig.keyPassword)}")
        println("\talias : ${encrypt(signingConfig.keyAlias)}")
        println("\tstorePassword : ${encrypt(signingConfig.storePassword)}")
        println("-------------- sign configuration --------------")
    }

    private fun encrypt(value: String?): String {
        if (value == null) return "/"
        if (value.length > 2) {
            return "${value.substring(0, value.length / 2)}****"
        }
        return "****"
    }
}