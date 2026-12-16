# Performance

## 2026-12-16: move generation and `Game.play`

The app's own rules code (`android/app/src/main/java/.../rules/`) runs on the main thread: every tap
calls `legalMoves()`, and every move goes through `Game.play()`, which calls `legalMoves()` three or
more times (legality check, SAN, game-over detection) plus a threefold-repetition scan of the whole
history. Stockfish/Fairy-Stockfish do the actual search, in a separate process, so they were not
touched.

Profiling (JFR) showed the time went to allocations, not chess logic:

- `Position.squares` rebuilt a 64-element list (plus intermediate lists) on **every** call, and
  `kingSquareOrNull` / `play()` called it for each king lookup.
- `kingSquareOrNull` and `isAttacked` allocated a new `Piece(...)` for every square compared, plus
  `listOf(-1, 1)` / `setOf(...)` per call; `off()` boxed a `Square?` for every step of every ray.
- `play()` copied the castling set, pocket map and promoted set (and re-filtered the pockets) on
  every move, even in standard chess where pockets/promoted are always empty.
- `Game.computeOutcome()` rebuilt the FEN-based repetition key of **every** past position on every
  move (O(n²) over a game).

Changes (same algorithm, same results):

- `Variant.squares` is computed once per variant; `Position.squares` returns it.
- Hot loops use an index-based `offIndex()` and field comparisons (`side`/`type`) instead of
  allocating `Square?` / `Piece` objects.
- `play()` only copies pockets/promoted pieces when the variant has drops (or the set is non-empty),
  and builds the new castling set in one pass (skipped when there are no rights left).
- `Position.repetitionKey()` is cached per (immutable) position.

| Metric (desktop JVM, median) | Before | After |
|---|---|---|
| perft(4) start position, 197,281 nodes | 2039 ms (97 knps) | 240 ms (823 knps) |
| perft(3) kiwipete, 97,862 nodes | 1010 ms (97 knps) | 76 ms (1294 knps) |
| perft(4) position 3, 43,238 nodes | 553 ms (78 knps) | 30 ms (1446 knps) |
| perft(3) crazyhouse start, 8,902 nodes | 86.9 ms | 9.0 ms |
| perft(3) horde start, 1,274 nodes | 10.4 ms | 1.3 ms |
| perft(3) atomic start, 8,902 nodes | 120.6 ms | 13.6 ms |
| `Game.play` per ply, 22-ply Ruy Lopez | 692 µs | 75 µs |
| `Game.play` per ply, 113-ply game (seeded random) | 1149 µs | 74 µs |
| Rules unit tests (Perft, VariantPerft, Fen, Game, San: 43 tests) | 29.9 s | 9.2 s |

All perft node counts are identical before and after (the existing `PerftTest` and
`VariantPerftTest` pass unchanged, covering standard positions plus all 11 variants).

### Method

The Android Gradle build was not used for the measurements (see below). Instead the `rules/*.kt`
sources plus the rules tests were compiled with the Kotlin 2.4.21 compiler
(`kotlin-compiler-embeddable` from the Gradle cache, `-jvm-target 17`) twice: once from
`git archive HEAD` (before) and once from the working tree (after), and run on Temurin JDK 25 with
`-Xmx512m`:

- a small benchmark `main` (perft on the positions above, 5 repetitions each, median; plus
  `Game.play` on a fixed 22-ply line ×200 and a 113-ply seeded random game ×30);
- `org.junit.runner.JUnitCore` on `PerftTest VariantPerftTest FenTest GameTest SanTest`.

Before/after runs were interleaved (3 rounds of the benchmark, 6 runs of the test suite per build)
because other builds were running on the machine; the table shows the median of the rounds.
`BoardController`, `PieceAnimator`, `BoardFeel` and `Cues` were also compiled against the new rules
code and their unit tests (`PieceAnimatorTest`, `BoardFeelTest`, `CuesTest`, 15 tests) pass.

Afterwards the full Gradle suite was run on the change (JDK 21):
`./gradlew :app:testDebugUnitTest` passes all 106 tests, including `BoardControllerTest`,
`BotBrainTest` and `LocalGameViewModelTest`. The 11 `VariantEngineTest` tests were skipped by their
own `assumeTrue` because the Fairy-Stockfish binary is not built on this machine.
`./gradlew :app:assembleRelease` (R8 minify + resource shrinking) succeeds. The APK has no
Stockfish binaries because `jniLibs/` is not built here.

### Not measured / not changed

- **On-device numbers.** These are HotSpot numbers on a desktop CPU; ART on a phone is slower in
  absolute terms, so the per-move savings on the main thread should be larger there, but they were
  not measured.
- **UI idle CPU.** `ChessBoard` keeps a `rememberInfiniteTransition` (check pulse) and `ClockPill`
  another (low-time pulse) running even when there is no check / plenty of time. Their value is
  only read when needed, so they do not cause redraws, but they keep the frame clock ticking while
  the board is visible. Gating them behind the condition is a likely small battery win, but it
  could not be measured without a device build, so it was left alone.
- **APK size.** The 22 WAV sounds (~0.5 MB) could be OGG, but that changes audio and the APK could
  not be built here to measure it. `puzzles.csv` (466 KB) is already parsed lazily.
- The make/unmake or bitboard rewrite a real engine would use was not done: the rules code is only
  for UI legality, and it is now far below a frame's budget.
