package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.ui.graphics.Color

enum class Mood { ANGRY, NEUTRAL, HAPPY, SAD, SHOCKED, SMUG, THINKING }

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

/** Tom e ritmo já estão nos áudios. Ajustamos aqui o volume e os intervalos entre reações. */
enum class Temperament(
    val volume: Float,
    val pauseMs: Long,
    val patienceMs: Long,
) {
    PLAYFUL(0.80f, 4500, 18000),
    WARM(0.70f, 8500, 42000),
    FIERY(1.00f, 3200, 10500),
    CALM(0.66f, 10500, 60000),
    FORMAL(0.83f, 6800, 30000),
    SHY(0.48f, 14000, 90000),
}

data class Bot(
    val temperament: Temperament,
    val id: String,
    private val namePt: String,
    private val taglinePt: String,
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
    private val linesPt: Map<BotEvent, List<String>>,
) {
    val name: String get() = tr(namePt)
    val tagline: String get() = tr(taglinePt)
    val lines: Map<BotEvent, List<String>> get() = linesPt.mapValues { (_, l) -> l.map { tr(it) } }
}

internal fun Bot.reaction(event: BotEvent): Mood = when (event) {
    BotEvent.BOT_LOSES_PIECE, BotEvent.BOT_LOSES_QUEEN -> when (temperament) {
        Temperament.FIERY, Temperament.FORMAL -> Mood.ANGRY
        Temperament.CALM, Temperament.WARM -> Mood.SHOCKED
        else -> Mood.SAD
    }
    // Vovó e professora parabenizam quem as vence: cara de orgulho, não de tristeza.
    BotEvent.BOT_LOSES -> when (temperament) {
        Temperament.CALM, Temperament.WARM -> Mood.HAPPY
        else -> event.mood
    }
    BotEvent.BOT_CAPTURES -> when (temperament) {
        Temperament.FIERY, Temperament.FORMAL -> Mood.SMUG
        else -> Mood.HAPPY
    }
    else -> event.mood
}

object Bots {
    val PIPOCA = Bot(
        temperament = Temperament.PLAYFUL,
        id = "pipoca", namePt = "Pipoca", taglinePt = "Iniciante animado que ataca tudo o que vê", elo = 400,
        face = Color(0xFFFFC14D), accent = Color(0xFF8A5A2B), accessory = Accessory.DOG_EARS,
        depth = 1, multiPv = 6, randomChance = 0.35f, worstChance = 0.15f, toleranceCp = 500, noiseCp = 160, thinkMs = 500,
        style = BotStyle(aggression = 120, queenLove = 30),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "E aí, bora jogar? Acabei de aprender as regras!",
                "Vou com tudo! Ainda não sei pra onde, mas vou.",
                "Se eu mexer errado, finge que não viu, tá?",
                "Já decorei como o cavalo anda. Quase.",
                "Bora! Hoje eu tô me sentindo um grande mestre.",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Peguei! Essa ficou dando sopa.",
                "Opa, essa agora é minha!",
                "Mais uma pra minha coleção!",
                "Vi uma peça solta e não resisti.",
                "Comi! Isso conta ponto, né?",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Ei! Eu ia usar essa ainda!",
                "Putz, nem vi que ela tava atacada.",
                "Tudo bem, eu ainda tenho outras.",
                "Ai! Essa doeu.",
                "Ué, de onde veio isso?",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "A minha dama não! Ela era tudo pra mim!",
                "Perdi a dama?! E agora, quem me salva?",
                "Ah, não… logo a minha dama!",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "Xeque! Falei certo? Xeque!",
                "Olha o seu rei aí! Xeque!",
                "Xeque! Sempre quis dizer isso.",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Xeque em mim? Calma, calma…",
                "Meu rei tá cercado! Socorro!",
                "Ih, preciso tirar o rei daí.",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Ué, você deixou isso aí pra mim?",
                "Até eu vi essa! Obrigado!",
                "Isso foi presente? Aceito!",
            ),
            BotEvent.BOT_WINS to listOf(
                "Eu ganhei?! Vou contar pra todo mundo!",
                "Melhor dia da minha vida! Mais uma?",
                "Nem eu acredito que ganhei!",
            ),
            BotEvent.BOT_LOSES to listOf(
                "Bom jogo! Me ensina esse truque depois?",
                "Perdi, mas aprendi um monte. Revanche?",
                "Você joga muito! Um dia eu chego lá.",
            ),
            BotEvent.DRAW to listOf(
                "Empate! Pra mim isso já é quase vitória.",
                "Ninguém ganhou? Então bora de novo!",
            ),
            BotEvent.IDLE to listOf(
                "Pensa com calma, eu espero. Mais ou menos.",
                "Tô tentando adivinhar seu plano… desisti.",
                "Vai mexer qual peça? Tô curioso.",
                "Pode pensar, eu fico aqui olhando meu cavalo.",
                "Será que eu devia ter feito o roque? Como é que faz mesmo?",
                "Seu silêncio tá me deixando nervoso.",
            ),
        ),
    )

    val GERTRUDES = Bot(
        temperament = Temperament.WARM,
        id = "gertrudes", namePt = "Dona Gertrudes", taglinePt = "Tricota e defende com calma", elo = 700,
        face = Color(0xFFF2B8A0), accent = Color(0xFFB8B8D9), accessory = Accessory.GRANNY,
        depth = 3, multiPv = 5, randomChance = 0.14f, worstChance = 0.10f, toleranceCp = 260, noiseCp = 110, thinkMs = 1100,
        style = BotStyle(defense = 80, aggression = -20),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "Senta aqui, meu bem. Quer um bolinho?",
                "Eu jogava isso com seu avô, sabia?",
                "Pera aí, meu bem… cadê meus óculos? Ah, tão no rosto.",
                "Vamos devagarinho, que a vovó não tem pressa.",
                "Que bom que você veio jogar com a vovó!",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Ah, essa pecinha tava sobrando, meu bem.",
                "Desculpa, meu bem, mas essa é da vovó.",
                "Fiz sem querer, juro.",
                "Peça largada a vovó recolhe, igual roupa no varal.",
                "Hihi, essa eu vi de longe.",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Ai, minha nossa senhora!",
                "Que falta de respeito com os mais velhos!",
                "Tudo bem, a vovó ainda tem outras pecinhas.",
                "Eita, essa eu não vi, meu bem.",
                "Ai, ai… a vista já não é mais a mesma.",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "Minha dama! Ela era a minha preferida!",
                "Ai, meu coração… cadê meu remédio?",
                "Logo a dama? Que maldade com a vovó!",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "Xeque, meu bem. Cuidado com o reizinho.",
                "Hihi, olha só onde a vovó chegou.",
                "Xeque! A vovó ainda tem seus truques.",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Calma, calma, deixa a vovó pensar.",
                "Isso não se faz com uma senhora!",
                "Ai, meu rei tá em perigo! Já vou, já vou.",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Ih, deixou cair. A vovó pega pra você.",
                "Na minha época a gente pensava antes de mexer!",
                "Tem certeza, meu bem? Agora já foi.",
            ),
            BotEvent.BOT_WINS to listOf(
                "A vovó ainda tem lenha pra queimar!",
                "Ganhei! Agora vai lavar a louça.",
                "Não fica triste, meu bem. Toma um bolinho.",
            ),
            BotEvent.BOT_LOSES to listOf(
                "Muito bem! Merece um pedaço de bolo.",
                "Você joga igualzinho seu avô. Ele também ganhava de mim.",
                "Que orgulho! Vou contar pras minhas amigas do crochê.",
            ),
            BotEvent.DRAW to listOf(
                "Empate. Que fofura, ninguém fica triste.",
                "Empatou? Então tem bolo pros dois.",
            ),
            BotEvent.IDLE to listOf(
                "Só mais um pontinho no meu tricô…",
                "Já comeu hoje, meu bem?",
                "Pode pensar, a vovó tem a tarde toda.",
                "Quer um cafezinho enquanto pensa?",
                "Seu avô também demorava assim. Depois jogava bem.",
                "Esse tabuleiro precisava de uma toalhinha de crochê.",
            ),
        ),
    )

    val TICO = Bot(
        temperament = Temperament.FIERY,
        id = "tico", namePt = "Tico Turbo", taglinePt = "Impaciente, provocador e sempre no ataque", elo = 1000,
        face = Color(0xFFC88A5E), accent = Color(0xFFFF4B4B), accessory = Accessory.CAP,
        depth = 5, multiPv = 4, randomChance = 0.06f, worstChance = 0.10f, toleranceCp = 160, noiseCp = 70, thinkMs = 350,
        style = BotStyle(aggression = 90, pawnStorm = 40, queenLove = 40),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "Segura essa pressão! Hoje eu vim pra atacar.",
                "Já pensei em 47 lances. Sua vez!",
                "Sem trégua. Quero ver você me acompanhar!",
                "Aquecimento feito. Bora pro ataque!",
                "Vou jogar rápido, tenta não piscar.",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Essa era sua? Agora é minha!",
                "Deixou solta, eu levo!",
                "Mais uma no placar!",
                "Ataque, ataque, ataque! Funcionou!",
                "Rápido demais pra você, hein?",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Ah, não! Você vai me pagar essa!",
                "Ei! Tira a mão das minhas peças!",
                "Que raiva! Agora eu quero revanche!",
                "Tá, essa passou. A próxima não passa!",
                "Foi sacrifício. Eu acho.",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "Minha dama?! Ah, agora é pessoal!",
                "Não acredito! Você pegou minha dama!",
                "Sem dama mesmo, eu continuo atacando!",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "XEQUE! Corre, corre!",
                "Rei na mira! Vai fugir pra onde?",
                "Xeque! Tá sentindo a pressão?",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Opa opa opa!",
                "Calma, eu tenho um plano. Acho.",
                "Xeque em mim? Isso não vai ficar assim!",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Vacilou! Agora eu vou pra cima!",
                "Valeu pelo presente, hein!",
                "Isso foi erro. E eu não perdoo!",
            ),
            BotEvent.BOT_WINS to listOf(
                "Não deu nem tempo de respirar! Mais uma?",
                "Já acabou? Foi rápido demais!",
                "Ataque total! É assim que se joga!",
            ),
            BotEvent.BOT_LOSES to listOf(
                "Foi sorte! Melhor de três!",
                "Tá, tá, você manda bem. Mas eu sou mais rápido!",
                "Perdi?! Bora outra agora, já!",
            ),
            BotEvent.DRAW to listOf(
                "Empate? Ah, bora desempatar!",
                "Empate não vale! Revanche!",
            ),
            BotEvent.IDLE to listOf(
                "Anda logo, eu tenho treino de skate!",
                "Tô batendo o pé de ansiedade.",
                "Já jogou? Já? E agora?",
                "O relógio tá correndo, hein!",
                "Pensa rápido, que eu já sei minha resposta.",
                "Daqui a pouco eu durmo aqui.",
            ),
        ),
    )

    val LUCIA = Bot(
        temperament = Temperament.CALM,
        id = "lucia", namePt = "Professora Lúcia", taglinePt = "Calma, paciente e sempre ensinando", elo = 1300,
        face = Color(0xFF9C6B4E), accent = Color(0xFF1CB0F6), accessory = Accessory.TEACHER,
        depth = 8, multiPv = 4, randomChance = 0.02f, worstChance = 0.06f, toleranceCp = 90, noiseCp = 40, thinkMs = 800,
        style = BotStyle(),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "Vamos com calma. Temos tempo pra pensar.",
                "Centro, desenvolvimento e rei seguro. Anotou?",
                "Vamos ver o que você aprendeu.",
                "Aula prática hoje. Pode começar quando quiser.",
                "Lembre: antes de mexer, veja o que está atacado.",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Peça desprotegida é peça perdida. Lição número um.",
                "Viu? Sempre confira o que está atacado.",
                "Material a mais. Anota no caderno.",
                "Toda peça precisa de proteção. Anota essa.",
                "Essa peça estava sem defesa. Repare nisso.",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Muito bem observado!",
                "Bom! Você viu a tática.",
                "Hum. Vou descontar da minha própria nota.",
                "Excelente! É isso que eu quero ver.",
                "Ponto pra você. Eu me distraí.",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "Nota dez pra você. Zero pra mim.",
                "Uau. Isso vai para o quadro de honra.",
                "Perdi a dama? Que aula você me deu!",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "Xeque. Quais são suas opções? Pense em três.",
                "Olha o seu rei, hein.",
                "Xeque. Fugir, bloquear ou capturar?",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Ótimo xeque. Agora eu respondo.",
                "Bem pensado. Mas tenho resposta.",
                "Xeque com propósito. Gostei.",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Tudo bem errar. Respira e tenta de novo.",
                "Esse lance vai para a lista de exercícios.",
                "Antes de mexer, confira suas peças soltas.",
            ),
            BotEvent.BOT_WINS to listOf(
                "Fim da aula. Revise suas partidas!",
                "Você evoluiu muito. Na próxima vai.",
                "Boa partida. Vamos estudar onde ela virou?",
            ),
            BotEvent.BOT_LOSES to listOf(
                "Parabéns! Nota dez.",
                "Quem aprende supera quem ensina. Orgulho!",
                "Você mereceu. Jogou com muita atenção.",
            ),
            BotEvent.DRAW to listOf(
                "Empate. Resultado justo para uma boa partida.",
                "Empate. Nenhum dos dois cedeu. Muito bom.",
            ),
            BotEvent.IDLE to listOf(
                "Pense: o que meu oponente quer fazer?",
                "Dica: peças no centro valem mais.",
                "Sem pressa. Xadrez é pensar.",
                "Quais peças suas ainda não saíram do lugar?",
                "Procure xeques, capturas e ameaças.",
                "Pensar bem vale mais que jogar rápido.",
            ),
        ),
    )

    val BARAO = Bot(
        temperament = Temperament.FORMAL,
        id = "barao", namePt = "Barão von Bispo", taglinePt = "Posicional, elegante e apaixonado por bispos", elo = 1650,
        face = Color(0xFFF0D2B8), accent = Color(0xFF7B4DD6), accessory = Accessory.BARON,
        depth = 11, multiPv = 3, randomChance = 0f, worstChance = 0.03f, toleranceCp = 45, noiseCp = 20, thinkMs = 900,
        style = BotStyle(bishopLove = 35, defense = 15),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "Saudações. Que comece o duelo de cavalheiros.",
                "Meus bispos estão ansiosos por diagonais abertas.",
                "Permita-me ensinar um pouco de classe.",
                "Bigode alinhado. Podemos começar.",
                "Espero um duelo elegante.",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Com licença, isso me pertence.",
                "Uma captura elegante, não acha?",
                "Que gentileza. Mais uma para a minha coleção.",
                "Peça mal posicionada é peça confiscada.",
                "Meu bispo agradece a refeição.",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Que afronta! Isso terá resposta.",
                "Que deselegante.",
                "Meu bigode chegou a tremer.",
                "Hum. Um pequeno deslize aristocrático.",
                "Anotado. E não será esquecido.",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "A Baronesa?! Mas que escândalo!",
                "Chamem meu advogado. E meu chá.",
                "Minha dama?! Isso é um ultraje!",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "Xeque, meu caro.",
                "Seu rei parece desconfortável.",
                "Xeque. Responda com classe, por favor.",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Que ousadia.",
                "Interessante. Muito interessante.",
                "Um xeque? Que falta de modos.",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Ah, um presente. Que cortês.",
                "Isso foi... corajoso. E errado.",
                "Que descuido. Permita-me aproveitar.",
            ),
            BotEvent.BOT_WINS to listOf(
                "Xeque-mate, com toda a classe.",
                "Foi um prazer. Para mim, principalmente.",
                "A elegância sempre vence a pressa.",
            ),
            BotEvent.BOT_LOSES to listOf(
                "Bravo! Tiro meu chapéu.",
                "Você joga com nobreza. Exijo revanche ao amanhecer.",
                "Perder com classe ainda é ter classe. Parabéns.",
            ),
            BotEvent.DRAW to listOf(
                "Um empate entre cavalheiros. Aceitável.",
                "Empate. Ninguém perdeu a compostura.",
            ),
            BotEvent.IDLE to listOf(
                "Um instante, deixe-me ajeitar o bigode…",
                "Diagonais... lindas diagonais.",
                "O bispo é a peça mais nobre. Discorde se tiver coragem.",
                "Pense à vontade. Pressa é coisa de plebeu.",
                "Que tal um chá enquanto decide?",
                "Uma posição tão bonita. Não a estrague.",
            ),
        ),
    )

    val MADAME = Bot(
        temperament = Temperament.SHY,
        id = "madame", namePt = "Madame Xeque", taglinePt = "Fala baixinho e calcula em silêncio", elo = 2000,
        face = Color(0xFFE8C4D8), accent = Color(0xFF2B2B3A), accessory = Accessory.MADAME,
        depth = 14, multiPv = 2, randomChance = 0f, worstChance = 0f, toleranceCp = 15, noiseCp = 8, thinkMs = 700,
        style = BotStyle(aggression = 25),
        linesPt = mapOf(
            BotEvent.START to listOf(
                "Oi… eu falo baixinho. Vamos jogar?",
                "Posso começar? Fico um pouco nervosa.",
                "Eu gosto do silêncio antes do primeiro lance.",
                "Vou jogar quietinha, tá?",
                "Boa sorte. De verdade.",
            ),
            BotEvent.BOT_CAPTURES to listOf(
                "Desculpa… eu precisava dessa.",
                "Obrigada.",
                "Acho que você esqueceu uma coisinha…",
                "Com licença… essa agora é minha.",
                "Ah… essa estava sozinha.",
            ),
            BotEvent.BOT_LOSES_PIECE to listOf(
                "Ai… eu gostava dessa peça.",
                "Ah… eu devia ter visto isso.",
                "Poxa… você percebeu.",
                "Hum… bem jogado.",
                "Calculei errado. Acontece.",
            ),
            BotEvent.BOT_LOSES_QUEEN to listOf(
                "Ah… minha dama.",
                "Eu não esperava por essa.",
                "Isso doeu um pouquinho…",
            ),
            BotEvent.BOT_CHECKS to listOf(
                "Com licença… xeque.",
                "É… acho que é xeque.",
                "Xeque… desculpa incomodar.",
            ),
            BotEvent.BOT_IN_CHECK to listOf(
                "Ah… preciso de um instante.",
                "Você me pegou de surpresa.",
                "Hum… boa jogada.",
            ),
            BotEvent.PLAYER_BLUNDER to listOf(
                "Eu agradeço.",
                "Ah… acho que isso foi um erro.",
                "Desculpa… mas eu vou aproveitar.",
            ),
            BotEvent.BOT_WINS to listOf(
                "Eu já tinha visto o fim… desculpa.",
                "Foi uma boa partida. Obrigada.",
                "Obrigada por jogar comigo.",
            ),
            BotEvent.BOT_LOSES to listOf(
                "…Impressionante.",
                "Você me venceu. Parabéns, de verdade.",
                "Ah… você jogou muito bem.",
            ),
            BotEvent.DRAW to listOf(
                "Empate. Considere isso uma vitória sua.",
                "Empate… foi uma partida bonita.",
            ),
            BotEvent.IDLE to listOf(
                "Tudo bem. Eu espero.",
                "Gosto de pensar em silêncio.",
                "Pode ir no seu tempo.",
                "Eu fico aqui, quietinha.",
                "Sem pressa… eu gosto de esperar.",
                "Hum… posição interessante.",
            ),
        ),
    )

    val all = listOf(PIPOCA, GERTRUDES, TICO, LUCIA, BARAO, MADAME)

    fun byId(id: String) = all.first { it.id == id }
}
