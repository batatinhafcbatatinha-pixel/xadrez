// Compilado uma vez para cada motor, com o mesmo desvio.h dos arquivos dele.
#include "motores.h"

#include <condition_variable>
#include <cstring>
#include <deque>
#include <streambuf>

int MOTOR_COLA(MOTOR, _main)(int argc, char *argv[]);

namespace {

/// Linhas passando de uma thread para outra.
class Fila {
  public:
    void por(std::string linha) {
        {
            std::lock_guard<std::mutex> l(m);
            linhas.push_back(std::move(linha));
        }
        chegou.notify_one();
    }

    /// Espera uma linha. Falso se a fila foi fechada e não sobrou nada.
    bool tirar(std::string &linha) {
        std::unique_lock<std::mutex> l(m);
        chegou.wait(l, [this] { return fechada || !linhas.empty(); });
        if (linhas.empty()) return false;
        linha = std::move(linhas.front());
        linhas.pop_front();
        return true;
    }

    void fechar() {
        {
            std::lock_guard<std::mutex> l(m);
            fechada = true;
        }
        chegou.notify_all();
    }

  private:
    std::mutex m;
    std::condition_variable chegou;
    std::deque<std::string> linhas;
    bool fechada = false;
};

/// O "teclado" do motor.
class Entrada : public std::streambuf {
  public:
    explicit Entrada(Fila &f) : fila(f) {}

  protected:
    int_type underflow() override {
        if (!fila.tirar(atual)) return traits_type::eof();
        atual.push_back('\n');
        setg(atual.data(), atual.data(), atual.data() + atual.size());
        return traits_type::to_int_type(*gptr());
    }

  private:
    Fila &fila;
    std::string atual;
};

/// A "tela" do motor. Várias threads escrevem nela.
class Saida : public std::streambuf {
  public:
    explicit Saida(Fila &f) : fila(f) {}

  protected:
    int_type overflow(int_type c) override {
        if (!traits_type::eq_int_type(c, traits_type::eof())) {
            const char letra = traits_type::to_char_type(c);
            xsputn(&letra, 1);
        }
        return traits_type::not_eof(c);
    }

    std::streamsize xsputn(const char *s, std::streamsize n) override {
        std::lock_guard<std::mutex> l(m);
        for (std::streamsize i = 0; i < n; ++i) {
            if (s[i] == '\n') {
                fila.por(std::move(atual));
                atual.clear();
            } else {
                atual.push_back(s[i]);
            }
        }
        return n;
    }

  private:
    Fila &fila;
    std::mutex m;
    std::string atual;
};

Fila comandos;
Fila respostas;
Entrada entrada(comandos);
Saida saida(respostas);

void *rodar(void *) {
    static char nome[] = "motor";
    static char *argv[] = {nome, nullptr};
    MOTOR_COLA(MOTOR, _main)(1, argv);
    respostas.fechar();
    return nullptr;
}

}  // namespace

namespace std {
istream cin(&entrada);
ostream cout(&saida);
}

/// O motor desistiu (por exemplo, posição impossível). O app continua: só este motor para de responder.
[[noreturn]] void exit(int) {
    respostas.fechar();
    for (;;) ::pause();
}

extern "C" void MOTOR_COLA(MOTOR, _ligar)(void) {
    // A busca é recursiva e não cabe na pilha padrão de 512 KB das threads da Apple.
    pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setstacksize(&attr, 8 * 1024 * 1024);
    pthread_attr_setdetachstate(&attr, PTHREAD_CREATE_DETACHED);
    pthread_t t;
    if (pthread_create(&t, &attr, rodar, nullptr) != 0) respostas.fechar();
    pthread_attr_destroy(&attr);
}

extern "C" void MOTOR_COLA(MOTOR, _enviar)(const char *linha) { comandos.por(linha); }

extern "C" char *MOTOR_COLA(MOTOR, _ler)(void) {
    std::string linha;
    return respostas.tirar(linha) ? strdup(linha.c_str()) : nullptr;
}
