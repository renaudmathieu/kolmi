import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    kotlin("native.cocoapods")
}

kotlin {
    // Shared UI library: applied via the Android-KMP library plugin (AGP 9).
    androidLibrary {
        namespace = "com.renaudmathieu.kolmi.composeapp"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        androidResources {
            enable = true
        }
    }

    // iOS targets
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    cocoapods {
        version = "1.0"
        summary = "Kolmi Compose App"
        homepage = "https://github.com/renaudmathieu/kolmi"
        ios.deploymentTarget = "13.0"

        // WebRTC needed for VideoRenderer.ios.kt (uses RTCMTLVideoView)
        pod("WebRTC-SDK") {
            version = "125.6422.05"
            moduleName = "WebRTC"
        }

        framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.accompanist.permissions)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(projects.shared)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        // Source set partagé pour JS et WASM
        val jsWasmMain by creating {
            dependsOn(commonMain.get())
        }

        jsMain {
            dependsOn(jsWasmMain)
            dependencies {
                // MediaBridge needs Ktor JS client for DOM video element handling
                implementation(libs.ktor.clientJs)
                implementation(libs.ktor.clientWebsockets)
            }
        }

        val wasmJsMain by getting {
            dependsOn(jsWasmMain)
        }

        // Source set partagé pour iOS
        val iosMain by creating {
            dependsOn(commonMain.get())
        }

        val iosX64Main by getting {
            dependsOn(iosMain)
        }
        val iosArm64Main by getting {
            dependsOn(iosMain)
        }
        val iosSimulatorArm64Main by getting {
            dependsOn(iosMain)
        }
    }
}
