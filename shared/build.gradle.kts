import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinxSerialization)
    kotlin("native.cocoapods")
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    jvm()

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    cocoapods {
        version = "1.0"
        summary = "Kolmi Shared Module"
        homepage = "https://github.com/renaudmathieu/kolmi"
        ios.deploymentTarget = "13.0"

        pod("WebRTC-SDK") {
            version = "125.6422.05"
            moduleName = "WebRTC"
        }

        framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serializationJson)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.ktor.clientCore)
            implementation(libs.ktor.clientWebsockets)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        androidMain.dependencies {
            api(libs.webrtc.kmp)  // Exposed to composeApp for VideoRenderer
            implementation(libs.ktor.clientOkhttp)
            implementation(libs.ktor.clientWebsockets)
            implementation(libs.ktor.clientCore)
        }

        // iOS shared source set
        val iosMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                api(libs.webrtc.kmp)  // Exposed to composeApp for VideoRenderer
                implementation(libs.ktor.clientDarwin)
                implementation(libs.ktor.clientCore)
                implementation(libs.ktor.clientWebsockets)
            }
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

        // JS/WASM shared source set
        val jsWasmMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.clientCore)
                implementation(libs.ktor.clientWebsockets)
                api(libs.ktor.clientWebrtc)  // Exposed to composeApp for VideoRenderer
            }
        }
        jsMain {
            dependsOn(jsWasmMain)
            dependencies {
                implementation(libs.ktor.clientJs)
            }
        }
        val wasmJsMain by getting {
            dependsOn(jsWasmMain)
        }
    }
}

android {
    namespace = "com.renaudmathieu.kolmi.shared"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
}
