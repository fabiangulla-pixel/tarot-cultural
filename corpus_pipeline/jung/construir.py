"""Genera app/src/main/assets/jung.json a partir de los textos de esta carpeta.

Los textos viven en Markdown (conceptos.md, mayores_*.md, menores.md, ensayos.md) para
poder escribirlos y revisarlos como prosa; este script los valida y los convierte en el
JSON que lee la app (JungLoader, esquema 2). Uso:

    python corpus_pipeline/jung/construir.py
"""

import json
import re
from pathlib import Path

CARPETA = Path(__file__).parent
SALIDA = CARPETA.parents[1] / "app/src/main/assets/jung.json"
ESQUEMA = 2
META = {"nombre", "fuente", "arquetipos", "tipo", "titulo", "cartas"}

PALOS = {
    "wands": ("intuicion", "Bastos e intuición: la función que capta posibilidades y lo "
              "que está por venir."),
    "cups": ("sentimiento", "Copas y sentimiento: la función que valora, que dice qué "
             "importa y qué no."),
    "swords": ("pensamiento", "Espadas y pensamiento: la función que distingue, nombra y "
               "juzga."),
    "pentacles": ("sensacion", "Oros y sensación: la función que percibe lo concreto, lo "
                  "que está aquí."),
}  # fmt: skip
NOTA_PALOS = (
    "Correspondencia frecuente en el tarot posjunguiano, no unánime: algunos autores "
    "intercambian bastos y espadas."
)
MAYORES = [
    "the_fool", "the_magician", "the_high_priestess", "the_empress", "the_emperor",
    "the_hierophant", "the_lovers", "the_chariot", "justice", "the_hermit",
    "wheel_of_fortune", "strength", "the_hanged_man", "death", "temperance", "the_devil",
    "the_tower", "the_star", "the_moon", "the_sun", "judgement", "the_world",
]  # fmt: skip
RANGOS = [
    "ace", "two", "three", "four", "five", "six", "seven",
    "eight", "nine", "ten", "page", "knight", "queen", "king",
]  # fmt: skip
MENORES = [f"{r}_of_{p}" for p in PALOS for r in RANGOS]


def bloques(texto):
    """[(cabecera, cuerpo)] de cada `=== cabecera`; lo anterior al primero se ignora."""
    partes = re.split(r"^=== (.+)$", texto, flags=re.M)
    return [(partes[i].strip(), partes[i + 1]) for i in range(1, len(partes), 2)]


def analizar(cuerpo):
    """Devuelve (meta, párrafos sueltos, apartados). Cada apartado: título, meta, texto."""
    meta, sueltos, apartados = {}, [], []
    actual = None
    for linea in cuerpo.strip().splitlines():
        linea = linea.rstrip()
        if linea.startswith("## "):
            actual = {"title": linea[3:].strip(), "meta": {}, "parrafos": []}
            apartados.append(actual)
            continue
        m = re.match(r"^(\w+):\s?(.*)$", linea)
        destino = actual["meta"] if actual else meta
        sin_texto = not (actual["parrafos"] if actual else sueltos)
        if m and m.group(1) in META and sin_texto:
            destino[m.group(1)] = m.group(2).strip()
        elif linea:
            (actual["parrafos"] if actual else sueltos).append(linea)
    for a in apartados:
        a["text"] = "\n\n".join(a.pop("parrafos"))
    return meta, sueltos, apartados


def lista(valor):
    return [x.strip() for x in valor.split(",") if x.strip()]


def conceptos():
    out = {}
    for cid, cuerpo in bloques((CARPETA / "conceptos.md").read_text(encoding="utf-8")):
        meta, sueltos, _ = analizar(cuerpo)
        titulo, vol = (x.strip() for x in meta["fuente"].split("|"))
        out[cid] = {
            "name": meta["nombre"],
            "definition": " ".join(sueltos),
            "source": f"C. G. Jung, {titulo} (Obra completa, vol. {vol})",
        }
    return out


def cartas(archivos):
    out = {}
    for ruta in archivos:
        for cid, cuerpo in bloques(ruta.read_text(encoding="utf-8")):
            meta, _, apartados = analizar(cuerpo)
            por_titulo = {a["title"]: a["text"] for a in apartados}
            resumen = por_titulo.pop("Resumen", None) or por_titulo.pop("Lectura")
            carta = {"archetypes": lista(meta.get("arquetipos", "")), "text": resumen}
            if "tipo" in meta:
                carta["type"] = meta["tipo"]
            if por_titulo:
                carta["sections"] = [{"title": t, "text": x} for t, x in por_titulo.items()]
            if cid in out:
                raise ValueError(f"{cid} repetida")
            out[cid] = carta
    return out


def ensayos():
    texto = (CARPETA / "ensayos.md").read_text(encoding="utf-8")
    intro, lista_ensayos, biblio = [], [], []
    for cabecera, cuerpo in bloques(texto):
        meta, sueltos, apartados = analizar(cuerpo)
        if cabecera == "intro":
            intro = sueltos
        elif cabecera == "bibliografia":
            biblio = [{"reference": a["title"], "note": a["text"]} for a in apartados]
        else:
            eid = cabecera.removeprefix("ensayo:").strip()
            secciones = []
            for a in apartados:
                s = {"title": a["title"], "text": a["text"]}
                if "cartas" in a["meta"]:
                    s["cards"] = lista(a["meta"]["cartas"])
                secciones.append(s)
            lista_ensayos.append(
                {"id": eid, "title": meta["titulo"], "lead": sueltos, "sections": secciones}
            )
    return intro, lista_ensayos, biblio


def construir():
    arq = conceptos()
    todas = cartas(sorted(CARPETA.glob("mayores_*.md")) + [CARPETA / "menores.md"])
    intro, lista_ensayos, biblio = ensayos()
    errores = []
    faltan = [c for c in MAYORES + MENORES if c not in todas]
    sobran = [c for c in todas if c not in MAYORES + MENORES]
    if faltan or sobran:
        errores.append(f"faltan {faltan}, sobran {sobran}")
    for cid, c in todas.items():
        errores += [f"{cid}: arquetipo {a}" for a in c["archetypes"] if a not in arq]
        if not c["archetypes"]:
            errores.append(f"{cid}: sin arquetipos")
    for e in lista_ensayos:
        for s in e["sections"]:
            errores += [f"{e['id']}: carta {c}" for c in s.get("cards", []) if c not in todas]
    if errores:
        raise ValueError("\n".join(errores))
    return {
        "schemaVersion": ESQUEMA,
        "intro": intro,
        "bibliography": biblio,
        "archetypes": arq,
        "cards": {c: todas[c] for c in MAYORES + MENORES},
        "suits": {p: {"function": f, "text": t, "note": NOTA_PALOS} for p, (f, t) in PALOS.items()},
        "essays": lista_ensayos,
    }


def serializar(datos):
    return json.dumps(datos, ensure_ascii=False, indent=1) + "\n"


if __name__ == "__main__":
    datos = construir()
    SALIDA.write_text(serializar(datos), encoding="utf-8", newline="\n")
    palabras = len(re.findall(r"\w+", serializar(datos)))
    print(
        f"{len(datos['cards'])} cartas, {len(datos['archetypes'])} conceptos, "
        f"{len(datos['essays'])} ensayos, ~{palabras} palabras -> {SALIDA}"
    )
