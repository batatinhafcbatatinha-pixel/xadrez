import AVFoundation
import UIKit

/// Sons curtos do tabuleiro. Tudo fica carregado e o motor de áudio ligado, para o som sair junto com a peça.
final class Sons {
    private struct Canal {
        let tocador = AVAudioPlayerNode()
        let velocidade = AVAudioUnitVarispeed()
    }

    private let motor = AVAudioEngine()
    private var canais: [Canal] = []
    private var proximo = 0
    private var sons: [String: AVAudioPCMBuffer] = [:]

    init() {
        // "ambient": respeita a chave de silencioso e não interrompe a música da pessoa
        let sessao = AVAudioSession.sharedInstance()
        try? sessao.setCategory(.ambient, options: .mixWithOthers)
        try? sessao.setPreferredIOBufferDuration(0.005)
        try? sessao.setActive(true)

        carregar()
        montar()
        ligar()

        let centro = NotificationCenter.default
        // trocar de fone para alto-falante desliga o motor de áudio
        centro.addObserver(forName: .AVAudioEngineConfigurationChange, object: motor, queue: .main) { [weak self] _ in
            self?.ligar()
        }
        // fim de uma ligação ou da Siri
        centro.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: .main) { [weak self] aviso in
            let tipo = aviso.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt
            if tipo == AVAudioSession.InterruptionType.ended.rawValue { self?.ligar() }
        }
        centro.addObserver(forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main) { [weak self] _ in
            self?.ligar()
        }
    }

    func tocar(_ nome: String, volume: Float, velocidade: Float) {
        guard let som = sons[nome] else { return }
        if !motor.isRunning { ligar() }
        // mandar tocar com o motor desligado derruba o app
        guard motor.isRunning else { return }
        let canal = canais[proximo]
        proximo = (proximo + 1) % canais.count
        canal.velocidade.rate = velocidade
        canal.tocador.volume = volume
        canal.tocador.scheduleBuffer(som, at: nil, options: .interrupts, completionHandler: nil)
        canal.tocador.play()
    }

    private func carregar() {
        for url in Bundle.main.urls(forResourcesWithExtension: "wav", subdirectory: "raw") ?? [] {
            guard let arquivo = try? AVAudioFile(forReading: url),
                  let som = AVAudioPCMBuffer(pcmFormat: arquivo.processingFormat, frameCapacity: AVAudioFrameCount(arquivo.length)),
                  (try? arquivo.read(into: som)) != nil else { continue }
            sons[url.deletingPathExtension().lastPathComponent] = som
        }
    }

    /// Oito sons ao mesmo tempo, como no Android. Todos os arquivos têm o mesmo formato.
    private func montar() {
        guard let formato = sons.values.first?.format else { return }
        for _ in 0..<8 {
            let canal = Canal()
            motor.attach(canal.tocador)
            motor.attach(canal.velocidade)
            motor.connect(canal.tocador, to: canal.velocidade, format: formato)
            motor.connect(canal.velocidade, to: motor.mainMixerNode, format: formato)
            canais.append(canal)
        }
        motor.prepare()
    }

    private func ligar() {
        guard !canais.isEmpty, !motor.isRunning else { return }
        try? AVAudioSession.sharedInstance().setActive(true)
        try? motor.start()
    }
}
