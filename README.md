# Word Conquest — Android

Native Android port of the Word Conquest (Territory Words) browser game.

## Tech Stack
- **Language**: Kotlin
- **UI**: Jetpack Compose + Compose Canvas
- **State**: ViewModel + StateFlow
- **Async**: Coroutines
- **Dictionary**: Local `dictionary.txt` asset (178k words)
- **Online MP**: Firebase Realtime Database
- **Persistence**: SharedPreferences (options + quest progress)

## Setup

### 1. Open in Android Studio
Open `E:/Coding Projects/WordConquestAndroid/` as an existing project.
Requires Android Studio Hedgehog (2023.1.1) or newer.

### 2. Add Fredoka Font (optional, improves UI)
1. Download `Fredoka_Condensed-SemiBold.ttf` from Google Fonts
2. Place at: `app/src/main/res/font/fredoka_semibold.ttf`
3. In `Type.kt`, uncomment the `FontFamily(Font(...))` line

### 3. Firebase (Online Multiplayer)
1. Create a Firebase project at https://console.firebase.google.com
2. Add an Android app with package name `com.wordconquest`
3. Download `google-services.json` and replace the placeholder at the project root
4. Enable Realtime Database in your Firebase console

### 4. Build & Run
```bash
./gradlew assembleDebug
```
Or use Android Studio → Run (▶).

**Min SDK**: Android 8.0 (API 26)
**Target SDK**: 35

---

## Game Modes
- **PvP** — Two players, same device
- **PvC** — Player vs CPU (Easy/Medium/Expert)
- **Tutorial** — Step-by-step walkthrough
- **Quest Mode** — 16 unique enemies, each with special powers
- **Online** — Real-time multiplayer via Firebase

## Quest Enemies (16 total)
| Enemy | Difficulty | Power |
|-------|-----------|-------|
| Goofy Goat | Easy | None |
| Foolish Flamingo | Easy | 3-letter words only |
| Hip Hop Hippo | Easy | Plays twice per your turn |
| Dastardly Duck | Easy | 20% headstart |
| Sneaky Snake | Medium | Territory hidden until end |
| Rowdy Raccoon | Medium | Scrambles board every 2 turns |
| Tenacious Turtle | Medium | Max strength captures |
| Stretchy Squirrel | Medium | Range of 7 tiles |
| Conceited Condor | Medium | Only CONCEITED+CONDOR letters |
| Restless Rhino | Medium | 15 second timer |
| Nerdy Newt | Medium | Number words only |
| Petty Panda | Expert | Split board |
| Decisive Dog | Expert | Invalid words lose turn |
| Pushy Possum | Expert | Board shoved each turn |
| Professor Penguin | Expert | Scientific terms only |
| Wizardly Walrus | Expert | 3 powerful spells |

## Project Structure
```
app/src/main/
├── java/com/wordconquest/
│   ├── game/           # Core engine: constants, state, territory, AI
│   ├── network/        # Dictionary validation (local + remote fallback)
│   ├── online/         # Firebase multiplayer manager
│   ├── quest/          # Enemy definitions + power engine
│   ├── ui/
│   │   ├── components/ # GameBoard, TurnHeader, GameOverlay, etc.
│   │   ├── screens/    # Menu, Options, Game, Quest, Online, Tutorial
│   │   └── theme/      # Colors, typography (jungle palette)
│   └── viewmodel/      # GameViewModel, QuestViewModel
├── assets/
│   ├── dictionary.txt      # 178k word dictionary
│   ├── scientific_terms.txt
│   └── characters/         # Quest enemy JPG images
└── res/
    └── drawable/           # Background.png + UI button assets
```
