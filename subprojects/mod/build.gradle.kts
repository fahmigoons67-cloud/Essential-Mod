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
import essential.universalLibs

plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("gg.essential.defaults")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(8))

universalLibs()

dependencies {
    api(project(":gui:essential"))
    api(project(":elementa:statev2"))
    api(project(":utils"))
    api(project(":libs"))
    api(project(":infra"))
    api(project(":services-impls"))
    api(project(":cosmetics"))
    api(project(":vigilance2"))
    api(project(":gui:elementa"))
    api(project(":gui:vigilance"))
    api(project(":gui:essential"))
    api(project(":ice"))
    api(project(":quic-connector"))
    api(project(":pseudotcp"))
    api(project(":lwjgl3"))
    api(project(":clipboard"))
    api(project(":minecraft-auth"))
    api(project(":kdiscordipc"))

    // For NotificationBuilder
    compileOnly(project(":api:1.12.2-forge")) { isTransitive = false}

    implementation(project(":feature-flags"))
}
