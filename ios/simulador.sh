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
PROCESSO=$(xcrun simctl launch --terminate-running-process --stdout="$PWD/$SAIDA/app.log" --stderr="$PWD/$SAIDA/erros.log" "$IPHONE" "$APP" | awk '{print $NF}')
sleep 20
xcrun simctl io "$IPHONE" screenshot "$SAIDA/abertura.png"
if ! kill -0 "$PROCESSO" 2> /dev/null; then
  echo "O app fechou sozinho." >&2
  tail -60 "$SAIDA/erros.log" >&2
  find ~/Library/Logs/DiagnosticReports -name 'Xadrez*' -exec cp {} "$SAIDA" \;
  exit 1
fi
echo "O app abriu e continua aberto."
