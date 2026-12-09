/*
 * Copyright (c) 2024 ModCore Inc. All rights reserved.
 *
 * This code is part of ModCore Inc.'s Essential Mod repository and is protected
 * under copyright registration # TX0009138511. For the full license, see:
 * https://github.com/EssentialGG/Essential/blob/main/LICENSE
 *
 * You may not use, copy, reproduce, modify, sell, license, distribute,
 * commercialize, or otherwise exploit, or create derivative works based
 * upon, this file or any other in this repository, all of which is reserved by Essential.
 */
plugins {
    `kotlin-dsl`
}

repositories {
    // Prefer mirrors to avoid Maven Central HTTP 429 rate limits in CI.
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
    maven(url = "https://maven.aliyun.com/repository/central")
    mavenCentral()
    gradlePluginPortal()
    maven(url = "https://maven.fabricmc.net/")
    maven(url = "https://maven.minecraftforge.net")
    maven(url = "https://maven.architectury.dev/")
    maven(url = "https://repo.essential.gg/repository/maven-public")
}

dependencies {
    implementation(gradleApi())
    implementation(localGroovy())

    val kotlinCompilerVersion = "2.4.21"

    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinCompilerVersion")
    implementation("org.jetbrains.kotlin:kotlin-serialization:$kotlinCompilerVersion")
    implementation("org.jetbrains.dokka:dokka-gradle-plugin:1.8.10")
    implementation("org.jetbrains.kotlinx:binary-compatibility-validator:0.18.1")
    runtimeOnly("org.jetbrains.kotlin:kotlin-metadata-jvm:$kotlinCompilerVersion") // for binary-compatibility-validator
    implementation("com.gradleup.shadow:com.gradleup.shadow.gradle.plugin:8.3.7")
    implementation("org.ow2.asm:asm-commons:9.9.1")
    implementation ("com.google.guava:guava:30.1.1-jre")

    implementation("gg.essential:essential-gradle-toolkit:0.7.4") {
        exclude("com.github.replaymod", "preprocessor")
    }
    // TODO remove once EGT is updated
    implementation("com.github.replaymod:preprocessor:dc13fe6d5bd71a5eccbf895aa332c73f58e32e50!!")
}

gradlePlugin {
    plugins {
        create("mixin") {
            id = "gg.essential.mixin"
            implementationClass = "gg.essential.gradle.MixinPlugin"
        }
        create("bundle") {
            id = "gg.essential.bundle"
            implementationClass = "gg.essential.gradle.BundlePlugin"
        }
        create("relocate") {
            id = "gg.essential.relocate"
            implementationClass = "gg.essential.gradle.RelocatePlugin"
        }
    }
}
