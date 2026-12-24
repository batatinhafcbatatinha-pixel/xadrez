# Xadrez no iPhone

> **Em teste.** O GitHub Actions compila o app e abre partidas e puzzles num iPhone simulado, mas ele ainda não rodou num aparelho de verdade.

O app é o mesmo do Android. Regras, telas, animações, bots, treinadores, puzzles, temas e textos são lidos direto de `android/app/src/main/java`, com Compose Multiplatform: o que muda lá muda aqui. Imagens, fonte, sons, vozes e puzzles também vêm da pasta do Android.

| Pasta | O que tem |
| --- | --- |
| `App/` | Swift: janela, som, vibração, vozes e a ligação com os motores |
| `comum/` | Kotlin que substitui os poucos arquivos que só servem para o Android |
| `motores/` | Stockfish 19 e Fairy-Stockfish 14 adaptados para rodar dentro do app |
| `project.yml` | O projeto do Xcode, em texto |

## Gerar o app

Precisa de um Mac com Xcode, Java 17 ou mais novo e [XcodeGen](https://github.com/yonaskolb/XcodeGen). O caminho da pasta não pode ter espaços.

```sh
bash ios/motores/compilar.sh
cd ios
xcodegen
open Xadrez.xcodeproj
```

No Xcode, escolha a sua conta em *Signing & Capabilities* e rode num iPhone com iOS 15 ou mais novo. O simulador não vibra.

## Diferenças do Android

- **Motores:** o iPhone não deixa um app abrir outro programa, então eles rodam numa thread dentro do app.
- **Voltar:** é o gesto de arrastar a partir da borda da tela.
- **Silencioso:** com a chave do iPhone no silencioso, o app não faz som.
- **Vibração:** os três toques ficam em `App/Vibracao.swift`, para acertar com o aparelho na mão.
