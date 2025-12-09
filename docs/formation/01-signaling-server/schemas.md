# Schémas du Module Signaling Server

## Architecture du serveur

```mermaid
graph TB
    subgraph "Clients"
        C1[Client 1<br/>WebSocket]
        C2[Client 2<br/>WebSocket]
        C3[Client 3<br/>WebSocket]
    end

    subgraph "Ktor Server"
        subgraph "Plugins"
            WS[WebSocket Plugin<br/>pingPeriod: 15s]
            CORS[CORS Plugin<br/>anyHost]
            JSON[ContentNegotiation<br/>JSON]
        end

        subgraph "Routes"
            HEALTH[GET /health]
            SIGNALING[WS /signaling/{roomId}]
        end

        subgraph "Business Logic"
            ROUTER[Message Router<br/>handleMessage()]
            ROOM[RoomManager]
        end
    end

    C1 <--> SIGNALING
    C2 <--> SIGNALING
    C3 <--> SIGNALING

    SIGNALING --> ROUTER
    ROUTER --> ROOM
    ROOM -->|broadcast| SIGNALING
```

---

## Diagramme de classes : SignalingMessage

```mermaid
classDiagram
    class SignalingMessage {
        <<sealed>>
        +type: String
    }

    class Join {
        +type: String = "join"
        +userId: String
    }

    class Offer {
        +type: String = "offer"
        +userId: String
        +targetUserId: String
        +sdp: String
    }

    class Answer {
        +type: String = "answer"
        +userId: String
        +targetUserId: String
        +sdp: String
    }

    class IceCandidate {
        +type: String = "ice-candidate"
        +userId: String
        +targetUserId: String
        +candidate: String
        +sdpMid: String?
        +sdpMLineIndex: Int?
    }

    class Leave {
        +type: String = "leave"
        +userId: String
    }

    class UserJoined {
        +type: String = "user-joined"
        +userId: String
        +existingUsers: List~String~
    }

    class UserLeft {
        +type: String = "user-left"
        +userId: String
    }

    class Error {
        +type: String = "error"
        +message: String
    }

    SignalingMessage <|-- Join
    SignalingMessage <|-- Offer
    SignalingMessage <|-- Answer
    SignalingMessage <|-- IceCandidate
    SignalingMessage <|-- Leave
    SignalingMessage <|-- UserJoined
    SignalingMessage <|-- UserLeft
    SignalingMessage <|-- Error
```

---

## Diagramme de classes : RoomManager

```mermaid
classDiagram
    class RoomManager {
        -rooms: ConcurrentHashMap~String, Map~String, Participant~~
        +getStats(): Stats
        +joinRoom(roomId, userId, session): List~String~
        +leaveRoom(roomId, userId)
        +getParticipant(roomId, userId): Participant?
        +getOtherParticipants(roomId, excludeUserId): List~Participant~
        +getRoomParticipants(roomId): List~Participant~
        +broadcastToRoom(roomId, message, excludeUserId?)
        +sendToUser(roomId, userId, message)
    }

    class Participant {
        +userId: String
        +session: WebSocketSession
    }

    class Stats {
        +activeRooms: Int
        +totalParticipants: Int
        +rooms: List~RoomInfo~
    }

    class RoomInfo {
        +roomId: String
        +participants: Int
    }

    RoomManager "1" --> "*" Participant : manages
    RoomManager --> Stats : produces
    Stats --> RoomInfo : contains
```

---

## Séquence : Join Room

```mermaid
sequenceDiagram
    participant C as Client
    participant R as SignalingRoutes
    participant RM as RoomManager

    C->>R: WebSocket connect<br/>/signaling/ABC
    R->>R: Extract roomId = "ABC"

    C->>R: {"type": "join", "userId": "user-1"}
    R->>R: Parse message as Join

    R->>RM: joinRoom("ABC", "user-1", session)
    RM->>RM: Get or create room "ABC"
    RM->>RM: Store participant
    RM-->>R: existingUsers = []

    R->>C: {"type": "user-joined",<br/>"userId": "user-1",<br/>"existingUsers": []}

    Note over C,RM: Second client joins

    C->>R: {"type": "join", "userId": "user-2"}
    R->>RM: joinRoom("ABC", "user-2", session)
    RM-->>R: existingUsers = ["user-1"]

    R->>C: {"type": "user-joined",<br/>"userId": "user-2",<br/>"existingUsers": ["user-1"]}

    R->>RM: broadcastToRoom("ABC", userJoined, exclude="user-2")
    RM->>C: {"type": "user-joined",<br/>"userId": "user-2",<br/>"existingUsers": []}
```

---

## Séquence : Offer/Answer Exchange

```mermaid
sequenceDiagram
    participant A as Client A
    participant S as Server
    participant B as Client B

    Note over A,B: A envoie une offre à B

    A->>S: {"type": "offer",<br/>"userId": "A",<br/>"targetUserId": "B",<br/>"sdp": "v=0..."}

    S->>S: Parse message
    S->>S: RoomManager.sendToUser("B", message)

    S->>B: {"type": "offer",<br/>"userId": "A",<br/>"targetUserId": "B",<br/>"sdp": "v=0..."}

    Note over A,B: B répond avec une answer

    B->>S: {"type": "answer",<br/>"userId": "B",<br/>"targetUserId": "A",<br/>"sdp": "v=0..."}

    S->>S: Parse message
    S->>S: RoomManager.sendToUser("A", message)

    S->>A: {"type": "answer",<br/>"userId": "B",<br/>"targetUserId": "A",<br/>"sdp": "v=0..."}
```

---

## Séquence : ICE Candidate Exchange

```mermaid
sequenceDiagram
    participant A as Client A
    participant S as Server
    participant B as Client B

    Note over A,B: Échange des ICE Candidates (bidirectionnel)

    par A envoie ses candidates
        A->>S: {"type": "ice-candidate",<br/>"userId": "A",<br/>"targetUserId": "B",<br/>"candidate": "candidate:...",<br/>"sdpMid": "0",<br/>"sdpMLineIndex": 0}
        S->>B: Forward ice-candidate

        A->>S: {"type": "ice-candidate", ...}
        S->>B: Forward ice-candidate
    and B envoie ses candidates
        B->>S: {"type": "ice-candidate",<br/>"userId": "B",<br/>"targetUserId": "A",<br/>"candidate": "candidate:...",<br/>"sdpMid": "0",<br/>"sdpMLineIndex": 0}
        S->>A: Forward ice-candidate

        B->>S: {"type": "ice-candidate", ...}
        S->>A: Forward ice-candidate
    end

    Note over A,B: Connexion P2P établie
```

---

## Séquence : Leave Room

```mermaid
sequenceDiagram
    participant A as Client A (leaving)
    participant S as Server
    participant B as Client B
    participant C as Client C

    Note over A,C: A quitte la room (volontairement)

    A->>S: {"type": "leave", "userId": "A"}
    S->>S: RoomManager.leaveRoom("ABC", "A")

    S->>B: {"type": "user-left", "userId": "A"}
    S->>C: {"type": "user-left", "userId": "A"}

    A->>S: WebSocket close

    Note over A,C: Alternative : A se déconnecte brutalement

    A--xS: Connection lost

    S->>S: finally block triggered
    S->>S: RoomManager.leaveRoom("ABC", "A")

    S->>B: {"type": "user-left", "userId": "A"}
    S->>C: {"type": "user-left", "userId": "A"}
```

---

## Flow de traitement des messages

```mermaid
flowchart TB
    START[WebSocket Frame reçu]
    PARSE[Extraire text]
    JSON[Décoder JSON]

    TYPE{Type de message?}

    JOIN[handleJoin]
    OFFER[handleOffer]
    ANSWER[handleAnswer]
    ICE[handleIceCandidate]
    LEAVE[handleLeave]
    ERROR[sendError]

    JOIN_ROOM[RoomManager.joinRoom]
    SEND_USER_JOINED[Send user-joined]
    BROADCAST[Broadcast to others]

    ROUTE[RoomManager.sendToUser]

    START --> PARSE
    PARSE --> JSON

    JSON -->|Success| TYPE
    JSON -->|Failure| ERROR

    TYPE -->|join| JOIN
    TYPE -->|offer| OFFER
    TYPE -->|answer| ANSWER
    TYPE -->|ice-candidate| ICE
    TYPE -->|leave| LEAVE
    TYPE -->|unknown| ERROR

    JOIN --> JOIN_ROOM
    JOIN_ROOM --> SEND_USER_JOINED
    SEND_USER_JOINED --> BROADCAST

    OFFER --> ROUTE
    ANSWER --> ROUTE
    ICE --> ROUTE

    LEAVE --> BROADCAST
```

---

## Structure des données en mémoire

```mermaid
graph TB
    subgraph "RoomManager.rooms (ConcurrentHashMap)"
        subgraph "Room 'ABC'"
            P1["'user-1' → Participant(userId, session)"]
            P2["'user-2' → Participant(userId, session)"]
        end

        subgraph "Room 'XYZ'"
            P3["'user-3' → Participant(userId, session)"]
            P4["'user-4' → Participant(userId, session)"]
            P5["'user-5' → Participant(userId, session)"]
        end
    end

    style P1 fill:#c8e6c9
    style P2 fill:#c8e6c9
    style P3 fill:#bbdefb
    style P4 fill:#bbdefb
    style P5 fill:#bbdefb
```

---

## Gestion des erreurs

```mermaid
flowchart TB
    subgraph "Erreurs possibles"
        E1[JSON invalide]
        E2[Type inconnu]
        E3[Utilisateur non trouvé]
        E4[Room n'existe pas]
        E5[WebSocket fermé]
    end

    subgraph "Handling"
        H1[Parse error → Send error message]
        H2[Unknown type → Send error message]
        H3[User not found → Message silently dropped]
        H4[Room not found → Message silently dropped]
        H5[Session closed → finally block cleanup]
    end

    E1 --> H1
    E2 --> H2
    E3 --> H3
    E4 --> H4
    E5 --> H5
```

---

## Configuration WebSocket

```mermaid
graph LR
    subgraph "Configuration"
        PING[pingPeriod = 15 seconds]
        TIMEOUT[timeout = 15 seconds]
        MAX_SIZE[maxFrameSize = Long.MAX_VALUE]
    end

    subgraph "Lifecycle"
        CONNECT[Client connects]
        PING_PONG[Server sends PING<br/>Client responds PONG]
        TIMEOUT_CHECK[No PONG received?]
        CLOSE[Close connection]
    end

    CONNECT --> PING_PONG
    PING_PONG -->|Every 15s| PING_PONG
    PING_PONG --> TIMEOUT_CHECK
    TIMEOUT_CHECK -->|Timeout| CLOSE
```
