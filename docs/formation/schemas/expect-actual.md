# Pattern Expect/Actual en Kotlin Multiplatform

## Concept

Le pattern `expect/actual` permet de définir une API commune dans `commonMain` et de fournir des implémentations spécifiques par plateforme.

```mermaid
graph TB
    subgraph "commonMain (Déclaration)"
        EXPECT[expect class/fun/object]
    end

    subgraph "Implémentations (actual)"
        AND[actual<br/>androidMain]
        IOS[actual<br/>iosMain]
        JS[actual<br/>jsMain]
        JVM[actual<br/>jvmMain]
    end

    EXPECT --> AND
    EXPECT --> IOS
    EXPECT --> JS
    EXPECT --> JVM

    style EXPECT fill:#e3f2fd
    style AND fill:#c8e6c9
    style IOS fill:#f3e5f5
    style JS fill:#fff9c4
    style JVM fill:#ffccbc
```

---

## Exemples dans le projet Kolmi

### 1. WebRTCConfig

Configuration des serveurs par plateforme.

```mermaid
classDiagram
    class WebRTCConfig {
        <<expect object>>
        +serverHost: String
        +serverPort: Int
        +iceServers: List~String~
    }

    class WebRTCConfig_Android {
        <<actual object>>
        +serverHost = "10.0.2.2"
        +serverPort = 8080
        +iceServers = [stun:google]
    }

    class WebRTCConfig_iOS {
        <<actual object>>
        +serverHost = "localhost"
        +serverPort = 8080
        +iceServers = [stun:google]
    }

    class WebRTCConfig_JsWasm {
        <<actual object>>
        +serverHost = "localhost"
        +serverPort = 8080
        +iceServers = [stun:google]
    }

    WebRTCConfig <|-- WebRTCConfig_Android
    WebRTCConfig <|-- WebRTCConfig_iOS
    WebRTCConfig <|-- WebRTCConfig_JsWasm
```

**Code source :**

```kotlin
// commonMain - shared/src/commonMain/kotlin/.../WebRTCConfig.kt
expect object WebRTCConfig {
    val serverHost: String
    val serverPort: Int
    val iceServers: List<String>
}

// androidMain - shared/src/androidMain/kotlin/.../WebRTCConfig.android.kt
actual object WebRTCConfig {
    actual val serverHost: String = "10.0.2.2"  // Émulateur Android
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302"
    )
}

// iosMain - shared/src/iosMain/kotlin/.../WebRTCConfig.ios.kt
actual object WebRTCConfig {
    actual val serverHost: String = "localhost"
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302"
    )
}
```

---

### 2. WebRTCManager

Gestionnaire WebRTC avec délégation aux implémentations natives.

```mermaid
classDiagram
    class WebRTCManager {
        <<expect class>>
        +state: StateFlow~CallState~
        +localVideoTrack: StateFlow~Any?~
        +remoteVideoTracks: StateFlow~Map~
        +events: SharedFlow~CallEvent~
        +startCall()
        +toggleAudio(enable: Boolean)
        +toggleVideo(enable: Boolean)
        +disconnect()
    }

    class WebRTCManager_Android {
        <<actual class>>
        -delegate: AndroidWebRTCManager
    }

    class AndroidWebRTCManager {
        -signalingClient: AndroidSignalingClient
        -peerConnections: Map~String, PeerConnection~
        +state: StateFlow~CallState~
        +localVideoTrack: StateFlow~VideoTrack?~
    }

    class WebRTCManager_iOS {
        <<actual class>>
        -delegate: IosWebRTCManager
    }

    class IosWebRTCManager {
        -signalingClient: IosSignalingClient
        -peerConnections: Map~String, PeerConnection~
    }

    class WebRTCManager_JsWasm {
        <<actual class>>
        -delegate: KtorWebRTCClient
    }

    class KtorWebRTCClient {
        -webRtcClient: WebRtcClient
        -signalingClient: KtorSignalingClient
    }

    WebRTCManager <|-- WebRTCManager_Android
    WebRTCManager <|-- WebRTCManager_iOS
    WebRTCManager <|-- WebRTCManager_JsWasm

    WebRTCManager_Android --> AndroidWebRTCManager : delegates to
    WebRTCManager_iOS --> IosWebRTCManager : delegates to
    WebRTCManager_JsWasm --> KtorWebRTCClient : delegates to
```

**Pattern de délégation :**

```kotlin
// commonMain
expect class WebRTCManager {
    val state: StateFlow<CallState>
    suspend fun startCall()
    // ...
}

expect fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager

// androidMain
actual class WebRTCManager(
    private val delegate: AndroidWebRTCManager
) {
    actual val state: StateFlow<CallState> = delegate.state

    actual suspend fun startCall() = delegate.startCall()
    // ...
}

actual fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager {
    return WebRTCManager(
        AndroidWebRTCManager(roomId, userId, scope)
    )
}
```

---

### 3. PermissionManager

Gestion des permissions caméra/microphone.

```mermaid
classDiagram
    class PermissionManager {
        <<expect class>>
        +cameraGranted: StateFlow~Boolean~
        +microphoneGranted: StateFlow~Boolean~
        +allGranted: Boolean
        +requestPermissions()
    }

    class PermissionManager_Android {
        <<actual class>>
        Uses Accompanist Permissions API
        CAMERA + RECORD_AUDIO
    }

    class PermissionManager_iOS {
        <<actual class>>
        Uses AVFoundation
        AVMediaTypeVideo + AVMediaTypeAudio
    }

    class PermissionManager_JsWasm {
        <<actual class>>
        Browser handles via getUserMedia
        Always returns true
    }

    class PermissionManager_Jvm {
        <<actual class>>
        Desktop - no permissions needed
        Always returns true
    }

    PermissionManager <|-- PermissionManager_Android
    PermissionManager <|-- PermissionManager_iOS
    PermissionManager <|-- PermissionManager_JsWasm
    PermissionManager <|-- PermissionManager_Jvm
```

**Différences par plateforme :**

| Plateforme | API Utilisée | Comportement |
|------------|--------------|--------------|
| Android | Accompanist Permissions | Dialogue système, callback |
| iOS | AVCaptureDevice.requestAccess | Dialogue système, completion handler |
| JS/WASM | getUserMedia prompt | Géré automatiquement par le navigateur |
| Desktop | N/A | Toujours autorisé |

---

### 4. VideoRenderer

Composant Compose pour afficher la vidéo.

```mermaid
classDiagram
    class VideoRenderer {
        <<expect Composable>>
        +track: Any?
        +modifier: Modifier
        +mirror: Boolean
    }

    class VideoRenderer_Android {
        <<actual Composable>>
        Uses SurfaceViewRenderer
        AndroidView wrapper
        EGL context required
    }

    class VideoRenderer_iOS {
        <<actual Composable>>
        Uses RTCMTLVideoView
        UIKitView wrapper
        Metal rendering
    }

    class VideoRenderer_JS {
        <<actual Composable>>
        Uses HTMLVideoElement
        DOM manipulation
        CSS transform for mirror
    }

    class VideoRenderer_Jvm {
        <<actual Composable>>
        Placeholder Box
        "WebRTC not supported"
    }

    VideoRenderer <|-- VideoRenderer_Android
    VideoRenderer <|-- VideoRenderer_iOS
    VideoRenderer <|-- VideoRenderer_JS
    VideoRenderer <|-- VideoRenderer_Jvm
```

**Code simplifié :**

```kotlin
// commonMain
@Composable
expect fun VideoRenderer(
    track: Any?,
    modifier: Modifier = Modifier,
    mirror: Boolean = false
)

// androidMain
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    AndroidView(
        factory = { context ->
            SurfaceViewRenderer(context).apply {
                init(WebRtc.rootEglBase.eglBaseContext, null)
                setMirror(mirror)
            }
        },
        update = { view ->
            (track as? VideoTrack)?.addSink(view)
        },
        modifier = modifier
    )
}

// iosMain
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    UIKitView(
        factory = {
            RTCMTLVideoView().apply {
                contentMode = UIViewContentModeScaleAspectFit
            }
        },
        update = { view ->
            (track as? VideoTrack)?.addRenderer(view)
        },
        modifier = modifier
    )
}

// jsMain
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    // Crée un HTMLVideoElement dans le DOM
    // Attache la MediaStream au srcObject
}
```

---

## Règles du pattern Expect/Actual

### Ce qui peut être `expect/actual`

| Type | Supporté | Exemple |
|------|----------|---------|
| `class` | Oui | `expect class WebRTCManager` |
| `object` | Oui | `expect object WebRTCConfig` |
| `fun` | Oui | `expect fun createManager(): Manager` |
| `val/var` (top-level) | Oui | `expect val platform: String` |
| `interface` | Non | Utilisez une classe abstraite |
| `typealias` | Partiel | Limité |

### Contraintes

```mermaid
flowchart TB
    subgraph "Règles"
        R1[Même signature exacte]
        R2[Même visibilité]
        R3[Chaque target doit avoir un actual]
        R4[actual ne peut pas ajouter de membres publics]
    end

    subgraph "Erreurs communes"
        E1[Signature différente<br/>Compilation error]
        E2[actual manquant<br/>Compilation error]
        E3[Typo dans le nom<br/>Non reconnu comme actual]
    end

    R1 --> E1
    R3 --> E2
```

### Bonnes pratiques

1. **Gardez l'interface minimale** dans `expect`
2. **Déléguez** aux implémentations natives
3. **Utilisez des types communs** (`Any`, `StateFlow<T>`) pour les types natifs
4. **Factory functions** plutôt que constructeurs complexes

```kotlin
// Bonne pratique : Factory function
expect fun createWebRTCManager(
    roomId: String,
    userId: String,
    scope: CoroutineScope
): WebRTCManager

// Éviter : Constructeur avec paramètres platform-specific
expect class WebRTCManager(
    // Difficile à implémenter différemment par plateforme
)
```

---

## Hiérarchie des Source Sets

```mermaid
graph TB
    COMMON[commonMain]

    COMMON --> ANDROID[androidMain]
    COMMON --> NATIVE[nativeMain]
    COMMON --> JS_WASM[jsWasmMain]
    COMMON --> JVM[jvmMain]

    NATIVE --> IOS[iosMain]
    IOS --> IOS_X64[iosX64Main]
    IOS --> IOS_ARM[iosArm64Main]
    IOS --> IOS_SIM[iosSimulatorArm64Main]

    JS_WASM --> JS[jsMain]
    JS_WASM --> WASM[wasmJsMain]

    style COMMON fill:#e3f2fd
    style JS_WASM fill:#fff9c4,stroke:#f57f17
    style NATIVE fill:#f3e5f5
```

**Source set intermédiaire `jsWasmMain` :**

```kotlin
// build.gradle.kts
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

Permet de partager du code entre JS et WASM sans duplication.

---

## Exercice

Implémentez un `expect/actual` pour obtenir l'identifiant unique de l'utilisateur :

```kotlin
// commonMain
expect fun generateUserId(): String

// Implémenter pour :
// - Android : "android-" + timestamp
// - iOS : "ios-" + UUID
// - JS : "web-" + random
// - Desktop : "desktop-" + UUID
```

<details>
<summary>Solution</summary>

```kotlin
// androidMain
actual fun generateUserId(): String =
    "android-${System.currentTimeMillis()}"

// iosMain
actual fun generateUserId(): String =
    "ios-${NSUUID().UUIDString.take(8)}"

// jsMain ou jsWasmMain
actual fun generateUserId(): String =
    "web-${kotlin.random.Random.nextInt(10000, 99999)}"

// jvmMain
actual fun generateUserId(): String =
    "desktop-${java.util.UUID.randomUUID().toString().take(8)}"
```

</details>
