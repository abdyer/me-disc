# How do the phone and the watch agree after a lost connection?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: open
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
