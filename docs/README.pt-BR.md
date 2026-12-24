# Xadrez

[English](../README.md) | **Português (Brasil)**

App de xadrez para Android e iPhone feito para ser **gostoso de jogar**: peças que pulam, deslizam e caem com som e vibração, capturas com efeito, tudo rápido e responsivo.

A sensação foi inspirada no xadrez do Duolingo. Arte, sons, personagens e código são todos originais; nada foi copiado do app deles.

## Instalar

Baixe o arquivo do seu celular no [último release](https://github.com/batatinhafcbatatinha-pixel/xadrez/releases/latest).

- **Android** 8.0 ou mais novo (arm64): abra o `.apk` no celular.
- **iPhone e iPad** com iOS 15 ou mais novo: instale o `.ipa` com o [AltStore](https://altstore.io), o [SideStore](https://sidestore.io) ou o [Sideloadly](https://sideloadly.io). Com uma conta gratuita da Apple, o app precisa ser renovado a cada 7 dias. A versão do iPhone é nova e ainda está em teste.

## Galeria

O app tem dois visuais, e dá para trocar entre eles na tela inicial.

### Visual original

<table>
  <tr>
    <td align="center"><img src="screenshots/infantil/inicio.png" width="250" alt="Início"><br><sub>Início</sub></td>
    <td align="center"><img src="screenshots/infantil/partida.png" width="250" alt="Partida contra bot"><br><sub>Partida contra bot</sub></td>
    <td align="center"><img src="screenshots/infantil/treinador.png" width="250" alt="Treinador"><br><sub>Treinador</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/infantil/analise.png" width="250" alt="Análise da partida"><br><sub>Análise da partida</sub></td>
    <td align="center"><img src="screenshots/infantil/puzzle.png" width="250" alt="Puzzles"><br><sub>Puzzles</sub></td>
    <td align="center"><img src="screenshots/infantil/xeques.png" width="250" alt="Modo Três xeques"><br><sub>Modo Três xeques</sub></td>
  </tr>
</table>

### Visual sóbrio

<table>
  <tr>
    <td align="center"><img src="screenshots/sobrio/inicio.png" width="250" alt="Início"><br><sub>Início</sub></td>
    <td align="center"><img src="screenshots/sobrio/partida.png" width="250" alt="Partida contra bot"><br><sub>Partida contra bot</sub></td>
    <td align="center"><img src="screenshots/sobrio/treinador.png" width="250" alt="Treinador"><br><sub>Treinador</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/sobrio/analise.png" width="250" alt="Análise da partida"><br><sub>Análise da partida</sub></td>
    <td align="center"><img src="screenshots/sobrio/puzzle.png" width="250" alt="Puzzles"><br><sub>Puzzles</sub></td>
    <td align="center"><img src="screenshots/sobrio/xeques.png" width="250" alt="Modo Três xeques"><br><sub>Modo Três xeques</sub></td>
  </tr>
</table>

## O que tem

- **Bots com personalidade**: 6 adversários do nível 400 ao 2000, cada um com rosto, humor e falas próprias. Vencer um libera o próximo. O temperamento muda o tom, o volume, a velocidade e o tempo que cada bot espera antes de comentar. Há no máximo uma fala de espera por turno e nenhuma nos últimos 15 segundos do jogador.
- **Treinador** — Quatro treinadores e oito níveis, de 400 a 2200 e o Stockfish sem limites. O balão mostra o lance jogado. A voz comenta sem ler jogadas, alterna as frases e faz pausas. As duas dicas são visuais. Desfazer interrompe a voz e limpa o comentário.
- **Opções de análise** — Na tela inicial ou na engrenagem da partida, ative separadamente a barra de avaliação e a classificação ao vivo. Ambas começam desligadas. A barra na revisão começa ligada e tem seu próprio controle. A faixa maior indica quem está melhor. A orientação acompanha o tabuleiro.
- **Revisão** — Após jogar contra bots, no Treinador ou em duelo local, toque em **Analisar partida**. A revisão funciona também nos 11 modos malucos. A casa de destino recebe a cor da classificação e o símbolo aparece ao lado da peça. Em duelos, a precisão é calculada separadamente para brancas e pretas. Use os botões, as setas do teclado ou a lista de lances para navegar. Toque em **Ver melhor lance** para comparar com a sugestão do motor. A precisão exclui respostas obrigatórias e lances sem avaliação.
- **Lance astuto (!?)** — Inspirado na [definição do Chess.com](https://support.chess.com/en/articles/8572705-how-are-moves-classified-what-is-a-blunder-or-brilliant-etc). Um bom lance ou uma imprecisão pode ganhar o selo ao criar um garfo, uma ameaça de mate ou um sacrifício diferente da melhor linha. O app exclui recuos e recapturas e estima a dificuldade pela diferença de pelo menos um peão entre as duas melhores respostas do Stockfish. Não usa estatísticas de jogadores por rating.
- **Temas** — Em **Temas → Criar a partir do tema atual**, escolha separadamente a cor e o brilho de cada tipo de casa e de cada lado. As peças também têm um controle de reflexo. Toque em **Salvar e usar** para aplicar o tema. Só os temas criados por você podem ser editados ou apagados. Apagar o tema em uso reativa o tema Noite.
- **Interface** — Toque em **Usar visual sóbrio** na tela inicial para trocar os retratos dos seis bots e dos quatro treinadores, a paleta, a tipografia e os botões. A escolha fica salva e o tema do tabuleiro continua independente.
- **Dois idiomas** — Interface, falas, vozes e notação dos lances em português e inglês. O app segue o idioma do celular na primeira vez, e a troca fica na tela inicial.
- **Vozes** — As falas usam vozes neurais da Microsoft (Antônio e Francisca em português, um narrador para cada personagem em inglês), com ajustes de timbre, ritmo e entonação por personagem. O app reproduz os arquivos FLAC offline, sem efeitos de tremor ou ruído de respiração. O treinador também pode usar o TTS do Android se um áudio estiver ausente. O botão de som guarda preferências separadas para bots e treinadores.
- **Puzzles**: ~3.700 problemas do banco do Lichess, com combo, dica e rating. Quem erra escolhe entre tentar de novo, ver a jogada no tabuleiro ou pular. Os erros das partidas contra os bots e com o treinador também viram puzzles, sem sair do aparelho.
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
- **Duelo**: dois jogadores no mesmo celular. Com **Virar**, as peças e as letras ficam de frente para quem vai jogar, cada um numa ponta do aparelho.
- **Coordenadas**: letras e números nas casas da borda, na cor de cada tema.
- **Relógio**: bullet, blitz (com incremento), partidas longas ou sem limite.
- **Ritmo humano**: com relógio, bots e treinadores pensam no tempo de uma pessoa, calibrado com cerca de 135 mil lances reais do Lichess. Lance óbvio sai rápido, posição difícil demora mais, e nenhum passa de 20 segundos. Pode ser desligado nas configurações.
- **Temas**: Noite, Floresta, Doce, Madeira e Neon.

Tudo roda offline, menos **Procurar atualização**, nas configurações, que olha no GitHub se há versão nova quando você toca: o [Stockfish](https://stockfishchess.org/) joga o xadrez normal e o [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) as variantes, ambos no próprio aparelho.

## Como compilar

Requer Android SDK, NDK e JDK 17. Só arm64.

```sh
bash tools/build_stockfish.sh      # baixa e compila o Stockfish para Android (uma vez)
bash tools/build_fairy.sh          # idem para o Fairy-Stockfish
cd android && ./gradlew assembleDebug
```

O app do iPhone precisa de um Mac: veja [ios/README.md](../ios/README.md). Ao enviar uma tag `v*`, o GitHub Actions gera os dois apps e publica o release.

Kotlin + Jetpack Compose. O tabuleiro, as regras e as animações são código próprio; o Stockfish entra como executável separado no Android e dentro do app no iPhone.

## Créditos

- [Stockfish](https://github.com/official-stockfish/Stockfish) e [Fairy-Stockfish](https://github.com/fairy-stockfish/Fairy-Stockfish) (GPL-3.0)
- Puzzles e tempos de lance do [banco de dados do Lichess](https://database.lichess.org/) (CC0)
- Fonte [Nunito](https://fonts.google.com/specimen/Nunito) (SIL Open Font License)

## Licença

GPL-3.0.
