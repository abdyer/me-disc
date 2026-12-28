# How do you back up your rounds without a server?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: none

## Question

How do the rounds and courses of the user stay safe if the phone is lost, replaced or reset?

- Compare Android automatic backup, a file that the user exports, and a file in Google Drive.
- Decide how often a backup occurs, and if the user must do something.
- Decide the file format, and how the user restores the data.
- From [ticket 03](03-google-map-limits.md): a backup or an export contains positions only, and no map pictures.

## Answer

The user confirmed these decisions on 2026-12-27.

**Version 1 uses two methods: Android automatic backup, and an export file that the user makes.** The automatic backup needs no work. The export file is the second copy, for the case where the automatic restore fails.

### Comparison of the methods

| Method | Work of the user | Advantages | Disadvantages | Decision |
|---|---|---|---|---|
| Android automatic backup | None, if backup is on in the phone settings | Occurs about each day. Android restores the data when the app is installed, also with `adb install`. | Keeps only the newest copy. The user cannot open it. It can stop with no message. | Use |
| Export file | Tap Export and choose a destination | The user can read it, and can keep many copies. It does not depend on the signing key. | Only as new as the last export. | Use |
| File in Google Drive through the Google API | Sign in one time | Automatic, and the user can see the file. | Needs a Google Cloud project, an OAuth client for each signing certificate, and more code. | Do not use |

The user can still put the export file in Google Drive, through the share menu.

### Automatic backup

- Android does a backup when at least 24 hours have elapsed since the last one, the phone is idle, and Wi-Fi is connected. Usually this is each night.
- The backup contains all rounds, throws and courses. It contains no map pictures.
- **Size limit:** the Auto Backup page says 25 MB for each app, but the test page says 2 MB for a cloud backup. The estimate for a round is 10 to 20 KB, thus 2 MB is about 100 rounds or more. This is an estimate, not a measurement.
- If the data is too large, Android calls `onQuotaExceeded()` and keeps the previous backup.
- **Signing key:** Android does not restore the data if the signing key of the installed app does not match the key of the backup. All builds with real rounds must use the same key, and the user must keep a copy of the key away from the Mac.

### Export

- One JSON file contains all rounds, throws and courses, and a format version number. It contains positions only, and no map pictures.
- The file also contains the IDs of the watch actions that the phone saved, so that the phone does not add an action two times after an import. This requirement comes from [ticket 09](09-phone-watch-agreement.md).
- The Export button opens the Android share menu. The user chooses the destination, for example Google Drive.
- The app cannot confirm that the copy arrived. It saves the date on which the share menu opened as the date of the last export.
- After 5 finished rounds without an export, the phone shows a small reminder. The user can ignore it. It never shows during a round.
- An export during a round is permitted. It contains the unfinished round, and the round can continue after a restore.

### Backup state in the settings screen

- The date of the last export.
- The last date on which Android asked the app for its data. This date does not prove that the upload was successful.
- A warning if that date is more than 14 days old, or if Android said that the data is too large.

The app needs a custom `BackupAgent` with `android:fullBackupOnly="true"` to get these events.

### Restore

1. **New or reset phone, automatic:** during the phone setup, the user signs in to the same Google account and chooses the old backup. Then the user installs the app, and Android restores the data before the first start. If the user does not choose a backup in the phone setup, a new phone has no automatic restore.
2. **If the automatic restore fails:** the app is empty, and its first screen offers "Import a file". The user chooses the export file.

**Import when the phone already has data:**

- The import replaces all data. It does not merge.
- Before the import, the app shows the number of rounds in the file and on the phone, and warns about rounds that are not in the file. The user must confirm.
- The app first saves the old data as one safety copy on the phone. The user can go back to it. [Ticket 12](12-phone-screens.md) made this an exchange: the current data becomes the new safety copy.
- Import is not available during a round.

**Different versions:**

- Each app version reads all older export files and older automatic backups, and converts the data.
- An older app refuses a newer export file with the message "Update the app first", and changes nothing.
- An older app does not get a newer automatic backup. This is the Android default, so keep `android:restoreAnyVersion` as `false`.

### Tests before the first real round

Only a test on the Pixel 8 can prove the restore for an app that is installed directly. Version 1 is not ready until both tests are successful with a test round:

1. Do an automatic backup, remove the app, install it again, and examine the data.
2. Export to Google Drive, remove the app, install it again, import the file, and examine the data.

The first test uses one phone. It does not prove a restore onto a different phone. The test also shows the real size limit, if Android writes it in the log.

### Sources

- [Back up user data with Auto Backup](https://developer.android.com/identity/data/autobackup): contents, 25 MB limit, schedule, restore, `adb install`, and `BackupAgent`.
- [Test backup and restore](https://developer.android.com/identity/data/testingbackup): test procedure, and the 2 MB limit.
- [Back up key-value pairs](https://developer.android.com/identity/data/keyvaluebackup) and [`<application>` manifest element](https://developer.android.com/guide/topics/manifest/application-element): app versions and `restoreAnyVersion`.
- [`BackupAgent` reference](https://developer.android.com/reference/android/app/backup/BackupAgent): `onFullBackup()` and `onQuotaExceeded()`.
- [`PerformUnifiedRestoreTask.java`](https://github.com/aosp-mirror/platform_frameworks_base/blob/master/services/backup/java/com/android/server/backup/restore/PerformUnifiedRestoreTask.java): the version check and the signing key check. The documentation pages do not give the signing key rule. The code of the Pixel 8 can be different from this public copy.
- [Access documents and other files](https://developer.android.com/training/data-storage/shared/documents-files): the file picker. The documentation does not say if the picker can write to a Google Drive folder.
- [Authorize access to Google user data](https://developer.android.com/identity/authorization): the Drive API needs a Google Cloud project and the SHA-1 of the signing certificate.
