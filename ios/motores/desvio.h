// Incluído à força em todos os arquivos dos motores (clang -include).
//
// Os motores foram feitos para ser programas: leem do teclado, escrevem na tela e fecham com exit().
// No iPhone os dois rodam dentro do app, então cada um recebe a sua entrada, a sua saída e um exit()
// que só encerra o próprio motor. MOTOR é "sf" ou "fairy".

// As bibliotecas entram antes dos desvios, para não serem afetadas por eles.
#include <cstdlib>
#include <cstdio>
#include <filesystem>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <memory>
#include <mutex>
#include <sstream>
#include <string>
#include <thread>
#include <pthread.h>
#include <stdlib.h>
#include <unistd.h>

#define MOTOR_COLA2(a, b) a##b
#define MOTOR_COLA(a, b) MOTOR_COLA2(a, b)

[[noreturn]] void MOTOR_COLA(MOTOR, _exit)(int);

namespace std {
extern istream MOTOR_COLA(MOTOR, _cin);
extern ostream MOTOR_COLA(MOTOR, _cout);
using ::MOTOR_COLA(MOTOR, _exit);
}

#define cin MOTOR_COLA(MOTOR, _cin)
#define cout MOTOR_COLA(MOTOR, _cout)
#define exit MOTOR_COLA(MOTOR, _exit)
