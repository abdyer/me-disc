# Which tools do we build with, and how do you install and test the app?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: open
Blocked by: none

## Question

Which language, libraries, project structure and minimum Android and Wear OS versions does me-disc use, and how does it get onto the two devices?

- The devices are a Pixel 8 and a Pixel Watch 3. No other device needs support.
- Known: Android Studio and the Android SDK are installed on the Mac of the user.
- Compare a direct install from the Mac with a private test track on Google Play. Include how the watch app installs and how updates occur.
- Decide which parts have automatic tests, and how to test GPS behavior without a visit to a course.
- From [ticket 03](03-google-map-limits.md): keep the Google API key out of git, restrict it to the signing certificate of each build, and do not use a map ID. Decide how the project does this.
