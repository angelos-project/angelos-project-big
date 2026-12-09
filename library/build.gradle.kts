import java.util.Properties

import com.vanniktech.maven.publish.SonatypeHost

object This {
    const val longName = "Big Integer implementation - Angelos Project™"
    const val longDescription = "Big Integer Implementation for Angelos Project™ with access to real entropy."
    const val url = "https://github.com/angelos-project/angelos-project-big"
}

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.vanniktech.mavenPublish)
    alias(libs.plugins.dokka)
    alias(libs.plugins.kover)
}

kotlin {
    explicitApi()
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())

    jvm()
    js {
        browser()
        nodejs()
    }
    // Wasm
    /*wasmJs {
        browser()
        nodejs()
    }
    wasmWasi { nodejs() }*/
    // Android
    androidTarget {
        publishLibraryVariants("release")
    }
    androidNativeArm32()
    androidNativeArm64()
    androidNativeX64()
    androidNativeX86()
    // Linux
    linuxArm64()
    linuxX64()
    // macOS
    macosArm64()
    macosX64()
    // MingW
    mingwX64()
    // iOS
    iosArm64()
    iosX64()
    iosSimulatorArm64()
    // tvOS
    tvosArm64()
    tvosX64()
    tvosSimulatorArm64()
    // watchOS
    watchosArm32()
    watchosArm64()
    watchosDeviceArm64()
    watchosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
        }
    }
}

android {
    namespace = group.toString()
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        //sourceCompatibility = JavaVersion.VERSION_11
        //targetCompatibility = JavaVersion.VERSION_11
    }
}

mavenPublishing {
    //publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL)
    //signAllPublications()

    coordinates(group.toString(), rootProject.name, version.toString())

    publishing {
        repositories {
            maven {
                name = "Repsy"
                val localProps = Properties()
                val localPropsFile = file("${rootProject.projectDir.path}/local.properties")
                if (localPropsFile.exists()) {
                    localProps.load(localPropsFile.inputStream())
                }
                val repsyUsername = localProps.getProperty("repsy.username") ?: System.getenv("REPSY_USERNAME") ?: ""
                val repsyPassword = localProps.getProperty("repsy.password") ?: System.getenv("REPSY_PASSWORD") ?: ""
                credentials {
                    username = repsyUsername
                    password = repsyPassword
                }
                url = uri("https://repo.repsy.io/$repsyUsername/angelos-project")
            }
        }
    }

    pom {
        name.set(This.longName)
        description.set(This.longDescription)
        inceptionYear.set("2023")
        url.set(This.url)

        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                name.set("Kristoffer Paulsson")
                email.set("kristoffer.paulsson@talenten.se")
                url.set("https://github.com/kristoffer-paulsson")
            }
        }
        scm {
            url.set(This.url)
            connection.set("scm:git:git://github.com/angelos-project/angelos-project-big.git")
            developerConnection.set("scm:git:ssh://github.com:angelos-project/angelos-project-big.git")
        }
    }
}

dokka {
    dokkaPublications.html {
        moduleName.set(rootProject.name)
    }

    pluginsConfiguration.html {
        footerMessage.set("Copyright (c) 2023-2026 Kristoffer Paulsson.")
    }

    dokkaSourceSets.commonMain {
        sourceLink {
            remoteUrl(This.url + "/tree/master/library")
        }
    }
}

kover {
    reports {
        total {
            xml.onCheck.set(true)
            html.onCheck.set(true)
        }
    }
}
