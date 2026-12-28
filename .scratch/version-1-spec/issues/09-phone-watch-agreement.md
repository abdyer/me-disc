# How do the phone and the watch agree after a lost connection?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: 02, 04

## Question

What are the rules that keep the round correct when the watch and the phone lose their connection and then connect again?

- The phone holds the only official copy of the round. The watch saves its marks and score changes until it can send them.
- What occurs if the player changes the same hole on both devices during the lost connection?
- What occurs if the player finishes the round on the phone before the watch sends its marks?
- What does the watch show while it has no connection?
- How do the devices prevent the same mark from being added two times?
- From [ticket 04](04-rules-of-a-throw.md): the watch sends all actions in order: marks, penalties, +, −, Undo and end taps. Undo is on both devices, so decide which device can reverse which action. A throw can get its position up to 10 seconds after it counts.
- From [ticket 05](05-what-is-a-course.md): can the player mark a tee or a basket on the watch, or only on the phone? If the watch can do it, it must also send those marks after a lost connection.
- From [ticket 06](06-backup-without-a-server.md): what does the watch do with marks that it did not send, if an import or a restore replaced the round on the phone?

## Answer

The user confirmed these rules on 2026-12-27.

**The watch saves and numbers each action, and the phone applies each action one time, in order. If both devices changed the same hole and the scores are different, the player chooses the correct version.**

### Actions and duplicates

1. The watch saves each action before it shows the result. The actions are: mark, penalty, +, −, Undo, end tap, and the first mark of a tee or a basket. The watch also saves, numbers and sends the answers to the fairway and putt questions, but Undo ignores them. [Ticket 11](11-watch-screens.md) added these answers.
2. Each action has a unique ID, a number, its round and its hole. The phone applies the actions of the watch in number order, and waits if a number is missing.
3. The phone ignores an ID that it already has. The watch deletes an action only after the phone confirms that it saved it.
4. A throw counts immediately. Its position can come later, with the ID of the mark. If the mark was reversed, the phone ignores the position.
5. While the devices are connected, the 5-second rule for double marks applies to both devices together.

### Changes to the same hole

6. If only one device changed a hole, the app uses those changes.
7. There is a conflict if each device changed the hole before it received the change from the other device.
   - **Same hole score:** the app uses the watch version and does not ask. A lie that the player moved on the phone during that time is lost. This is an accepted limit.
   - **Different hole scores:** both devices ask, for example, "Hole 5: watch 4, phone 3. Which is correct?". The player chooses one full version. If neither is correct, the player chooses one and corrects it.
8. The player can continue to play before the answer. The hole uses the watch version and has a "check" sign. The app asks again when the player finishes the round.
9. New taps on that hole go into the watch version, and the question shows the new score. If the player answers on both devices, the first answer that the phone saves counts.

The app does not add the two versions together, because it cannot know if both devices recorded the same throw.

### A round that is finished before the watch sends its marks

10. The phone adds the late marks to the finished round, calculates the scores again, and tells the player, for example "The watch added 3 throws to holes 17 and 18". The round stays finished. Rule 7 applies to a conflict.
11. If the watch is not connected when the player finishes the round, the phone shows "The watch possibly has marks that it did not send". The player can still finish.

### The watch without a connection

12. The normal screen stays: the hole, the score and the distance to the basket. A small "no phone" sign shows the number of actions that are not sent, for example "3 waiting". There is no vibration and no message. The watch already has the course positions and the pars, and its marks use its own GPS.

### Undo

13. Undo reverses the newest action of the hole that the device shows, from either device. During a lost connection, a device cannot reverse an action that it did not receive. Two Undo taps for the same action reverse it one time. Undo also reverses a correction on the phone, from either device.

### Additions from ticket 12

- Each device sends the hole that it shows. [Ticket 12](12-phone-screens.md) gives the rules for the hole on each device.
- If the player deletes a round, rule 17 applies to the waiting actions of that round.

### Additions after the tickets

The user confirmed these two decisions on 2026-12-27.

- **Different app versions:** if the phone app and the watch app have different versions, the phone shows "Update both apps", and the watch cannot join a new round. The watch keeps the marks that it did not send, and sends them after the update.
- **Undo of a second mark:** Undo also reverses a second mark of a tee or a basket ("It moved" or "Correct the position"), the same as each other change.

### Tees and baskets

14. The watch can do the first mark of a tee or a basket, and sends it as all other actions. A second mark ("It moved" or "Correct the position") is only on the phone.
15. If both devices did the first mark during a lost connection, the phone keeps its own position and tells the player.

### After an import or a restore

16. If the new data contains the round, the normal rules apply. If the new data does not have some earlier actions of the watch, the watch sends its full version of the hole, and rule 7 applies.
17. If the new data does not contain the round, the phone shows, for example, "The watch has 3 throws for a round that is not in the app", with "Delete" and "Later". With "Later", the watch keeps the marks. The marks never go into a different round.

### Examples

M = mark, B = In the basket. "Start" is the hole score that both devices had before the connection was lost. The number in parentheses is the hole score on that device.

| # | Start | Watch | Phone | Result |
|---|---|---|---|---|
| 1 | 0 | M, M, B (3) | No change | 3 |
| 2 | 1 | M, B (3) | + (2) | The app asks: watch 3 or phone 2 |
| 3 | 1 | M (2) | + (2) | 2, from the watch version, with no question |
| 4 | Hole 3: 4. Hole 5: 0. | Hole 5: M, M, B (3) | Hole 3: − (3) | Hole 3 is 3, and hole 5 is 3 |
| 5 | Hole 18: 0 | M, M, B (3) | The player finishes the round | Hole 18 changes from 0 to 3, and the round stays finished |
| 6 | 0 | M (1), sent two times | No change | 1 |
| 7 | 1 | Undo (0) | Undo (0) | 0 |
| 8 | 1 | M, Undo (1), received in the wrong order | No change | 1 |
| 9 | 0 | M (1), with no position after 10 seconds | No change | 1, with an unplaced throw |
| 10 | 0 | Penalty OB Here, M, B (4) | No change | 4 |
| 11 | 0, connected | M | M, 3 seconds later | 1 |
| 12 | 2 | M (3) | An import removed the round | No round changes. The phone asks: Delete or Later |

### Facts about the Data Layer API

- **Lost connection:** an app can write a data item without a connection. The system sends it when the connection returns. A message (`MessageClient`) goes only to a connected device, and the system does not send it again. Thus the actions must be data items.
- **Order:** the documentation gives an order only for updates to the same path. It gives no order for different data items. Thus the app needs the numbers in rule 2.
- **One item for each action:** a data item holds the current value of its path. The app must not depend on receiving each earlier value of one path. Thus each action has its own path.
- **Ownership:** the documentation warns about changes to one data item from two devices, and recommends that only the creator changes it. Thus the watch writes and deletes the actions, and the phone writes the official round and its confirmations.
- **Delay:** the system can delay a data item by up to 30 minutes, unless the app calls `setUrgent()`. All actions and round updates must call it.
- **Size:** a data item can have a maximum of 100 KB.
- **Connection state:** `CapabilityClient` with `FILTER_REACHABLE` and its listener give the reachable devices that have the app. Use it for the "no phone" sign only. Use the confirmations of the phone, and not this state, to know if an action arrived.
- **Cloud:** if Bluetooth is not available, the data can go through the Google cloud with end-to-end encryption. "Connected" thus does not mean that the phone is near.
- **Return of the connection:** in some conditions, this can take up to 4 minutes.
- **Signature:** the phone app and the watch app must have the same package name and the same signature.

These facts come from the documentation. No test on the two devices was done.

### Sources

- [Data Layer overview](https://developer.android.com/training/wearables/data/overview): Bluetooth, cloud, package name and signature.
- [Sync data items](https://developer.android.com/training/wearables/data/data-items): lost connection, 100 KB limit, and `setUrgent()`.
- [Client types and messages](https://developer.android.com/training/wearables/data/client-types): messages have no retry, and data items are persistent.
- [Discover devices](https://developer.android.com/training/wearables/data/discover-devices): reachable and nearby devices, and the 4 minutes.
- [`DataClient` reference](https://developers.google.com/android/reference/com/google/android/gms/wearable/DataClient): writes without a connection, and ownership of data items.
- [`PutDataRequest` reference](https://developers.google.com/android/reference/com/google/android/gms/wearable/PutDataRequest): order of updates to the same path.
- [`MessageClient` reference](https://developers.google.com/android/reference/com/google/android/gms/wearable/MessageClient): messages go only to connected devices.
- [`CapabilityClient` reference](https://developers.google.com/android/reference/com/google/android/gms/wearable/CapabilityClient): connection state.
