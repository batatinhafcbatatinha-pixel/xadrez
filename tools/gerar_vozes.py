"""Rebuild the Brazilian Portuguese and English voice assets, retaining original character timbres.
Requires numpy, soundfile, edge-tts. Run from repo root. Only the fixed spoken lines
are sent to the speech service. Source audio is cached in android/build/voice-source.
"""
import asyncio
import hashlib
import io
import re
import sys
from pathlib import Path

import numpy as np
import soundfile as sf

ROOT = Path("android/app/src/main")
SRC = ROOT / "java/io/github/batatinha/xadrez"
CACHE = Path("android/build/voice-source")
OUT = Path("android/build/voice-master")
RATE = 24000
# Voice, pitch delta (Hz), speed delta (%), final sample-rate ratio.
PROFILES = {
    # Bots: ajustes pequenos. Pitch alto e reamostragem longe de 1.0 deslocam os
    # formantes e deixam a voz com cara de sintetizada.
    "tico": ("Antonio", 6, 8, 1.0),
    "gertrudes": ("Francisca", -6, -10, .975),
    "madame": ("Francisca", 3, -7, 1.0),
    "gambito": ("Antonio", -5, -10, .985),
    "lucia": ("Francisca", -3, -4, 1.0),
    "barao": ("Antonio", -6, -3, .975),
    "teo": ("Antonio", 3, 8, 1.0),
    "leo": ("Antonio", 2, 3, 1.0),
    "iris": ("Francisca", 1, 2, 1.0),
    # Rapaz jovem: sem reamostragem, que desloca os formantes e soa robótico.
    "pipoca": ("Antonio", 3, 6, 1.0),
}

# English narrators; pitch, speed and resampling come from PROFILES.
ENGLISH = {
    "tico": "en-US-GuyNeural", "gertrudes": "en-GB-SoniaNeural", "madame": "en-US-MichelleNeural",
    "gambito": "en-US-RogerNeural", "lucia": "en-US-JennyNeural", "barao": "en-GB-RyanNeural",
    "teo": "en-US-EricNeural", "leo": "en-US-BrianNeural", "iris": "en-US-AriaNeural",
    "pipoca": "en-US-SteffanNeural",
}


def translations():
    source = (SRC / "i18n/InglesFalas.kt").read_text("utf8")
    return dict(re.findall(r'"([^"]+)" to\s+"([^"]+)"', source))


def inventory():
    """(event, line, is_english) of every fixed line, by character."""
    result = {}
    english = translations()
    for path in ("bots/Bots.kt", "coach/Coaches.kt"):
        for section in (SRC / path).read_text("utf8").split('id = "')[1:]:
            who = section.split('"')[0]
            groups = re.findall(r'(?:Bot|Coach)Event\.(\w+) to listOf\((.*?)\),\s*\n', section, re.S)
            lines = [(event, line) for event, group in groups
                     for line in re.findall('"([^"]+)"', group) if '{' not in line]
            result[who] = [(event, line, False) for event, line in lines]
            result[who] += [(event, english[line], True) for event, line in lines]
    assert result.keys() == PROFILES.keys()
    return result


def key(who, line):
    return Path(who) / hashlib.sha256(line.encode()).hexdigest()[:16]


async def fetch(who, event, line, is_english):
    import edge_tts
    voice, pitch, speed, _ = PROFILES[who]
    if event in {"BOT_LOSES_QUEEN", "BOT_CHECKS", "BOT_WINS", "WIN", "PRAISE_BEST"}:
        pitch += 3
        speed += 2
    if line.startswith(("A Baronesa?!", "The Baroness?!")):
        pitch, speed = -1, 5
    text = re.sub(r'[A-ZÁÃÇÉÊÓÚÍ]{3,}', lambda m: m[0].capitalize(), line)
    text = text.replace("(a)", "").replace("47", "forty-seven" if is_english else "quarenta e sete").replace("?!", "?")
    text = text.replace("...", "…").replace("Opa opa opa", "Opa, opa, opa")
    name = ENGLISH[who] if is_english else f"pt-BR-{voice}Neural"
    cache = CACHE / key(who, line).with_suffix(".mp3")
    if cache.exists():
        return
    cache.parent.mkdir(parents=True, exist_ok=True)
    for attempt in range(4):
        try:
            stream = edge_tts.Communicate(text, name, pitch=f"{pitch:+d}Hz", rate=f"{speed:+d}%")
            audio = bytearray()
            async for msg in stream.stream():
                if msg["type"] == "audio":
                    audio.extend(msg["data"])
            data, rate = sf.read(io.BytesIO(audio))
            assert rate == RATE and len(data) > RATE // 5 and np.max(np.abs(data)) > .01
            cache.write_bytes(audio)
            return
        except Exception:
            if attempt == 3:
                raise
            await asyncio.sleep(2 ** (attempt + 1))


async def download():
    jobs = asyncio.Queue()
    lines = inventory()
    for i in range(max(map(len, lines.values()))):
        for who in PROFILES:
            if i < len(lines[who]):
                jobs.put_nowait((who, *lines[who][i]))

    total = jobs.qsize()
    completed = 0

    async def worker():
        nonlocal completed
        while not jobs.empty():
            item = jobs.get_nowait()
            await fetch(*item)
            completed += 1
            if completed % 25 == 0:
                print("Remaining", total - completed, flush=True)
            await asyncio.sleep(.5)
    await asyncio.gather(worker(), worker())


def master(samples, who):
    """Apply one band-limited resample, no time-varying pitch or generated noise."""
    ratio = PROFILES[who][3]
    active = np.flatnonzero(np.abs(samples) > .003)
    if not len(active):
        raise ValueError("Silent source")
    x = samples[max(0, active[0] - 1440):active[-1] + 3120]
    # Padding avoids wrap-around at consonants. Use smooth FFT sizes for short clips.
    n = 1 << (len(x) + 2048 - 1).bit_length()
    m = round(n / ratio / 256) * 256
    spectrum = np.fft.rfft(np.pad(x, (1024, n - len(x) - 1024)))
    hz = np.fft.rfftfreq(n, 1 / RATE) * n / m
    # Gentle presence cut avoids the hard edge of short, emphatic lines.
    db = np.interp(hz, [0, 40, 85, 280, 1100, 2800, 3900, 5800, 8200, 10800, 12000],
                   [-70, -12, 0, .45, 0, -.5, -1.25, -.8, -.35, -1, -80])
    if who == "madame":
        db -= np.interp(hz, [0, 1200, 4200, 9000], [0, 0, 1.2, 1.7])
    spectrum *= 10 ** (db / 20)
    spectrum[min(m, n) // 2:] = 0
    y = np.fft.irfft(spectrum, m) * (m / n)
    y = y[round(1024 * m / n):round((1024 + len(x)) * m / n)]
    if who == "tico":
        loud = np.flatnonzero(abs(y) > .006)
        for k in np.flatnonzero(np.diff(loud) > 10560)[::-1]:
            left, right = loud[k] + 4800, loud[k + 1] - 3600
            fade = np.linspace(1, 0, 240)
            splice = y[left:left + 240] * fade + y[right - 240:right] * (1 - fade)
            y = np.concatenate([y[:left], splice, y[right:]])
    y[:120] *= np.linspace(0, 1, 120)
    y[-240:] *= np.linspace(1, 0, 240)
    y *= min(.86 / max(abs(y)), .102 / np.std(y))
    return y


def render():
    count = 0
    for who, items in inventory().items():
        for _, line, _ in items:
            stem = key(who, line)
            src = CACHE / stem.with_suffix(".mp3")
            if not src.exists():
                continue
            target = OUT / stem.with_suffix(".flac")
            if not target.exists() or target.stat().st_mtime < max(src.stat().st_mtime, Path(__file__).stat().st_mtime):
                data, rate = sf.read(src)
                assert rate == RATE
                result = master(data, who)
                target.parent.mkdir(exist_ok=True, parents=True)
                sf.write(target, result, RATE, subtype="PCM_16")
                check, rate = sf.read(target)
                assert rate == RATE and np.max(abs(result - check)) < 1 / 32768
            count += 1
    print("Mastered", count, "of", sum(map(len, inventory().values())))


if __name__ == "__main__":
    if "--fetch" in sys.argv:
        asyncio.run(download())
    if "--render" in sys.argv:
        render()
