# System Architecture Diagrams (PlantUML)

Paste this code into a PlantUML renderer (like [PlantText](https://www.planttext.com/) or the PlantUML IntelliJ plugin) to generate the diagrams for your academic documentation.

## Class Diagram

```plantuml
@startuml
skinparam classAttributeIconSize 0

package "com.chuong.dragonaistudy.model" {
    class Card {
        - cardId: String
        - name: String
        - imageUrl: String
        - rarity: String
        - buffPercent: int
        - description: String
        + getRarityEnum(): Rarity
    }

    enum Rarity {
        COMMON
        UNCOMMON
        RARE
        EPIC
        LEGENDARY
        MYTHIC
        --
        - displayName: String
        - dropRate: double
    }

    class UserInventory {
        - userId: String
        - ownedCards: List<CardInstance>
    }

    class CardInstance {
        - instanceId: String
        - cardId: String
        - acquiredAt: long
        - isLocked: boolean
    }

    class TradeOffer {
        - tradeId: String
        - senderId: String
        - receiverId: String
        - senderOfferedCardInstanceId: String
        - receiverRequestedCardInstanceId: String
        - tokenPrice: int
        - status: String
        - createdAt: long
    }

    enum Status {
        PENDING
        ACCEPTED
        REJECTED
        EXPIRED
        CANCELLED
    }
}

package "com.chuong.dragonaistudy.network" {
    class GachaEngine {
        - db: FirebaseFirestore
        + rollGacha(userId: String, callback: GachaCallback)
        - calculateWeightedRarity(): Rarity
    }

    class TradeService {
        - db: FirebaseFirestore
        + executeDirectTrade(offer: TradeOffer, callback: TradeCallback)
        - findCardInstance(inv: UserInventory, id: String): CardInstance
    }
}

Card +-- Rarity
UserInventory +-- CardInstance
TradeOffer +-- Status
GachaEngine ..> Card : pulls
TradeService ..> TradeOffer : executes
TradeService ..> UserInventory : updates
@enduml
```

## Sequence Diagram: Direct P2P Trade

```plantuml
@startuml
actor "User A (Sender)" as UA
actor "User B (Receiver)" as UB
participant "TradeService" as TS
database "Firebase Firestore" as DB

== Initiation ==
UA -> DB: Create TradeOffer (Status: PENDING)
DB -> UB: Notify Trade Request

== Acceptance ==
UB -> TS: executeDirectTrade(TradeOffer)

== Firestore Transaction (Atomic) ==
activate TS
TS -> DB: runTransaction()
activate DB
DB -> DB: Check Trade Status == PENDING
DB -> DB: Verify User A owns Card A
DB -> DB: Verify User B owns Card B

alt Success
    DB -> DB: Remove Card A from User A Inventory
    DB -> DB: Remove Card B from User B Inventory
    DB -> DB: Add Card B to User A Inventory
    DB -> DB: Add Card A to User B Inventory
    DB -> DB: Update Trade Status = ACCEPTED
    DB -> TS: Transaction Committed
else Failure (Race Condition / Ownership change)
    DB -> TS: Transaction Rollback
end
deactivate DB

TS -> UB: onSuccess() / onError()
TS -> UA: Notify Trade Complete
deactivate TS

@enduml
```
