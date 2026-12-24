package io.github.batatinha.xadrez.i18n

// Formatação sem String.format, que só existe na JVM: este código também roda no iPhone.

/** Troca cada %s pelo próximo valor, em ordem; %% vira %. */
internal fun preencher(modelo: String, valores: List<Any?>): String = buildString {
    var proximo = 0
    var i = 0
    while (i < modelo.length) {
        val marca = if (modelo[i] == '%') modelo.getOrNull(i + 1) else null
        when (marca) {
            's' -> { append(valores[proximo++]); i += 2 }
            '%' -> { append('%'); i += 2 }
            else -> { append(modelo[i]); i++ }
        }
    }
}

internal fun Long.doisDigitos(): String = toString().padStart(2, '0')

/** Centésimos com uma casa: 125 vira "1,3" em português e "1.3" em inglês. */
internal fun umaCasa(centesimos: Int): String {
    val decimos = (centesimos + 5) / 10
    return "${decimos / 10}${if (Idioma.ingles) '.' else ','}${decimos % 10}"
}

/** Cor sem a transparência: #1CB0F6. */
internal fun corEmHexa(argb: Int): String = "#" + (argb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')
