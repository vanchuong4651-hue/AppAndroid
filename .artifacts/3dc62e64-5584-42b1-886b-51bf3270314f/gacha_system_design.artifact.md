# Gacha & Trading System Design

This document outlines the Firestore collection structure and relationships for the Meme Card system.

## Firestore Database Schema

### `cards` (Root Collection)
Master list of all available cards in the game.
```json
{
  "cardId": "string",
  "name": "string",
  "imageUrl": "string",
  "rarity": "string", // Common, Uncommon, Rare, Epic, Legendary, Mythic
  "buffPercent": "number", // e.g., 5 for +5% Dragon Tokens
  "description": "string"
}
```

### `users` (Root Collection)
Extending existing user data with economy fields.
```json
{
  "userId": "string",
  "dragonTokens": "number",
  "stats": {
    "quizzesSolved": "number",
    "totalGachaRolls": "number"
  }
}
```

### `inventories` (Root Collection)
Mapping users to their card instances.
```json
{
  "userId": "string",
  "ownedCards": [
    {
      "instanceId": "string", // Unique UUID for this specific card copy
      "cardId": "string",
      "acquiredAt": "timestamp",
      "isLocked": "boolean" // To prevent accidental trading
    }
  ]
}
```

### `market_trades` (Root Collection)
Public listings on the marketplace.
```json
{
  "listingId": "string",
  "sellerId": "string",
  "cardInstanceId": "string",
  "cardId": "string",
  "price": "number",
  "status": "string", // ACTIVE, SOLD, CANCELLED
  "createdAt": "timestamp"
}
```

### `direct_trades` (Root Collection)
Private 1-on-1 trade requests.
```json
{
  "tradeId": "string",
  "senderId": "string",
  "receiverId": "string",
  "senderOfferedCardId": "string", // instanceId
  "receiverRequestedCardId": "string", // instanceId (optional if asking for tokens)
  "tokenPrice": "number",
  "status": "string" // PENDING, ACCEPTED, REJECTED, EXPIRED
}
```
