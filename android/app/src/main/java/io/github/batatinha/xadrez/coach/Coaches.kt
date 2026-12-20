package io.github.batatinha.xadrez.coach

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
    val name: String,
    val tagline: String,
    val face: Color,
    val accent: Color,
    val accessory: Accessory,
    val gender: CoachGender,
    /** Velocidade da fala no TTS (0.5 lento .. 2.0 rápido). */
    val speechRate: Float,
    /** Tom da fala no TTS. */
    val speechPitch: Float,
    val lines: Map<CoachEvent, List<String>>,
)

object Coaches {
    val GAMBITO = Coach(
        id = "gambito",
        name = "Seu Gambito",
        tagline = "Paciência de quem já viu de tudo",
        face = Color(0xFFE6BE9A),
        accent = Color(0xFF7B4DD6),
        accessory = Accessory.BERET,
        gender = CoachGender.MALE,
        speechRate = 0.90f,
        speechPitch = 0.92f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "Senta aí, meu jovem. Xadrez é paciência: um lance de cada vez.",
                "Hoje a gente treina sem pressa. Eu sopro as ideias, você joga.",
                "Bora? Prometo não resmungar muito com os seus vacilos.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Bela leitura!",
                "É isso, jovem.",
                "Nem eu faria melhor.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Gostei dessa.",
                "Bem pensado.",
                "Tá no caminho.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Quase lá.",
                "Olha outra vez.",
                "Dava pra caprichar.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, escapou um detalhe.",
                "Vamos repensar?",
                "Cuidado com a resposta.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Ih, ficou difícil.",
                "Essa custou caro.",
                "Respira e olha de novo.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Olha para {peca} em {casa}. Ele tem uma continuação interessante.",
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
            ),
            CoachEvent.WIN to listOf(
                "Vitória! E com boa técnica. Fico orgulhoso.",
                "Ganhou da gente, hein? Aula concluída com louvor.",
            ),
            CoachEvent.LOSE to listOf(
                "Perdeu, mas aprendeu. Revisa os vacilos e volta mais forte.",
                "Não foi hoje. Xadrez é assim: cada derrota ensina um lance.",
            ),
            CoachEvent.DRAW to listOf(
                "Empate. Partida equilibrada, bom treino.",
            ),
        ),
    )

    val TEO = Coach(
        id = "teo",
        name = "Téo Tática",
        tagline = "Olho vivo em garfos e cravadas",
        face = Color(0xFFC88A5E),
        accent = Color(0xFFFF4B4B),
        accessory = Accessory.CAP,
        gender = CoachGender.MALE,
        speechRate = 1.12f,
        speechPitch = 1.04f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "E aí, bora treinar tática? Fica de olho nos garfos!",
                "Chegou o Téo! Eu falo rápido, você pensa rápido. Bora?",
                "Treino relâmpago? Fica ligado que eu comento cada lance!",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Na mosca!",
                "Que visão!",
                "Mandou muito!",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa!",
                "Gostei do ritmo.",
                "É por aí!",
            ),
            CoachEvent.INACCURACY to listOf(
                "Passou perto.",
                "Quase acertou.",
                "Faltou um detalhe.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, olha de novo.",
                "Essa complicou.",
                "Calcula mais um pouco.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Perigo à vista!",
                "Eita, que vacilo!",
                "Essa doeu!",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Pensa rápido! {peca} em {casa} é a estrela do momento.",
                "Fichinha nova: examina {peca} em {casa} com atenção.",
                "Olho vivo em {casa}: {peca} pode aprontar.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Agora é com você! {peca} em {casa} tem um lance certeiro. Qual é?",
                "Pensa rápido: para onde {peca} em {casa} deveria ir?",
                "Sem cola! Olha para {peca} em {casa} e acha a jogada.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "ALERTA! Xeque no seu rei! Corre pra defender!",
                "Xeque! Não vacila com o rei agora.",
            ),
            CoachEvent.WIN to listOf(
                "BOA! Vitória relâmpago! Você é fera!",
                "Ganhou até do Téo, hein? Respeita!",
            ),
            CoachEvent.LOSE to listOf(
                "Foi rápido, mas aprendemos. Revanche? Bora!",
                "Perdeu dessa vez. Anota o erro e parte pro próximo!",
            ),
            CoachEvent.DRAW to listOf(
                "Empate! Jogo pegado do começo ao fim.",
            ),
        ),
    )

    val IRIS = Coach(
        id = "iris",
        name = "Mestra Íris",
        tagline = "Plano antes do lance, sempre",
        face = Color(0xFF9C6B4E),
        accent = Color(0xFF1CB0F6),
        accessory = Accessory.TEACHER,
        gender = CoachGender.FEMALE,
        speechRate = 0.99f,
        speechPitch = 1.02f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "Vamos treinar com calma. Antes de cada lance, pergunte: o que meu oponente quer?",
                "Olá! Hoje vou comentar suas decisões e ajudar a construir um plano.",
                "Respira. Xadrez é estratégia e precisão. Eu estou aqui do seu lado.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Excelente escolha.",
                "Muito preciso.",
                "Ótima leitura.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Decisão sólida.",
                "Bom raciocínio.",
                "Bem calculado.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Observe com calma.",
                "Há outra ideia aqui.",
                "Faltou precisão.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Reveja essa decisão.",
                "O que mudou agora?",
                "Confira a resposta.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Um erro sério.",
                "A posição mudou bastante.",
                "Vale revisar esse momento.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Concentre-se: {peca} na casa {casa} merece atenção.",
                "Observe {peca} em {casa} e as linhas que ele controla.",
                "A pista é {peca}, em {casa}. Pense em como melhorar a posição dele.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Qual destino você escolheria para {peca} em {casa}? Calcule antes de jogar.",
                "A posição pede um lance de {peca} em {casa}. Qual será?",
                "Se calcular bem, você vai encontrar o lance de {peca} em {casa}.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Atenção aos reis: o seu está em xeque. Responda com precisão.",
                "Seu rei está em xeque. Avalie as saídas legais com calma.",
            ),
            CoachEvent.WIN to listOf(
                "Parabéns! A partida foi conduzida com maturidade.",
                "Vitória merecida. Seus lances mostraram plano e precisão.",
            ),
            CoachEvent.LOSE to listOf(
                "Tudo bem. Cada erro anotado é um passo para evoluir.",
                "A derrota de hoje é lição para a próxima partida. Revisaremos juntos.",
            ),
            CoachEvent.DRAW to listOf(
                "Empate justo. Duas boas ideias se enfrentaram em equilíbrio.",
            ),
        ),
    )

    val LEO = Coach(
        id = "leo",
        name = "Léo Lance",
        tagline = "Seu parceiro de treino, no ritmo certo",
        face = Color(0xFFF2C6A0),
        accent = Color(0xFF2EC4B6),
        accessory = Accessory.HEADSET,
        gender = CoachGender.MALE,
        speechRate = 1.06f,
        speechPitch = 0.98f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "E aí, tudo bem? Tô aqui na escuta pra te ajudar. Bora?",
                "E aí! Treino de hoje: você joga, eu comento. Sem pressão.",
                "Missão de hoje: jogar bem e ouvir as dicas. Tamo junto!",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Que jogada!",
                "Aí sim!",
                "Acertou em cheio!",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa escolha.",
                "Gostei do plano.",
                "Tá mandando bem.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Foi por pouco.",
                "Tem uma ideia melhor.",
                "Quase, hein?",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, se liga.",
                "Dá mais uma olhada.",
                "E a resposta dele?",
            ),
            CoachEvent.BLUNDER to listOf(
                "Agora complicou.",
                "Essa pesou.",
                "Hora de repensar.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Deu um sinal: {peca}, em {casa}, é quem manda agora.",
                "Fichinha: {peca}, em {casa}, é o cara da vez.",
                "Tenta mirar em {casa}: {peca} tem plano ali.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Tamo junto: qual lance {peca} em {casa} pode fazer? Adivinha!",
                "Pensa aí, parceiro(a): qual é o destino de {peca} em {casa}?",
                "Dica fechada: olha para {peca} em {casa} e escolhe o lance. Cai dentro!",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Opa! Teu rei tá em xeque. Segura essa antes de tudo.",
                "Xeque no teu rei! Corre pra defender.",
            ),
            CoachEvent.WIN to listOf(
                "Boa demais! Vitória com estilo. Parabéns!",
                "Boa! Jogou muito!",
            ),
            CoachEvent.LOSE to listOf(
                "Tô contigo. Perdeu hoje, mas o aprendizado ficou. Bora de novo?",
                "Não deu dessa vez, mas você jogou bem em vários momentos. Revanche!",
            ),
            CoachEvent.DRAW to listOf(
                "Deu empate. Jogo duro e bem jogado.",
            ),
        ),
    )

    val all = listOf(GAMBITO, TEO, IRIS, LEO)

    fun byId(id: String): Coach = all.firstOrNull { it.id == id } ?: all.first()
}
