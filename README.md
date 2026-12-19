# Xadrez

App de xadrez para Android feito para ser **gostoso de jogar**: peças que pulam, deslizam e caem com som e vibração, capturas com efeito, tudo rápido e responsivo.

A sensação foi inspirada no xadrez do Duolingo. Arte, sons, personagens e código são todos originais; nada foi copiado do app deles.

<p>
  <img src="docs/screenshots/inicio.png" width="200">
  <img src="docs/screenshots/partida.png" width="200">
  <img src="docs/screenshots/puzzle.png" width="200">
  <img src="docs/screenshots/temas.png" width="200">
</p>

## O que tem

- **Bots com personalidade**: 6 adversários do nível 400 ao 2000, cada um com rosto, humor e falas próprias. Vencer um libera o próximo.
- **Treinador**: jogue contra um dos quatro treinadores (Seu Gambito, Téo Tática, Mestra Íris e Léo Lance) em 6 níveis de 400 a 2000. Cada lance seu é comentado em tempo real: elogios para lances precisos, correções de imprecisões, erros e vacilos, com dica progressiva (primeiro a peça, depois o lance), desfazer, desistir e voz em português (TTS) com opção de mudo.
- **Puzzles**: ~3.700 problemas do banco do Lichess, com combo, dica e rating.
- **Modos malucos**, contra bot ou em duelo:
  - **Chess960**: peças de trás embaralhadas.
  - **Três xeques**: dê 3 xeques e vença.
  - **Rei da colina**: leve o rei ao centro.
  - **Crazyhouse**: peças capturadas voltam para o seu lado.
  - **Atômico**: toda captura explode.
  - **Antixadrez**: perca todas as peças.
  - **Horda**: 36 peões contra um exército.
  - **Corrida de reis**: primeiro rei na última fileira vence.
  - **Minichess**, **Los Alamos** e **Tinychess**: tabuleiros 5x5, 6x6 e 4x5.
- **Duelo**: dois jogadores no mesmo celular.
- **Relógio**: bullet, blitz (com incremento), partidas longas ou sem limite.
- **Temas**: Noite, Floresta, Doce, Madeira e Neon.

Tudo roda offline: o [Stockfish](https://stockfishchess.org/) joga o xadrez normal e o [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) as variantes, ambos no próprio aparelho.

## Como compilar

Requer Android SDK, NDK e JDK 17. Só arm64.

```sh
bash tools/build_stockfish.sh      # baixa e compila o Stockfish para Android (uma vez)
bash tools/build_fairy.sh          # idem para o Fairy-Stockfish
cd android && ./gradlew assembleDebug
```

Kotlin + Jetpack Compose. O tabuleiro, as regras e as animações são código próprio; o Stockfish entra como executável separado.

## Créditos

- [Stockfish](https://github.com/official-stockfish/Stockfish) e [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) (GPL-3.0)
- Puzzles do [banco de dados do Lichess](https://database.lichess.org/) (CC0)
- Fonte [Nunito](https://fonts.google.com/specimen/Nunito) (SIL Open Font License)

## Licença

GPL-3.0.
