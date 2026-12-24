import Foundation
import XadrezKit

/// O que o código comum pede ao iPhone. O contrato está em Aparelho.kt.
final class AparelhoIphone: NSObject, Aparelho {
    static let unico = AparelhoIphone()

    private let sons = Sons()
    private let vibracao = Vibracao()

    func tocarSom(nome: String, volume: Float, velocidade: Float) {
        sons.tocar(nome, volume: volume, velocidade: velocidade)
    }

    func vibrar(forca: Int32) {
        vibracao.tocar(Vibracao.Forca(rawValue: Int(forca)) ?? .leve)
    }

    func criarVoz() -> Voz { VozIphone() }

    func abrirMotor(nome: String) -> Motor { nome == "fairy" ? MotorEmbutido.fairy : MotorEmbutido.stockfish }
}
