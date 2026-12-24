#!/usr/bin/env bash
# Baixa (se preciso) o Stockfish 19 e o Fairy-Stockfish 14 e compila os dois para iPhone e simulador,
# como biblioteca: ios/motores/pronto/Motores.xcframework. Só roda no Mac, com o Xcode instalado.
# uso: bash ios/motores/compilar.sh (o caminho do projeto não pode ter espaços)
set -euo pipefail
AQUI="$(cd "$(dirname "$0")" && pwd)"
RAIZ="$(cd "$AQUI/../.." && pwd)"
SF="$RAIZ/engine/src19/src"
FAIRY="$RAIZ/engine/fairy/src"
OBJ="$AQUI/obj"
PRONTO="$AQUI/pronto"
MIN_IOS=15.0

baixar() { # pasta, repositório, versão
  [ -f "$1/src/main.cpp" ] && return
  mkdir -p "$1"
  curl -fsSL "https://api.github.com/repos/$2/tarball/$3" | tar xz -C "$1" --strip-components=1
}
baixar "$RAIZ/engine/src19" official-stockfish/Stockfish sf_19
baixar "$RAIZ/engine/fairy" fairy-stockfish/Fairy-Stockfish fairy_sf_14
REDE=$(sed -n 's/.*EvalFileDefaultName "\(nn-[0-9a-f]*\.nnue\)".*/\1/p' "$SF/evaluate.h")
[ -f "$SF/$REDE" ] || curl -fsSL "https://tests.stockfishchess.org/api/nn/$REDE" -o "$SF/$REDE"

# O iOS não deixa apps criarem memória compartilhada entre programas: o Stockfish usa a memória comum.
sed -i '' 's/ || defined(__APPLE__) || defined(__FreeBSD__)/ || defined(__FreeBSD__)/' "$SF/shm.h"
if grep -q '__APPLE__.*__FreeBSD__' "$SF/shm.h"; then
  echo "shm.h mudou: a memória compartilhada continua ligada para a Apple" >&2
  exit 1
fi

SF_SRCS="attacks.cpp benchmark.cpp bitboard.cpp evaluate.cpp main.cpp misc.cpp movegen.cpp movepick.cpp position.cpp search.cpp thread.cpp timeman.cpp tt.cpp uci.cpp ucioption.cpp tune.cpp syzygy/tbprobe.cpp nnue/nnue_accumulator.cpp nnue/nnue_misc.cpp nnue/network.cpp nnue/features/half_ka_v2_hm.cpp nnue/features/full_threats.cpp nnue/features/pp_3wide.cpp engine.cpp score.cpp memory.cpp"
FAIRY_SRCS="benchmark.cpp bitbase.cpp bitboard.cpp endgame.cpp evaluate.cpp main.cpp material.cpp misc.cpp movegen.cpp movepick.cpp pawns.cpp position.cpp psqt.cpp search.cpp thread.cpp timeman.cpp tt.cpp uci.cpp ucioption.cpp tune.cpp syzygy/tbprobe.cpp nnue/evaluate_nnue.cpp nnue/features/half_ka_v2.cpp partner.cpp parser.cpp piece.cpp variant.cpp xboard.cpp nnue/features/half_ka_v2_variants.cpp"

# Sem DOTPROD: o iPhone XS e o XR não têm essas instruções e o app fecharia.
COMUM="-O3 -std=c++17 -DNDEBUG -DIS_64BIT -DUSE_PTHREADS -DUSE_POPCNT -fno-exceptions -fvisibility=hidden -Wno-everything"

# Compila um arquivo. Exportada porque roda em paralelo, uma por processo.
um_arquivo() {
  local extra=""
  [ "$1" = main.cpp ] && extra="-Dmain=${MOTOR_ATUAL}_main"
  $CXX_ATUAL $extra -c "$1" -o "$SAIDA_ATUAL/${MOTOR_ATUAL}_$(echo "$1" | tr / _).o" || exit 255
}
export -f um_arquivo

compilar() { # motor, namespace, pasta, opções, arquivos, sdk, alvo
  export MOTOR_ATUAL=$1 SAIDA_ATUAL="$OBJ/$6"
  export CXX_ATUAL="xcrun --sdk $6 clang++ -target $7 $COMUM $4 -DMOTOR=$1 -DStockfish=$2 -I$AQUI -include $AQUI/desvio.h"
  mkdir -p "$SAIDA_ATUAL"
  # incbin procura a rede a partir da pasta atual; por isso o cd
  (cd "$3" && echo "$5" | tr ' ' '\n' | xargs -P "$(sysctl -n hw.ncpu)" -n 1 bash -c 'um_arquivo "$1"' _)
  $CXX_ATUAL -c "$AQUI/ponte.cpp" -o "$SAIDA_ATUAL/${MOTOR_ATUAL}_ponte.o"
}

rm -rf "$OBJ" "$PRONTO"
LIBS=()
for par in "iphoneos arm64-apple-ios$MIN_IOS" "iphonesimulator arm64-apple-ios$MIN_IOS-simulator"; do
  read -r SDK ALVO <<<"$par"
  # Os dois motores usam o namespace "Stockfish": cada um ganha um nome próprio para caberem no mesmo app.
  compilar sf StockfishOficial "$SF" "-DUSE_NEON=8" "$SF_SRCS" "$SDK" "$ALVO"
  compilar fairy StockfishFairy "$FAIRY" "-DUSE_NEON -DNNUE_EMBEDDING_OFF" "$FAIRY_SRCS" "$SDK" "$ALVO"
  xcrun --sdk "$SDK" libtool -static -no_warning_for_no_symbols -o "$OBJ/$SDK/libMotores.a" "$OBJ/$SDK"/*.o
  LIBS+=(-library "$OBJ/$SDK/libMotores.a")
done
xcodebuild -create-xcframework "${LIBS[@]}" -output "$PRONTO/Motores.xcframework"
rm -rf "$OBJ"
