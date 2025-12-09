# Flux WebRTC Complet

## Diagramme de séquence principal

```mermaid
sequenceDiagram
    autonumber
    participant UA as User A
    participant CA as Client A
    participant SIG as Signaling Server
    participant CB as Client B
    participant UB as User B

    Note over CA,CB: Phase 1 - Initialisation

    UA->>CA: Clique "Rejoindre la room ABC"
    CA->>CA: PermissionManager.requestPermissions()
    CA-->>UA: Popup permission caméra/micro
    UA->>CA: Autorise
    CA->>CA: CallState = RequestingCamera

    CA->>CA: getUserMedia(audio: true, video: true)
    CA->>CA: CallState = CameraReady
    CA->>CA: Affiche preview local

    Note over CA,CB: Phase 2 - Connexion au serveur de signaling

    CA->>SIG: WebSocket connect<br/>ws://host:8080/signaling/ABC
    CA->>SIG: {"type": "join", "userId": "android-123"}
    SIG->>CA: {"type": "user-joined", "userId": "android-123", "existingUsers": []}
    CA->>CA: CallState = Connecting

    Note over CA,CB: User B rejoint la room

    UB->>CB: Clique "Rejoindre la room ABC"
    CB->>CB: requestPermissions() + getUserMedia()
    CB->>SIG: WebSocket connect
    CB->>SIG: {"type": "join", "userId": "web-456"}
    SIG->>CB: {"type": "user-joined", "userId": "web-456", "existingUsers": ["android-123"]}
    SIG->>CA: {"type": "user-joined", "userId": "web-456", "existingUsers": []}

    Note over CA,CB: Phase 3 - Négociation WebRTC (A est l'initiateur)

    CA->>CA: createPeerConnection("web-456")
    CA->>CA: addTrack(localAudioTrack)
    CA->>CA: addTrack(localVideoTrack)
    CA->>CA: createOffer()
    CA->>CA: setLocalDescription(offer)

    CA->>SIG: {"type": "offer", "userId": "android-123",<br/>"targetUserId": "web-456", "sdp": "..."}
    SIG->>CB: {"type": "offer", "userId": "android-123",<br/>"targetUserId": "web-456", "sdp": "..."}

    CB->>CB: createPeerConnection("android-123")
    CB->>CB: addTrack(localAudioTrack)
    CB->>CB: addTrack(localVideoTrack)
    CB->>CB: setRemoteDescription(offer)
    CB->>CB: createAnswer()
    CB->>CB: setLocalDescription(answer)

    CB->>SIG: {"type": "answer", "userId": "web-456",<br/>"targetUserId": "android-123", "sdp": "..."}
    SIG->>CA: {"type": "answer", "userId": "web-456",<br/>"targetUserId": "android-123", "sdp": "..."}
    CA->>CA: setRemoteDescription(answer)

    Note over CA,CB: Phase 4 - Échange des ICE Candidates

    par ICE Gathering Client A
        CA->>CA: onIceCandidate (host)
        CA->>SIG: {"type": "ice-candidate", "candidate": "...",<br/>"targetUserId": "web-456"}
        SIG->>CB: ICE candidate de A
        CB->>CB: addIceCandidate()

        CA->>CA: onIceCandidate (srflx via STUN)
        CA->>SIG: ICE candidate
        SIG->>CB: ICE candidate de A
        CB->>CB: addIceCandidate()
    and ICE Gathering Client B
        CB->>CB: onIceCandidate (host)
        CB->>SIG: {"type": "ice-candidate", "candidate": "...",<br/>"targetUserId": "android-123"}
        SIG->>CA: ICE candidate de B
        CA->>CA: addIceCandidate()

        CB->>CB: onIceCandidate (srflx via STUN)
        CB->>SIG: ICE candidate
        SIG->>CA: ICE candidate de B
        CA->>CA: addIceCandidate()
    end

    Note over CA,CB: Phase 5 - Connexion P2P établie

    CA->>CA: onConnectionStateChange: connected
    CA->>CA: CallState = Connected

    CB->>CB: onConnectionStateChange: connected
    CB->>CB: CallState = Connected

    CA->>CA: onTrack(remoteVideoTrack from B)
    CA->>CA: remoteVideoTracks["web-456"] = track
    CA-->>UA: Affiche vidéo de B

    CB->>CB: onTrack(remoteVideoTrack from A)
    CB->>CB: remoteVideoTracks["android-123"] = track
    CB-->>UB: Affiche vidéo de A

    Note over CA,CB: Phase 6 - Communication en cours

    CA<-->CB: Audio/Video SRTP over UDP (P2P)

    Note over CA,CB: Phase 7 - Fin d'appel

    UA->>CA: Clique "Raccrocher"
    CA->>CA: peerConnection.close()
    CA->>CA: localVideoTrack.stop()
    CA->>SIG: {"type": "leave", "userId": "android-123"}
    SIG->>CB: {"type": "user-left", "userId": "android-123"}
    CB->>CB: removePeerConnection("android-123")
    CB->>CB: remoteVideoTracks.remove("android-123")
    CB-->>UB: Retire vidéo de A

    CA->>SIG: WebSocket close
    CA->>CA: CallState = Idle
```

---

## États de connexion (CallState)

```mermaid
stateDiagram-v2
    [*] --> Idle: Initial
    Idle --> RequestingCamera: startCall()

    RequestingCamera --> CameraReady: getUserMedia OK
    RequestingCamera --> Error: Permission denied

    CameraReady --> Connecting: WebSocket connected

    Connecting --> Connected: PeerConnection connected
    Connecting --> Error: Connection failed

    Connected --> Connecting: Peer disconnected,<br/>waiting for reconnect
    Connected --> Idle: disconnect()

    Error --> Idle: dismiss error
```

---

## Flux des messages de signaling

```mermaid
flowchart TB
    subgraph "Client Messages"
        JOIN[JOIN<br/>userId]
        OFFER[OFFER<br/>userId, targetUserId, sdp]
        ANSWER[ANSWER<br/>userId, targetUserId, sdp]
        ICE[ICE-CANDIDATE<br/>userId, targetUserId, candidate]
        LEAVE[LEAVE<br/>userId]
    end

    subgraph "Server Messages"
        USER_JOINED[USER-JOINED<br/>userId, existingUsers]
        USER_LEFT[USER-LEFT<br/>userId]
        ERROR[ERROR<br/>message]
    end

    subgraph "Server Logic"
        ROOM[RoomManager]
    end

    JOIN -->|Join room| ROOM
    ROOM -->|Notify all| USER_JOINED

    OFFER -->|Route to target| ROOM
    ROOM -->|Forward| OFFER

    ANSWER -->|Route to target| ROOM
    ROOM -->|Forward| ANSWER

    ICE -->|Route to target| ROOM
    ROOM -->|Forward| ICE

    LEAVE -->|Leave room| ROOM
    ROOM -->|Notify all| USER_LEFT
```

---

## Négociation multi-utilisateurs (3+ participants)

```mermaid
sequenceDiagram
    participant A as Client A<br/>(Premier)
    participant S as Server
    participant B as Client B<br/>(Deuxième)
    participant C as Client C<br/>(Troisième)

    Note over A,C: A est déjà dans la room

    A->>S: JOIN (A)
    S->>A: USER_JOINED (existingUsers: [])

    Note over A,C: B rejoint - A initie vers B

    B->>S: JOIN (B)
    S->>B: USER_JOINED (existingUsers: [A])
    S->>A: USER_JOINED (B, existingUsers: [])

    A->>A: Je suis déjà là, B vient d'arriver
    A->>A: shouldInitiate = true (je suis plus ancien)
    A->>S: OFFER (A -> B)
    S->>B: OFFER (A -> B)
    B->>S: ANSWER (B -> A)
    S->>A: ANSWER (B -> A)

    Note over A,C: C rejoint - A et B initient vers C

    C->>S: JOIN (C)
    S->>C: USER_JOINED (existingUsers: [A, B])
    S->>A: USER_JOINED (C, existingUsers: [])
    S->>B: USER_JOINED (C, existingUsers: [])

    par A -> C
        A->>S: OFFER (A -> C)
        S->>C: OFFER (A -> C)
        C->>S: ANSWER (C -> A)
        S->>A: ANSWER (C -> A)
    and B -> C
        B->>S: OFFER (B -> C)
        S->>C: OFFER (B -> C)
        C->>S: ANSWER (C -> B)
        S->>B: ANSWER (C -> B)
    end

    Note over A,C: Résultat: Mesh complet A<->B<->C<->A
```

---

## ICE Candidate Buffering

```mermaid
flowchart TB
    subgraph "Problème"
        P1[ICE candidates arrivent<br/>AVANT création PeerConnection]
        P2[setRemoteDescription pas encore appelé]
    end

    subgraph "Solution: Buffer"
        RECEIVE[Recevoir ICE candidate]
        CHECK{PeerConnection<br/>existe ?}
        BUFFER[Stocker dans<br/>pendingIceCandidates]
        ADD[addIceCandidate()]

        PC_CREATED[PeerConnection créé]
        FLUSH[Flush buffer:<br/>ajouter tous les<br/>pending candidates]
    end

    RECEIVE --> CHECK
    CHECK -->|Non| BUFFER
    CHECK -->|Oui| ADD

    PC_CREATED --> FLUSH
    BUFFER -.-> FLUSH
    FLUSH --> ADD
```

---

## Gestion des erreurs

```mermaid
flowchart TB
    subgraph "Erreurs possibles"
        E1[Permission refusée]
        E2[Pas de caméra/micro]
        E3[WebSocket déconnecté]
        E4[ICE failed]
        E5[Peer disconnected]
    end

    subgraph "Handling"
        H1[CallState.Error<br/>"Permission denied"]
        H2[CallState.Error<br/>"No device found"]
        H3[Tentative reconnexion<br/>puis Error]
        H4[Fallback TURN<br/>ou Error]
        H5[Retirer de remoteVideoTracks]
    end

    subgraph "Recovery"
        R1[Afficher message<br/>Retour Idle]
        R2[Afficher message<br/>Retour Idle]
        R3[Reconnexion auto<br/>ou retour Idle]
        R4[Reconnexion auto<br/>ou retour Idle]
        R5[Continuer appel<br/>sans ce peer]
    end

    E1 --> H1 --> R1
    E2 --> H2 --> R2
    E3 --> H3 --> R3
    E4 --> H4 --> R4
    E5 --> H5 --> R5
```

---

## Timeline d'un appel réussi

```mermaid
gantt
    title Timeline d'établissement d'un appel WebRTC
    dateFormat X
    axisFormat %s

    section Permissions
    Request permissions     :p1, 0, 1
    Get user media          :p2, after p1, 1

    section Signaling
    WebSocket connect       :s1, after p2, 1
    Send JOIN              :s2, after s1, 0
    Receive USER_JOINED    :s3, after s2, 1

    section WebRTC Setup
    Create PeerConnection   :w1, after s3, 0
    Add local tracks        :w2, after w1, 0
    Create Offer           :w3, after w2, 1
    Set local description  :w4, after w3, 0

    section Offer/Answer
    Send Offer via signaling:o1, after w4, 1
    Receive Answer         :o2, after o1, 2

    section ICE
    Gather ICE candidates  :i1, after w4, 3
    Exchange ICE          :i2, after o1, 2
    ICE connection check  :i3, after i2, 1

    section Connected
    P2P Media flow        :c1, after i3, 5
```

---

## Résumé des messages

| Message | Direction | Champs | Description |
|---------|-----------|--------|-------------|
| `join` | Client -> Server | `userId` | Rejoindre une room |
| `user-joined` | Server -> Client | `userId`, `existingUsers` | Notification d'arrivée |
| `offer` | Client -> Server -> Client | `userId`, `targetUserId`, `sdp` | Proposition de session |
| `answer` | Client -> Server -> Client | `userId`, `targetUserId`, `sdp` | Réponse à l'offre |
| `ice-candidate` | Client -> Server -> Client | `userId`, `targetUserId`, `candidate`, `sdpMid`, `sdpMLineIndex` | Candidat ICE |
| `leave` | Client -> Server | `userId` | Quitter la room |
| `user-left` | Server -> Client | `userId` | Notification de départ |
| `error` | Server -> Client | `message` | Message d'erreur |
