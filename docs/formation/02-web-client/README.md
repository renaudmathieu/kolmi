# Module 2 : Client Web (JavaScript/WASM)

**Durée estimée** : 4h
**Objectif** : Implémenter un client WebRTC pour navigateur avec Kotlin/JS et Compose for Web

---

## Objectifs pédagogiques

A la fin de ce module, vous serez capable de :

1. Utiliser Ktor WebRTC Client pour les connexions peer-to-peer
2. Implémenter un client de signalisation WebSocket en Kotlin/JS
3. Gérer l'état d'appel avec StateFlow
4. Rendre la vidéo dans le DOM avec HTMLVideoElement
5. Comprendre le source set intermédiaire `jsWasmMain`

---

## Prérequis

- Module 1 terminé (serveur de signalisation fonctionnel)
- Notions de Compose Multiplatform
- Compréhension des concepts WebRTC (Module 0)

---

## Architecture du module

```
composeApp/src/
├── commonMain/
│   └── kotlin/.../
│       ├── ui/
│       │   ├── screens/
│       │   │   ├── VideoCallScreen.kt    # Orchestrateur
│       │   │   ├── JoinScreen.kt         # Formulaire room
│       │   │   ├── CallScreen.kt         # UI d'appel
│       │   │   └── PermissionScreen.kt   # Demande permissions
│       │   └── video/
│       │       └── VideoRenderer.kt      # expect
│       └── permissions/
│           └── PermissionManager.kt      # expect
│
├── jsWasmMain/                           # Partagé JS + WASM
│   └── kotlin/.../
│       ├── permissions/
│       │   └── PermissionManager.jsWasm.kt
│       └── ui/screens/
│           └── VideoCallScreen.jsWasm.kt
│
├── jsMain/
│   └── kotlin/.../
│       ├── main.kt                       # Entry point
│       └── ui/video/
│           └── VideoRenderer.js.kt       # Rendu DOM
│
└── wasmJsMain/
    └── kotlin/.../
        └── main.kt                       # Entry point WASM

shared/src/
├── commonMain/
│   └── kotlin/.../webrtc/
│       ├── WebRTCManager.kt              # expect
│       ├── CallState.kt                  # États
│       └── WebRTCConfig.kt               # expect
│
└── jsWasmMain/
    └── kotlin/.../webrtc/
        ├── WebRTCManager.jsWasm.kt       # actual
        ├── KtorWebRTCClient.kt           # Implémentation
        ├── KtorSignalingClient.kt        # WebSocket
        └── WebRTCConfig.jsWasm.kt        # actual
```

---

## Concepts clés

### 1. Ktor WebRTC Client

Ktor fournit une API WebRTC pour Kotlin/JS via `ktor-client-webrtc` :

```kotlin
// Création d'un client WebRTC
val webRtcClient = WebRtcClient()

// Accès aux médias locaux
val localMedia = webRtcClient.getUserMedia(
    audio = true,
    video = true
)
val localVideoTrack = localMedia.videoTrack
val localAudioTrack = localMedia.audioTrack

// Création d'une connexion peer
val peerConnection = webRtcClient.createPeerConnection(
    configuration = WebRtcConfiguration(
        iceServers = listOf(
            WebRtcIceServer(urls = "stun:stun.l.google.com:19302")
        )
    )
)

// Ajout des tracks locaux
peerConnection.addTrack(localAudioTrack)
peerConnection.addTrack(localVideoTrack)

// Création d'une offre
val offer = peerConnection.createOffer()
peerConnection.setLocalDescription(offer)
```

### 2. Gestion des événements WebRTC

```kotlin
// Collection des ICE Candidates
launch {
    peerConnection.iceCandidates.collect { candidate ->
        signalingClient.sendIceCandidate(
            targetUserId = remoteUserId,
            candidate = candidate.candidate,
            sdpMid = candidate.sdpMid,
            sdpMLineIndex = candidate.sdpMLineIndex
        )
    }
}

// Réception des tracks distants
launch {
    peerConnection.trackEvents.collect { event ->
        when (event) {
            is TrackEvent.Add -> {
                if (event.track.kind == "video") {
                    _remoteVideoTracks.update { current ->
                        current + (remoteUserId to event.track)
                    }
                }
            }
            is TrackEvent.Remove -> {
                _remoteVideoTracks.update { current ->
                    current - remoteUserId
                }
            }
        }
    }
}
```

### 3. Rendu vidéo dans le DOM

En Kotlin/JS, on ne peut pas directement utiliser Compose pour le rendu vidéo. On crée un `HTMLVideoElement` natif :

```kotlin
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    DisposableEffect(track) {
        val videoElement = document.createElement("video") as HTMLVideoElement
        videoElement.autoplay = true
        videoElement.playsInline = true

        if (mirror) {
            videoElement.style.transform = "scaleX(-1)"
        }

        // Attacher le MediaStream
        val mediaStream = MediaStream()
        mediaStream.addTrack(track.nativeTrack)
        videoElement.srcObject = mediaStream

        // Ajouter au DOM
        document.body?.appendChild(videoElement)

        onDispose {
            videoElement.remove()
        }
    }
}
```

### 4. Source Set jsWasmMain

Pour partager du code entre Kotlin/JS et Kotlin/WASM :

```kotlin
// build.gradle.kts
kotlin {
    sourceSets {
        val jsWasmMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.clientWebrtc)
            }
        }

        jsMain.get().dependsOn(jsWasmMain)
        wasmJsMain.get().dependsOn(jsWasmMain)
    }
}
```

---

## Étapes d'implémentation

### Étape 1 : Configuration du projet (20 min)

1. Vérifier les dépendances dans `shared/build.gradle.kts`
2. Créer le source set `jsWasmMain`
3. Configurer `WebRTCConfig.jsWasm.kt`

### Étape 2 : Client de signalisation (45 min)

1. Implémenter `KtorSignalingClient`
2. Connexion WebSocket au serveur
3. Parsing des messages `SignalingEvent`
4. Envoi des messages (Offer, Answer, ICE)

### Étape 3 : Client WebRTC (60 min)

1. Implémenter `KtorWebRTCClient`
2. `getUserMedia()` pour accéder à la caméra
3. Gestion des `PeerConnection` par utilisateur
4. ICE Candidate buffering
5. Track events handling

### Étape 4 : UI Compose (45 min)

1. Implémenter `VideoCallScreen.jsWasm.kt`
2. Générer l'userId (`web-{random}`)
3. Observer les StateFlow

### Étape 5 : Rendu vidéo (30 min)

1. Implémenter `VideoRenderer.js.kt`
2. Créer les éléments DOM
3. Gérer le mirroring de la vidéo locale

### Étape 6 : Tests (30 min)

1. Lancer le serveur de signalisation
2. Ouvrir deux onglets navigateur
3. Tester l'appel bidirectionnel

---

## Points d'attention

### Accès aux propriétés internes de Ktor

Ktor WebRTC abstrait le `MediaStreamTrack` natif. Pour l'utiliser avec un `HTMLVideoElement`, on doit accéder à la propriété interne :

```kotlin
// Workaround pour accéder au track natif
@Suppress("UnsafeCastFromDynamic")
val nativeTrack: MediaStreamTrack = track.asDynamic().nativeTrack_1
```

### Permissions navigateur

Les permissions caméra/micro sont gérées automatiquement par le navigateur lors de l'appel à `getUserMedia()`. Le `PermissionManager` côté JS est donc simplifié :

```kotlin
actual class PermissionManager {
    actual val cameraGranted = MutableStateFlow(true)
    actual val microphoneGranted = MutableStateFlow(true)
    actual val allGranted: Boolean = true

    actual suspend fun requestPermissions() {
        // Le navigateur affiche automatiquement la popup
        // lors de getUserMedia()
    }
}
```

### CORS

Le serveur doit autoriser les requêtes cross-origin. Vérifiez la configuration CORS du serveur :

```kotlin
install(CORS) {
    anyHost()
    allowHeader(HttpHeaders.ContentType)
}
```

---

## Exercice pratique

### TP : Implémenter le client WebRTC web

**Fichiers fournis** (dans `starter/`) :
- `KtorSignalingClient.kt` : Squelette avec TODOs
- `KtorWebRTCClient.kt` : Squelette avec TODOs
- `VideoRenderer.js.kt` : À compléter

**Instructions** :

1. Assurez-vous que le serveur de signalisation fonctionne (Module 1)
2. Complétez les TODOs dans l'ordre :
   - `KtorSignalingClient.kt`
   - `KtorWebRTCClient.kt`
   - `VideoRenderer.js.kt`
3. Lancez l'application web :

```bash
# Terminal 1 : Serveur de signalisation
./gradlew :server:run

# Terminal 2 : Client web
./gradlew :composeApp:jsBrowserRun
```

4. Ouvrez deux onglets sur `http://localhost:8081`
5. Rejoignez la même room et testez l'appel

**Validation** :
- [ ] La page s'affiche sans erreur
- [ ] La permission caméra est demandée
- [ ] La vidéo locale s'affiche (en miroir)
- [ ] En rejoignant la même room depuis 2 onglets, la vidéo distante apparaît
- [ ] L'audio fonctionne
- [ ] Le bouton raccrocher fonctionne

---

## Solution

La solution complète est disponible dans le dossier `solution/`.

Fichiers clés :
- [KtorSignalingClient.kt](./solution/KtorSignalingClient.kt)
- [KtorWebRTCClient.kt](./solution/KtorWebRTCClient.kt)
- [VideoRenderer.js.kt](./solution/VideoRenderer.js.kt)

---

## Debugging

### Console navigateur

Ouvrez les DevTools (F12) et vérifiez :
- Onglet Console : Erreurs JavaScript
- Onglet Network : WebSocket connecté ?
- Onglet Application > Media : Flux audio/vidéo

### Erreurs communes

| Erreur | Cause | Solution |
|--------|-------|----------|
| `NotAllowedError` | Permission refusée | Autoriser la caméra dans le navigateur |
| `NotFoundError` | Pas de caméra | Vérifier la présence d'une webcam |
| `WebSocket connection failed` | Serveur non démarré | Lancer `./gradlew :server:run` |
| `ICE failed` | Problème réseau | Vérifier les serveurs STUN |

---

## Pour aller plus loin

1. **Screen sharing** : Utiliser `getDisplayMedia()` pour partager l'écran
2. **Recording** : Enregistrer l'appel avec `MediaRecorder`
3. **Statistics** : Afficher les stats WebRTC (`getStats()`)
4. **Adaptive bitrate** : Ajuster la qualité selon la bande passante

---

## Ressources

- [Ktor WebRTC Client Documentation](https://ktor.io/docs/client-websockets.html)
- [MDN WebRTC API](https://developer.mozilla.org/en-US/docs/Web/API/WebRTC_API)
- [Compose for Web](https://www.jetbrains.com/lp/compose-multiplatform/)

---

[← Module 1 : Signaling Server](../01-signaling-server/README.md) | [Schémas →](./schemas.md) | [Suivant : Module Android →](../03-android-client/README.md)
