# Module 3 : Client Android

**Durée estimée** : 4h
**Objectif** : Implémenter un client WebRTC pour Android avec webrtc-kmp et Compose

---

## Objectifs pédagogiques

A la fin de ce module, vous serez capable de :

1. Configurer webrtc-kmp pour Android
2. Gérer les permissions caméra/microphone avec Accompanist
3. Utiliser SurfaceViewRenderer pour le rendu vidéo
4. Comprendre les spécificités Android (EGL context, lifecycle)
5. Adapter la configuration réseau pour l'émulateur Android

---

## Prérequis

- Module 1 terminé (serveur de signalisation fonctionnel)
- Module 2 compris (même logique WebRTC)
- Android Studio installé
- Émulateur Android ou device physique

---

## Architecture du module

```
shared/src/
├── commonMain/
│   └── kotlin/.../webrtc/
│       ├── WebRTCManager.kt              # expect class
│       ├── CallState.kt                  # États partagés
│       └── WebRTCConfig.kt               # expect object
│
└── androidMain/
    └── kotlin/.../webrtc/
        ├── WebRTCManager.android.kt      # actual class (délégation)
        ├── AndroidWebRTCManager.kt       # Implémentation
        ├── AndroidSignalingClient.kt     # WebSocket avec OkHttp
        └── WebRTCConfig.android.kt       # IP émulateur 10.0.2.2

composeApp/src/
├── commonMain/
│   └── kotlin/.../
│       ├── ui/screens/*.kt               # Écrans partagés
│       ├── ui/video/VideoRenderer.kt     # expect
│       └── permissions/PermissionManager.kt # expect
│
└── androidMain/
    └── kotlin/.../
        ├── MainActivity.kt
        ├── ui/video/VideoRenderer.android.kt
        └── permissions/PermissionManager.android.kt
```

---

## Concepts clés

### 1. webrtc-kmp

webrtc-kmp est une bibliothèque Kotlin Multiplatform qui wrape les SDK WebRTC natifs :

```kotlin
// Dépendance
implementation("com.shepeliev:webrtc-kmp:0.125.11")

// Utilisation
val mediaStream = WebRtc.getUserMedia(audio = true, video = true)
val localVideoTrack = mediaStream.videoTracks.firstOrNull()

val peerConnection = WebRtc.createPeerConnection(
    rtcConfiguration = RtcConfiguration(
        iceServers = listOf(
            IceServer(urls = listOf("stun:stun.l.google.com:19302"))
        )
    )
)
```

### 2. Configuration réseau Android

L'émulateur Android ne peut pas accéder à `localhost` de l'hôte. Utilisez `10.0.2.2` :

```kotlin
// WebRTCConfig.android.kt
actual object WebRTCConfig {
    actual val serverHost: String = "10.0.2.2"  // IP spéciale émulateur
    actual val serverPort: Int = 8080
    actual val iceServers: List<String> = listOf(
        "stun:stun.l.google.com:19302"
    )
}
```

**Sur un device physique**, utilisez l'IP de votre machine sur le réseau local.

### 3. Permissions Android

Android requiert des permissions runtime pour la caméra et le micro :

```kotlin
// AndroidManifest.xml
<uses-permission android:name="android.permission.CAMERA"/>
<uses-permission android:name="android.permission.RECORD_AUDIO"/>
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS"/>

// Kotlin avec Accompanist
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberPermissionManager(): PermissionManager {
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val micPermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)

    return remember(cameraPermission, micPermission) {
        PermissionManager(cameraPermission, micPermission)
    }
}
```

### 4. SurfaceViewRenderer

Le rendu vidéo WebRTC sur Android utilise `SurfaceViewRenderer` :

```kotlin
@Composable
actual fun VideoRenderer(
    track: Any?,
    modifier: Modifier,
    mirror: Boolean
) {
    AndroidView(
        factory = { context ->
            SurfaceViewRenderer(context).apply {
                // Initialiser avec le contexte EGL
                init(WebRtc.rootEglBase.eglBaseContext, null)
                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
                setMirror(mirror)
                setEnableHardwareScaler(true)
            }
        },
        update = { view ->
            // Attacher le track vidéo au renderer
            (track as? VideoTrack)?.addSink(view)
        },
        onRelease = { view ->
            // Nettoyer lors de la destruction
            (track as? VideoTrack)?.removeSink(view)
            view.release()
        },
        modifier = modifier
    )
}
```

### 5. EGL Context

WebRTC Android nécessite un contexte EGL (OpenGL) pour le rendu vidéo :

```kotlin
// webrtc-kmp expose automatiquement le contexte EGL
val eglContext = WebRtc.rootEglBase.eglBaseContext

// À utiliser lors de l'initialisation du SurfaceViewRenderer
surfaceViewRenderer.init(eglContext, rendererEvents)
```

---

## Étapes d'implémentation

### Étape 1 : Configuration du projet (30 min)

1. Vérifier les dépendances dans `shared/build.gradle.kts`
2. Ajouter les permissions dans `AndroidManifest.xml`
3. Configurer `WebRTCConfig.android.kt` avec `10.0.2.2`

### Étape 2 : Client de signalisation (30 min)

1. Implémenter `AndroidSignalingClient`
2. Utiliser Ktor client avec moteur OkHttp
3. Réutiliser la logique du Module 2

### Étape 3 : Client WebRTC (60 min)

1. Implémenter `AndroidWebRTCManager`
2. Utiliser webrtc-kmp pour `getUserMedia`
3. Gérer les PeerConnections
4. Émettre les états via StateFlow

### Étape 4 : Gestion des permissions (45 min)

1. Implémenter `PermissionManager.android.kt`
2. Utiliser Accompanist Permissions
3. Observer les états des permissions

### Étape 5 : Rendu vidéo (45 min)

1. Implémenter `VideoRenderer.android.kt`
2. Configurer le SurfaceViewRenderer
3. Gérer le mirroring et le scaling

### Étape 6 : Tests (30 min)

1. Lancer le serveur de signalisation
2. Tester sur émulateur Android
3. Tester l'appel entre Android et Web

---

## Points d'attention

### Lifecycle Android

Le `SurfaceViewRenderer` doit être correctement nettoyé :

```kotlin
AndroidView(
    // ...
    onRelease = { view ->
        (track as? VideoTrack)?.removeSink(view)
        view.release()
    }
)
```

### Thread Safety

webrtc-kmp gère automatiquement le threading, mais attention aux StateFlow :

```kotlin
// Utilisez viewModelScope ou un scope approprié
scope.launch {
    webRtcManager.state.collect { state ->
        // Mise à jour UI
    }
}
```

### Cleartext Traffic

Pour le développement, autorisez le trafic HTTP non chiffré :

```xml
<!-- AndroidManifest.xml -->
<application
    android:usesCleartextTraffic="true"
    ...>
```

En production, utilisez WSS (WebSocket Secure).

---

## Exercice pratique

### TP : Implémenter le client WebRTC Android

**Fichiers fournis** (dans `starter/`) :
- `AndroidSignalingClient.kt` : Squelette avec TODOs
- `AndroidWebRTCManager.kt` : Squelette avec TODOs
- `PermissionManager.android.kt` : À compléter
- `VideoRenderer.android.kt` : À compléter

**Instructions** :

1. Assurez-vous que le serveur de signalisation fonctionne
2. Complétez les TODOs dans l'ordre :
   - `WebRTCConfig.android.kt`
   - `AndroidSignalingClient.kt`
   - `AndroidWebRTCManager.kt`
   - `PermissionManager.android.kt`
   - `VideoRenderer.android.kt`
3. Lancez l'application :

```bash
# Terminal 1 : Serveur
./gradlew :server:run

# Terminal 2 : Build et install Android
./gradlew :composeApp:installDebug

# Ou depuis Android Studio : Run 'composeApp'
```

4. Autorisez les permissions caméra/micro
5. Testez l'appel avec un client web

**Validation** :
- [ ] L'app démarre sans crash
- [ ] Les permissions sont demandées
- [ ] La vidéo locale s'affiche en miroir
- [ ] La connexion au serveur fonctionne
- [ ] L'appel avec un client web fonctionne
- [ ] L'audio et la vidéo sont transmis

---

## Solution

La solution complète est disponible dans le dossier `solution/`.

Fichiers clés :
- [AndroidSignalingClient.kt](./solution/AndroidSignalingClient.kt)
- [AndroidWebRTCManager.kt](./solution/AndroidWebRTCManager.kt)
- [PermissionManager.android.kt](./solution/PermissionManager.android.kt)
- [VideoRenderer.android.kt](./solution/VideoRenderer.android.kt)

---

## Debugging

### Logs Android

```kotlin
// Utilisez le TAG pour filtrer
private const val TAG = "AndroidWebRTCManager"
Log.d(TAG, "Creating peer connection for: $userId")
```

Dans Logcat, filtrez par `AndroidWebRTCManager` ou `AndroidSignalingClient`.

### Erreurs communes

| Erreur | Cause | Solution |
|--------|-------|----------|
| `SecurityException` | Permissions manquantes | Vérifier AndroidManifest.xml |
| `Connection refused` | Serveur non accessible | Vérifier l'IP (10.0.2.2 pour émulateur) |
| `EGL error` | Contexte EGL non initialisé | S'assurer que `WebRtc.rootEglBase` est accessible |
| `Video black` | Track non attaché | Vérifier `addSink()` sur le SurfaceViewRenderer |

### Network Security Config

Si vous avez des problèmes de connexion, créez un fichier de configuration réseau :

```xml
<!-- res/xml/network_security_config.xml -->
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="true">
        <trust-anchors>
            <certificates src="system"/>
        </trust-anchors>
    </base-config>
</network-security-config>
```

```xml
<!-- AndroidManifest.xml -->
<application
    android:networkSecurityConfig="@xml/network_security_config"
    ...>
```

---

## Pour aller plus loin

1. **Camera switching** : Passer de la caméra frontale à arrière
2. **Audio routing** : Haut-parleur vs écouteur
3. **Background service** : Continuer l'appel en arrière-plan
4. **Picture-in-Picture** : Mode PiP pour Android O+

---

## Ressources

- [webrtc-kmp GitHub](https://github.com/aspect-build/aspect-webrtc-kmp)
- [Accompanist Permissions](https://google.github.io/accompanist/permissions/)
- [Android WebRTC Guide](https://webrtc.github.io/webrtc-org/native-code/android/)

---

[← Module 2 : Web Client](../02-web-client/README.md) | [Schémas →](./schemas.md) | [Suivant : Module iOS →](../04-ios-client/README.md)
