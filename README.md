# Lethe

*Lethe is the river of forgetfulness in the Greek underworld. Words dissolve on screen as if in
its waters, yet remain whole in the note.*

![Lethe demo showing words being typed and fading after a space](docs/fade-mode.gif)

A minimalist note-taking app for Android. In fade mode, only the word you are typing is visible:
after a space, it fades away. The full text appears once you leave the mode.

## Features

- Fade mode shows one word at a time above the keyboard. Finished words fade away and can no longer be edited.
- The note list, editor and fade mode follow the system light or dark theme.
- Copy the full note in one tap, share it as plain text, or delete it from the editor.
- Continue writing in fade mode from any open note.
- Note list with creation date and time.
- "New entry" shortcut on a long press of the app icon.
- Portrait orientation only.

## Privacy

- Faded words cannot be deleted or changed, and the cursor cannot be moved back.
- Lethe asks the keyboard to turn off personalized learning while you type.
- Screen content is hidden in the Recents view.
- Android can transfer notes directly to a new Android device. Notes are excluded from Android cloud backups.
- The app does not use the network and requests no permissions.

## Storage

Each note is stored as a UTF-8 text file in the app's internal storage:
`files/notes/<timestamp>.txt`, where `timestamp` is the creation time in milliseconds.
Changes are saved automatically. If a save fails, the editor keeps your changes on screen
and offers a retry. The previous saved copy stays intact.

## Building

Install OpenJDK 25 and Android SDK Platform 37. Set `JAVA_HOME` to the JDK directory
and `ANDROID_HOME` to the Android SDK directory.

```bash
bash ./gradlew assembleDebug
bash ./gradlew assembleRelease
```

On Windows, use `.\gradlew.bat assembleDebug` or `.\gradlew.bat assembleRelease`.
The APKs are written to `app/build/outputs/apk/`. The release APK is unsigned.

In Android Studio: Build → Generate App Bundles or APKs → Generate APKs.

## Technical details

| Parameter | Value |
|---|---|
| Language | Java 17 |
| minSdk / targetSdk / compileSdk | 33 / 36 / 37 |
| Build | Android Gradle Plugin 9.5, Gradle 9.6 |

## Structure

| Class | Purpose |
|---|---|
| `MainActivity` | Note list |
| `WriteActivity` | Fade mode |
| `NoteActivity` | Viewing and editing a note |
| `NoteStore` | Reading and writing note files |
| `TrapEditText` | Input field whose cursor always stays at the end of the text |
| `Ui` | Date formatting and word counts |

## Third-party assets

The Carlito font is distributed under the SIL Open Font License 1.1. Its
[license](app/src/main/assets/licenses/Carlito-OFL.txt) is included in the APK.
