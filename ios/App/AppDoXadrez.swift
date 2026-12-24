import SwiftUI
import XadrezKit

@main
struct AppDoXadrez: App {
    var body: some Scene {
        WindowGroup {
            Tela()
                .ignoresSafeArea()
                .preferredColorScheme(.dark)
        }
    }
}

/// Todas as telas são do código comum em Kotlin; aqui só entra a janela.
private struct Tela: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        TelaPrincipalKt.criarTela(aparelho: AparelhoIphone.unico)
    }

    func updateUIViewController(_ tela: UIViewController, context: Context) {}
}
