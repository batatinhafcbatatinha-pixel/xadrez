#!/usr/bin/env bash
# Baixa (se preciso) e compila o Fairy-Stockfish (motor de variantes) para arm64 Android -> jniLibs/libfairy.so
# uso: bash tools/build_fairy.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
NDK="${ANDROID_NDK:-$LOCALAPPDATA/Android/Sdk/ndk/28.2.13676358}"
case "$(uname -s)" in
  Linux) PC=linux-x86_64 EXE= ;;
  Darwin) PC=darwin-x86_64 EXE= ;;
  *) PC=windows-x86_64 EXE=.exe ;;
esac
BIN="$NDK/toolchains/llvm/prebuilt/$PC/bin"
CXX="$BIN/clang++$EXE"
SRC="$ROOT/engine/fairy/src"
OBJ="$ROOT/engine/obj_fairy"
OUT="$ROOT/android/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$OBJ" "$OUT"
if [ ! -f "$SRC/main.cpp" ]; then
  mkdir -p "$ROOT/engine/fairy"
  curl -fsSL https://api.github.com/repos/fairy-stockfish/Fairy-Stockfish/tarball/fairy_sf_14 | tar xz -C "$ROOT/engine/fairy" --strip-components=1
fi
FLAGS="--target=aarch64-linux-android29 -O3 -std=c++17 -DNDEBUG -DIS_64BIT -DUSE_PTHREADS -DUSE_POPCNT -DUSE_NEON -DNNUE_EMBEDDING_OFF -march=armv8-a -fPIE -fno-exceptions -Wno-everything"
SRCS="benchmark.cpp bitbase.cpp bitboard.cpp endgame.cpp evaluate.cpp main.cpp material.cpp misc.cpp movegen.cpp movepick.cpp pawns.cpp position.cpp psqt.cpp search.cpp thread.cpp timeman.cpp tt.cpp uci.cpp ucioption.cpp tune.cpp syzygy/tbprobe.cpp nnue/evaluate_nnue.cpp nnue/features/half_ka_v2.cpp partner.cpp parser.cpp piece.cpp variant.cpp xboard.cpp nnue/features/half_ka_v2_variants.cpp"
cd "$SRC"
echo "$SRCS" | tr ' ' '\n' | xargs -P 8 -I{} sh -c 'o="'"$OBJ"'/$(echo {} | tr / _).o"; "'"$CXX"'" '"$FLAGS"' -c {} -o "$o" || exit 255'
"$CXX" --target=aarch64-linux-android29 -fPIE -pie -static-libstdc++ -O3 "$OBJ"/*.o -o "$OUT/libfairy.so" -lm
"$BIN/llvm-strip$EXE" "$OUT/libfairy.so"
ls -la "$OUT/libfairy.so"
