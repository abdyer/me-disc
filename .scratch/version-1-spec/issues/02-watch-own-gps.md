# How does the watch use its own GPS while it is connected to the phone?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:research
Type: research
Status: open
Blocked by: none

## Question

How does an app on a Pixel Watch 3 get a position from the GPS of the watch, and not from the phone, while the two are connected?

- This is a possible problem, not a confirmed fact: a connected watch can possibly use the position of the phone to save battery. If the phone is in a bag, each lie would then be wrong. Confirm it in the Android documentation.
- Compare the available location sources on Wear OS. Include Health Services if it applies.
- Find how an app keeps the GPS ready for a full round, and which permissions and services this needs.
- State how the app can know which device gave a position, and how large its error is.
