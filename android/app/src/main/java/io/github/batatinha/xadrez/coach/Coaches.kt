package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.ui.graphics.Color
import io.github.batatinha.xadrez.bots.Accessory

/** Momentos em que o treinador opina. */
enum class CoachEvent {
    START,
    PRAISE_BEST,
    PRAISE_GOOD,
    INACCURACY,
    MISTAKE,
    BLUNDER,
    HINT_PIECE,
    HINT_MOVE,
    CHECK_WARNING,
    WIN,
    LOSE,
    DRAW,
}

/** Gênero da voz do treinador, para escolher uma voz do TTS coerente com o personagem. */
enum class CoachGender { MALE, FEMALE }

/** Personalidade do treinador: rosto, voz e falas próprias. */
data class Coach(
    val id: String,
    private val namePt: String,
    private val taglinePt: String,
    val face: Color,
    val accent: Color,
    val accessory: Accessory,
    val gender: CoachGender,
    /** Velocidade da fala no TTS (0.5 lento .. 2.0 rápido). */
    val speechRate: Float,
    /** Tom da fala no TTS. */
    val speechPitch: Float,
    private val linesPt: Map<CoachEvent, List<String>>,
) {
    val name: String get() = tr(namePt)
    val tagline: String get() = tr(taglinePt)
    val lines: Map<CoachEvent, List<String>> get() = linesPt.mapValues { (_, l) -> l.map { tr(it) } }
}

object Coaches {
    val GAMBITO = Coach(
        id = "gambito",
        namePt = "Seu Gambito",
        taglinePt = "Paciência de quem já viu de tudo",
        face = Color(0xFFE6BE9A),
        accent = Color(0xFF7B4DD6),
        accessory = Accessory.BERET,
        gender = CoachGender.MALE,
        speechRate = 0.90f,
        speechPitch = 0.92f,
        linesPt = mapOf(
            CoachEvent.START to listOf(
                "Senta aí, meu jovem. Xadrez é paciência: um lance de cada vez.",
                "Hoje a gente treina sem pressa. Eu sopro as ideias, você joga.",
                "Bora? Prometo não resmungar muito com os seus vacilos.",
                "Já vi muita partida nessa vida. Vamos ver a sua.",
                "Tabuleiro arrumado, café do lado. Pode começar.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Bela leitura!",
                "É isso, meu jovem.",
                "Nem eu faria melhor.",
                "Lance de quem pensou direitinho.",
                "Aí sim. Esse eu aplaudo.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Gostei dessa.",
                "Bem pensado.",
                "Tá no caminho.",
                "Lance honesto. Segue assim.",
                "Nada mal, nada mal.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Quase lá.",
                "Olha outra vez.",
                "Dava pra caprichar.",
                "Tinha coisa melhor, mas tudo bem.",
                "Não é erro, mas também não é o melhor.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, escapou um detalhe.",
                "Vamos repensar?",
                "Cuidado com a resposta.",
                "Esse lance deixou uma porta aberta.",
                "Hum. Pensa no que ele vai fazer agora.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Ih, ficou difícil.",
                "Essa custou caro.",
                "Respira e olha de novo.",
                "Ai, ai. Essa peça ficou desprotegida.",
                "Calma. Até os mestres já fizeram isso.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Olha para {peca} em {casa}. Tem uma continuação interessante ali.",
                "Tenta começar por {casa}: {peca} está pedindo para sair.",
                "O segredo está em {peca}, na casa {casa}.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Agora é você: qual lance {peca} em {casa} pode fazer para melhorar a posição?",
                "Olha bem para {peca} em {casa} e descobre o destino certo. Sem cola!",
                "Pensa com calma: o que {peca} em {casa} pode fazer? Você consegue.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Cuidado! Seu rei está em xeque. Primeiro resolve isso.",
                "Xeque no rei. Não deixa a coroa cair, não.",
                "Xeque. Antes de tudo, proteja o rei.",
            ),
            CoachEvent.WIN to listOf(
                "Vitória! E com boa técnica. Fico orgulhoso.",
                "Ganhou, hein? Aula concluída com louvor.",
                "Muito bem, meu jovem. Jogou com paciência.",
            ),
            CoachEvent.LOSE to listOf(
                "Perdeu, mas aprendeu. Revisa os vacilos e volta mais forte.",
                "Não foi hoje. Xadrez é assim: cada derrota ensina um lance.",
                "Tudo bem. Amanhã a gente joga de novo.",
            ),
            CoachEvent.DRAW to listOf(
                "Empate. Partida equilibrada, bom treino.",
                "Empate. Ninguém cedeu, e isso também é saber jogar.",
            ),
        ),
    )

    val TEO = Coach(
        id = "teo",
        namePt = "Téo Tática",
        taglinePt = "Olho vivo em garfos e cravadas",
        face = Color(0xFFC88A5E),
        accent = Color(0xFFFF4B4B),
        accessory = Accessory.CAP,
        gender = CoachGender.MALE,
        speechRate = 1.12f,
        speechPitch = 1.04f,
        linesPt = mapOf(
            CoachEvent.START to listOf(
                "E aí, bora treinar tática? Fica de olho nos garfos!",
                "Chegou o Téo! Eu falo rápido, você pensa rápido. Bora?",
                "Treino relâmpago? Fica ligado que eu comento cada lance!",
                "Aquece a cabeça aí, que hoje tem tática!",
                "Bora! Cada lance conta, hein!",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Na mosca!",
                "Que visão!",
                "Mandou muito!",
                "Isso aí! Lance de craque!",
                "Perfeito! Nem pensou duas vezes!",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa!",
                "Gostei do ritmo.",
                "É por aí!",
                "Mandou bem!",
                "Segue nessa pegada!",
            ),
            CoachEvent.INACCURACY to listOf(
                "Passou perto.",
                "Quase acertou.",
                "Faltou um detalhe.",
                "Tinha um lance mais forte ali.",
                "Hum, dava pra ser mais agressivo.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, olha de novo.",
                "Essa complicou.",
                "Calcula mais um pouco.",
                "Cuidado, ele pode aproveitar!",
                "Esse lance deixou brecha!",
            ),
            CoachEvent.BLUNDER to listOf(
                "Perigo à vista!",
                "Eita, que vacilo!",
                "Essa doeu!",
                "Ih, deixou peça de graça!",
                "Opa! Essa vai custar caro!",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Pensa rápido! {peca} em {casa} é a estrela do momento.",
                "Dica rápida: examina {peca} em {casa} com atenção.",
                "Olho vivo em {casa}: {peca} pode aprontar.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Agora é com você! {peca} em {casa} tem um lance certeiro. Qual é?",
                "Pensa rápido: para onde {peca} em {casa} deveria ir?",
                "Sem cola! Olha para {peca} em {casa} e acha a jogada.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Alerta! Xeque no seu rei! Corre pra defender!",
                "Xeque! Não vacila com o rei agora.",
                "Rei em xeque! Resolve isso primeiro!",
            ),
            CoachEvent.WIN to listOf(
                "Boa! Vitória relâmpago! Você é fera!",
                "Ganhou com estilo! Respeita!",
                "Que partida! Tática afiada!",
            ),
            CoachEvent.LOSE to listOf(
                "Foi rápido, mas aprendemos. Revanche? Bora!",
                "Perdeu dessa vez. Anota o erro e parte pro próximo!",
                "Faz parte! Na próxima você pega o garfo.",
            ),
            CoachEvent.DRAW to listOf(
                "Empate! Jogo pegado do começo ao fim.",
                "Empate! Ninguém deu mole hoje.",
            ),
        ),
    )

    val IRIS = Coach(
        id = "iris",
        namePt = "Mestra Íris",
        taglinePt = "Plano antes do lance, sempre",
        face = Color(0xFF9C6B4E),
        accent = Color(0xFF1CB0F6),
        accessory = Accessory.TEACHER,
        gender = CoachGender.FEMALE,
        speechRate = 0.99f,
        speechPitch = 1.02f,
        linesPt = mapOf(
            CoachEvent.START to listOf(
                "Vamos treinar com calma. Antes de cada lance, pergunte: o que meu oponente quer?",
                "Olá! Hoje vou comentar suas decisões e ajudar a construir um plano.",
                "Respira. Xadrez é estratégia e precisão. Eu estou aqui do seu lado.",
                "Primeiro o plano, depois o lance. Vamos começar.",
                "Bom te ver. Vamos jogar com atenção a cada detalhe.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Excelente escolha.",
                "Muito preciso.",
                "Ótima leitura.",
                "Exatamente o que a posição pedia.",
                "Lance de quem entendeu o plano.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Decisão sólida.",
                "Bom raciocínio.",
                "Bem calculado.",
                "Coerente com o seu plano.",
                "Um lance seguro. Gostei.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Observe com calma.",
                "Há outra ideia aqui.",
                "Faltou precisão.",
                "Havia um plano mais forte.",
                "Não é ruim, mas a posição pedia mais.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Reveja essa decisão.",
                "O que mudou agora?",
                "Confira a resposta.",
                "Esse lance enfraqueceu sua posição.",
                "Pense na resposta do adversário.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Um erro sério.",
                "A posição mudou bastante.",
                "Vale revisar esse momento.",
                "Esse lance entregou material.",
                "Calma. Vamos entender o que aconteceu.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Concentre-se: {peca} na casa {casa} merece atenção.",
                "Observe {peca} em {casa} e as linhas que essa peça controla.",
                "A pista é {peca}, em {casa}. Pense em como melhorar essa peça.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Qual destino você escolheria para {peca} em {casa}? Calcule antes de jogar.",
                "A posição pede um lance de {peca} em {casa}. Qual será?",
                "Se calcular bem, você vai encontrar o lance de {peca} em {casa}.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Atenção: seu rei está em xeque. Responda com precisão.",
                "Seu rei está em xeque. Avalie as saídas com calma.",
                "Xeque. Fugir, bloquear ou capturar: qual é a melhor saída?",
            ),
            CoachEvent.WIN to listOf(
                "Parabéns! A partida foi conduzida com maturidade.",
                "Vitória merecida. Seus lances mostraram plano e precisão.",
                "Muito bem. Você jogou com propósito do início ao fim.",
            ),
            CoachEvent.LOSE to listOf(
                "Tudo bem. Cada erro anotado é um passo para evoluir.",
                "A derrota de hoje é lição para a próxima partida. Vamos revisar juntos.",
                "Faz parte do caminho. O importante é entender onde a partida virou.",
            ),
            CoachEvent.DRAW to listOf(
                "Empate justo. Duas boas ideias se enfrentaram em equilíbrio.",
                "Empate. Uma partida bem disputada.",
            ),
        ),
    )

    val LEO = Coach(
        id = "leo",
        namePt = "Léo Lance",
        taglinePt = "Seu parceiro de treino, sempre na torcida",
        face = Color(0xFFF2C6A0),
        accent = Color(0xFF2EC4B6),
        accessory = Accessory.HEADSET,
        gender = CoachGender.MALE,
        speechRate = 1.06f,
        speechPitch = 0.98f,
        linesPt = mapOf(
            CoachEvent.START to listOf(
                "E aí, tudo bem? Tô aqui pra te ajudar. Bora?",
                "E aí! Treino de hoje: você joga, eu comento. Sem pressão.",
                "Missão de hoje: jogar bem e ouvir as dicas. Tamo junto!",
                "Bora jogar? Eu fico na torcida e dou umas dicas.",
                "Relaxa e joga. Qualquer coisa, eu tô aqui.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Que jogada!",
                "Aí sim!",
                "Acertou em cheio!",
                "Lance perfeito, parceiro!",
                "Isso! Era exatamente esse!",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa escolha.",
                "Gostei do plano.",
                "Tá mandando bem.",
                "Boa, segue assim.",
                "Lance tranquilo. Gostei.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Foi por pouco.",
                "Tem uma ideia melhor.",
                "Quase, hein?",
                "Dava pra melhorar um pouquinho.",
                "Não foi ruim, mas tinha coisa melhor.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, se liga.",
                "Dá mais uma olhada.",
                "E a resposta dele?",
                "Esse lance abriu espaço pro adversário.",
                "Cuidado, isso pode dar problema.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Agora complicou.",
                "Essa pesou.",
                "Hora de repensar.",
                "Eita, deixou peça solta!",
                "Calma, ainda dá pra lutar.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Repara: {peca}, em {casa}, é quem manda agora.",
                "Dica: {peca}, em {casa}, é a peça da vez.",
                "Tenta olhar para {casa}: {peca} tem plano ali.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Tamo junto: qual lance {peca} em {casa} pode fazer?",
                "Pensa aí, parceiro: qual é o destino de {peca} em {casa}?",
                "Dica fechada: olha para {peca} em {casa} e escolhe o lance.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Opa! Teu rei tá em xeque. Resolve isso antes de tudo.",
                "Xeque no teu rei! Corre pra defender.",
                "Xeque! Primeiro protege o rei.",
            ),
            CoachEvent.WIN to listOf(
                "Boa demais! Vitória com estilo. Parabéns!",
                "Boa! Jogou muito!",
                "Venceu! Sabia que você conseguia.",
            ),
            CoachEvent.LOSE to listOf(
                "Tô contigo. Perdeu hoje, mas o aprendizado ficou. Bora de novo?",
                "Não deu dessa vez, mas você jogou bem em vários momentos. Revanche!",
                "Tudo bem, parceiro. A próxima é nossa.",
            ),
            CoachEvent.DRAW to listOf(
                "Deu empate. Jogo duro e bem jogado.",
                "Empate! Ninguém deu mole.",
            ),
        ),
    )

    val all = listOf(GAMBITO, TEO, IRIS, LEO)

    fun byId(id: String): Coach = all.firstOrNull { it.id == id } ?: all.first()
}
