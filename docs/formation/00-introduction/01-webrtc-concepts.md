# Module 0.1 : Concepts WebRTC

## Introduction

WebRTC (Web Real-Time Communication) est une technologie permettant la communication en temps réel directement entre navigateurs ou applications, sans nécessiter de serveur intermédiaire pour le flux média.

---

## Architecture WebRTC

```mermaid
graph TB
    subgraph "Client A"
        APP_A[Application]
        PC_A[PeerConnection]
        MEDIA_A[MediaStream<br/>Camera + Micro]
    end

    subgraph "Client B"
        APP_B[Application]
        PC_B[PeerConnection]
        MEDIA_B[MediaStream<br/>Camera + Micro]
    end

    subgraph "Infrastructure"
        SIG[Serveur de Signaling<br/>WebSocket]
        STUN[Serveur STUN]
        TURN[Serveur TURN<br/>Optionnel]
    end

    APP_A <-->|Signaling| SIG
    APP_B <-->|Signaling| SIG

    PC_A <-.->|ICE Candidates| STUN
    PC_B <-.->|ICE Candidates| STUN

    PC_A <-.->|Fallback| TURN
    PC_B <-.->|Fallback| TURN

    PC_A <====>|Media P2P<br/>SRTP/SCTP| PC_B

    MEDIA_A --> PC_A
    MEDIA_B --> PC_B
```

---

## Concepts clés

### 1. Signaling (Signalisation)

Le signaling est le processus d'échange de métadonnées entre pairs **avant** l'établissement de la connexion P2P.

**Ce qui est échangé :**
- Session Description Protocol (SDP) : capacités média
- ICE Candidates : adresses réseau possibles

**Important :** WebRTC ne définit PAS de protocole de signaling. C'est à vous de l'implémenter (WebSocket, HTTP, Firebase, etc.).

```mermaid
sequenceDiagram
    participant A as Client A
    participant S as Serveur Signaling
    participant B as Client B

    Note over A,B: Phase de Signaling

    A->>S: Offer (SDP)
    S->>B: Offer (SDP)
    B->>S: Answer (SDP)
    S->>A: Answer (SDP)

    A->>S: ICE Candidate
    S->>B: ICE Candidate
    B->>S: ICE Candidate
    S->>A: ICE Candidate

    Note over A,B: Connexion P2P établie
    A<-->B: Media Stream (Audio/Video)
```

### 2. SDP (Session Description Protocol)

Le SDP décrit les capacités média d'un pair :
- Codecs supportés (VP8, VP9, H.264, Opus, etc.)
- Types de média (audio, video, data)
- Paramètres de transport

**Exemple simplifié de SDP :**
```
v=0
o=- 123456 2 IN IP4 127.0.0.1
s=-
t=0 0
m=video 9 UDP/TLS/RTP/SAVPF 96
a=rtpmap:96 VP8/90000
a=ice-ufrag:abcd
a=ice-pwd:efghijklmnop
```

### 3. Offer/Answer Model

Le modèle Offer/Answer est utilisé pour négocier les paramètres de session :

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Creating_Offer: createOffer()
    Creating_Offer --> Have_Local_Offer: setLocalDescription(offer)
    Have_Local_Offer --> Stable: setRemoteDescription(answer)

    Idle --> Have_Remote_Offer: setRemoteDescription(offer)
    Have_Remote_Offer --> Creating_Answer: createAnswer()
    Creating_Answer --> Stable: setLocalDescription(answer)

    Stable --> [*]
```

| Rôle | Action | Description |
|------|--------|-------------|
| **Offerer** (Initiateur) | `createOffer()` | Crée une proposition de session |
| **Offerer** | `setLocalDescription(offer)` | Applique l'offre localement |
| **Answerer** (Répondant) | `setRemoteDescription(offer)` | Reçoit l'offre |
| **Answerer** | `createAnswer()` | Crée une réponse compatible |
| **Answerer** | `setLocalDescription(answer)` | Applique la réponse |
| **Offerer** | `setRemoteDescription(answer)` | Finalise la négociation |

### 4. ICE (Interactive Connectivity Establishment)

ICE est le framework utilisé pour trouver le meilleur chemin de communication entre deux pairs.

**Types de candidats ICE :**

| Type | Description | Exemple |
|------|-------------|---------|
| **host** | Adresse IP locale | `192.168.1.100:54321` |
| **srflx** | Server Reflexive (via STUN) | `203.0.113.5:12345` |
| **relay** | Relayé via TURN | `turn.server.com:3478` |

```mermaid
flowchart LR
    subgraph "Réseau Local A"
        A[Client A<br/>192.168.1.100]
    end

    subgraph "Internet"
        NAT_A[NAT A<br/>203.0.113.5]
        STUN[STUN Server]
        TURN[TURN Server]
        NAT_B[NAT B<br/>198.51.100.10]
    end

    subgraph "Réseau Local B"
        B[Client B<br/>192.168.2.50]
    end

    A -->|1. Demande IP publique| NAT_A
    NAT_A -->|2. Request| STUN
    STUN -->|3. "Votre IP: 203.0.113.5:12345"| NAT_A
    NAT_A -->|4. Response| A

    A <-.->|5. P2P si possible| B
    A -->|6. Fallback via TURN| TURN
    TURN -->|6. Relay| B
```

### 5. STUN (Session Traversal Utilities for NAT)

STUN permet à un client derrière un NAT de découvrir son adresse IP publique et le type de NAT.

**Serveurs STUN gratuits :**
- `stun:stun.l.google.com:19302`
- `stun:stun1.l.google.com:19302`
- `stun:stun.cloudflare.com:3478`

### 6. TURN (Traversal Using Relays around NAT)

TURN est utilisé quand la connexion directe est impossible (NAT symétrique, pare-feu strict).

**Caractéristiques :**
- Relaye tout le trafic média
- Plus coûteux en bande passante
- Nécessaire dans ~10-15% des cas

---

## Topologies de connexion

### Mesh (Pair-à-pair complet)

```mermaid
graph TB
    A((Client A))
    B((Client B))
    C((Client C))
    D((Client D))

    A <--> B
    A <--> C
    A <--> D
    B <--> C
    B <--> D
    C <--> D
```

**Avantages :** Simple, pas de serveur média
**Inconvénients :** N*(N-1)/2 connexions, ne scale pas au-delà de 4-5 participants

### SFU (Selective Forwarding Unit)

```mermaid
graph TB
    A((Client A)) --> SFU[SFU Server]
    B((Client B)) --> SFU
    C((Client C)) --> SFU

    SFU --> A
    SFU --> B
    SFU --> C
```

**Avantages :** Scale mieux, chaque client envoie 1 flux
**Inconvénients :** Serveur nécessaire, latence légèrement supérieure

### MCU (Multipoint Control Unit)

```mermaid
graph TB
    A((Client A)) --> MCU[MCU Server]
    B((Client B)) --> MCU
    C((Client C)) --> MCU

    MCU --> A
    MCU --> B
    MCU --> C
```

**Avantages :** Un seul flux reçu par client
**Inconvénients :** Serveur très coûteux (transcodage), latence plus élevée

---

## Flux d'un appel WebRTC complet

```mermaid
sequenceDiagram
    participant UA as User A
    participant CA as Client A
    participant SIG as Signaling Server
    participant CB as Client B
    participant UB as User B

    Note over CA,CB: 1. Initialisation
    UA->>CA: Clic "Rejoindre"
    CA->>CA: getUserMedia()
    CA->>CA: new RTCPeerConnection()

    UB->>CB: Clic "Rejoindre"
    CB->>CB: getUserMedia()
    CB->>CB: new RTCPeerConnection()

    Note over CA,CB: 2. Signaling - Join Room
    CA->>SIG: JOIN {roomId, oderId}
    SIG->>CA: USER_JOINED {existingUsers: [B]}
    SIG->>CB: USER_JOINED {userId: A}

    Note over CA,CB: 3. Offer/Answer (A initie car il a rejoint après)
    CB->>CB: createOffer()
    CB->>CB: setLocalDescription(offer)
    CB->>SIG: OFFER {to: A, sdp}
    SIG->>CA: OFFER {from: B, sdp}
    CA->>CA: setRemoteDescription(offer)
    CA->>CA: createAnswer()
    CA->>CA: setLocalDescription(answer)
    CA->>SIG: ANSWER {to: B, sdp}
    SIG->>CB: ANSWER {from: A, sdp}
    CB->>CB: setRemoteDescription(answer)

    Note over CA,CB: 4. ICE Candidates Exchange
    CA->>SIG: ICE_CANDIDATE {to: B, candidate}
    SIG->>CB: ICE_CANDIDATE {from: A, candidate}
    CB->>CB: addIceCandidate()

    CB->>SIG: ICE_CANDIDATE {to: A, candidate}
    SIG->>CA: ICE_CANDIDATE {from: B, candidate}
    CA->>CA: addIceCandidate()

    Note over CA,CB: 5. Media Flow
    CA<-->CB: Audio/Video (SRTP over UDP)
    UA->>UA: Voit vidéo de B
    UB->>UB: Voit vidéo de A

    Note over CA,CB: 6. Fin d'appel
    UA->>CA: Clic "Raccrocher"
    CA->>CA: pc.close()
    CA->>SIG: LEAVE {userId: A}
    SIG->>CB: USER_LEFT {userId: A}
    CB->>CB: removePeer(A)
```

---

## Protocoles et ports

| Protocole | Port | Utilisation |
|-----------|------|-------------|
| WebSocket (WSS) | 443/8080 | Signaling |
| STUN | 3478/19302 | Découverte NAT |
| TURN | 3478/443 | Relay média |
| SRTP | Dynamique (UDP) | Média chiffré |
| SCTP | Dynamique | DataChannel |

---

## Exercice pratique

**Question 1 :** Dans quel ordre les opérations suivantes doivent-elles être effectuées côté Answerer ?
- [ ] A. `createAnswer()`
- [ ] B. `setLocalDescription(answer)`
- [ ] C. `setRemoteDescription(offer)`

<details>
<summary>Réponse</summary>

C -> A -> B

1. D'abord recevoir et appliquer l'offre distante
2. Puis créer une réponse compatible
3. Enfin appliquer la réponse localement

</details>

**Question 2 :** Pourquoi les ICE candidates sont-ils envoyés après l'Offer/Answer ?

<details>
<summary>Réponse</summary>

Les ICE candidates sont générés de manière asynchrone pendant que le navigateur découvre les différentes interfaces réseau et contacte les serveurs STUN. Ils peuvent commencer à être générés dès que `setLocalDescription()` est appelé, mais leur collecte prend du temps.

On peut les envoyer dès qu'ils sont disponibles (Trickle ICE) ou attendre qu'ils soient tous collectés avant d'envoyer l'SDP (non recommandé car plus lent).

</details>

---

## Points clés à retenir

1. **WebRTC = P2P** : Le média ne passe pas par votre serveur (sauf TURN)
2. **Signaling = Votre responsabilité** : WebRTC ne le définit pas
3. **STUN = Découverte** : Trouve l'IP publique
4. **TURN = Fallback** : Relay quand P2P impossible
5. **Offer/Answer = Négociation** : Échange des capacités média
6. **ICE = Connectivité** : Trouve le meilleur chemin

---

[Suivant : Architecture Kotlin Multiplatform →](./02-kmp-architecture.md)
