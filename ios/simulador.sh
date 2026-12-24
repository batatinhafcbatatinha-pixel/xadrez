#!/usr/bin/env bash
# Compila para o simulador, abre o app e confere que ele continua aberto. Fotos e log em build/simulador.
# uso, num Mac, depois do xcodegen: bash ios/simulador.sh
set -euo pipefail
cd "$(dirname "$0")"
APP=io.github.batatinha.xadrez
SAIDA=build/simulador
mkdir -p "$SAIDA"
IPHONE=$(xcrun simctl list devices available | sed -nE 's/^ +iPhone.*\(([0-9A-F-]{36})\).*/\1/p' | head -1)
xcrun simctl boot "$IPHONE" || true
xcodebuild -project Xadrez.xcodeproj -scheme Xadrez -configuration Debug \
  -destination "id=$IPHONE" -derivedDataPath build/xcode CODE_SIGNING_ALLOWED=NO build > "$SAIDA/build.log" 2>&1 ||
  { grep -E "^e: |error:" "$SAIDA/build.log"; tail -40 "$SAIDA/build.log"; exit 1; }
xcrun simctl bootstatus "$IPHONE" -b > /dev/null
xcrun simctl install "$IPHONE" build/xcode/Build/Products/Debug-iphonesimulator/Xadrez.app

# foto, segundos de espera, tela (como em Screen.encode, no Kotlin)
abrir() {
  local processo
  processo=$(xcrun simctl launch --terminate-running-process --stdout="$PWD/$SAIDA/$1.log" --stderr="$PWD/$SAIDA/$1-erros.log" "$IPHONE" "$APP" -tela "$3" | awk '{print $NF}')
  sleep "$2"
  xcrun simctl io "$IPHONE" screenshot "$SAIDA/$1.png"
  kill -0 "$processo" 2> /dev/null && return
  echo "O app fechou sozinho em: $1" >&2
  tail -60 "$SAIDA/$1-erros.log" >&2
  find ~/Library/Logs/DiagnosticReports -name 'Xadrez*' -exec cp {} "$SAIDA" \;
  exit 1
}
abrir inicio 15 home
# o bot começa de brancas: a foto mostra o lance de cada motor
abrir stockfish 40 partida:pipoca:BLACK:0+0:0
abrir fairy 40 partida:pipoca:BLACK:0+0:0:atomic
abrir puzzle 10 puzzles
echo "O app abriu nas quatro telas e continua aberto."
