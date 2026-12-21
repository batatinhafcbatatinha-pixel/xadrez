"""Gera os sons originais do tabuleiro (WAV 44.1 kHz mono 16 bits), só com a biblioteca padrão.

uso: python tools/gerar_sons.py android/app/src/main/res/raw
"""
import math
import random
import struct
import sys
import wave
from pathlib import Path

SR = 44100
rng = random.Random(7)


def silence(ms):
    return [0.0] * int(SR * ms / 1000)


def mix(*tracks):
    n = max(len(t) for t in tracks)
    out = [0.0] * n
    for t in tracks:
        for i, v in enumerate(t):
            out[i] += v
    return out


def offset(track, ms):
    return silence(ms) + track


def modal(freq, partials, ms, decay_ms, amp=1.0, attack_ms=0.8, glide=1.0):
    """Soma de senoides com decaimento exponencial (madeira, marimba, sino)."""
    n = int(SR * ms / 1000)
    out = []
    phases = [0.0] * len(partials)
    for i in range(n):
        t = i / SR
        f_now = freq * (glide ** (t * 1000 / ms))
        env = math.exp(-t * 1000 / decay_ms)
        att = min(1.0, t * 1000 / attack_ms)
        v = 0.0
        for k, (ratio, gain, dmul) in enumerate(partials):
            phases[k] += 2 * math.pi * f_now * ratio / SR
            v += math.sin(phases[k]) * gain * math.exp(-t * 1000 / (decay_ms * dmul))
        out.append(v * env * att * amp)
    return out


def noise(ms, decay_ms, amp, lowpass=0.3, highpass=0.0):
    n = int(SR * ms / 1000)
    out, lp, prev = [], 0.0, 0.0
    for i in range(n):
        t = i / SR
        x = rng.uniform(-1, 1)
        lp += lowpass * (x - lp)
        hp = lp - prev * highpass
        prev = lp
        out.append(hp * amp * math.exp(-t * 1000 / decay_ms))
    return out


def normalize(track, peak=0.85):
    m = max(abs(v) for v in track) or 1.0
    # pequeno fade-out para não estalar
    fade = int(SR * 0.004)
    for i in range(1, fade + 1):
        track[-i] *= i / fade
    return [v / m * peak for v in track]


def save(path, track, peak=0.85):
    track = normalize(track, peak)
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, v)) * 32767)) for v in track))


WOOD = [(1.0, 1.0, 1.0), (2.76, 0.45, 0.5), (5.4, 0.2, 0.3)]
MARIMBA = [(1.0, 1.0, 1.0), (3.93, 0.35, 0.35), (9.9, 0.08, 0.15)]
BELL = [(1.0, 1.0, 1.0), (2.76, 0.5, 0.6), (5.4, 0.25, 0.4), (8.9, 0.12, 0.25)]


def main(out_dir):
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    # pegar: "tic" agudo, curtinho
    for name, f in zip("abc", (1050, 1180, 1320)):
        save(out / f"som_pegar_{name}.wav", mix(modal(f, WOOD, 70, 18), noise(8, 2, 0.35, 0.6)), 0.55)
    # soltar: "toc" de madeira mais grave e encorpado
    for name, f in zip("abc", (360, 410, 460)):
        body = modal(f, WOOD, 140, 38)
        click = modal(f * 3.1, WOOD, 40, 8, 0.5)
        save(out / f"som_soltar_{name}.wav", mix(body, click, noise(10, 3, 0.4, 0.5)), 0.8)
    # capturar: toc + estalo
    for name, f in zip("ab", (340, 400)):
        body = modal(f, WOOD, 180, 45)
        crack = noise(90, 22, 1.0, 0.85, 0.9)
        sparkle = offset(modal(f * 4.2, WOOD, 90, 25, 0.35), 15)
        save(out / f"som_capturar_{name}.wav", mix(body, crack, sparkle), 0.9)
    # desselecionar: tic suave descendo
    save(out / "som_desselecionar.wav", modal(760, WOOD, 90, 25, glide=0.75), 0.45)
    # inválido: dois "bóps" graves e macios
    bop = modal(240, [(1.0, 1.0, 1.0), (2.0, 0.3, 0.5)], 90, 35, glide=0.85)
    save(out / "som_invalido.wav", mix(bop, offset(modal(200, [(1.0, 1.0, 1.0), (2.0, 0.3, 0.5)], 110, 40, glide=0.85), 110)), 0.6)
    # xeque: sininho curto
    save(out / "som_xeque.wav", mix(modal(1568, BELL, 450, 140), offset(modal(2093, BELL, 380, 110, 0.6), 60)), 0.55)
    # explosão (atômico): baque grave descendo + chiado longo
    thump = modal(90, [(1.0, 1.0, 1.0), (1.5, 0.5, 0.6), (2.3, 0.3, 0.4)], 650, 220, glide=0.55)
    rumble = noise(700, 260, 0.9, 0.08)
    crack = noise(120, 30, 0.8, 0.9, 0.9)
    save(out / "som_explosao.wav", mix(thump, rumble, crack), 0.95)
    # combo: escala maior ascendente estilo marimba (Dó5 a Dó6)
    for i, f in enumerate((523.25, 587.33, 659.25, 698.46, 783.99, 880.0, 987.77, 1046.5), start=1):
        save(out / f"som_combo_{i}.wav", modal(f, MARIMBA, 420, 160), 0.7)
    # pouco tempo: dois toques suaves de marimba subindo, curtos; chamam a atenção sem assustar
    ding = modal(880.0, MARIMBA, 260, 90)
    dong = offset(modal(1174.66, MARIMBA, 300, 100, 0.85), 150)
    save(out / "som_pouco_tempo.wav", mix(ding, dong), 0.6)
    print("sons gerados em", out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "android/app/src/main/res/raw")
