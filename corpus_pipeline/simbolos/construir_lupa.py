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
import re
from pathlib import Path

AQUI = Path(__file__).parent
RAIZ = AQUI.parents[1]
ASSET = RAIZ / "app/src/main/assets/iconografia/lupa_rws.json"
IMG = RAIZ / "app/src/main/assets/iconografia/img/rider-waite"
FUENTE_MAYOR = "Waite, The Pictorial Key to the Tarot (1910), parte II"
FUENTE_MENOR = "Waite, The Pictorial Key to the Tarot (1910), parte III"
SIN_GLOSA = "Observación sobre la imagen"
COMPARACION = "Comparación con "
LIBRO_T = "«Book T» de la Golden Dawn, en The Equinox, vol. I, n.º 8 (Londres, 1912)"

# Con qué mazo compara la lupa cada carta, y por qué ese.
COMPARAR_MENORES = (
    "sola-busca",
    "El Sola Busca (c. 1491) es el primer mazo conocido con escenas en todas las cartas "
    "numeradas: el gran precedente de los menores ilustrados de Pamela Colman Smith.",
)
COMPARAR_MAYORES = (
    "conver-1760",
    "El Tarot de Marsella de Nicolas Conver (1760) llegó a ser el modelo de referencia: "
    "compara qué conservó y qué cambió el Rider-Waite.",
)
COMPARAR_PROPIO = {
    "three_of_swords": "Pamela Colman Smith tomó este emblema casi literalmente del tres de "
    "espadas del Sola Busca (c. 1491), uno de los préstamos más claros entre ambos mazos.",
}

# Motivos que se repiten entre cartas: (id, nombre para mostrar, patrón sobre el título).
MOTIVOS = [
    ("sol", "el sol", r"\bsol\b"),
    ("luna", "la luna", r"\blunas?\b"),
    ("estrellas", "las estrellas", r"\bestrellas?\b"),
    ("nubes", "las nubes", r"\bnubes?\b"),
    ("agua", "el agua", r"\b(agua|mar|r[ií]o|lago|estanque|arroyo|cascada)\b"),
    ("montanas", "las montañas", r"\b(monta[ñn]as?|pe[ñn]ascos?|colinas?|cumbres?|picos?)\b"),
    ("corona", "la corona", r"\bcoronas?\b"),
    ("rosas", "las rosas", r"\brosas?\b"),
    ("lirios", "los lirios", r"\blirios?\b"),
    ("angel", "el ángel", r"\b[áa]ngel(es)?\b"),
    ("serpiente", "la serpiente", r"\bserpientes?\b"),
    ("columnas", "las columnas", r"\b(columnas?|pilares?)\b"),
    ("aves", "las aves", r"\b(p[áa]jaros?|[áa]guilas?|aves?|halc[óo]n|paloma|ibis)\b"),
    ("leon", "el león", r"\bleo(n|nes)|le[óo]n\b"),
    ("perro", "el perro y el lobo", r"\b(perros?|lobos?)\b"),
    ("toro", "el toro", r"\btoros?\b"),
    ("caballo", "el caballo", r"\bcaballos?\b"),
    ("nino", "el niño", r"\bni[ñn]os?\b"),
    (
        "edificios",
        "torres, casas y ciudades",
        r"\b(torres?|torreón|castillos?|casa|ciudad|casa se[ñn]orial|monasterio)\b",
    ),
    ("barcos", "los barcos", r"\b(barcos?|batea|barquero)\b"),
    ("puente", "los puentes", r"\bpuentes?\b"),
    ("esfinge", "las esfinges", r"\besfinges?\b"),
    ("venda", "los ojos vendados", r"\b(venda|vendados)\b"),
    ("vitral", "los vitrales", r"\b(vitral|ventana iluminada)\b"),
    ("trono", "los tronos", r"\btronos?\b"),
    ("cetro", "los cetros", r"\bcetros?\b"),
    ("manto", "los mantos", r"\bmantos?\b"),
    ("mano_alzada", "la mano alzada", r"\bmano alzada\b"),
    ("arbol", "los árboles", r"\bárbol(es)?\b"),
    ("gorro", "el gorro rojo", r"\bgorro rojo\b"),
    ("banco", "el banco", r"\bbanco\b"),
    ("vara", "la vara que se sostiene", r"\bvara (en alto|que blande|en que se apoya)\b"),
    ("espada", "la espada", r"^la espada( desnuda| hacia el suelo)?$"),
    ("arco", "los arcos", r"^el arco( del monasterio)?$"),
    ("rocio", "el rocío", r"\brocío\b"),
    ("copa", "la copa", r"^la (gran )?copa$"),
    ("balanza", "la balanza", r"\bbalanza\b"),
    ("globo", "el globo", r"\bglobo\b"),
    ("lemniscata", "el ocho tendido", r"ocho tendido|lemniscata"),
    ("guirnalda", "las guirnaldas", r"\bguirnaldas?\b"),
    ("brotes", "las varas que brotan", r"\bbrotes?\b"),
    ("monograma", "el monograma de Pamela Colman Smith", r"\bmonograma\b"),
    ("rotulo", "el rótulo", r"\br[óo]tulo\b"),
]


def motivo(titulo: str) -> str | None:
    t = titulo.lower()
    for mid, _, patron in MOTIVOS:
        if re.search(patron, t):
            return mid
    return None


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


def _de(planeta: str) -> str:
    """«de» + planeta, con la contracción: «del Sol», «de la Luna», «de Marte»."""
    return "del " + planeta[3:] if planeta.startswith("el ") else "de " + planeta


def _tipo(p: list) -> str:
    if p[4]:
        return "waite"
    if len(p) > 5 and p[5].startswith(COMPARACION):
        return "comparacion"
    return "visto"


def _fuente(p: list, base: str) -> str:
    tipo = _tipo(p)
    if tipo == "waite":
        return p[5] if len(p) > 5 else base
    return p[5] if tipo == "comparacion" else SIN_GLOSA


def validar_extras(lotes: dict, libro_t: dict) -> list[str]:
    """Libro T: las 36 numeradas y nada más. Comparación: el mazo tiene imagen de la carta."""
    errores = []
    numeradas = {
        c for c in lotes if re.match(r"(two|three|four|five|six|seven|eight|nine|ten)_of_", c)
    }
    if set(libro_t) != numeradas:
        errores.append(f"Libro T: no coincide con las 36 numeradas ({len(libro_t)})")
    raiz_img = IMG.parent
    # Las láminas no se versionan (ver .gitignore): en una copia limpia, como la CI, no
    # hay carpeta que revisar. Si la carpeta existe, la comprobación es estricta.
    hay_imagenes = raiz_img.is_dir()
    for cid in lotes:
        mayor = "_of_" not in cid or cid == "wheel_of_fortune"
        mazo = (COMPARAR_MAYORES if mayor else COMPARAR_MENORES)[0]
        if hay_imagenes and not (raiz_img / mazo / f"{cid}.webp").exists():
            errores.append(f"{cid}: sin imagen de {mazo} para comparar")
        for p in lotes[cid]["spots"]:
            if not p[4] and len(p) > 5 and not p[5].startswith(COMPARACION):
                errores.append(f"{cid} «{p[2]}»: fuente sin cita ni comparación")
    for cid in COMPARAR_PROPIO:
        if cid not in lotes:
            errores.append(f"comparación propia de carta inexistente: {cid}")
    return errores


def construir(lotes: dict, libro_t: dict | None = None) -> dict:
    libro_t = libro_t or {}
    cartas = {}
    for cid, carta in lotes.items():
        mayor = "_of_" not in cid or cid == "wheel_of_fortune"
        base = FUENTE_MAYOR if mayor else FUENTE_MENOR
        conj = carta.get("conjunto")
        mazo, nota = COMPARAR_MAYORES if mayor else COMPARAR_MENORES
        gd = libro_t.get(cid)
        cartas[cid] = {
            "overall": {"text": conj[0], "quote": conj[1], "source": base} if conj else None,
            "goldenDawn": {
                "text": f"En el Libro T de la Golden Dawn, esta carta es el «{gd['titulo_es']}» "
                f"y corresponde al decanato {_de(gd['planeta'])} en {gd['signo']}.",
                "quote": gd["titulo_en"],
                "source": LIBRO_T,
            }
            if gd
            else None,
            "compare": {"deckId": mazo, "note": COMPARAR_PROPIO.get(cid, nota)},
            "spots": [
                {
                    "x": p[0],
                    "y": p[1],
                    "title": p[2],
                    "text": p[3],
                    "quote": p[4],
                    "source": _fuente(p, base),
                    "kind": _tipo(p),
                    "motif": motivo(p[2]),
                }
                for p in carta["spots"]
            ],
        }
    return {
        "schemaVersion": 1,
        "deckId": "rider-waite",
        "about": "Lupa de símbolos: dónde está cada elemento en la carta y qué dice de él "
        "A. E. Waite (1910). Las glosas resumen a Waite; donde él calla, se dice qué se ve. "
        "Títulos de la Golden Dawn según el Libro T (1912).",
        "motifs": {mid: nombre for mid, nombre, _ in MOTIVOS},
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
    libro_t = json.loads((AQUI / "libro_t.json").read_text(encoding="utf-8"))
    errores = validar_extras(lotes, libro_t)
    if errores:
        print("\n".join(errores))
        raise SystemExit(f"[FALLO] {len(errores)} problemas")
    datos = construir(lotes, libro_t)
    ASSET.write_text(json.dumps(datos, ensure_ascii=False, indent=1), encoding="utf-8")
    n = sum(len(c["spots"]) for c in lotes.values())
    print(f"[OK] {len(lotes)} cartas, {n} símbolos -> {ASSET.relative_to(RAIZ)}")
    if args.hojas:
        hojas(lotes, args.hojas)
        print(f"[OK] hojas de control en {args.hojas}")


if __name__ == "__main__":
    main()
