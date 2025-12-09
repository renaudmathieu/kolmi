# Architecture Globale du Projet Kolmi

## Vue d'ensemble du système

```mermaid
graph TB
    subgraph "Clients Multiplateforme"
        WEB_JS[Web JS<br/>Kotlin/JS + Compose]
        WEB_WASM[Web WASM<br/>Kotlin/WASM + Compose]
        ANDROID[Android<br/>Kotlin/JVM + Compose]
        IOS[iOS<br/>Kotlin/Native + Compose]
        DESKTOP[Desktop JVM<br/>Kotlin/JVM + Compose]
    end

    subgraph "Backend"
        SERVER[Signaling Server<br/>Ktor + Netty]
        ROOM[RoomManager<br/>ConcurrentHashMap]
    end

    subgraph "Infrastructure Externe"
        STUN[STUN Servers<br/>Google]
        TURN[TURN Server<br/>Optionnel]
    end

    WEB_JS <-->|WebSocket<br/>ws://host:8080/signaling/{room}| SERVER
    WEB_WASM <-->|WebSocket| SERVER
    ANDROID <-->|WebSocket| SERVER
    IOS <-->|WebSocket| SERVER
    DESKTOP <-->|Non supporté| SERVER

    SERVER --> ROOM

    WEB_JS <-.->|WebRTC P2P<br/>Audio/Video| ANDROID
    WEB_JS <-.->|WebRTC P2P| IOS
    ANDROID <-.->|WebRTC P2P| IOS

    WEB_JS -.->|ICE Discovery| STUN
    ANDROID -.->|ICE Discovery| STUN
    IOS -.->|ICE Discovery| STUN

    WEB_JS -.->|Fallback Relay| TURN
    ANDROID -.->|Fallback Relay| TURN
    IOS -.->|Fallback Relay| TURN

    style DESKTOP fill:#ffcdd2
    style WEB_WASM fill:#fff9c4
```

---

## Architecture des modules Kotlin

```mermaid
graph TB
    subgraph "Module server/"
        SERVER_APP[Application.kt]
        SERVER_SIG[signaling/<br/>Routes + RoomManager]
        SERVER_PLUGINS[plugins/<br/>WebSocket, CORS, HTTP]
    end

    subgraph "Module shared/"
        SHARED_COMMON[commonMain/<br/>WebRTCManager expect<br/>CallState sealed class]
        SHARED_ANDROID[androidMain/<br/>AndroidWebRTCManager]
        SHARED_IOS[iosMain/<br/>IosWebRTCManager]
        SHARED_JSWASM[jsWasmMain/<br/>KtorWebRTCClient]
        SHARED_JVM[jvmMain/<br/>Stub]
    end

    subgraph "Module composeApp/"
        COMPOSE_COMMON[commonMain/<br/>UI Screens<br/>VideoRenderer expect]
        COMPOSE_ANDROID[androidMain/<br/>SurfaceViewRenderer]
        COMPOSE_IOS[iosMain/<br/>RTCMTLVideoView]
        COMPOSE_JS[jsMain/<br/>HTMLVideoElement]
        COMPOSE_JVM[jvmMain/<br/>Placeholder]
    end

    subgraph "Module iosApp/"
        IOS_SWIFT[Swift Wrapper<br/>UIKit + SwiftUI]
    end

    SERVER_APP --> SERVER_SIG
    SERVER_APP --> SERVER_PLUGINS

    SHARED_COMMON --> SHARED_ANDROID
    SHARED_COMMON --> SHARED_IOS
    SHARED_COMMON --> SHARED_JSWASM
    SHARED_COMMON --> SHARED_JVM

    COMPOSE_COMMON --> COMPOSE_ANDROID
    COMPOSE_COMMON --> COMPOSE_IOS
    COMPOSE_COMMON --> COMPOSE_JS
    COMPOSE_COMMON --> COMPOSE_JVM

    SHARED_ANDROID --> COMPOSE_ANDROID
    SHARED_IOS --> COMPOSE_IOS
    SHARED_JSWASM --> COMPOSE_JS

    COMPOSE_IOS --> IOS_SWIFT
```

---

## Flux de données

```mermaid
flowchart LR
    subgraph "UI Layer"
        SCREEN[VideoCallScreen]
        JOIN[JoinScreen]
        CALL[CallScreen]
        PERM[PermissionScreen]
    end

    subgraph "State Management"
        CALL_STATE[CallState<br/>StateFlow]
        PERM_STATE[PermissionManager<br/>StateFlow]
    end

    subgraph "Business Layer"
        WEBRTC[WebRTCManager]
        SIGNAL[SignalingClient]
    end

    subgraph "Platform Layer"
        MEDIA[getUserMedia<br/>Camera + Micro]
        PC[PeerConnection]
        WS[WebSocket]
    end

    subgraph "External"
        SERVER[Signaling Server]
        PEER[Remote Peer]
    end

    SCREEN --> JOIN
    SCREEN --> CALL
    SCREEN --> PERM

    JOIN -->|roomId, userId| WEBRTC
    CALL -->|toggleAudio/Video| WEBRTC
    PERM -->|requestPermissions| PERM_STATE

    WEBRTC --> CALL_STATE
    WEBRTC --> SIGNAL
    WEBRTC --> MEDIA
    WEBRTC --> PC

    SIGNAL --> WS
    WS <--> SERVER

    PC <-.->|Media P2P| PEER

    CALL_STATE -->|observe| SCREEN
    PERM_STATE -->|observe| SCREEN
```

---

## Composants par plateforme

| Composant | Android | iOS | JS | WASM | Desktop |
|-----------|---------|-----|-----|------|---------|
| **HTTP Client** | Ktor + OkHttp | Ktor + Darwin | Ktor + Fetch | Ktor + Fetch | Ktor + CIO |
| **WebRTC Lib** | webrtc-kmp | webrtc-kmp | ktor-webrtc | ktor-webrtc | N/A |
| **Video Renderer** | SurfaceViewRenderer | RTCMTLVideoView | HTMLVideoElement | Canvas | Placeholder |
| **Permissions** | Accompanist | AVFoundation | Browser API | Browser API | N/A |

---

## Ports et protocoles

```mermaid
flowchart TB
    subgraph "Signaling"
        WS_PORT[WebSocket<br/>Port 8080<br/>ws://host:8080/signaling/{room}]
    end

    subgraph "Media Discovery"
        STUN_PORT[STUN<br/>Port 19302<br/>stun:stun.l.google.com:19302]
    end

    subgraph "Media Transport"
        UDP_PORT[SRTP over UDP<br/>Ports dynamiques<br/>49152-65535]
    end

    subgraph "Fallback"
        TURN_PORT[TURN<br/>Port 3478 ou 443<br/>turn:server:3478]
    end

    CLIENT[Client] --> WS_PORT
    CLIENT --> STUN_PORT
    CLIENT <--> UDP_PORT
    CLIENT --> TURN_PORT
```

---

## Déploiement

```mermaid
graph TB
    subgraph "Development"
        DEV_SERVER[./gradlew :server:run<br/>localhost:8080]
        DEV_WEB[./gradlew :composeApp:jsBrowserRun<br/>localhost:8081]
        DEV_ANDROID[./gradlew :composeApp:installDebug]
        DEV_IOS[Xcode Run]
    end

    subgraph "Production"
        PROD_SERVER[Docker Container<br/>Ktor Server]
        PROD_WEB[Static Files<br/>CDN / Nginx]
        PROD_ANDROID[Google Play Store]
        PROD_IOS[App Store]
    end

    DEV_SERVER -->|docker build| PROD_SERVER
    DEV_WEB -->|gradle build| PROD_WEB
    DEV_ANDROID -->|release build| PROD_ANDROID
    DEV_IOS -->|archive| PROD_IOS
```

---

## Légende

| Symbole | Signification |
|---------|---------------|
| `-->` | Dépendance / Appel synchrone |
| `<-->` | Communication bidirectionnelle |
| `-.->` | Communication P2P / Asynchrone |
| Rectangle | Composant / Module |
| Losange | Point de décision |
| Cylindre | Stockage de données |
