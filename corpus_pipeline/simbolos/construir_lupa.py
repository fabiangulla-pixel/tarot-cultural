"""Construye la lupa de símbolos del Rider-Waite para la app.

Junta los lotes de lupa/*.json (escritos a mano: coordenadas sobre la
miniatura de la app, glosa en español y cita de Waite) y escribe
app/src/main/assets/iconografia/lupa_rws.json.

Antes de escribir comprueba, y aborta si algo falla:
- que estén las 78 cartas, ni una más;
- que cada coordenada caiga dentro de la carta;
- que cada cita en inglés aparezca, letra por letra, en Waite (waite_rws.json):
  en la carta misma o, si el punto declara otra fuente, en alguna carta;
- que ningún punto quede a menos de 40 px de otro en un teléfono (la yema
  del dedo no los distinguiría).

Uso:
    python construir_lupa.py            # valida y escribe el asset
    python construir_lupa.py --hojas D  # además, hojas de control en D
"""

from __future__ import annotations

import argparse
import json
import math
from pathlib import Path

AQUI = Path(__file__).parent
RAIZ = AQUI.parents[1]
ASSET = RAIZ / "app/src/main/assets/iconografia/lupa_rws.json"
IMG = RAIZ / "app/src/main/assets/iconografia/img/rider-waite"
FUENTE_MAYOR = "Waite, The Pictorial Key to the Tarot (1910), parte II"
FUENTE_MENOR = "Waite, The Pictorial Key to the Tarot (1910), parte III"
SIN_GLOSA = "Sin glosa en Waite (1910)"
# Tamaño de la carta en un teléfono típico (ancho útil 360 dp) y separación mínima.
ANCHO_DP, ALTO_DP, MIN_DP = 360.0, 617.0, 40.0


def _norm(s: str) -> str:
    # El texto de Wikisource trae guiones suaves; no deben romper la comparación.
    return s.replace("\u00ad", "")


def cargar() -> tuple[dict, dict]:
    waite = json.loads((AQUI / "waite_rws.json").read_text(encoding="utf-8"))
    lotes: dict = {}
    for f in sorted((AQUI / "lupa").glob("*.json")):
        datos = json.loads(f.read_text(encoding="utf-8"))
        repetidas = set(datos) & set(lotes)
        if repetidas:
            raise SystemExit(f"{f.name}: cartas repetidas {sorted(repetidas)}")
        lotes.update(datos)
    return waite, lotes


def validar(waite: dict, lotes: dict) -> list[str]:
    errores = []
    if set(lotes) != set(waite):
        errores.append(
            f"faltan {sorted(set(waite) - set(lotes))}, sobran {sorted(set(lotes) - set(waite))}"
        )
    todo = _norm(" ".join(waite.values()))
    for cid, carta in lotes.items():
        propio = _norm(waite.get(cid, ""))
        conj = carta.get("conjunto")
        if conj and _norm(conj[1]) not in propio:
            errores.append(f"{cid} conjunto: cita no hallada: {conj[1]!r}")
        puntos = carta["spots"]
        if not puntos:
            errores.append(f"{cid}: sin puntos")
        for i, p in enumerate(puntos):
            x, y, titulo, texto, cita = p[:5]
            otra = p[5] if len(p) > 5 else None
            if not (0.02 <= x <= 0.98 and 0.02 <= y <= 0.98):
                errores.append(f"{cid} #{i + 1} {titulo}: fuera de la carta ({x}, {y})")
            if not texto.strip() or not titulo.strip():
                errores.append(f"{cid} #{i + 1}: sin título o sin texto")
            if cita and _norm(cita) not in (todo if otra else propio):
                errores.append(f"{cid} #{i + 1} {titulo}: cita no hallada: {cita!r}")
        for i in range(len(puntos)):
            for j in range(i + 1, len(puntos)):
                dx = (puntos[i][0] - puntos[j][0]) * ANCHO_DP
                dy = (puntos[i][1] - puntos[j][1]) * ALTO_DP
                if math.hypot(dx, dy) < MIN_DP:
                    errores.append(f"{cid}: «{puntos[i][2]}» y «{puntos[j][2]}» casi se tocan")
    return errores


def construir(lotes: dict) -> dict:
    cartas = {}
    for cid, carta in lotes.items():
        mayor = "_of_" not in cid or cid == "wheel_of_fortune"
        base = FUENTE_MAYOR if mayor else FUENTE_MENOR
        conj = carta.get("conjunto")
        cartas[cid] = {
            "overall": {"text": conj[0], "quote": conj[1], "source": base} if conj else None,
            "spots": [
                {
                    "x": p[0],
                    "y": p[1],
                    "title": p[2],
                    "text": p[3],
                    "quote": p[4],
                    "source": (p[5] if len(p) > 5 else base) if p[4] else SIN_GLOSA,
                }
                for p in carta["spots"]
            ],
        }
    return {
        "schemaVersion": 1,
        "deckId": "rider-waite",
        "about": "Lupa de símbolos: dónde está cada elemento en la carta y qué dice de él "
        "A. E. Waite (1910). Las glosas resumen a Waite; donde él calla, se dice.",
        "cards": cartas,
    }


def hojas(lotes: dict, destino: Path) -> None:
    from PIL import Image, ImageDraw, ImageFont

    destino.mkdir(parents=True, exist_ok=True)
    fuente = ImageFont.truetype("arialbd.ttf", 13)
    ids = list(lotes)
    for s in range(0, len(ids), 6):
        grupo = ids[s : s + 6]
        hoja = Image.new("RGB", (6 * 280, 500), "white")
        for k, cid in enumerate(grupo):
            im = Image.open(IMG / f"{cid}.webp").convert("RGB").resize((270, 463))
            d = ImageDraw.Draw(im)
            for n, p in enumerate(lotes[cid]["spots"], 1):
                cx, cy = p[0] * 270, p[1] * 463
                d.ellipse(
                    [cx - 9, cy - 9, cx + 9, cy + 9], fill=(169, 48, 31), outline="white", width=2
                )
                d.text((cx, cy), str(n), fill="white", font=fuente, anchor="mm")
            hoja.paste(im, (k * 280 + 5, 30))
            ImageDraw.Draw(hoja).text((k * 280 + 5, 8), cid, fill="black", font=fuente)
        hoja.save(destino / f"control_{s // 6:02d}.png")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--hojas", type=Path)
    args = ap.parse_args()
    waite, lotes = cargar()
    errores = validar(waite, lotes)
    if errores:
        print("\n".join(errores))
        raise SystemExit(f"[FALLO] {len(errores)} problemas")
    ASSET.write_text(json.dumps(construir(lotes), ensure_ascii=False, indent=1), encoding="utf-8")
    n = sum(len(c["spots"]) for c in lotes.values())
    print(f"[OK] {len(lotes)} cartas, {n} símbolos -> {ASSET.relative_to(RAIZ)}")
    if args.hojas:
        hojas(lotes, args.hojas)
        print(f"[OK] hojas de control en {args.hojas}")


if __name__ == "__main__":
    main()
