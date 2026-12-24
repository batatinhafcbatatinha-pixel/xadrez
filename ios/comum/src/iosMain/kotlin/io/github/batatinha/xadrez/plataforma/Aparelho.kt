package io.github.batatinha.xadrez.plataforma

// Contrato entre o código Kotlin e o Swift: o que só dá para fazer bem com as ferramentas da Apple.
// Quem implementa é ios/App/Aparelho.swift, AparelhoSom.swift, AparelhoVoz.swift e Motores.swift.

interface Aparelho {
    /** Toca raw/[nome].wav na hora. [velocidade] muda também o tom: 1 é o som original. */
    fun tocarSom(nome: String, volume: Float, velocidade: Float)

    /** 0 = leve, 1 = média, 2 = forte. */
    fun vibrar(forca: Int)

    /** Cada tela tem a sua voz: parar a de uma não cala a da outra. */
    fun criarVoz(): Voz

    /** "stockfish" ou "fairy". O motor vive até o app fechar. */
    fun abrirMotor(nome: String): Motor
}

interface Voz {
    /** Toca voices/[arquivo]. Falso se o arquivo não existir. [aoTerminar] é chamado na thread principal. */
    fun tocar(arquivo: String, volume: Float, aoTerminar: () -> Unit): Boolean

    /** Voz do sistema, para quando falta a gravação. */
    fun falar(texto: String, idioma: String, feminina: Boolean, ritmo: Float, tom: Float)

    fun parar()
}

interface Motor {
    fun enviar(linha: String)

    /** Espera a próxima linha. Null se o motor parou de funcionar. */
    fun ler(): String?
}
