# Module 0.2 : Architecture Kotlin Multiplatform

## Introduction

Kotlin Multiplatform (KMP) permet de partager du code Kotlin entre plusieurs plateformes tout en gardant la possibilité d'écrire du code natif quand nécessaire.

---

## Vue d'ensemble de l'architecture Kolmi

```mermaid
graph TB
    subgraph "Modules du projet"
        SERVER[server/<br/>Ktor JVM]
        SHARED[shared/<br/>Bibliothèque KMP]
        COMPOSE[composeApp/<br/>UI Multiplateforme]
        IOS_APP[iosApp/<br/>Wrapper Swift]
    end

    subgraph "Plateformes cibles"
        ANDROID[Android APK]
        IOS[iOS App]
        WEB_JS[Web JS]
        WEB_WASM[Web WASM]
        DESKTOP[Desktop JVM]
    end

    SERVER -->|runs on| JVM_SERVER[JVM Server]

    SHARED --> COMPOSE
    COMPOSE --> ANDROID
    COMPOSE --> WEB_JS
    COMPOSE --> WEB_WASM
    COMPOSE --> DESKTOP
    COMPOSE --> IOS_APP
    IOS_APP --> IOS
```

---

## Structure des modules

### Module `shared/`

Contient la logique métier partagée (WebRTC, Signaling).

```
shared/
├── build.gradle.kts
└── src/
    ├── commonMain/          # Code partagé par TOUTES les plateformes
    │   └── kotlin/
    │       └── webrtc/
    │           ├── WebRTCManager.kt      # expect class
    │           ├── CallState.kt          # Sealed classes
    │           └── WebRTCConfig.kt       # expect object
    │
    ├── androidMain/         # Implémentation Android
    │   └── kotlin/
    │       └── webrtc/
    │           ├── WebRTCManager.android.kt
    │           ├── AndroidWebRTCManager.kt
    │           └── AndroidSignalingClient.kt
    │
    ├── iosMain/             # Implémentation iOS
    │   └── kotlin/
    │       └── webrtc/
    │           ├── WebRTCManager.ios.kt
    │           ├── IosWebRTCManager.kt
    │           └── IosSignalingClient.kt
    │
    ├── jsWasmMain/          # Implémentation Web (JS + WASM)
    │   └── kotlin/
    │       └── webrtc/
    │           ├── WebRTCManager.jsWasm.kt
    │           ├── KtorWebRTCClient.kt
    │           └── KtorSignalingClient.kt
    │
    └── jvmMain/             # Implémentation Desktop (stub)
        └── kotlin/
            └── webrtc/
                └── WebRTCManager.jvm.kt
```

### Module `composeApp/`

Contient l'UI Compose Multiplateforme.

```
composeApp/
├── build.gradle.kts
└── src/
    ├── commonMain/          # UI partagée
    │   └── kotlin/
    │       ├── App.kt
    │       ├── ui/
    │       │   ├── screens/
    │       │   │   ├── VideoCallScreen.kt
    │       │   │   ├── CallScreen.kt
    │       │   │   ├── JoinScreen.kt
    │       │   │   └── PermissionScreen.kt
    │       │   ├── video/
    │       │   │   └── VideoRenderer.kt      # expect
    │       │   ├── components/
    │       │   │   └── NeoButton.kt
    │       │   └── theme/
    │       │       └── NeoTheme.kt
    │       └── permissions/
    │           └── PermissionManager.kt      # expect
    │
    ├── androidMain/         # Implémentations Android
    │   └── kotlin/
    │       ├── MainActivity.kt
    │       ├── ui/video/
    │       │   └── VideoRenderer.android.kt
    │       └── permissions/
    │           └── PermissionManager.android.kt
    │
    ├── iosMain/             # Implémentations iOS
    │   └── kotlin/
    │       ├── MainViewController.kt
    │       ├── ui/video/
    │       │   └── VideoRenderer.ios.kt
    │       └── permissions/
    │           └── PermissionManager.ios.kt
    │
    ├── jsMain/              # Implémentations JS
    │   └── kotlin/
    │       ├── main.kt
    │       └── ui/video/
    │           └── VideoRenderer.js.kt
    │
    ├── wasmJsMain/          # Implémentations WASM
    │   └── kotlin/
    │       └── main.kt
    │
    └── jvmMain/             # Implémentations Desktop
        └── kotlin/
            ├── main.kt
            ├── ui/video/
            │   └── VideoRenderer.jvm.kt
            └── permissions/
                └── PermissionManager.jvm.kt
```

---

## Pattern Expect/Actual

Le pattern `expect/actual` permet de déclarer une API commune et de fournir des implémentations spécifiques par plateforme.

```mermaid
graph TB
    subgraph "commonMain"
        EXPECT[expect class WebRTCManager]
    end

    subgraph "Implémentations actual"
        AND_ACTUAL[actual class WebRTCManager<br/>androidMain]
        IOS_ACTUAL[actual class WebRTCManager<br/>iosMain]
        JS_ACTUAL[actual class WebRTCManager<br/>jsWasmMain]
        JVM_ACTUAL[actual class WebRTCManager<br/>jvmMain]
    end

    EXPECT --> AND_ACTUAL
    EXPECT --> IOS_ACTUAL
    EXPECT --> JS_ACTUAL
    EXPECT --> JVM_ACTUAL
```

### Exemple : WebRTCConfig

**commonMain** - Déclaration `expect` :
```kotlin
// shared/src/commonMain/kotlin/.../WebRTCConfig.kt
expect object WebRTCConfig {
    val serverHost: String
    val serverPort: Int
    val iceServers: List<String>
}
```

**androidMain** - Implémentation `actual` :
```kotlin
// shared/src/androidMain/kotlin/.../WebRTCConfig.android.kt
actual object WebRTCConfig {
    actual val serverHost: String = "10.0.2.2"  // IP spéciale émulateur
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302"
    )
}
```

**iosMain** - Implémentation `actual` :
```kotlin
// shared/src/iosMain/kotlin/.../WebRTCConfig.ios.kt
actual object WebRTCConfig {
    actual val serverHost: String = "localhost"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302"
    )
}
```

### Exemple : WebRTCManager

**commonMain** - Interface commune :
```kotlin
// shared/src/commonMain/kotlin/.../WebRTCManager.kt
expect class WebRTCManager {
    val state: StateFlow<CallState>
    val localVideoTrack: StateFlow<Any?>
    val remoteVideoTracks: StateFlow<Map<String, Any>>
    val events: SharedFlow<CallEvent>

    suspend fun startCall()
    fun toggleAudio(enable: Boolean)
    fun toggleVideo(enable: Boolean)
    suspend fun disconnect()
}

expect fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager
```

**androidMain** - Délègue à l'implémentation native :
```kotlin
// shared/src/androidMain/kotlin/.../WebRTCManager.android.kt
actual class WebRTCManager(
    private val delegate: AndroidWebRTCManager
) {
    actual val state = delegate.state
    actual val localVideoTrack = delegate.localVideoTrack
    // ...
}

actual fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager {
    return WebRTCManager(AndroidWebRTCManager(roomId, userId, scope))
}
```

---

## Hiérarchie des Source Sets

```mermaid
graph TB
    COMMON[commonMain]

    COMMON --> ANDROID[androidMain]
    COMMON --> IOS[iosMain]
    COMMON --> JS_WASM[jsWasmMain]
    COMMON --> JVM[jvmMain]

    IOS --> IOS_X64[iosX64Main]
    IOS --> IOS_ARM[iosArm64Main]
    IOS --> IOS_SIM[iosSimulatorArm64Main]

    JS_WASM --> JS[jsMain]
    JS_WASM --> WASM[wasmJsMain]

    style COMMON fill:#e1f5fe
    style JS_WASM fill:#fff3e0
    style IOS fill:#f3e5f5
```

### Source Set intermédiaire : jsWasmMain

Pour éviter la duplication de code entre JS et WASM, on crée un source set intermédiaire :

```kotlin
// composeApp/build.gradle.kts
kotlin {
    sourceSets {
        val jsWasmMain by creating {
            dependsOn(commonMain.get())
        }

        jsMain.get().dependsOn(jsWasmMain)
        wasmJsMain.get().dependsOn(jsWasmMain)
    }
}
```

---

## Configuration Gradle

### libs.versions.toml (Version Catalog)

```toml
[versions]
kotlin = "2.2.21"
composeMultiplatform = "1.9.3"
ktor = "3.3.3"
webrtc-kmp = "0.125.11"

[libraries]
webrtc-kmp = { module = "com.shepeliev:webrtc-kmp", version.ref = "webrtc-kmp" }
ktor-clientWebrtc = { module = "io.ktor:ktor-client-webrtc", version.ref = "ktor" }
ktor-clientOkhttp = { module = "io.ktor:ktor-client-okhttp", version.ref = "ktor" }
ktor-clientDarwin = { module = "io.ktor:ktor-client-darwin", version.ref = "ktor" }

[plugins]
kotlinMultiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
composeMultiplatform = { id = "org.jetbrains.compose", version.ref = "composeMultiplatform" }
```

### shared/build.gradle.kts

```kotlin
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    androidTarget()

    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework { baseName = "shared" }
    }

    js { browser() }
    wasmJs { browser() }
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.kotlinx.serializationJson)
        }

        androidMain.dependencies {
            implementation(libs.webrtc.kmp)
            implementation(libs.ktor.clientOkhttp)
        }

        iosMain.dependencies {
            implementation(libs.webrtc.kmp)
            implementation(libs.ktor.clientDarwin)
        }

        val jsWasmMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.clientWebrtc)
            }
        }
    }
}
```

---

## Flux de compilation

```mermaid
flowchart LR
    subgraph "Source"
        COMMON[commonMain]
        ANDROID_SRC[androidMain]
        IOS_SRC[iosMain]
        JS_SRC[jsMain]
    end

    subgraph "Compilation"
        COMMON --> K_JVM[Kotlin/JVM]
        COMMON --> K_NATIVE[Kotlin/Native]
        COMMON --> K_JS[Kotlin/JS]

        ANDROID_SRC --> K_JVM
        IOS_SRC --> K_NATIVE
        JS_SRC --> K_JS
    end

    subgraph "Output"
        K_JVM --> AAR[Android AAR]
        K_JVM --> JAR[JVM JAR]
        K_NATIVE --> FRAMEWORK[iOS Framework]
        K_JS --> JS_BUNDLE[JS Bundle]
    end
```

---

## Gestion des dépendances par plateforme

| Plateforme | HTTP Client | WebRTC Library |
|------------|-------------|----------------|
| Android | Ktor + OkHttp | webrtc-kmp |
| iOS | Ktor + Darwin | webrtc-kmp |
| JS/WASM | Ktor + Fetch | ktor-client-webrtc |
| Desktop | Ktor + CIO | Non supporté |

---

## Exercice pratique

**Question 1 :** Dans quel source set devez-vous placer une fonction qui utilise `NSLog` pour le logging iOS ?

<details>
<summary>Réponse</summary>

Dans `iosMain` (ou un de ses enfants comme `iosArm64Main`).

`NSLog` est une API native iOS disponible uniquement dans Kotlin/Native compilant pour iOS.

</details>

**Question 2 :** Si vous avez du code identique pour JS et WASM, où le placer ?

<details>
<summary>Réponse</summary>

Dans un source set intermédiaire `jsWasmMain` qui est parent de `jsMain` et `wasmJsMain`.

```kotlin
val jsWasmMain by creating {
    dependsOn(commonMain.get())
}
jsMain.get().dependsOn(jsWasmMain)
wasmJsMain.get().dependsOn(jsWasmMain)
```

</details>

**Question 3 :** Que se passe-t-il si vous oubliez de fournir une implémentation `actual` pour une plateforme ?

<details>
<summary>Réponse</summary>

Erreur de compilation ! Le compilateur Kotlin vérifie que chaque déclaration `expect` a une implémentation `actual` correspondante pour chaque plateforme cible configurée.

</details>

---

## Points clés à retenir

1. **commonMain** : Code partagé par toutes les plateformes
2. **expect/actual** : Déclaration + implémentation par plateforme
3. **Source sets intermédiaires** : Évitent la duplication (ex: jsWasmMain)
4. **Dépendances par plateforme** : Chaque source set peut avoir ses propres dépendances
5. **Gradle Kotlin DSL** : Configuration déclarative du multiplateforme

---

[← Précédent : Concepts WebRTC](./01-webrtc-concepts.md) | [Suivant : Module Signaling Server →](../01-signaling-server/README.md)
