# Xadrez

**English** | [Português (Brasil)](docs/README.pt-BR.md)

A chess app for Android and iPhone made to **feel good to play**: pieces that hop, glide and land with sound and vibration, captures with impact, everything fast and responsive.

The feel was inspired by Duolingo's chess. Art, sounds, characters and code are all original; nothing was copied from their app.

## Install

Download the file for your phone from the [latest release](https://github.com/batatinhafcbatatinha-pixel/xadrez/releases/latest).

- **Android** 8.0 or newer (arm64): open the `.apk` on the phone.
- **iPhone and iPad** with iOS 15 or newer: install the `.ipa` with [AltStore](https://altstore.io), [SideStore](https://sidestore.io) or [Sideloadly](https://sideloadly.io). With a free Apple account, the app has to be refreshed every 7 days. The iPhone version is new and still being tested.

## Gallery

The app has two looks, and you can switch between them on the home screen. The screenshots are in Portuguese.

### Original look

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/infantil/inicio.png" width="250" alt="Home"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/infantil/partida.png" width="250" alt="Game against a bot"><br><sub>Game against a bot</sub></td>
    <td align="center"><img src="docs/screenshots/infantil/treinador.png" width="250" alt="Coach"><br><sub>Coach</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/infantil/analise.png" width="250" alt="Game analysis"><br><sub>Game analysis</sub></td>
    <td align="center"><img src="docs/screenshots/infantil/puzzle.png" width="250" alt="Puzzles"><br><sub>Puzzles</sub></td>
    <td align="center"><img src="docs/screenshots/infantil/xeques.png" width="250" alt="Three-check mode"><br><sub>Three-check mode</sub></td>
  </tr>
</table>

### Sober look

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/sobrio/inicio.png" width="250" alt="Home"><br><sub>Home</sub></td>
    <td align="center"><img src="docs/screenshots/sobrio/partida.png" width="250" alt="Game against a bot"><br><sub>Game against a bot</sub></td>
    <td align="center"><img src="docs/screenshots/sobrio/treinador.png" width="250" alt="Coach"><br><sub>Coach</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/sobrio/analise.png" width="250" alt="Game analysis"><br><sub>Game analysis</sub></td>
    <td align="center"><img src="docs/screenshots/sobrio/puzzle.png" width="250" alt="Puzzles"><br><sub>Puzzles</sub></td>
    <td align="center"><img src="docs/screenshots/sobrio/xeques.png" width="250" alt="Three-check mode"><br><sub>Three-check mode</sub></td>
  </tr>
</table>

## Features

- **Bots with personality**: 6 opponents rated 400 to 2000, each with a face, moods and lines of their own. Beating one unlocks the next. Temperament changes the tone, volume, speed and how long each bot waits before commenting. There is at most one waiting line per turn, and none in the player's last 15 seconds.
- **Coach**: four coaches and eight levels, from 400 to 2200 plus Stockfish with no limits. The bubble shows the move played. The voice comments without reading moves aloud, varies its lines and takes breaks. Both hints are visual. Undo stops the voice and clears the comment.
- **Analysis options**: turn the evaluation bar and live move grading on separately, from the home screen or the gear during a game. Both start off. The bar in the review starts on and has its own switch.
- **Review**: after playing a bot, the coach or a local duel, tap **Analyze game**. It also works in the 11 crazy modes. The destination square takes the color of the grade, with its symbol next to the piece. In duels, accuracy is computed separately for White and Black. Move around with the buttons, the keyboard arrows or the move list, and compare any move with the engine's suggestion.
- **Tricky move (!?)**: inspired by [Chess.com's definition](https://support.chess.com/en/articles/8572705-how-are-moves-classified-what-is-a-blunder-or-brilliant-etc). A good move or an inaccuracy can earn it by creating a fork, a mate threat or a sacrifice that differs from the best line. Difficulty is estimated from a gap of at least one pawn between Stockfish's two best replies, not from player statistics.
- **Puzzles**: about 3,700 problems from the Lichess database, with streaks, hints and a rating. After a wrong move you choose: try again, watch the solution on the board, or skip. Mistakes from your own games against bots and coaches also become puzzles, without leaving the device.
- **Crazy modes**, against a bot or as a duel:
  - **Chess960**: shuffled back rank.
  - **Three-check**: give 3 checks and win.
  - **King of the hill**: take your king to the center.
  - **Crazyhouse**: captured pieces join your side.
  - **Atomic**: every capture explodes.
  - **Antichess**: lose all your pieces.
  - **Horde**: 36 pawns against an army.
  - **Racing kings**: first king to the last rank wins.
  - **Minichess**, **Los Alamos** and **Tinychess**: 5x5, 6x6 and 4x5 boards.
- **Duel**: two players on the same phone. With **Flip**, pieces and coordinates turn to face whoever is about to move, one player at each end of the device.
- **Clock**: bullet, blitz (with increment), long games or no limit.
- **Human pace**: in timed games, bots and coaches think for as long as a person would, calibrated with about 135,000 real Lichess moves. Obvious moves come quickly, hard positions take longer, and no move takes more than 20 seconds. It can be turned off in the settings.
- **Board themes**: Night, Forest, Candy, Wood and Neon, or your own. Pick the color and brightness of each square and each side, plus the shine of the pieces. Coordinates take their color from the theme.
- **Two languages**: interface, lines, voices and move notation in English and Portuguese. The app follows the phone's language the first time, and you can switch on the home screen.
- **Voices**: invented for each character with [VoxCPM2](https://github.com/OpenBMB/VoxCPM) and bundled as FLAC files that play offline. The coach can fall back to Android's text-to-speech if a recording is missing. The sound button keeps separate preferences for bots and coaches.

Everything runs offline, except **Check for updates** in the settings, which looks for a new release on GitHub when you tap it: [Stockfish](https://stockfishchess.org/) plays standard chess and [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) plays the variants, both on the device itself.

## Building

Requires the Android SDK, the NDK and JDK 17. arm64 only.

```sh
bash tools/build_stockfish.sh      # downloads and builds Stockfish for Android (once)
bash tools/build_fairy.sh          # same for Fairy-Stockfish
cd android && ./gradlew assembleDebug
```

The iPhone app needs a Mac: see [ios/README.md](ios/README.md) (in Portuguese). Pushing a `v*` tag makes GitHub Actions build both apps and publish the release.

Kotlin + Jetpack Compose. The board, rules and animations are original code; Stockfish runs as a separate executable on Android and inside the app on iPhone.

## Credits

- [Stockfish](https://github.com/official-stockfish/Stockfish) and [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) (GPL-3.0)
- Puzzles and move times from the [Lichess database](https://database.lichess.org/) (CC0)
- [Nunito](https://fonts.google.com/specimen/Nunito) font (SIL Open Font License)

## License

GPL-3.0.
