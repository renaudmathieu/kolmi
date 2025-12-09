# Schémas du Module iOS Client

## Architecture iOS

```mermaid
graph TB
    subgraph "Swift Layer"
        APP[iosApp<br/>Xcode Project]
        CONTENT[ContentView.swift]
        MAIN_VC[MainViewController]
    end

    subgraph "Compose Layer"
        COMPOSE_APP[App.kt]
        SCREEN[VideoCallScreen]
        CALL[CallScreen]
        RENDERER[VideoRenderer<br/>UIKitView]
    end

    subgraph "Business Layer (Kotlin)"
        WEBRTC_MGR[WebRTCManager<br/>actual class]
        IOS_MGR[IosWebRTCManager]
        SIGNAL[IosSignalingClient]
        PERM_MGR[PermissionManager]
    end

    subgraph "Platform Layer"
        WEBRTC[webrtc-kmp<br/>WebRTC Bindings]
        AV[AVFoundation<br/>Permissions]
        MTL[RTCMTLVideoView<br/>Metal Renderer]
    end

    subgraph "Network Layer (Ktor)"
        KTOR[HttpClient<br/>Darwin Engine]
        WS[WebSocketSession]
    end

    APP --> CONTENT
    CONTENT --> MAIN_VC
    MAIN_VC --> COMPOSE_APP
    COMPOSE_APP --> SCREEN
    SCREEN --> CALL
    CALL --> RENDERER

    WEBRTC_MGR --> IOS_MGR
    IOS_MGR --> SIGNAL
    IOS_MGR --> WEBRTC

    SIGNAL --> KTOR
    KTOR --> WS

    RENDERER --> MTL
    PERM_MGR --> AV
```

---

## Intégration CocoaPods

```mermaid
graph TB
    subgraph "Gradle Build"
        GRADLE[shared/build.gradle.kts]
        KMP[Kotlin Multiplatform]
        COCOAPODS_PLUGIN[CocoaPods Plugin]
        FRAMEWORK[shared.framework]
    end

    subgraph "CocoaPods"
        PODSPEC[shared.podspec<br/>Auto-generated]
        PODFILE[Podfile]
        WEBRTC_POD[WebRTC-SDK Pod]
    end

    subgraph "Xcode"
        XCWORKSPACE[iosApp.xcworkspace]
        TARGET[iosApp Target]
        EMBED[Embedded Frameworks]
    end

    GRADLE --> KMP
    KMP --> COCOAPODS_PLUGIN
    COCOAPODS_PLUGIN --> PODSPEC
    COCOAPODS_PLUGIN --> FRAMEWORK

    PODFILE --> PODSPEC
    PODFILE --> WEBRTC_POD

    XCWORKSPACE --> TARGET
    TARGET --> EMBED
    EMBED --> FRAMEWORK
    EMBED --> WEBRTC_POD
```

---

## Flow des permissions iOS

```mermaid
sequenceDiagram
    participant U as User
    participant A as App
    participant PM as PermissionManager
    participant AV as AVFoundation
    participant S as System

    A->>PM: rememberPermissionManager()
    PM->>AV: AVCaptureDevice.authorizationStatus(for: .video)

    alt Already authorized
        AV-->>PM: .authorized
        PM-->>A: cameraGranted = true
    else Not determined
        AV-->>PM: .notDetermined
        A->>PM: requestPermissions()
        PM->>AV: requestAccess(for: .video)
        AV->>S: Show permission dialog
        S->>U: "App would like to access the camera"

        alt User allows
            U->>S: Allow
            S->>AV: true
            AV-->>PM: granted = true
            PM-->>A: cameraGranted = true
        else User denies
            U->>S: Don't Allow
            S->>AV: false
            AV-->>PM: granted = false
            PM-->>A: cameraGranted = false
        end
    else Denied
        AV-->>PM: .denied
        PM-->>A: cameraGranted = false
        Note over A: Direct user to Settings
    end
```

---

## Pipeline vidéo iOS

```mermaid
flowchart LR
    subgraph "Capture"
        CAM[AVCaptureDevice]
        SESSION[AVCaptureSession]
        SRC[RTCCameraVideoCapturer]
    end

    subgraph "Processing"
        TRACK[RTCVideoTrack]
        ENCODER[H264 Encoder<br/>VideoToolbox]
    end

    subgraph "Network"
        PC[RTCPeerConnection]
        RTP[RTP Packets]
    end

    subgraph "Remote"
        DECODER[H264 Decoder<br/>VideoToolbox]
        REMOTE_TRACK[Remote RTCVideoTrack]
    end

    subgraph "Rendering"
        MTL_VIEW[RTCMTLVideoView]
        METAL[Metal API]
        GPU[GPU]
    end

    CAM --> SESSION
    SESSION --> SRC
    SRC --> TRACK
    TRACK --> ENCODER
    ENCODER --> PC
    PC --> RTP

    RTP --> DECODER
    DECODER --> REMOTE_TRACK

    TRACK --> MTL_VIEW
    REMOTE_TRACK --> MTL_VIEW
    MTL_VIEW --> METAL
    METAL --> GPU
```

---

## UIKitView dans Compose

```mermaid
sequenceDiagram
    participant C as Compose
    participant UK as UIKitView
    participant MTL as RTCMTLVideoView
    participant T as VideoTrack

    C->>UK: @Composable VideoRenderer()

    UK->>UK: factory { }
    UK->>MTL: RTCMTLVideoView()
    MTL->>MTL: Configure contentMode
    UK-->>C: Return UIView

    Note over C,T: Track available

    C->>UK: update { view }
    UK->>T: track.addRenderer(view)
    T-->>MTL: Video frames via Metal

    Note over C,T: Cleanup

    C->>UK: onRelease { view }
    UK->>T: track.removeRenderer(view)
```

---

## Diagramme de classes : iOS Implementation

```mermaid
classDiagram
    class WebRTCManager {
        <<actual class>>
        -delegate: IosWebRTCManager
        +state: StateFlow~CallState~
        +localVideoTrack: StateFlow~Any?~
        +remoteVideoTracks: StateFlow~Map~
        +events: SharedFlow~CallEvent~
        +startCall()
        +toggleAudio(enable)
        +toggleVideo(enable)
        +disconnect()
    }

    class IosWebRTCManager {
        -signalingClient: IosSignalingClient
        -peerConnections: Map~String, PeerConnection~
        -pendingIceCandidates: Map~String, List~
        -_state: MutableStateFlow~CallState~
        -_localVideoTrack: MutableStateFlow~VideoTrack?~
        -_remoteVideoTracks: MutableStateFlow~Map~

        +startCall()
        -setupLocalMedia()
        -createPeerConnection(userId)
        -handleSignalingEvent(event)
    }

    class IosSignalingClient {
        -httpClient: HttpClient (Darwin)
        -session: WebSocketSession?
        -_events: MutableSharedFlow~SignalingEvent~

        +connect(scope)
        +sendOffer(targetUserId, sdp)
        +sendAnswer(targetUserId, sdp)
        +sendIceCandidate(...)
        +disconnect()
    }

    class PermissionManager {
        <<actual class>>
        -_cameraGranted: MutableStateFlow~Boolean~
        -_microphoneGranted: MutableStateFlow~Boolean~
        +cameraGranted: StateFlow~Boolean~
        +microphoneGranted: StateFlow~Boolean~
        +allGranted: Boolean
        +requestPermissions()
    }

    WebRTCManager --> IosWebRTCManager : delegates
    IosWebRTCManager --> IosSignalingClient : uses
```

---

## Configuration Info.plist

```mermaid
graph TB
    subgraph "Info.plist"
        CAMERA[NSCameraUsageDescription<br/>"Camera access for video calls"]
        MIC[NSMicrophoneUsageDescription<br/>"Microphone access for audio"]
        BG[UIBackgroundModes<br/>audio, voip]
    end

    subgraph "Entitlements"
        VOIP[com.apple.developer.pushkit.voip]
        BG_TASK[com.apple.background-task-assertion]
    end

    subgraph "Capabilities"
        PUSH[Push Notifications]
        BACKGROUND[Background Modes]
    end

    CAMERA --> PUSH
    MIC --> PUSH
    BG --> BACKGROUND
    VOIP --> PUSH
    BG_TASK --> BACKGROUND
```

---

## Comparaison Android vs iOS

```mermaid
graph TB
    subgraph "Android"
        A_PERM[Accompanist Permissions]
        A_RENDER[SurfaceViewRenderer]
        A_EGL[EGL Context]
        A_HTTP[Ktor + OkHttp]
        A_HOST[10.0.2.2 for emulator]
    end

    subgraph "iOS"
        I_PERM[AVFoundation]
        I_RENDER[RTCMTLVideoView]
        I_METAL[Metal API]
        I_HTTP[Ktor + Darwin]
        I_HOST[localhost]
    end

    subgraph "Shared (commonMain)"
        S_STATE[CallState]
        S_EVENT[SignalingEvent]
        S_WEBRTC[WebRTCManager expect]
        S_UI[Compose UI]
    end

    A_PERM --> S_STATE
    I_PERM --> S_STATE
    A_RENDER --> S_UI
    I_RENDER --> S_UI
    A_HTTP --> S_EVENT
    I_HTTP --> S_EVENT
```

---

## Gestion des erreurs iOS

```mermaid
flowchart TB
    subgraph "Permission Errors"
        E1[.denied<br/>User denied permission]
        E2[.restricted<br/>Device restriction]
    end

    subgraph "Camera Errors"
        E3[No camera available<br/>Simulator without video]
        E4[Camera in use<br/>By another app]
    end

    subgraph "Network Errors"
        E5[WebSocket failed]
        E6[ICE connection failed]
    end

    subgraph "Handling"
        H1[Show Settings link]
        H2[Show error message]
        H3[Use test video]
        H4[Retry connection]
    end

    E1 --> H1
    E2 --> H2
    E3 --> H3
    E4 --> H2
    E5 --> H4
    E6 --> H4
```

---

## Build et déploiement iOS

```mermaid
flowchart TB
    subgraph "Development"
        GRADLE_BUILD[./gradlew :shared:build]
        POD_INSTALL[pod install]
        XCODE_BUILD[Xcode Build]
        SIM[Run on Simulator]
    end

    subgraph "Testing"
        DEVICE[Run on Device]
        TESTFLIGHT[TestFlight]
    end

    subgraph "Production"
        ARCHIVE[Xcode Archive]
        APPSTORE[App Store Connect]
        RELEASE[App Store]
    end

    GRADLE_BUILD --> POD_INSTALL
    POD_INSTALL --> XCODE_BUILD
    XCODE_BUILD --> SIM
    XCODE_BUILD --> DEVICE

    DEVICE --> TESTFLIGHT
    TESTFLIGHT --> ARCHIVE
    ARCHIVE --> APPSTORE
    APPSTORE --> RELEASE
```
