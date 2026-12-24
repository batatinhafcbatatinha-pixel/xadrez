// Os dois motores de xadrez vistos pelo Swift. Cada um conversa em UCI, uma linha por vez.
#ifndef MOTORES_H
#define MOTORES_H

#ifdef __cplusplus
extern "C" {
#endif

/// Liga o motor numa thread própria. Chamar uma única vez por motor.
void sf_ligar(void);
void fairy_ligar(void);

/// Envia um comando, sem a quebra de linha.
void sf_enviar(const char *linha);
void fairy_enviar(const char *linha);

/// Espera a próxima linha. Quem recebe libera com free(). NULL se o motor parou.
char *sf_ler(void);
char *fairy_ler(void);

#ifdef __cplusplus
}
#endif

#endif
