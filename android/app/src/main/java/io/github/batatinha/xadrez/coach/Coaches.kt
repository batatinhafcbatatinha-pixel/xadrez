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
    UNDO,
    WIN,
    LOSE,
    DRAW,
}

/** Personalidade do treinador: rosto, voz e falas próprias. */
data class Coach(
    val id: String,
    val name: String,
    val tagline: String,
    val face: Color,
    val accent: Color,
    val accessory: Accessory,
    /** Velocidade da fala no TTS (0.5 lento .. 2.0 rápido). */
    val speechRate: Float,
    /** Tom da voz no TTS. */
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
        speechRate = 0.92f,
        speechPitch = 0.86f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "Senta aí, meu jovem. Xadrez é paciência: um lance de cada vez.",
                "Hoje a gente treina sem pressa. Eu sopro as ideias, você joga.",
                "Bora? Prometo não resmungar muito com os seus vacilos.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Isso! {lance} é xadrez de gente grande.",
                "Olha só! {lance} foi o lance que eu ia sugerir. Mandou bem.",
                "Impecável. {lance} mostra que você tá pensando como mestre.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa escolha. {lance} é sólido e mantém a posição saudável.",
                "Gostei de {lance}. Não é o único caminho, mas é um bom caminho.",
                "Tá evoluindo! {lance} segue um plano sensato.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Hmm, {lance} não foi ruim, mas dava pra fazer melhor. Olha {melhor}.",
                "Quase! Essa de {lance} deixou passar uma opção mais precisa: {melhor}.",
                "Tem coisa melhor que {lance}. Experimenta enxergar {melhor}.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, {lance} deixou escapar algo importante. {melhor} era o lance certo.",
                "Cuidado com {lance}: essa mexida custou caro. O certo era {melhor}.",
                "Aí não, meu filho. {lance} entrega vantagem; {melhor} segurava tudo.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Eita! {lance} foi um vacilo grande. Respira e vê {melhor}.",
                "Meu Deus do céu, {lance}?! Isso complica a partida. {melhor} era o lance.",
                "Aí você me quebra, jovem. {lance} custa caro demais; {melhor} resolvia.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Olha para {peca} em {casa}. Ele tem uma continuação interessante.",
                "Tenta começar por {casa}: {peca} está pedindo para sair.",
                "O segredo está em {peca}, na casa {casa}.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "O lance é {lance}. Já anota no caderno.",
                "Se eu fosse você, jogava {lance}.",
                "A ideia é {lance}. Agora é com você.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Cuidado! Seu rei está em xeque. Primeiro resolve isso.",
                "Xeque no rei. Não deixa a coroa cair, não.",
            ),
            CoachEvent.UNDO to listOf(
                "Voltamos um lance. Pensar de novo também é treinar.",
                "Sem vergonha de voltar atrás. Vamos com calma.",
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
        speechRate = 1.12f,
        speechPitch = 1.12f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "E aí, bora treinar tática? Olho no garfo! VRUUUM!",
                "Chegou o Téo! Eu falo rápido, você pensa rápido. Bora?",
                "Treino relâmpago? Fica ligado que eu comento cada lance!",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "WOOHOO! {lance} é puro brilho! Mandou muito!",
                "É ISSO! {lance} é nível de vídeo de tática! TOP!",
                "OLHA O TALENTO! {lance} foi o melhor lance da galáxia!",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa, hein! {lance} é elegante e eficiente.",
                "Gostei, {lance} mantém tudo sob controle. Segue o jogo!",
                "Mandou bem! {lance} não é óbvio, mas é bom já.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Hmm, {lance}? Dava pra ser mais afiado. Tenta ver {melhor}.",
                "Vacilou pouquinho em {lance}. {melhor} era mais rápido!",
                "Quase no ritmo! {lance} perde um tempinho; {melhor} era o corte.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa! {lance} foi um erro de cálculo. {melhor} era o caminho!",
                "Cuidado! {lance} te deixa atrás. O motor acha {melhor}, confia!",
                "Aí escapou, {lance} custou caro. Reage com {melhor}!",
            ),
            CoachEvent.BLUNDER to listOf(
                "NOOO! {lance}?! Isso foi um apagão! {melhor} era o lance, ó!",
                "EITA! {lance} entregou a partida! Respira e vê {melhor}.",
                "Vacilo gigante! {lance} não dá. {melhor} era o certo.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Pensa rápido! {peca} em {casa} é a estrela do momento.",
                "Fichinha nova: examina {peca} em {casa} com atenção.",
                "Olho vivo em {casa}: {peca} pode aprontar.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Dica final: {lance}! Vai vai vai!",
                "O lance matador é {lance}. Fechou?",
                "Tenta {lance}. Confia no Téo!",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "ALERTA! Xeque no seu rei! Corre pra defender!",
                "Xeque! Não vacila com o rei agora.",
            ),
            CoachEvent.UNDO to listOf(
                "Volta um lance! Errar rápido e corrigir rápido é treino!",
                "Refaz o lance, sem crise. Dá tempo!",
            ),
            CoachEvent.WIN to listOf(
                "BOA! Vitória relâmpago! Você é fera!",
                "GG! Ganhou até do Téo! Respeita!",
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
        speechRate = 1.0f,
        speechPitch = 1.0f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "Vamos treinar com calma. Antes de cada lance, pergunte: o que meu oponente quer?",
                "Olá! Hoje vou comentar suas decisões e ajudar a construir um plano.",
                "Respira. Xadrez é estratégia e precisão. Eu estou aqui do seu lado.",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Excelente. {lance} concretiza a melhor ideia da posição.",
                "Muito bem! {lance} demonstra visão posicional e cálculo preciso.",
                "Perfeito. {lance} era exatamente o lance que a posição pedia.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Bom lance. {lance} mantém a posição equilibrada e saudável.",
                "Correto. {lance} segue um princípio sólido de desenvolvimento.",
                "Agradável escolha. {lance} não é o máximo, mas está muito próximo.",
            ),
            CoachEvent.INACCURACY to listOf(
                "Quase preciso. {lance} perde um pouco do ritmo; {melhor} era mais direto.",
                "Hmm, {lance} não compromete, porém {melhor} aproveitava melhor a posição.",
                "Faltou um detalhe em {lance}. Observe a alternativa {melhor}.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Atenção: {lance} é um erro. A posição pedia {melhor}.",
                "Esse lance, {lance}, custa material ou tempo. Melhor seria {melhor}.",
                "Não foi uma boa decisão. {melhor} preservava a sua vantagem.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Pausa. {lance} é um erro grave. O lance correto era {melhor}.",
                "Esse lance {lance} muda completamente o jogo. Reveja com calma: {melhor} era essencial.",
                "Infelizmente {lance} é um deslize sério. A boa notícia é que {melhor} mostra a ideia certa.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Concentre-se: {peca} na casa {casa} merece atenção.",
                "Observe {peca} em {casa} e as linhas que ele controla.",
                "A pista é {peca}, em {casa}. Pense em como melhorar a posição dele.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "O lance mais preciso é {lance}. Tente compreender por quê antes de jogar.",
                "A posição pede {lance}.",
                "Se calcular bem, vai encontrar {lance}.",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Atenção aos reis: o seu está em xeque. Responda com precisão.",
                "Seu rei está em xeque. Avalie as saídas legais com calma.",
            ),
            CoachEvent.UNDO to listOf(
                "Voltamos o lance. Reavaliar também faz parte do aprendizado.",
                "Sem problemas. Recomece o raciocínio com calma.",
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
        speechRate = 1.06f,
        speechPitch = 1.04f,
        lines = mapOf(
            CoachEvent.START to listOf(
                "Fala, parceiro(a)! Tô aqui na escuta pra te ajudar. Bora?",
                "E aí! Treino de hoje: você joga, eu comento. Sem pressão.",
                "Missão de hoje: jogar bem e ouvir as dicas. Tamo junto!",
            ),
            CoachEvent.PRAISE_BEST to listOf(
                "Isso, parceiro(a)! {lance} foi o lance perfeito. Mandou bem demais!",
                "Brabo! {lance} é o tipo de lance que ganha jogo. Mandou certo!",
                "Show de bola! {lance} era exatamente o que tínhamos em mente.",
            ),
            CoachEvent.PRAISE_GOOD to listOf(
                "Boa, hein! {lance} é seguro e mantém sua posição firme.",
                "Mandou bem! {lance} é uma boa escolha pra manter o controle.",
                "Gostei de {lance}. Segue nesse ritmo que tá voando!",
            ),
            CoachEvent.INACCURACY to listOf(
                "Hmm, {lance} deu uma esfriada. Dava pra acelerar com {melhor}.",
                "Quase, {lance} não foi ruim, mas {melhor} era mais afiado.",
                "Faltou pouco! {lance} deixou {melhor} passar batido.",
            ),
            CoachEvent.MISTAKE to listOf(
                "Opa, mei, {lance} complicou. {melhor} era a jogada mais segura.",
                "Errou o tempo em {lance}. O certo era {melhor}.",
                "Cuidado, {lance} te custou vantagem. Tenta enxergar {melhor}.",
            ),
            CoachEvent.BLUNDER to listOf(
                "Eita, parceiro(a)! {lance} foi um vacilo feio. Respira que {melhor} era o lance.",
                "Não acredito! {lance} entregou o ouro. {melhor} segurava a onda.",
                "Foi mal, mas {lance} foi um erro pesado. O certo era {melhor}.",
            ),
            CoachEvent.HINT_PIECE to listOf(
                "Deu um sinal: {peca}, em {casa}, é quem manda agora.",
                "Fichinha: {peca}, em {casa}, é o cara da vez.",
                "Tenta mirar em {casa}: {peca} tem plano ali.",
            ),
            CoachEvent.HINT_MOVE to listOf(
                "Tamo junto: o lance é {lance}.",
                "Pode confiar: {lance}.",
                "Dica fechada: {lance}. Cai dentro!",
            ),
            CoachEvent.CHECK_WARNING to listOf(
                "Opa! Teu rei tá em xeque. Segura essa antes de tudo.",
                "Xeque no teu rei! Corre pra defender, parceiro(a).",
            ),
            CoachEvent.UNDO to listOf(
                "Voltamos o lance. Errar e tentar de novo é o caminho.",
                "Beleza, refaz o lance com calma. Tô na escuta.",
            ),
            CoachEvent.WIN to listOf(
                "Boa demais! Vitória com estilo. Parabéns!",
                "GG, parceiro(a)! Jogou muito!",
            ),
            CoachEvent.LOSE to listOf(
                "Tô contigo. Perdeu hoje, mas o aprendizado ficou. Bora de novo?",
                "Não deu dessa vez, mas você jogou bem em vários momentos. Revanche!",
            ),
            CoachEvent.DRAW to listOf(
                "Empate, parceiro(a). Jogo duro e bem jogado.",
            ),
        ),
    )

    val all = listOf(GAMBITO, TEO, IRIS, LEO)

    fun byId(id: String): Coach = all.firstOrNull { it.id == id } ?: all.first()
}
