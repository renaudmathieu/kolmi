# Module 1 : Serveur de Signalisation

**Durée estimée** : 2h30
**Objectif** : Implémenter un serveur de signalisation WebRTC avec Ktor et WebSockets

---

## Objectifs pédagogiques

A la fin de ce module, vous serez capable de :

1. Comprendre le rôle du serveur de signalisation dans WebRTC
2. Créer un serveur Ktor avec support WebSocket
3. Implémenter un protocole de signalisation JSON
4. Gérer les rooms et les participants avec un RoomManager
5. Router les messages entre pairs (Offer, Answer, ICE Candidates)

---

## Prérequis

- Kotlin basique
- Notions de WebSocket (connexion bidirectionnelle)
- Notions de sérialisation JSON

---

## Architecture du module

```
server/
├── build.gradle.kts           # Configuration Gradle + Ktor plugin
└── src/main/kotlin/
    └── com/renaudmathieu/kolmi/
        ├── Application.kt         # Point d'entrée
        ├── plugins/
        │   ├── HTTP.kt            # Configuration HTTP (CORS, Status Pages)
        │   └── WebSockets.kt      # Configuration WebSocket
        ├── routes/
        │   └── HealthRoutes.kt    # Endpoint /health
        └── signaling/
            ├── SignalingMessage.kt    # Messages JSON sérialisables
            ├── RoomManager.kt         # Gestion des rooms et participants
            └── SignalingRoutes.kt     # Routes WebSocket /signaling/{roomId}
```

---

## Concepts clés

### 1. Pourquoi un serveur de signalisation ?

WebRTC permet la communication P2P, mais les pairs ne se connaissent pas au départ. Le serveur de signalisation permet :

- **Découverte** : Savoir qui est dans la room
- **Négociation** : Échanger les SDP (Offer/Answer)
- **Connectivité** : Échanger les ICE Candidates

> **Important** : Le média (audio/vidéo) ne passe JAMAIS par le serveur de signalisation. Seuls les messages de contrôle transitent.

### 2. Protocole de signalisation

Notre protocole utilise des messages JSON avec un champ `type` discriminant :

| Type | Direction | Description |
|------|-----------|-------------|
| `join` | Client → Server | Rejoindre une room |
| `user-joined` | Server → Client | Notification d'arrivée |
| `offer` | Client → Server → Client | Proposition SDP |
| `answer` | Client → Server → Client | Réponse SDP |
| `ice-candidate` | Client → Server → Client | Candidat ICE |
| `leave` | Client → Server | Quitter la room |
| `user-left` | Server → Client | Notification de départ |
| `error` | Server → Client | Message d'erreur |

### 3. Gestion des rooms

```
Room "ABC"
├── Participant 1 (userId: "android-123", session: WebSocketSession)
├── Participant 2 (userId: "web-456", session: WebSocketSession)
└── Participant 3 (userId: "ios-789", session: WebSocketSession)
```

---

## Étapes d'implémentation

### Étape 1 : Configuration du projet (15 min)

1. Créer le `build.gradle.kts` avec les dépendances Ktor
2. Configurer le plugin Ktor pour le packaging
3. Définir la main class

### Étape 2 : Messages de signalisation (20 min)

1. Créer la sealed class `SignalingMessage`
2. Implémenter les data classes pour chaque type de message
3. Configurer kotlinx.serialization avec `@Serializable` et `@SerialName`

### Étape 3 : Gestion des rooms (30 min)

1. Créer la classe `RoomManager`
2. Implémenter `joinRoom()` qui retourne la liste des utilisateurs existants
3. Implémenter `leaveRoom()` avec nettoyage des rooms vides
4. Implémenter `broadcastToRoom()` et `sendToUser()`

### Étape 4 : Routes WebSocket (45 min)

1. Créer la route `/signaling/{roomId}`
2. Parser les messages entrants
3. Implémenter le routing par type de message
4. Gérer la déconnexion (finally block)

### Étape 5 : Tests et validation (30 min)

1. Tester avec un client WebSocket (wscat, Postman)
2. Vérifier les scénarios : join, offer/answer, disconnect

---

## Points d'attention

### Sérialisation polymorphique

Les messages utilisent une sealed class avec `@SerialName` pour le polymorphisme :

```kotlin
@Serializable
sealed class SignalingMessage {
    abstract val type: String

    @Serializable
    @SerialName("join")
    data class Join(
        override val type: String = "join",
        val userId: String
    ) : SignalingMessage()
    // ...
}
```

### Thread-safety

`RoomManager` utilise `ConcurrentHashMap` pour la gestion thread-safe des rooms :

```kotlin
private val rooms = ConcurrentHashMap<String, MutableMap<String, Participant>>()
```

### Gestion des erreurs

Toujours envoyer un message d'erreur en cas de problème de parsing :

```kotlin
catch (e: Exception) {
    val errorMessage = signalingJson.encodeToString(
        SignalingMessage.Error.serializer(),
        SignalingMessage.Error(message = "Failed to parse: ${e.message}")
    )
    session.send(Frame.Text(errorMessage))
}
```

---

## Exercice pratique

### TP : Implémenter le serveur de signalisation

**Fichiers fournis** (dans `starter/`) :
- `build.gradle.kts` : Configuration complète
- `Application.kt` : Squelette avec TODOs
- `SignalingMessage.kt` : Structure vide à compléter
- `RoomManager.kt` : Méthodes à implémenter
- `SignalingRoutes.kt` : Logique de routing à écrire

**Instructions** :

1. Ouvrez le dossier `starter/` dans IntelliJ IDEA
2. Complétez les TODOs dans l'ordre suivant :
   - `SignalingMessage.kt` : Définir les messages
   - `RoomManager.kt` : Implémenter la gestion des rooms
   - `SignalingRoutes.kt` : Implémenter le routing
3. Lancez le serveur avec `./gradlew :server:run`
4. Testez avec la commande :

```bash
# Terminal 1 : Lancer le serveur
./gradlew :server:run

# Terminal 2 : Tester avec wscat
npm install -g wscat
wscat -c ws://localhost:8080/signaling/test-room

# Envoyer un message JOIN
{"type": "join", "userId": "test-user-1"}
```

**Validation** :
- [ ] Le serveur démarre sur le port 8080
- [ ] La connexion WebSocket fonctionne
- [ ] Le message JOIN retourne un USER_JOINED
- [ ] Un second client reçoit la notification USER_JOINED
- [ ] Les messages OFFER/ANSWER sont routés correctement

---

## Solution

La solution complète est disponible dans le dossier `solution/`.

Fichiers clés à consulter :
- [SignalingMessage.kt](./solution/SignalingMessage.kt)
- [RoomManager.kt](./solution/RoomManager.kt)
- [SignalingRoutes.kt](./solution/SignalingRoutes.kt)

---

## Pour aller plus loin

1. **Persistance** : Ajouter Redis pour le clustering multi-serveur
2. **Authentification** : Valider les tokens JWT avant de rejoindre une room
3. **Rate limiting** : Limiter le nombre de messages par seconde
4. **Métriques** : Exposer des statistiques Prometheus
5. **Tests** : Écrire des tests d'intégration avec `ktor-server-test-host`

---

## Ressources

- [Ktor WebSockets Documentation](https://ktor.io/docs/server-websockets.html)
- [kotlinx.serialization Guide](https://github.com/Kotlin/kotlinx.serialization/blob/master/docs/basic-serialization.md)
- [WebRTC Signaling Best Practices](https://webrtc.org/getting-started/signaling)

---

[← Retour au sommaire](../README.md) | [Schémas →](./schemas.md) | [Suivant : Module Web Client →](../02-web-client/README.md)
