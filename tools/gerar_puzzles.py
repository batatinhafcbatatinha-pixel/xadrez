"""Seleciona puzzles do banco do Lichess (CC0) para o app.

uso: python tools/gerar_puzzles.py engine/dados/puzzles.csv.zst android/app/src/main/assets/puzzles.csv
"""
import csv
import io
import sys
from collections import defaultdict
from compression import zstd

POR_FAIXA = 160
FAIXAS = range(400, 2700, 100)


def main(src, dst):
    faixas = defaultdict(list)
    com_zst = zstd.open(src, "rt", encoding="utf-8", newline="")
    leitor = csv.DictReader(com_zst)
    for r in leitor:
        try:
            rating = int(r["Rating"]); pop = int(r["Popularity"]); jogos = int(r["NbPlays"]); dev = int(r["RatingDeviation"])
        except ValueError:
            continue
        if pop < 88 or jogos < 400 or dev > 85:
            continue
        faixa = (rating // 100) * 100
        if faixa not in FAIXAS or len(faixas[faixa]) >= POR_FAIXA:
            continue
        if len(r["Moves"].split()) > 9:
            continue
        faixas[faixa].append((r["PuzzleId"], r["FEN"], r["Moves"], rating, r["Themes"]))
        if all(len(faixas[f]) >= POR_FAIXA for f in FAIXAS):
            break
    total = 0
    with open(dst, "w", encoding="utf-8", newline="") as f:
        f.write("id,fen,moves,rating,themes\n")
        for faixa in FAIXAS:
            for p in faixas[faixa]:
                f.write(",".join(map(str, p)) + "\n")
                total += 1
    print(total, "puzzles em", dst)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
