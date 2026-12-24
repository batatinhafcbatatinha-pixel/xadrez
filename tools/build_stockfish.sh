#!/usr/bin/env bash
# Baixa (se preciso) e compila o Stockfish 19 para arm64 Android e coloca como libstockfish.so (executável) em jniLibs.
# uso: bash tools/build_stockfish.sh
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
SRC="$ROOT/engine/src19/src"
OBJ="$ROOT/engine/obj"
OUT="$ROOT/android/app/src/main/jniLibs/arm64-v8a"
mkdir -p "$OBJ" "$OUT"
if [ ! -f "$SRC/main.cpp" ]; then
  mkdir -p "$ROOT/engine/src19"
  curl -fsSL https://api.github.com/repos/official-stockfish/Stockfish/tarball/sf_19 | tar xz -C "$ROOT/engine/src19" --strip-components=1
fi
NET=$(sed -n 's/.*EvalFileDefaultName "\(nn-[0-9a-f]*\.nnue\)".*/\1/p' "$SRC/evaluate.h")
[ -f "$SRC/$NET" ] || curl -fsSL "https://tests.stockfishchess.org/api/nn/$NET" -o "$SRC/$NET"
FLAGS="--target=aarch64-linux-android29 -O3 -std=c++17 -DNDEBUG -DIS_64BIT -DUSE_PTHREADS -DUSE_POPCNT -DUSE_NEON=8 -DUSE_NEON_DOTPROD -march=armv8.2-a+dotprod -fPIE -fno-exceptions -Wno-everything"
SRCS="attacks.cpp benchmark.cpp bitboard.cpp evaluate.cpp main.cpp misc.cpp movegen.cpp movepick.cpp position.cpp search.cpp thread.cpp timeman.cpp tt.cpp uci.cpp ucioption.cpp tune.cpp syzygy/tbprobe.cpp nnue/nnue_accumulator.cpp nnue/nnue_misc.cpp nnue/network.cpp nnue/features/half_ka_v2_hm.cpp nnue/features/full_threats.cpp nnue/features/pp_3wide.cpp engine.cpp score.cpp memory.cpp"
cd "$SRC"
echo "$SRCS" | tr ' ' '\n' | xargs -P 8 -I{} sh -c 'o="'"$OBJ"'/$(echo {} | tr / _).o"; "'"$CXX"'" '"$FLAGS"' -c {} -o "$o" || exit 255'
"$CXX" --target=aarch64-linux-android29 -fPIE -pie -static-libstdc++ -O3 "$OBJ"/*.o -o "$OUT/libstockfish.so" -lm
"$BIN/llvm-strip$EXE" "$OUT/libstockfish.so"
ls -la "$OUT/libstockfish.so"
