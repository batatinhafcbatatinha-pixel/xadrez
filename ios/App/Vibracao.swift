import CoreHaptics
import UIKit

/// Três toques curtos, um para cada força do Android. São estes números que se ajusta com o iPhone na mão.
final class Vibracao {
    enum Forca: Int, CaseIterable {
        case leve, media, forte
    }

    private var motor: CHHapticEngine?
    private var toques: [Forca: CHHapticPatternPlayer] = [:]
    private var ligado = false

    init() {
        guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        preparar()
        NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main
        ) { [weak self] _ in self?.ligar() }
    }

    func tocar(_ forca: Forca) {
        if !ligado { ligar() }
        try? toques[forca]?.start(atTime: CHHapticTimeImmediate)
    }

    private func preparar() {
        guard let novo = try? CHHapticEngine() else { return }
        novo.playsHapticsOnly = true
        // ligado o tempo todo: religar a cada toque atrasaria a vibração
        novo.isAutoShutdownEnabled = false
        novo.stoppedHandler = { [weak self] _ in
            DispatchQueue.main.async { self?.ligado = false }
        }
        // o sistema reiniciou o serviço: os toques antigos não valem mais
        novo.resetHandler = { [weak self] in
            DispatchQueue.main.async {
                self?.ligado = false
                self?.criarToques()
                self?.ligar()
            }
        }
        motor = novo
        criarToques()
        ligar()
    }

    private func ligar() {
        guard let motor, !ligado else { return }
        ligado = (try? motor.start()) != nil
    }

    private func criarToques() {
        toques = [:]
        for forca in Forca.allCases {
            guard let padrao = try? CHHapticPattern(events: eventos(forca), parameters: []) else { continue }
            toques[forca] = try? motor?.makePlayer(with: padrao)
        }
    }

    private func eventos(_ forca: Forca) -> [CHHapticEvent] {
        switch forca {
        case .leve: return [batida(intensidade: 0.45, nitidez: 0.75)]
        case .media: return [batida(intensidade: 0.75, nitidez: 0.6)]
        case .forte:
            // a captura tem corpo: a batida e uma cauda curta e grave
            return [
                batida(intensidade: 1, nitidez: 0.45),
                CHHapticEvent(
                    eventType: .hapticContinuous,
                    parameters: parametros(intensidade: 0.5, nitidez: 0.2),
                    relativeTime: 0.01, duration: 0.04
                ),
            ]
        }
    }

    private func batida(intensidade: Float, nitidez: Float) -> CHHapticEvent {
        CHHapticEvent(eventType: .hapticTransient, parameters: parametros(intensidade: intensidade, nitidez: nitidez), relativeTime: 0)
    }

    private func parametros(intensidade: Float, nitidez: Float) -> [CHHapticEventParameter] {
        [
            CHHapticEventParameter(parameterID: .hapticIntensity, value: intensidade),
            CHHapticEventParameter(parameterID: .hapticSharpness, value: nitidez),
        ]
    }
}
