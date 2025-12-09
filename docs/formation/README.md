# Formation WebRTC avec Kotlin Multiplatform

**Durée** : 2 jours (16 heures)
**Niveau** : Intermédiaire (connaissance de Kotlin requise)
**Projet** : Application de visioconférence multiplateforme "Kolmi"

---

## Objectifs de la formation

A l'issue de cette formation, les participants seront capables de :

1. Comprendre les concepts fondamentaux de WebRTC (Signaling, ICE, SDP, STUN/TURN)
2. Implémenter un serveur de signalisation avec Ktor et WebSockets
3. Créer un client WebRTC multiplateforme avec Kotlin Multiplatform
4. Gérer les permissions caméra/micro sur chaque plateforme
5. Intégrer le rendu vidéo natif (DOM, SurfaceView, RTCMTLVideoView)

---

## Prérequis

- Connaissance de Kotlin (syntaxe, coroutines, Flow)
- Environnement de développement configuré :
  - IntelliJ IDEA ou Android Studio
  - JDK 17+
  - Node.js (pour le build web)
  - Xcode (pour iOS, macOS uniquement)
  - Android SDK

---

## Planning

### Jour 1 : Fondamentaux + Serveur + Client Web

| Horaire | Module | Contenu |
|---------|--------|---------|
| 09:00 - 10:30 | [Module 0 - Introduction](./00-introduction/) | Concepts WebRTC, Architecture KMP |
| 10:30 - 10:45 | *Pause* | |
| 10:45 - 12:30 | [Module 1 - Signaling Server](./01-signaling-server/) | Serveur Ktor, WebSocket, RoomManager |
| 12:30 - 14:00 | *Déjeuner* | |
| 14:00 - 15:45 | [Module 2 - Client Web](./02-web-client/) | Ktor WebRTC, Compose for Web |
| 15:45 - 16:00 | *Pause* | |
| 16:00 - 18:00 | Module 2 (suite) | Rendu vidéo DOM, Tests E2E |

### Jour 2 : Applications Mobiles

| Horaire | Module | Contenu |
|---------|--------|---------|
| 09:00 - 10:45 | [Module 3 - Android](./03-android-client/) | webrtc-kmp, Permissions, SurfaceView |
| 10:45 - 11:00 | *Pause* | |
| 11:00 - 12:30 | Module 3 (suite) | Tests sur émulateur/device |
| 12:30 - 14:00 | *Déjeuner* | |
| 14:00 - 15:45 | [Module 4 - iOS](./04-ios-client/) | webrtc-kmp, AVFoundation, Metal |
| 15:45 - 16:00 | *Pause* | |
| 16:00 - 17:30 | Module 4 (suite) | Tests sur simulateur/device |
| 17:30 - 18:00 | Conclusion | Q&A, Ressources, Next steps |

---

## Structure des modules

Chaque module contient :

```
module/
├── README.md      # Guide détaillé avec explications
├── schemas.md     # Diagrammes Mermaid
├── starter/       # Code de départ pour le TP
└── solution/      # Code solution complet
```

---

## Schémas d'architecture

- [Architecture Globale](./schemas/architecture-globale.md) - Vue d'ensemble du système
- [Flux WebRTC](./schemas/flux-webrtc.md) - Séquence complète d'un appel
- [Pattern Expect/Actual](./schemas/expect-actual.md) - Abstraction multiplateforme

---

## Technologies utilisées

| Composant | Technologie | Version |
|-----------|-------------|---------|
| Langage | Kotlin | 2.2.21 |
| Framework UI | Compose Multiplatform | 1.9.3 |
| Serveur | Ktor | 3.3.3 |
| WebRTC (Mobile) | webrtc-kmp | 0.125.11 |
| WebRTC (Web) | ktor-client-webrtc | 3.3.3 |
| Sérialisation | kotlinx-serialization | 1.8.1 |

---

## Plateformes cibles

| Plateforme | Support | Rendu vidéo |
|------------|---------|-------------|
| Web (JS) | Complet | HTMLVideoElement |
| Web (WASM) | Partiel | Canvas (limité) |
| Android | Complet | SurfaceViewRenderer |
| iOS | Complet | RTCMTLVideoView |
| Desktop (JVM) | Non supporté | - |

---

## Ressources complémentaires

- [WebRTC Official](https://webrtc.org/)
- [Kotlin Multiplatform Documentation](https://kotlinlang.org/docs/multiplatform.html)
- [Ktor Documentation](https://ktor.io/docs/)
- [webrtc-kmp GitHub](https://github.com/aspect-build/aspect-webrtc-kmp)
- [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/)

---

## Support

Pour toute question pendant la formation, n'hésitez pas à lever la main ou à poser vos questions dans le chat.

Bon apprentissage !
