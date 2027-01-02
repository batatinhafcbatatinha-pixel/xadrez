"""Rebuild the Brazilian Portuguese and English voice assets with VoxCPM2, on this machine.

https://github.com/OpenBMB/VoxCPM (Apache-2.0). Every voice is invented from a written description: no real
person is cloned. The chosen recording of each character becomes its reference, so all its lines share one timbre.

Needs an NVIDIA card with 8 GB and: torch torchaudio (CUDA builds), voxcpm, triton (triton-windows), "transformers<5",
soundfile, faster-whisper. Run from the repo root; every step resumes where it stopped:

    python tools/gerar_vozes.py vozes     # candidates for each character, the best one becomes the reference
    python tools/gerar_vozes.py falas     # every fixed line
    python tools/gerar_vozes.py conferir  # listens with Whisper, redoes the wrong lines
    python tools/gerar_vozes.py instalar  # masters into android/app/src/main/assets/voices

Add character ids to limit a step: python tools/gerar_vozes.py falas pipoca tico
"""
import difflib
import hashlib
import json
import re
import sys
import time
import unicodedata
from pathlib import Path

import numpy as np

ROOT = Path("android/app/src/main")
SRC = ROOT / "java/io/github/batatinha/xadrez"
ASSETS = ROOT / "assets/voices"
WORK = Path("android/build/voxcpm")
REFERENCES = WORK / "referencias"
# The chosen recording of each character. In Git: new lines keep the same voice.
CHOSEN = Path("tools/vozes")
LINES = WORK / "falas"
CHECKS = WORK / "conferencia.json"
RATE = 24000
MODEL = "openbmb/VoxCPM2"
SEEDS = (11, 47, 83)
ATTEMPTS = 6
# Below this similarity between the line and what Whisper heard, the line is recorded again.
GOOD = 0.9

# Who the character is, how they speak, and the median pitch (Hz) the voice may have.
PROFILES = {
    "pipoca": ("a cheerful teenage boy, bright and light voice", "excited, curious and a little clumsy", (110, 290)),
    "gertrudes": ("a sweet elderly grandmother, warm and slightly raspy voice", "slow, tender and unhurried", (140, 290)),
    "tico": ("an energetic man in his mid twenties, low-pitched, sharp and lively male voice", "fast, cocky and impatient", (95, 230)),
    "lucia": ("a woman in her forties, a teacher, clear and velvety voice", "calm, patient and kind", (145, 280)),
    "barao": ("an aristocratic man in his fifties, deep and resonant voice", "formal, elegant and theatrical", (70, 165)),
    "madame": ("a mysterious woman in her thirties, low and breathy voice", "soft, slow and quiet", (135, 270)),
    "gambito": ("a wise old man in his seventies, deep and gravelly voice", "slow, patient and good-humored", (70, 165)),
    "teo": ("a middle-aged man with a deep, low male voice, crisp and clear", "quick, alert and enthusiastic", (85, 195)),
    "iris": ("a woman in her thirties, a strategist, firm and clear voice", "composed, precise and confident", (145, 280)),
    "leo": ("a friendly man in his mid twenties, warm and relaxed voice", "casual, upbeat and encouraging", (80, 185)),
}
ACCENT = {"pt": "native Brazilian Portuguese speaker from São Paulo", "en": "native English speaker"}
# What happened in the game colors the line.
MOODS = {
    "BOT_WINS": "triumphant", "WIN": "proud and happy", "PRAISE_BEST": "impressed and happy",
    "BOT_LOSES_QUEEN": "shocked", "BOT_LOSES_PIECE": "annoyed", "BOT_CHECKS": "daring",
    "BOT_IN_CHECK": "worried", "BOT_LOSES": "resigned", "LOSE": "comforting",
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
    """Same name the app looks for: the first 8 bytes of the SHA-256 of the line."""
    return f"{who}/{hashlib.sha256(line.encode()).hexdigest()[:16]}"


def jobs(chosen):
    """(character, event, line, language), without repeated lines."""
    seen = set()
    for who, lines in inventory().items():
        for event, line, is_english in lines:
            if who in chosen and key(who, line) not in seen:
                seen.add(key(who, line))
                yield who, event, line, "en" if is_english else "pt"


def spoken(line, language):
    """Only what is heard: "(a)" would be read as a voice description, and capitals as an acronym."""
    text = re.sub(r"[A-ZÁÃÇÉÊÓÚÍ]{3,}", lambda m: m[0].capitalize(), line)
    text = text.replace("(a)", "").replace("47", "forty-seven" if language == "en" else "quarenta e sete")
    if language == "pt":
        # Same sound, and the model stumbles on the rarer word.
        text = text.replace("Xeque", "Cheque").replace("xeque", "cheque")
    return text.replace("?!", "?").replace("…", "...")


def load_model():
    import torch
    from voxcpm.model.voxcpm2 import VoxCPM2Model, VoxCPMConfig
    from voxcpm import VoxCPM

    # The default cache holds 8192 steps (over 5 minutes). Short lines need far less, and 8 GB is tight.
    original = VoxCPMConfig.model_validate_json.__func__

    def short_cache(cls, *args, **kwargs):
        config = original(cls, *args, **kwargs)
        config.max_length = 1024
        return config

    # The weights are replaced right after: creating them in 32 bits, with random values, took 9 GB of RAM.
    linear = torch.nn.Linear
    create, fill = linear.__init__, linear.reset_parameters

    def light(self, *args, **kwargs):
        kwargs.setdefault("dtype", torch.bfloat16)
        create(self, *args, **kwargs)

    VoxCPMConfig.model_validate_json = classmethod(short_cache)
    linear.__init__, linear.reset_parameters = light, lambda self: None
    try:
        model = VoxCPM.from_pretrained(MODEL, load_denoiser=False, optimize=True)
    finally:
        del VoxCPMConfig.model_validate_json
        linear.__init__, linear.reset_parameters = create, fill
    assert isinstance(model.tts_model, VoxCPM2Model) and torch.cuda.is_available(), "Sem placa NVIDIA"
    return model


def record(model, target, text, seed, reference=None):
    import soundfile as sf
    import torch

    torch.manual_seed(seed)
    samples = model.generate(text=text, cfg_value=2.0, inference_timesteps=10,
                             reference_wav_path=str(reference) if reference else None)
    rate = model.tts_model.sample_rate
    target.parent.mkdir(parents=True, exist_ok=True)
    partial = target.with_suffix(".parcial.wav")
    sf.write(partial, samples, rate, subtype="PCM_16")
    partial.replace(target)
    return len(samples) / rate


def load_ears():
    import os

    import torch
    # Whisper uses the CUDA libraries that come with PyTorch; on Windows it only looks in PATH.
    os.environ["PATH"] = str(Path(torch.__file__).parent / "lib") + os.pathsep + os.environ["PATH"]
    from faster_whisper import WhisperModel

    try:
        return WhisperModel("large-v3-turbo", device="cuda", compute_type="int8_float16")
    except (RuntimeError, ValueError):
        return WhisperModel("large-v3-turbo", device="cpu", compute_type="int8")


def plain(text):
    text = unicodedata.normalize("NFD", text.lower())
    text = "".join(c for c in text if not unicodedata.combining(c))
    return "".join(c for c in text if c.isalnum())


def listen(ears, path, text, language):
    """Similarity between the text and what was heard, and the transcript."""
    segments, _ = ears.transcribe(str(path), language=language, beam_size=5, condition_on_previous_text=False)
    heard = " ".join(s.text.strip() for s in segments)
    # Same sound, other spelling.
    same = {"47": "forty-seven"} if language == "en" else {
        "47": "quarenta e sete", "10": "dez", "Xeque": "Cheque", "xeque": "cheque", "Tá ": "Está ", "tá ": "está ",
        "Tô ": "Estou ", "tô ": "estou "}
    for written, other in same.items():
        heard, text = heard.replace(written, other), text.replace(written, other)
    return difflib.SequenceMatcher(None, plain(text), plain(heard), autojunk=False).ratio(), heard


def pitch(path):
    """Median pitch in Hz, by autocorrelation of the loud frames."""
    import soundfile as sf

    x, rate = sf.read(path)
    step = rate // 100
    size = rate // 20
    frames = np.array([x[i:i + size] for i in range(0, len(x) - size, step)])
    level = np.sqrt((frames ** 2).mean(axis=1))
    values = []
    for frame in frames[level > .3 * level.max()]:
        frame = frame - frame.mean()
        ac = np.fft.irfft(np.abs(np.fft.rfft(frame, 2 * size)) ** 2)[:size]
        low, high = rate // 400, rate // 60
        peak = low + int(np.argmax(ac[low:high]))
        if ac[peak] > .5 * ac[0]:
            values.append(rate / peak)
    return float(np.median(values)) if values else 0.0


def reference_text(who, language):
    lines = [line for event, line, english in inventory()[who]
             if event == "START" and english == (language == "en")]
    return spoken(" ".join(lines[:2]), language)


def voices(chosen):
    pending = [(who, language) for who in chosen for language in ACCENT
               if not reference(who, language).exists()]
    if not pending:
        return
    model = load_model()
    for who, language in pending:
        person, manner, _ = PROFILES[who]
        for seed in SEEDS:
            target = REFERENCES / f"{who}-{language}-{seed}.wav"
            if not target.exists():
                start = time.time()
                seconds = record(model, target, f"({person}, {ACCENT[language]}, {manner})"
                                 + reference_text(who, language), seed)
                print(f"{target.name}: {seconds:.1f}s de som em {time.time() - start:.0f}s", flush=True)
    del model
    free()
    ears = load_ears()
    for who, language in pending:
        low, high = PROFILES[who][2]
        options = []
        for seed in SEEDS:
            path = REFERENCES / f"{who}-{language}-{seed}.wav"
            score, heard = listen(ears, path, reference_text(who, language), language)
            hz = pitch(path)
            options.append({"semente": seed, "fidelidade": round(score, 3), "tom": round(hz),
                            "serve": low <= hz <= high and score >= .9, "ouvido": heard})
        best = max(options, key=lambda o: (o["serve"], o["fidelidade"]))
        result = {"escolhida": best["semente"], "opcoes": options}
        (REFERENCES / f"{who}-{language}.json").write_text(json.dumps(result, ensure_ascii=False, indent=1), "utf8")
        choose(who, language, best["semente"])
        print(f"{who}-{language}:", [(o["semente"], o["fidelidade"], o["tom"]) for o in options],
              "->", best["semente"], "" if best["serve"] else "ATENÇÃO: nenhuma serve", flush=True)


def free():
    import gc

    import torch
    gc.collect()
    torch.cuda.empty_cache()


def reference(who, language):
    return CHOSEN / f"{who}-{language}.flac"


def choose(who, language, seed):
    """The model listens to references at 16 kHz."""
    import soundfile as sf
    import torch
    import torchaudio

    samples, rate = sf.read(REFERENCES / f"{who}-{language}-{seed}.wav", dtype="float32")
    CHOSEN.mkdir(exist_ok=True)
    sf.write(reference(who, language), torchaudio.functional.resample(torch.from_numpy(samples), rate, 16000).numpy(), 16000)


def text_for(who, event, line, language):
    manner = PROFILES[who][1]
    mood = MOODS.get(event)
    return f"({manner}{', ' + mood if mood else ''}){spoken(line, language)}"


def lines(chosen):
    pending = [job for job in jobs(chosen) if not (LINES / f"{key(job[0], job[2])}.wav").exists()]
    if not pending:
        return
    model = load_model()
    begin = time.time()
    sound = 0.0
    for i, (who, event, line, language) in enumerate(pending, 1):
        sound += record(model, LINES / f"{key(who, line)}.wav", text_for(who, event, line, language),
                        1000, reference(who, language))
        if i % 20 == 0 or i == len(pending):
            spent = time.time() - begin
            print(f"{i}/{len(pending)}: {sound:.0f}s de som em {spent:.0f}s; "
                  f"faltam {spent / i * (len(pending) - i) / 60:.0f} min", flush=True)


def check(chosen):
    """Listens to every line; what came out wrong is recorded with other seeds and the best take stays."""
    done = json.loads(CHECKS.read_text("utf8")) if CHECKS.exists() else {}

    def save():
        CHECKS.write_text(json.dumps(done, ensure_ascii=False, indent=1), "utf8")

    def judge(ears, path, line, language, spoken_line):
        score, heard = listen(ears, path, spoken_line, language)
        import soundfile as sf
        # Slower than any character speaks: silence or babbling after the line.
        info = sf.info(str(path))
        if info.duration > 2.5 + len(spoken_line) / 7:
            score = min(score, .5)
        return round(score, 3), heard

    for attempt in range(ATTEMPTS):
        everything = list(jobs(chosen))
        fresh = [j for j in everything if key(j[0], j[2]) not in done]
        if fresh:
            ears = load_ears()
            for who, event, line, language in fresh:
                name = key(who, line)
                score, heard = judge(ears, LINES / f"{name}.wav", line, language, spoken(line, language))
                done[name] = {"fala": line, "ouvido": heard, "fidelidade": score, "tentativa": 0}
            save()
            del ears
            free()
        bad = [j for j in everything if done[key(j[0], j[2])]["fidelidade"] < GOOD
               and done[key(j[0], j[2])]["tentativa"] < ATTEMPTS - 1]
        print(f"rodada {attempt}: {len(bad)} de {len(everything)} para refazer", flush=True)
        if not bad:
            break
        model = load_model()
        for who, event, line, language in bad:
            name = key(who, line)
            new = LINES / f"{name}.nova.wav"
            if not new.exists():
                record(model, new, text_for(who, event, line, language),
                       2000 + done[name]["tentativa"], reference(who, language))
        del model
        free()
        ears = load_ears()
        for who, event, line, language in bad:
            name = key(who, line)
            new = LINES / f"{name}.nova.wav"
            score, heard = judge(ears, new, line, language, spoken(line, language))
            done[name]["tentativa"] += 1
            if score > done[name]["fidelidade"]:
                new.replace(LINES / f"{name}.wav")
                done[name].update(ouvido=heard, fidelidade=score)
            else:
                new.unlink()
        save()
        del ears
        free()
    for who, _, line, _ in jobs(chosen):
        item = done[key(who, line)]
        if item["fidelidade"] < GOOD:
            print(f"{item['fidelidade']:.2f} {key(who, line)}\n  escrito: {line}\n  ouvido:  {item['ouvido']}")


def master(samples, rate):
    """Trims the silence, resamples to 24 kHz and evens the loudness of all lines."""
    import torch
    import torchaudio

    x = torchaudio.functional.resample(torch.from_numpy(samples), rate, RATE).numpy()
    active = np.flatnonzero(np.abs(x) > .01 * np.max(np.abs(x)))
    x = x[max(0, active[0] - 1200):active[-1] + 3000].copy()
    x[:120] *= np.linspace(0, 1, 120)
    x[-240:] *= np.linspace(1, 0, 240)
    return x * min(.86 / np.max(np.abs(x)), .102 / np.std(x))


def install(chosen):
    import soundfile as sf

    count = 0
    for who, _, line, _ in jobs(chosen):
        samples, rate = sf.read(LINES / f"{key(who, line)}.wav", dtype="float32")
        target = ASSETS / f"{key(who, line)}.flac"
        target.parent.mkdir(parents=True, exist_ok=True)
        sf.write(target, master(samples, rate), RATE, subtype="PCM_16")
        count += 1
    wanted = {f"{key(who, line)}.flac" for who, _, line, _ in jobs(PROFILES)}
    extra = [p for p in ASSETS.glob("*/*.flac") if p.relative_to(ASSETS).as_posix() not in wanted]
    print(f"{count} falas instaladas; {len(extra)} arquivos sem fala correspondente", *extra, sep="\n  ")


if __name__ == "__main__":
    steps = {"vozes": voices, "falas": lines, "conferir": check, "instalar": install}
    if len(sys.argv) < 2 or sys.argv[1] not in steps or not set(sys.argv[2:]) <= PROFILES.keys():
        sys.exit(__doc__)
    sys.stdout.reconfigure(encoding="utf8")
    steps[sys.argv[1]](sys.argv[2:] or list(PROFILES))
