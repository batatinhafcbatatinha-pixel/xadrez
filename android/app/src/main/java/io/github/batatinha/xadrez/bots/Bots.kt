package io.github.batatinha.xadrez.bots

import androidx.compose.ui.graphics.Color

enum class Mood { NEUTRAL, HAPPY, SAD, SHOCKED, SMUG, THINKING }

enum class BotEvent(val mood: Mood) {
    START(Mood.HAPPY),
    BOT_CAPTURES(Mood.HAPPY),
    BOT_LOSES_PIECE(Mood.SAD),
    BOT_LOSES_QUEEN(Mood.SHOCKED),
    BOT_CHECKS(Mood.SMUG),
    BOT_IN_CHECK(Mood.SHOCKED),
    PLAYER_BLUNDER(Mood.SMUG),
    BOT_WINS(Mood.HAPPY),
    BOT_LOSES(Mood.SAD),
    DRAW(Mood.NEUTRAL),
    IDLE(Mood.NEUTRAL),
}

enum class Accessory { DOG_EARS, GRANNY, CAP, TEACHER, BARON, MADAME, BERET, HEADSET }

/** Como o bot escolhe entre os lances bons: bônus em centipeões por tipo de lance. */
data class BotStyle(
    val aggression: Int = 0,
    val defense: Int = 0,
    val bishopLove: Int = 0,
    val pawnStorm: Int = 0,
    val queenLove: Int = 0,
)

data class Bot(
    val id: String,
    val name: String,
    val tagline: String,
    val elo: Int,
    val face: Color,
    val accent: Color,
    val accessory: Accessory,
    val depth: Int,
    val multiPv: Int,
    /** Chance de jogar um lance aleatório qualquer. */
    val randomChance: Float,
    /** Chance de jogar o pior entre os lances analisados. */
    val worstChance: Float,
    val toleranceCp: Int,
    val noiseCp: Int,
    /** Tempo mínimo "pensando", para parecer gente. */
    val thinkMs: Int,
    val style: BotStyle,
    val lines: Map<BotEvent, List<String>>,
)

object Bots {
    val PIPOCA = Bot(
        id = "pipoca", name = "Pipoca", tagline = "Um filhote que só quer morder peças", elo = 400,
        face = Color(0xFFFFC14D), accent = Color(0xFF8A5A2B), accessory = Accessory.DOG_EARS,
        depth = 1, multiPv = 6, randomChance = 0.35f, worstChance = 0.15f, toleranceCp = 500, noiseCp = 160, thinkMs = 500,
        style = BotStyle(aggression = 120, queenLove = 30),
        lines = mapOf(
            BotEvent.START to listOf("Au au! Bora brincar?", "Eu nem sei como o cavalo anda. Isso é bom?", "Prometo não comer as peças. Mentira."),
            BotEvent.BOT_CAPTURES to listOf("Nhac!", "Peguei! Posso enterrar no quintal?", "Essa era de comer, né?"),
            BotEvent.BOT_LOSES_PIECE to listOf("Ei! Era meu brinquedo!", "Cainhooo...", "Tudo bem, eu tenho mais."),
            BotEvent.BOT_LOSES_QUEEN to listOf("A RAINHA NÃO! Ela me dava petisco!", "Auuuuuuu! 😭"),
            BotEvent.BOT_CHECKS to listOf("Xeque! Ganhei biscoito?", "Olha o rei fugindo! Pega, pega!"),
            BotEvent.BOT_IN_CHECK to listOf("Meu rei tá com medo!", "Socorro, alguém abre a porta!"),
            BotEvent.PLAYER_BLUNDER to listOf("Ué, você deixou isso aí pra mim?", "Que presente! Abanando o rabo!"),
            BotEvent.BOT_WINS to listOf("EU GANHEI?! Volta da vitória no sofá!", "Melhor dia da minha vida!"),
            BotEvent.BOT_LOSES to listOf("Bom jogo! Agora coça minha barriga.", "Perdi, mas me diverti! Au!"),
            BotEvent.DRAW to listOf("Empate? Então todo mundo ganha petisco!"),
            BotEvent.IDLE to listOf("Será que esse peão tem gosto de frango?", "Tô pensando... não, tô coçando a orelha.", "*persegue o próprio rabo*"),
        ),
    )

    val GERTRUDES = Bot(
        id = "gertrudes", name = "Dona Gertrudes", tagline = "Tricota e defende com calma", elo = 700,
        face = Color(0xFFF2B8A0), accent = Color(0xFFB8B8D9), accessory = Accessory.GRANNY,
        depth = 3, multiPv = 5, randomChance = 0.14f, worstChance = 0.10f, toleranceCp = 260, noiseCp = 110, thinkMs = 1100,
        style = BotStyle(defense = 80, aggression = -20),
        lines = mapOf(
            BotEvent.START to listOf("Que menino(a) educado(a)! Senta, aceita um bolinho?", "Eu jogava isso com seu avô, sabia?", "Vamos devagarinho, que eu esqueci os óculos de perto."),
            BotEvent.BOT_CAPTURES to listOf("Ah, essa peça tava sobrando, querido(a).", "Guardei no pote de biscoito.", "Fiz sem querer, juro."),
            BotEvent.BOT_LOSES_PIECE to listOf("Ai, minha nossa senhora!", "Tudo bem, eu tricoto outra.", "Que falta de respeito com os mais velhos!"),
            BotEvent.BOT_LOSES_QUEEN to listOf("MINHA RAINHA! Eu bordei a coroa dela à mão!", "Ai, meu coração... cadê meu remédio?"),
            BotEvent.BOT_CHECKS to listOf("Xeque, meu bem. Cuidado com o reizinho.", "Hihi, olha só onde a vovó chegou."),
            BotEvent.BOT_IN_CHECK to listOf("Calma, calma, deixa a vovó pensar.", "Isso não se faz com uma senhora!"),
            BotEvent.PLAYER_BLUNDER to listOf("Ih, deixou cair, querido(a). Vou pegar pra você.", "Na minha época a gente pensava antes de mexer!"),
            BotEvent.BOT_WINS to listOf("A vovó ainda tem lenha pra queimar!", "Ganhei! Agora vai lavar a louça."),
            BotEvent.BOT_LOSES to listOf("Muito bem! Merece um pedaço de bolo.", "Você joga igualzinho seu avô. Ele também ganhava de mim."),
            BotEvent.DRAW to listOf("Empate. Que fofura, ninguém fica triste."),
            BotEvent.IDLE to listOf("*tric tric tric*", "Esse tabuleiro precisa de uma toalhinha de crochê.", "Já comeu hoje? Tá magrinho(a)."),
        ),
    )

    val TICO = Bot(
        id = "tico", name = "Tico Turbo", tagline = "Joga rápido e ataca tudo", elo = 1000,
        face = Color(0xFFC88A5E), accent = Color(0xFFFF4B4B), accessory = Accessory.CAP,
        depth = 5, multiPv = 4, randomChance = 0.06f, worstChance = 0.10f, toleranceCp = 160, noiseCp = 70, thinkMs = 350,
        style = BotStyle(aggression = 90, pawnStorm = 40, queenLove = 40),
        lines = mapOf(
            BotEvent.START to listOf("Bora bora bora! Sem enrolar!", "Já pensei em 47 lances. Sua vez!", "Eu sou rápido. Muito rápido. VRUUUM."),
            BotEvent.BOT_CAPTURES to listOf("Pá! Combo!", "Essa foi de primeira!", "Toma! Nem vi direito mas toma!"),
            BotEvent.BOT_LOSES_PIECE to listOf("Ah, mas isso foi lag!", "Eu deixei. Estratégia.", "Ok ok ok, respira, Tico."),
            BotEvent.BOT_LOSES_QUEEN to listOf("NÃÃÃO! Minha dama era meu power-up!", "Isso é hack! Cadê o replay?"),
            BotEvent.BOT_CHECKS to listOf("XEQUE! Corre, corre!", "Rei na mira! Pew pew!"),
            BotEvent.BOT_IN_CHECK to listOf("Opa opa opa!", "Calma, eu tenho um plano. Acho."),
            BotEvent.PLAYER_BLUNDER to listOf("HAHA, vacilou!", "Valeu pelo presente, mano(a)!"),
            BotEvent.BOT_WINS to listOf("GG EZ! Revanche? Eu deixo você ganhar. Mentira.", "Speedrun de vitória!"),
            BotEvent.BOT_LOSES to listOf("Foi sorte! Melhor de três!", "Tá, tá, você é bom(boa). Mas eu sou mais rápido!"),
            BotEvent.DRAW to listOf("Empate? Isso é tipo um respawn?"),
            BotEvent.IDLE to listOf("Anda logo, eu tenho treino de skate!", "Tô batendo o pé de ansiedade.", "Já jogou? Já? E agora?"),
        ),
    )

    val LUCIA = Bot(
        id = "lucia", name = "Professora Lúcia", tagline = "Equilibrada e sempre ensinando", elo = 1300,
        face = Color(0xFF9C6B4E), accent = Color(0xFF1CB0F6), accessory = Accessory.TEACHER,
        depth = 8, multiPv = 4, randomChance = 0.02f, worstChance = 0.06f, toleranceCp = 90, noiseCp = 40, thinkMs = 800,
        style = BotStyle(),
        lines = mapOf(
            BotEvent.START to listOf("Bom dia, turma! Hoje a aula é prática.", "Centro, desenvolvimento e rei seguro. Anotou?", "Vamos ver o que você aprendeu."),
            BotEvent.BOT_CAPTURES to listOf("Peça desprotegida é peça perdida. Lição número um.", "Viu? Sempre confira o que está atacado.", "Material a mais. Anota no caderno."),
            BotEvent.BOT_LOSES_PIECE to listOf("Muito bem observado!", "Hum. Vou descontar da minha própria nota.", "Bom! Você viu a tática."),
            BotEvent.BOT_LOSES_QUEEN to listOf("Nota dez para você, zero para mim.", "Uau. Isso vai para o quadro de honra."),
            BotEvent.BOT_CHECKS to listOf("Xeque. Quais são suas opções? Pense em três.", "Atenção ao seu rei, aluno(a)."),
            BotEvent.BOT_IN_CHECK to listOf("Ótimo xeque. Agora eu respondo.", "Bem pensado. Mas tenho resposta."),
            BotEvent.PLAYER_BLUNDER to listOf("Hmm. Quer repensar esse lance? Tarde demais.", "Esse lance vai para a lista de exercícios."),
            BotEvent.BOT_WINS to listOf("Fim da aula. Revise suas partidas!", "Você evoluiu muito. Na próxima vai."),
            BotEvent.BOT_LOSES to listOf("Parabéns! Aprovado(a) com louvor.", "Quem aprende supera quem ensina. Orgulho!"),
            BotEvent.DRAW to listOf("Empate. Resultado justo para uma boa partida."),
            BotEvent.IDLE to listOf("Pense: o que meu oponente quer fazer?", "Dica: peças no centro valem mais.", "Sem pressa. Xadrez é pensar."),
        ),
    )

    val BARAO = Bot(
        id = "barao", name = "Barão von Bispo", tagline = "Posicional, elegante e apaixonado por bispos", elo = 1650,
        face = Color(0xFFF0D2B8), accent = Color(0xFF7B4DD6), accessory = Accessory.BARON,
        depth = 11, multiPv = 3, randomChance = 0f, worstChance = 0.03f, toleranceCp = 45, noiseCp = 20, thinkMs = 900,
        style = BotStyle(bishopLove = 35, defense = 15),
        lines = mapOf(
            BotEvent.START to listOf("Saudações. Que comece o duelo de cavalheiros.", "Meus bispos estão ansiosos por diagonais abertas.", "Permita-me ensinar um pouco de classe."),
            BotEvent.BOT_CAPTURES to listOf("Com licença, isso me pertence.", "Uma captura elegante, não acha?", "Tsc tsc. Peça mal posicionada."),
            BotEvent.BOT_LOSES_PIECE to listOf("Hmpf. Um sacrifício calculado.", "Que deselegante.", "Meu monóculo quase caiu."),
            BotEvent.BOT_LOSES_QUEEN to listOf("A BARONESA! Isso é um escândalo!", "Chamem meu advogado. E meu chá."),
            BotEvent.BOT_CHECKS to listOf("Xeque, meu caro.", "Seu rei parece desconfortável."),
            BotEvent.BOT_IN_CHECK to listOf("Que ousadia.", "Interessante. Muito interessante."),
            BotEvent.PLAYER_BLUNDER to listOf("Ah, um presente. Que cortês.", "Isso foi... corajoso. E errado."),
            BotEvent.BOT_WINS to listOf("Xeque-mate, com toda a classe.", "Foi um prazer. Para mim, principalmente."),
            BotEvent.BOT_LOSES to listOf("Bravo! Tiro meu chapéu.", "Você joga com nobreza. Exijo revanche ao amanhecer."),
            BotEvent.DRAW to listOf("Um empate entre cavalheiros. Aceitável."),
            BotEvent.IDLE to listOf("*ajusta o monóculo*", "Diagonais... lindas diagonais.", "O bispo é a peça mais nobre. Discorde se tiver coragem."),
        ),
    )

    val MADAME = Bot(
        id = "madame", name = "Madame Xeque", tagline = "Fria, calculista e implacável", elo = 2000,
        face = Color(0xFFE8C4D8), accent = Color(0xFF2B2B3A), accessory = Accessory.MADAME,
        depth = 14, multiPv = 2, randomChance = 0f, worstChance = 0f, toleranceCp = 15, noiseCp = 8, thinkMs = 700,
        style = BotStyle(aggression = 25),
        lines = mapOf(
            BotEvent.START to listOf("Você chegou até aqui. Que fofo.", "Vamos acabar com isso rápido, sim?", "Eu já vi o fim desta partida."),
            BotEvent.BOT_CAPTURES to listOf("Previsível.", "Obrigada.", "Mais uma para a coleção."),
            BotEvent.BOT_LOSES_PIECE to listOf("Hm. Você tem dentes.", "Aproveite enquanto dura.", "Interessante. Mas irrelevante."),
            BotEvent.BOT_LOSES_QUEEN to listOf("...O QUÊ?", "Ninguém faz isso comigo. Ninguém."),
            BotEvent.BOT_CHECKS to listOf("Xeque, querido(a).", "Sinta a pressão."),
            BotEvent.BOT_IN_CHECK to listOf("Uma picada de mosquito.", "Isso foi quase bonitinho."),
            BotEvent.PLAYER_BLUNDER to listOf("Eu agradeço.", "Erro anotado. E punido."),
            BotEvent.BOT_WINS to listOf("Como eu disse. Já tinha visto o fim.", "Volte quando estiver pronto(a)."),
            BotEvent.BOT_LOSES to listOf("...Impressionante. Isso não vai se repetir.", "Você me venceu. Saboreie, é raro."),
            BotEvent.DRAW to listOf("Empate. Considere isso uma vitória sua."),
            BotEvent.IDLE to listOf("Estou esperando.", "Tic, tac.", "Pense bem. Ou não, tanto faz."),
        ),
    )

    val all = listOf(PIPOCA, GERTRUDES, TICO, LUCIA, BARAO, MADAME)

    fun byId(id: String) = all.first { it.id == id }
}
