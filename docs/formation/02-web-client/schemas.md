# Schémas du Module Web Client

## Architecture du client web

```mermaid
graph TB
    subgraph "UI Layer (Compose)"
        SCREEN[VideoCallScreen]
        JOIN[JoinScreen]
        CALL[CallScreen]
        RENDERER[VideoRenderer]
    end

    subgraph "Business Layer"
        WEBRTC[KtorWebRTCClient]
        SIGNAL[KtorSignalingClient]
        STATE[CallState<br/>StateFlow]
    end

    subgraph "Platform Layer (Ktor/Browser APIs)"
        KTOR_WS[Ktor WebSocket]
        KTOR_WEBRTC[Ktor WebRTC Client]
        DOM[HTMLVideoElement]
    end

    subgraph "External"
        SERVER[Signaling Server]
        PEER[Remote Peer]
    end

    SCREEN --> JOIN
    SCREEN --> CALL
    CALL --> RENDERER

    JOIN -->|roomId, userId| WEBRTC
    WEBRTC --> STATE
    WEBRTC --> SIGNAL
    WEBRTC --> KTOR_WEBRTC

    SIGNAL --> KTOR_WS
    KTOR_WS <--> SERVER

    KTOR_WEBRTC <-.->|P2P| PEER
    RENDERER --> DOM

    STATE -->|observe| SCREEN
```

---

## Diagramme de classes : KtorWebRTCClient

```mermaid
classDiagram
    class KtorWebRTCClient {
        -webRtcClient: WebRtcClient
        -signalingClient: KtorSignalingClient
        -peerConnections: Map~String, WebRtcPeerConnection~
        -pendingIceCandidates: Map~String, List~IceCandidate~~
        -_state: MutableStateFlow~CallState~
        -_localVideoTrack: MutableStateFlow~Track?~
        -_localAudioTrack: MutableStateFlow~Track?~
        -_remoteVideoTracks: MutableStateFlow~Map~

        +state: StateFlow~CallState~
        +localVideoTrack: StateFlow~Track?~
        +remoteVideoTracks: StateFlow~Map~

        +startCall()
        +toggleAudio(enable: Boolean)
        +toggleVideo(enable: Boolean)
        +disconnect()
        -createPeerConnection(userId: String)
        -handleSignalingEvent(event: SignalingEvent)
    }

    class KtorSignalingClient {
        -httpClient: HttpClient
        -webSocketSession: WebSocketSession?
        -_events: MutableSharedFlow~SignalingEvent~
        +events: SharedFlow~SignalingEvent~

        +connect(scope: CoroutineScope)
        +sendOffer(targetUserId, sdp)
        +sendAnswer(targetUserId, sdp)
        +sendIceCandidate(targetUserId, candidate, sdpMid, sdpMLineIndex)
        +disconnect()
    }

    class SignalingEvent {
        <<sealed>>
    }

    class CallState {
        <<sealed>>
        Idle
        RequestingCamera
        CameraReady
        Connecting
        Connected
        Error
    }

    KtorWebRTCClient --> KtorSignalingClient
    KtorWebRTCClient --> CallState
    KtorSignalingClient --> SignalingEvent
```

---

## Machine à états : CallState

```mermaid
stateDiagram-v2
    [*] --> Idle

    Idle --> RequestingCamera: startCall()

    RequestingCamera --> CameraReady: getUserMedia() OK
    RequestingCamera --> Error: Permission denied

    CameraReady --> Connecting: WebSocket connected<br/>Waiting for peer

    Connecting --> Connected: PeerConnection connected
    Connecting --> Error: Connection failed

    Connected --> Idle: disconnect()
    Connected --> Connecting: Peer disconnected

    Error --> Idle: Reset
```

---

## Séquence : Établissement d'un appel web

```mermaid
sequenceDiagram
    participant U as User
    participant UI as VideoCallScreen
    participant WC as KtorWebRTCClient
    participant SC as KtorSignalingClient
    participant S as Server
    participant P as Remote Peer

    U->>UI: Click "Join Room"
    UI->>WC: startCall()
    WC->>WC: state = RequestingCamera

    WC->>WC: webRtcClient.getUserMedia()
    Note over WC: Browser shows permission popup
    WC->>WC: localVideoTrack = media.videoTrack
    WC->>WC: state = CameraReady
    UI->>UI: Show local video preview

    WC->>SC: connect(scope)
    SC->>S: WebSocket connect
    SC->>S: {"type": "join", "userId": "web-123"}
    S->>SC: {"type": "user-joined", "existingUsers": ["android-456"]}

    WC->>WC: state = Connecting

    Note over WC,P: Create PeerConnection for each existing user

    WC->>WC: createPeerConnection("android-456")
    WC->>WC: pc.addTrack(localAudio)
    WC->>WC: pc.addTrack(localVideo)
    WC->>WC: offer = pc.createOffer()
    WC->>WC: pc.setLocalDescription(offer)

    WC->>SC: sendOffer("android-456", offer.sdp)
    SC->>S: {"type": "offer", ...}
    S->>P: Forward offer

    P->>S: {"type": "answer", ...}
    S->>SC: Forward answer
    SC->>WC: SignalingEvent.AnswerReceived

    WC->>WC: pc.setRemoteDescription(answer)

    par ICE Exchange
        WC->>SC: sendIceCandidate(...)
        SC->>S: Forward
        S->>P: Forward
    and
        P->>S: ICE candidate
        S->>SC: Forward
        SC->>WC: SignalingEvent.IceCandidateReceived
        WC->>WC: pc.addIceCandidate()
    end

    WC->>WC: onConnectionStateChange: connected
    WC->>WC: state = Connected

    WC->>WC: pc.trackEvents → Add video track
    WC->>WC: remoteVideoTracks["android-456"] = track

    UI->>UI: Show remote video
```

---

## Flux des tracks vidéo

```mermaid
flowchart TB
    subgraph "Local Video Flow"
        CAM[Camera]
        GUM[getUserMedia]
        LOCAL_TRACK[Local VideoTrack]
        ADD_TRACK[pc.addTrack]
        ENCODER[Encoder<br/>VP8/H264]
    end

    subgraph "Network"
        RTP[RTP Packets<br/>UDP/SRTP]
    end

    subgraph "Remote Video Flow"
        DECODER[Decoder]
        REMOTE_TRACK[Remote VideoTrack]
        TRACK_EVENT[trackEvents.collect]
        STATE_FLOW[remoteVideoTracks<br/>StateFlow]
    end

    subgraph "Rendering"
        COMPOSE[VideoRenderer<br/>Composable]
        DOM[HTMLVideoElement]
        MEDIA_STREAM[MediaStream]
    end

    CAM --> GUM
    GUM --> LOCAL_TRACK
    LOCAL_TRACK --> ADD_TRACK
    ADD_TRACK --> ENCODER
    ENCODER --> RTP

    RTP --> DECODER
    DECODER --> REMOTE_TRACK
    REMOTE_TRACK --> TRACK_EVENT
    TRACK_EVENT --> STATE_FLOW

    STATE_FLOW --> COMPOSE
    COMPOSE --> DOM
    LOCAL_TRACK --> MEDIA_STREAM
    REMOTE_TRACK --> MEDIA_STREAM
    MEDIA_STREAM --> DOM
```

---

## Rendu vidéo DOM

```mermaid
flowchart TB
    subgraph "Compose Layer"
        VR[VideoRenderer<br/>@Composable]
        DE[DisposableEffect]
    end

    subgraph "DOM Layer"
        CREATE[document.createElement<br/>"video"]
        CONFIG[Configure:<br/>autoplay, playsInline]
        MIRROR[CSS transform<br/>scaleX-1]
        MS[new MediaStream]
        ADD[mediaStream.addTrack]
        SRC[video.srcObject = stream]
        APPEND[body.appendChild]
    end

    subgraph "Cleanup"
        DISPOSE[onDispose]
        REMOVE[video.remove]
    end

    VR --> DE
    DE --> CREATE
    CREATE --> CONFIG
    CONFIG --> MIRROR
    MIRROR --> MS
    MS --> ADD
    ADD --> SRC
    SRC --> APPEND

    DE --> DISPOSE
    DISPOSE --> REMOVE
```

---

## Gestion des erreurs

```mermaid
flowchart TB
    subgraph "getUserMedia Errors"
        NOT_ALLOWED[NotAllowedError<br/>Permission denied]
        NOT_FOUND[NotFoundError<br/>No camera found]
        NOT_READABLE[NotReadableError<br/>Device in use]
    end

    subgraph "WebSocket Errors"
        WS_FAIL[Connection failed]
        WS_CLOSE[Unexpected close]
    end

    subgraph "WebRTC Errors"
        ICE_FAIL[ICE connection failed]
        PEER_CLOSE[Peer disconnected]
    end

    subgraph "Handling"
        ERR_STATE[CallState.Error<br/>message]
        UI_MSG[Show error message]
        RETRY[Allow retry]
    end

    NOT_ALLOWED --> ERR_STATE
    NOT_FOUND --> ERR_STATE
    NOT_READABLE --> ERR_STATE

    WS_FAIL --> ERR_STATE
    WS_CLOSE --> ERR_STATE

    ICE_FAIL --> ERR_STATE
    PEER_CLOSE -->|Remove peer| UI_MSG

    ERR_STATE --> UI_MSG
    UI_MSG --> RETRY
```

---

## Source Sets Hierarchy

```mermaid
graph TB
    subgraph "shared module"
        S_COMMON[commonMain<br/>WebRTCManager expect<br/>CallState]
        S_JSWASM[jsWasmMain<br/>KtorWebRTCClient<br/>KtorSignalingClient]
        S_JS[jsMain]
        S_WASM[wasmJsMain]
    end

    subgraph "composeApp module"
        C_COMMON[commonMain<br/>UI Screens<br/>VideoRenderer expect]
        C_JSWASM[jsWasmMain<br/>PermissionManager<br/>VideoCallScreen platform]
        C_JS[jsMain<br/>VideoRenderer.js<br/>main.kt]
        C_WASM[wasmJsMain<br/>VideoRenderer.wasm<br/>main.kt]
    end

    S_COMMON --> S_JSWASM
    S_JSWASM --> S_JS
    S_JSWASM --> S_WASM

    C_COMMON --> C_JSWASM
    C_JSWASM --> C_JS
    C_JSWASM --> C_WASM

    S_JSWASM -.-> C_JSWASM

    style S_JSWASM fill:#fff9c4
    style C_JSWASM fill:#fff9c4
```

---

## Configuration Ktor WebRTC

```mermaid
classDiagram
    class WebRtcClient {
        +getUserMedia(audio, video): UserMedia
        +createPeerConnection(config): WebRtcPeerConnection
    }

    class WebRtcConfiguration {
        +iceServers: List~WebRtcIceServer~
    }

    class WebRtcIceServer {
        +urls: String
        +username: String?
        +credential: String?
    }

    class WebRtcPeerConnection {
        +localDescription: SessionDescription?
        +remoteDescription: SessionDescription?
        +iceCandidates: Flow~IceCandidate~
        +trackEvents: Flow~TrackEvent~

        +addTrack(track)
        +createOffer(): SessionDescription
        +createAnswer(): SessionDescription
        +setLocalDescription(sdp)
        +setRemoteDescription(sdp)
        +addIceCandidate(candidate)
        +close()
    }

    class UserMedia {
        +audioTrack: Track?
        +videoTrack: Track?
    }

    WebRtcClient --> WebRtcConfiguration
    WebRtcConfiguration --> WebRtcIceServer
    WebRtcClient --> WebRtcPeerConnection
    WebRtcClient --> UserMedia
```

---

## Buffering des ICE Candidates

```mermaid
sequenceDiagram
    participant SC as SignalingClient
    participant WC as WebRTCClient
    participant PC as PeerConnection

    Note over SC,PC: ICE arrive AVANT PeerConnection créé

    SC->>WC: ICE Candidate pour "user-X"
    WC->>WC: peerConnections["user-X"] existe?
    alt PeerConnection n'existe pas
        WC->>WC: pendingIceCandidates["user-X"].add(candidate)
    else PeerConnection existe
        WC->>PC: addIceCandidate(candidate)
    end

    Note over SC,PC: Plus tard, PeerConnection créé

    WC->>WC: createPeerConnection("user-X")
    WC->>WC: Flush pending candidates
    loop Pour chaque candidate en attente
        WC->>PC: addIceCandidate(candidate)
    end
    WC->>WC: pendingIceCandidates["user-X"].clear()
```
