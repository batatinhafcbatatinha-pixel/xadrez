import AVFoundation
import XadrezKit

/// Fala dos bots e dos treinadores: a gravação do app ou, se faltar, a voz do sistema.
final class VozIphone: NSObject, Voz, AVAudioPlayerDelegate {
    private var tocador: AVAudioPlayer?
    private var aoTerminar: (() -> Void)?
    private lazy var sistema = AVSpeechSynthesizer()

    func tocar(arquivo: String, volume: Float, aoTerminar: @escaping () -> Void) -> Bool {
        parar()
        guard let url = Bundle.main.resourceURL?.appendingPathComponent("voices/\(arquivo)"),
              let novo = try? AVAudioPlayer(contentsOf: url) else { return false }
        novo.volume = volume
        novo.delegate = self
        guard novo.play() else { return false }
        tocador = novo
        self.aoTerminar = aoTerminar
        return true
    }

    func falar(texto: String, idioma: String, feminina: Bool, ritmo: Float, tom: Float) {
        parar()
        let fala = AVSpeechUtterance(string: texto)
        fala.voice = melhorVoz(idioma: idioma, feminina: feminina)
        fala.rate = min(max(AVSpeechUtteranceDefaultSpeechRate * ritmo, AVSpeechUtteranceMinimumSpeechRate), AVSpeechUtteranceMaximumSpeechRate)
        fala.pitchMultiplier = tom
        sistema.speak(fala)
    }

    func parar() {
        aoTerminar = nil
        tocador?.stop()
        tocador = nil
        if sistema.isSpeaking { sistema.stopSpeaking(at: .immediate) }
    }

    private func melhorVoz(idioma: String, feminina: Bool) -> AVSpeechSynthesisVoice? {
        let genero: AVSpeechSynthesisVoiceGender = feminina ? .female : .male
        let vozes = AVSpeechSynthesisVoice.speechVoices().filter { $0.language == idioma }
        let certas = vozes.filter { $0.gender == genero }
        return (certas.isEmpty ? vozes : certas).max { $0.quality.rawValue < $1.quality.rawValue }
            ?? AVSpeechSynthesisVoice(language: idioma)
    }

    // MARK: AVAudioPlayerDelegate

    func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        DispatchQueue.main.async { self.terminou(player) }
    }

    func audioPlayerDecodeErrorDidOccur(_ player: AVAudioPlayer, error: Error?) {
        DispatchQueue.main.async { self.terminou(player) }
    }

    private func terminou(_ player: AVAudioPlayer) {
        guard player === tocador else { return }
        let avisar = aoTerminar
        aoTerminar = nil
        tocador = nil
        avisar?()
    }
}
