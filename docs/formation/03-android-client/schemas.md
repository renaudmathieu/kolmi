# Schémas du Module Android Client

## Architecture Android

```mermaid
graph TB
    subgraph "UI Layer (Compose)"
        ACTIVITY[MainActivity]
        SCREEN[VideoCallScreen]
        JOIN[JoinScreen]
        CALL[CallScreen]
        PERM[PermissionScreen]
        RENDERER[VideoRenderer<br/>AndroidView]
    end

    subgraph "Business Layer"
        WEBRTC_MGR[WebRTCManager<br/>actual class]
        ANDROID_MGR[AndroidWebRTCManager]
        SIGNAL[AndroidSignalingClient]
        PERM_MGR[PermissionManager]
    end

    subgraph "Platform Layer (webrtc-kmp)"
        WEBRTC[WebRtc<br/>getUserMedia<br/>createPeerConnection]
        EGL[rootEglBase<br/>EGL Context]
        SURFACE[SurfaceViewRenderer]
    end

    subgraph "Network Layer (Ktor)"
        KTOR[HttpClient<br/>OkHttp Engine]
        WS[WebSocketSession]
    end

    ACTIVITY --> SCREEN
    SCREEN --> JOIN
    SCREEN --> CALL
    SCREEN --> PERM
    CALL --> RENDERER

    WEBRTC_MGR --> ANDROID_MGR
    ANDROID_MGR --> SIGNAL
    ANDROID_MGR --> WEBRTC

    SIGNAL --> KTOR
    KTOR --> WS

    WEBRTC --> EGL
    RENDERER --> SURFACE
    SURFACE --> EGL

    PERM --> PERM_MGR
```

---

## Cycle de vie AndroidWebRTCManager

```mermaid
stateDiagram-v2
    [*] --> Created: new AndroidWebRTCManager()

    Created --> RequestingCamera: startCall()

    RequestingCamera --> CameraReady: getUserMedia() success
    RequestingCamera --> Error: Permission denied

    CameraReady --> Connecting: signalingClient.connect()

    Connecting --> Connected: First peer joins
    Connecting --> Error: WebSocket error

    Connected --> Connected: More peers join/leave
    Connected --> Idle: disconnect()

    Error --> Idle: Reset

    Idle --> [*]
```

---

## Flow des permissions Android

```mermaid
sequenceDiagram
    participant U as User
    participant A as App
    participant PM as PermissionManager
    participant S as System

    A->>PM: rememberPermissionManager()
    PM->>S: Check current permissions

    alt Permissions already granted
        S-->>PM: Granted
        PM-->>A: allGranted = true
        A->>A: Show VideoCallScreen
    else Permissions not granted
        S-->>PM: Not granted
        PM-->>A: allGranted = false
        A->>A: Show PermissionScreen
        U->>A: Click "Request Permissions"
        A->>PM: requestPermissions()
        PM->>S: Request CAMERA + RECORD_AUDIO
        S->>U: Show system dialog

        alt User accepts
            U->>S: Allow
            S-->>PM: Granted
            PM-->>A: Update StateFlow
            A->>A: Navigate to VideoCallScreen
        else User denies
            U->>S: Deny
            S-->>PM: Denied
            PM-->>A: Update StateFlow
            A->>A: Show error message
        end
    end
```

---

## Pipeline vidéo Android

```mermaid
flowchart LR
    subgraph "Capture"
        CAM[Camera2 API]
        CAPTURER[CameraCapturer]
        SRC[VideoSource]
    end

    subgraph "Processing"
        TRACK[VideoTrack]
        ENCODER[H264/VP8<br/>Encoder]
    end

    subgraph "Network"
        PC[PeerConnection]
        RTP[RTP Packets]
    end

    subgraph "Remote"
        DECODER[Decoder]
        REMOTE_TRACK[Remote VideoTrack]
    end

    subgraph "Rendering"
        EGL[EGL Context]
        SINK[VideoSink]
        SURFACE[SurfaceViewRenderer]
        GL[OpenGL ES]
    end

    CAM --> CAPTURER
    CAPTURER --> SRC
    SRC --> TRACK
    TRACK --> ENCODER
    ENCODER --> PC
    PC --> RTP

    RTP --> DECODER
    DECODER --> REMOTE_TRACK

    TRACK --> SINK
    REMOTE_TRACK --> SINK
    SINK --> SURFACE
    SURFACE --> EGL
    EGL --> GL
```

---

## Configuration SurfaceViewRenderer

```mermaid
flowchart TB
    subgraph "Initialization"
        CREATE[SurfaceViewRenderer(context)]
        INIT[init(eglContext, null)]
        SCALE[setScalingType(SCALE_ASPECT_FIT)]
        MIRROR[setMirror(true/false)]
        HW[setEnableHardwareScaler(true)]
    end

    subgraph "Usage"
        ADD_SINK[videoTrack.addSink(renderer)]
        RENDER[Rendering active]
    end

    subgraph "Cleanup"
        REMOVE_SINK[videoTrack.removeSink(renderer)]
        RELEASE[renderer.release()]
    end

    CREATE --> INIT
    INIT --> SCALE
    SCALE --> MIRROR
    MIRROR --> HW
    HW --> ADD_SINK
    ADD_SINK --> RENDER
    RENDER --> REMOVE_SINK
    REMOVE_SINK --> RELEASE
```

---

## Diagramme de classes : Android Implementation

```mermaid
classDiagram
    class WebRTCManager {
        <<actual class>>
        -delegate: AndroidWebRTCManager
        +state: StateFlow~CallState~
        +localVideoTrack: StateFlow~Any?~
        +remoteVideoTracks: StateFlow~Map~
        +events: SharedFlow~CallEvent~
        +startCall()
        +toggleAudio(enable)
        +toggleVideo(enable)
        +disconnect()
    }

    class AndroidWebRTCManager {
        -signalingClient: AndroidSignalingClient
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

    class AndroidSignalingClient {
        -httpClient: HttpClient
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
        -cameraPermission: PermissionState
        -micPermission: PermissionState
        +cameraGranted: StateFlow~Boolean~
        +microphoneGranted: StateFlow~Boolean~
        +allGranted: Boolean
        +requestPermissions()
    }

    WebRTCManager --> AndroidWebRTCManager : delegates
    AndroidWebRTCManager --> AndroidSignalingClient : uses
    AndroidWebRTCManager --> PeerConnection : manages
```

---

## Gestion du réseau émulateur

```mermaid
graph TB
    subgraph "Host Machine"
        SERVER[Signaling Server<br/>localhost:8080]
    end

    subgraph "Android Emulator"
        APP[Kolmi App]
        CONFIG[WebRTCConfig<br/>serverHost = 10.0.2.2]
    end

    subgraph "Virtual Network"
        GATEWAY[10.0.2.2<br/>Host Loopback]
        DNS[10.0.2.3<br/>DNS Server]
    end

    APP --> CONFIG
    CONFIG --> GATEWAY
    GATEWAY --> SERVER

    style GATEWAY fill:#fff9c4
```

| IP Émulateur | Destination |
|--------------|-------------|
| 10.0.2.1 | Router/gateway |
| 10.0.2.2 | Host loopback (localhost) |
| 10.0.2.3 | DNS server |
| 10.0.2.15 | Emulator's own IP |

---

## AndroidView pour SurfaceViewRenderer

```mermaid
sequenceDiagram
    participant C as Compose
    participant AV as AndroidView
    participant SVR as SurfaceViewRenderer
    participant T as VideoTrack

    C->>AV: @Composable VideoRenderer()

    AV->>AV: factory { context ->
    AV->>SVR: SurfaceViewRenderer(context)
    SVR->>SVR: init(eglContext, null)
    SVR->>SVR: setScalingType()
    SVR->>SVR: setMirror()
    AV-->>C: Return view

    Note over C,T: Track updates

    C->>AV: update { view ->
    AV->>T: track.addSink(view)
    T-->>SVR: Video frames

    Note over C,T: Cleanup

    C->>AV: onRelease { view ->
    AV->>T: track.removeSink(view)
    AV->>SVR: view.release()
```

---

## Gestion des erreurs Android

```mermaid
flowchart TB
    subgraph "Erreurs Runtime"
        E1[SecurityException<br/>Permission non accordée]
        E2[Camera2 Error<br/>Caméra non disponible]
        E3[Network Error<br/>WebSocket failed]
    end

    subgraph "Erreurs WebRTC"
        E4[ICE Failed<br/>Connectivité impossible]
        E5[Codec Error<br/>Encodeur non supporté]
    end

    subgraph "Handling"
        H1[Show permission dialog]
        H2[Show error + retry button]
        H3[Reconnection automatique]
        H4[Fallback TURN server]
        H5[Fallback software codec]
    end

    E1 --> H1
    E2 --> H2
    E3 --> H3
    E4 --> H4
    E5 --> H5
```

---

## Threading Model

```mermaid
flowchart TB
    subgraph "Main Thread (UI)"
        COMPOSE[Compose UI]
        STATE_COLLECT[StateFlow.collect]
    end

    subgraph "IO Dispatcher"
        WS[WebSocket Connection]
        MSG_PARSE[Message Parsing]
    end

    subgraph "WebRTC Thread (Internal)"
        CAPTURE[Camera Capture]
        ENCODE[Encoding]
        DECODE[Decoding]
        RENDER[Rendering]
    end

    subgraph "Coroutine Scope"
        EVENTS[Event Processing]
        PC_MGMT[PeerConnection Management]
    end

    COMPOSE --> STATE_COLLECT
    WS --> MSG_PARSE
    MSG_PARSE --> EVENTS
    EVENTS --> PC_MGMT
    PC_MGMT --> CAPTURE
    CAPTURE --> ENCODE
    ENCODE --> DECODE
    DECODE --> RENDER
    RENDER --> COMPOSE
```
