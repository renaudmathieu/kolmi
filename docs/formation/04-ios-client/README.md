# Module 4 : Client iOS

**Durée estimée** : 4h
**Objectif** : Implémenter un client WebRTC pour iOS avec webrtc-kmp et Compose Multiplatform

---

## Objectifs pédagogiques

A la fin de ce module, vous serez capable de :

1. Configurer webrtc-kmp pour iOS avec CocoaPods
2. Gérer les permissions caméra/microphone avec AVFoundation
3. Utiliser RTCMTLVideoView pour le rendu vidéo Metal
4. Intégrer UIKit avec Compose via UIKitView
5. Comprendre les spécificités iOS (Info.plist, entitlements)

---

## Prérequis

- Module 1 terminé (serveur de signalisation fonctionnel)
- Modules 2 et 3 compris (même logique WebRTC)
- Xcode installé (macOS requis)
- Simulateur iOS ou device physique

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
└── iosMain/
    └── kotlin/.../webrtc/
        ├── WebRTCManager.ios.kt          # actual class (délégation)
        ├── IosWebRTCManager.kt           # Implémentation
        ├── IosSignalingClient.kt         # WebSocket avec Darwin
        └── WebRTCConfig.ios.kt           # localhost config

composeApp/src/
├── commonMain/
│   └── kotlin/.../
│       ├── ui/screens/*.kt               # Écrans partagés
│       ├── ui/video/VideoRenderer.kt     # expect
│       └── permissions/PermissionManager.kt # expect
│
└── iosMain/
    └── kotlin/.../
        ├── MainViewController.kt
        ├── ui/video/VideoRenderer.ios.kt
        └── permissions/PermissionManager.ios.kt

iosApp/
├── iosApp.xcodeproj/
├── iosApp/
│   ├── Info.plist                        # Permissions declarations
│   └── ContentView.swift
└── Podfile                               # CocoaPods dependencies
```

---

## Concepts clés

### 1. CocoaPods et webrtc-kmp

webrtc-kmp utilise CocoaPods pour distribuer les binaires WebRTC natifs :

```ruby
# Podfile
platform :ios, '14.0'

target 'iosApp' do
  use_frameworks!
  pod 'shared', :path => '../shared'
end
```

```kotlin
// shared/build.gradle.kts
kotlin {
    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "shared"
        }
    }

    cocoapods {
        summary = "Shared WebRTC module"
        homepage = "https://example.com"
        ios.deploymentTarget = "14.0"

        pod("WebRTC-SDK") {
            version = "125.6422.02"
            moduleName = "WebRTC"
        }
    }
}
```

### 2. Permissions iOS

Les permissions doivent être déclarées dans `Info.plist` :

```xml
<!-- Info.plist -->
<key>NSCameraUsageDescription</key>
<string>L'application a besoin d'accéder à votre caméra pour les appels vidéo.</string>

<key>NSMicrophoneUsageDescription</key>
<string>L'application a besoin d'accéder à votre microphone pour les appels audio.</string>
```

En code Kotlin :

```kotlin
import platform.AVFoundation.*
import platform.Foundation.*

actual class PermissionManager {
    actual suspend fun requestPermissions() {
        // Demander la permission caméra
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
            _cameraGranted.value = granted
        }

        // Demander la permission micro
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeAudio) { granted ->
            _microphoneGranted.value = granted
        }
    }
}
```

### 3. RTCMTLVideoView (Metal)

iOS utilise Metal pour le rendu vidéo haute performance :

```kotlin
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
        onRelease = { view ->
            (track as? VideoTrack)?.removeRenderer(view)
        },
        modifier = modifier
    )
}
```

### 4. UIKitView dans Compose

`UIKitView` permet d'intégrer des vues UIKit dans Compose :

```kotlin
import androidx.compose.ui.interop.UIKitView

@Composable
fun MyUIKitComponent() {
    UIKitView(
        factory = { UILabel() },
        update = { label ->
            label.text = "Hello from UIKit"
        },
        modifier = Modifier.fillMaxWidth()
    )
}
```

### 5. HTTP Client Darwin

Ktor utilise le moteur Darwin (URLSession) pour iOS :

```kotlin
// Dépendance
implementation("io.ktor:ktor-client-darwin:3.3.3")

// Utilisation
val httpClient = HttpClient(Darwin) {
    install(WebSockets)
}
```

---

## Étapes d'implémentation

### Étape 1 : Configuration du projet (45 min)

1. Configurer CocoaPods dans `shared/build.gradle.kts`
2. Ajouter les permissions dans `Info.plist`
3. Configurer `WebRTCConfig.ios.kt`
4. Exécuter `pod install` dans le dossier `iosApp`

### Étape 2 : Client de signalisation (30 min)

1. Implémenter `IosSignalingClient`
2. Utiliser Ktor client avec moteur Darwin
3. Même logique que Android (copy-paste avec adaptations)

### Étape 3 : Client WebRTC (60 min)

1. Implémenter `IosWebRTCManager`
2. Utiliser webrtc-kmp (API identique à Android)
3. Logging avec NSLog

### Étape 4 : Gestion des permissions (30 min)

1. Implémenter `PermissionManager.ios.kt`
2. Utiliser AVFoundation pour les requêtes
3. Observer les changements d'état

### Étape 5 : Rendu vidéo (45 min)

1. Implémenter `VideoRenderer.ios.kt`
2. Utiliser RTCMTLVideoView avec UIKitView
3. Configurer le contentMode

### Étape 6 : Tests (30 min)

1. Lancer le serveur de signalisation
2. Build et run sur simulateur iOS
3. Tester l'appel entre iOS et Web/Android

---

## Points d'attention

### Pod Install

Après chaque modification de dépendances :

```bash
cd iosApp
pod install --repo-update
```

### Simulateur vs Device

- **Simulateur** : Pas de vraie caméra, utilise une vidéo de test
- **Device** : Caméra réelle, nécessite un certificat de développeur

### NSLog pour le debugging

```kotlin
import platform.Foundation.NSLog

private fun log(message: String) {
    NSLog("IosWebRTCManager: $message")
}
```

### MainViewController

Le point d'entrée iOS utilise `MainViewController` :

```kotlin
// MainViewController.kt
fun MainViewController() = ComposeUIViewController {
    App()
}
```

---

## Exercice pratique

### TP : Implémenter le client WebRTC iOS

**Fichiers fournis** (dans `starter/`) :
- `IosWebRTCManager.kt` : Squelette avec TODOs
- `PermissionManager.ios.kt` : À compléter
- `VideoRenderer.ios.kt` : À compléter

**Instructions** :

1. Assurez-vous que le serveur de signalisation fonctionne
2. Configurez CocoaPods :
```bash
cd iosApp
pod install
```
3. Complétez les TODOs dans l'ordre :
   - `WebRTCConfig.ios.kt`
   - `IosSignalingClient.kt` (similaire à Android)
   - `IosWebRTCManager.kt`
   - `PermissionManager.ios.kt`
   - `VideoRenderer.ios.kt`
4. Ouvrez `iosApp.xcworkspace` dans Xcode
5. Build et run sur simulateur

**Validation** :
- [ ] L'app démarre sans crash
- [ ] Les permissions sont demandées (popup système)
- [ ] La vidéo locale s'affiche
- [ ] La connexion au serveur fonctionne
- [ ] L'appel avec un client web/Android fonctionne

---

## Solution

La solution complète est disponible dans le dossier `solution/`.

Fichiers clés :
- [IosWebRTCManager.kt](./solution/IosWebRTCManager.kt)
- [PermissionManager.ios.kt](./solution/PermissionManager.ios.kt)
- [VideoRenderer.ios.kt](./solution/VideoRenderer.ios.kt)

---

## Debugging

### Xcode Console

Les logs `NSLog` apparaissent dans la console Xcode. Filtrez par votre tag.

### Erreurs communes

| Erreur | Cause | Solution |
|--------|-------|----------|
| `Pod not found` | CocoaPods non installé | `gem install cocoapods` |
| `Module not found` | Pod install manquant | `cd iosApp && pod install` |
| `Camera permission` | Info.plist manquant | Ajouter NSCameraUsageDescription |
| `Signing error` | Pas de team Xcode | Configurer Signing & Capabilities |

### Network Debugging

Pour voir les requêtes réseau sur simulateur :
1. Ouvrez Safari
2. Develop > Simulator > Inspecteur Web

---

## Pour aller plus loin

1. **CallKit** : Intégration avec les appels téléphoniques iOS
2. **PushKit** : Notifications push pour les appels entrants
3. **Background modes** : Continuer l'appel en arrière-plan
4. **Screen recording** : Partage d'écran via ReplayKit

---

## Ressources

- [webrtc-kmp GitHub](https://github.com/aspect-build/aspect-webrtc-kmp)
- [Compose Multiplatform iOS](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform-getting-started.html)
- [AVFoundation Permissions](https://developer.apple.com/documentation/avfoundation/avcapturedevice/1624584-requestaccess)
- [RTCMTLVideoView](https://webrtc.googlesource.com/src/+/refs/heads/main/sdk/objc/components/renderer/metal/)

---

[← Module 3 : Android Client](../03-android-client/README.md) | [Schémas →](./schemas.md) | [Retour au sommaire →](../README.md)
