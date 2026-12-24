import Foundation
import XadrezKit

/// Um dos motores de xadrez que rodam dentro do app. Só existe um de cada e ele liga uma única vez.
final class MotorEmbutido: NSObject, Motor {
    static let stockfish = MotorEmbutido(ligar: sf_ligar, enviar: { sf_enviar($0) }, ler: { sf_ler() })
    static let fairy = MotorEmbutido(ligar: fairy_ligar, enviar: { fairy_enviar($0) }, ler: { fairy_ler() })

    private let mandar: (String) -> Void
    private let receber: () -> UnsafeMutablePointer<CChar>?

    private init(
        ligar: () -> Void,
        enviar: @escaping (String) -> Void,
        ler: @escaping () -> UnsafeMutablePointer<CChar>?
    ) {
        mandar = enviar
        receber = ler
        super.init()
        ligar()
    }

    func enviar(linha: String) { mandar(linha) }

    func ler() -> String? {
        guard let linha = receber() else { return nil }
        defer { free(linha) }
        return String(cString: linha)
    }
}
