"""Genera app/src/main/assets/egipto.json: el panteón, las cartas y los ensayos.

La prosa vive en los .md de esta carpeta. ``cartas.md`` es también la fuente de las
relaciones entre cartas y dioses del grafo, para que la ficha y la red digan lo mismo.
Uso:

    python corpus_pipeline/egipto/construir.py
"""

from __future__ import annotations

import json
import re
import sys
from dataclasses import dataclass
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA.parent))

from fuentes.capa_esoterica import NOMBRE_MAYOR  # noqa: E402

ASSETS = CARPETA.parents[1] / "app/src/main/assets"
SALIDA = ASSETS / "egipto.json"
ESQUEMA = 1
META = re.compile(
    r"^(nombre|tambien|resumen|pieza|astro|elemento|paginas|obra|lazo|thoth|crowley|titulo|cartas)"
    r":\s?(.*)$"
)
# Quién habla: cómo se titula en la ficha, de qué obra sale y en qué orden aparece.
VOCES = {
    "gebelin": ("Court de Gébelin, 1781", "gebelin"),
    "mellet": ("El conde de Mellet, 1781", "gebelin"),
    "levi": ("Éliphas Lévi, 1856", "levi"),
    "papus": ("Papus, 1889", "papus"),
    "falconnier": ("Robert Falconnier, 1896", "falconnier"),
    "waite": ("A. E. Waite, 1910", "waite"),
    "crowley": ("Aleister Crowley, 1944", "crowley"),
}
LAZOS = {"hijo_de", "hija_de", "pareja", "fusion", "forma_de", "enemigo"}


@dataclass(frozen=True)
class Dicho:
    """Lo que un autor dijo de una carta."""

    voz: str
    dioses: tuple[str, ...]
    lugar: str
    texto: str


@dataclass(frozen=True)
class Carta:
    thoth: str | None
    crowley: tuple[str, ...]
    lamina: str
    dichos: tuple[Dicho, ...]


def _lista(texto: str) -> tuple[str, ...]:
    return tuple(x.strip() for x in texto.split(",") if x.strip())


def leer(nombre: str) -> list[dict]:
    """Bloques `=== cabecera` de un .md: meta, texto, apartados, lazos y dichos."""
    partes = re.split(r"^=== (.+)$", (CARPETA / nombre).read_text(encoding="utf-8"), flags=re.M)
    out = []
    for i in range(1, len(partes), 2):
        b: dict = {
            "id": partes[i].strip(), "meta": {}, "texto": [], "apartados": [], "lazos": [],
            "dichos": [],
        }  # fmt: skip
        for linea in filter(None, map(str.strip, partes[i + 1].splitlines())):
            if linea.startswith("## "):
                b["apartados"].append({"title": linea[3:], "meta": {}, "texto": []})
            elif linea.startswith("- "):
                voz, dioses, lugar, texto = (x.strip() for x in linea[2:].split("|", 3))
                b["dichos"].append(Dicho(voz, _lista(dioses), lugar, texto))
            elif m := META.match(linea):
                if m.group(1) == "lazo":
                    b["lazos"].append(tuple(x.strip() for x in m.group(2).split("|")))
                else:
                    donde = b["apartados"][-1] if b["apartados"] else b
                    donde["meta"][m.group(1)] = m.group(2).strip()
            else:
                (b["apartados"][-1] if b["apartados"] else b)["texto"].append(linea)
        out.append(b)
    return out


def panteon() -> list[dict]:
    return leer("dioses.md")


def cartas() -> dict[str, Carta]:
    dioses = {b["id"] for b in panteon()}
    out = {}
    for b in leer("cartas.md"):
        c = Carta(
            b["meta"].get("thoth"),
            _lista(b["meta"].get("crowley", "")),
            "\n\n".join(b["texto"]),
            tuple(b["dichos"]),
        )
        nombrados = {*c.crowley, *(d for x in c.dichos for d in x.dioses)}
        if raros := nombrados - dioses:
            raise ValueError(f"{b['id']}: dioses desconocidos {sorted(raros)}")
        if raras := {x.voz for x in c.dichos} - set(VOCES):
            raise ValueError(f"{b['id']}: voces desconocidas {sorted(raras)}")
        out[b["id"]] = c
    if faltan := set(NOMBRE_MAYOR) - {k for k, c in out.items() if c.thoth and c.lamina}:
        raise ValueError(f"mayores sin su carta Thoth: {sorted(faltan)}")
    return out


def _dioses(las_cartas: dict[str, Carta]) -> list[dict]:
    piezas = json.loads((ASSETS / "taller/piezas.json").read_text(encoding="utf-8"))["pieces"]
    laminas = {p["id"] for p in piezas}
    out = []
    for b in panteon():
        did, m = b["id"], b["meta"]
        if (pieza := m.get("pieza")) and pieza not in laminas:
            raise ValueError(f"{did}: no hay pieza {pieza!r} en el taller")
        if malos := {x[0] for x in b["lazos"]} - LAZOS:
            raise ValueError(f"{did}: lazos desconocidos {malos}")
        suyas = [
            c
            for c, x in las_cartas.items()
            if did in x.crowley or any(did in y.dioses for y in x.dichos)
        ]
        dios = {
            "id": did,
            "name": m["nombre"],
            "also": m.get("tambien"),
            "role": m["resumen"],
            "piece": pieza,
            "text": " ".join(b["texto"]),
            "recognizeTitle": b["apartados"][0]["title"],
            "recognize": " ".join(b["apartados"][0]["texto"]),
            "source": f"Budge, The Gods of the Egyptians, {m['paginas']}"
            if "paginas" in m
            else "Wikipedia: Hermanubis",
            "cards": suyas,
        }
        out.append({k: v for k, v in dios.items() if v is not None})
    return out


def _ensayo(b: dict, conocidas: dict[str, Carta]) -> dict:
    secciones = []
    for a in b["apartados"]:
        ids = list(_lista(a["meta"].get("cartas", "")))
        if malas := [x for x in ids if x not in conocidas and "_of_" not in x]:
            raise ValueError(f"{b['id']}: cartas desconocidas {malas}")
        secciones.append({"title": a["title"], "text": "\n\n".join(a["texto"]), "cards": ids})
    return {
        "id": b["id"].split(":")[1].strip(),
        "title": b["meta"]["titulo"],
        "sections": secciones,
    }


def construir() -> dict:
    las_cartas = cartas()
    bloques = leer("ensayos.md")
    fichas = {}
    for cid, c in las_cartas.items():
        ficha = {
            "voices": [
                {
                    "title": VOCES[x.voz][0],
                    "text": x.texto,
                    "source": x.lugar,
                    "gods": list(x.dioses),
                }
                for x in c.dichos
            ],
        }
        if c.thoth:
            ficha["thoth"] = {"name": c.thoth, "text": c.lamina, "gods": list(c.crowley)}
        fichas[cid] = ficha
    return {
        "schemaVersion": ESQUEMA,
        "intro": next(b["texto"] for b in bloques if b["id"] == "intro"),
        "gods": _dioses(las_cartas),
        "cards": fichas,
        "essays": [_ensayo(b, las_cartas) for b in bloques if b["id"].startswith("ensayo:")],
        "thoth": [_ensayo(b, las_cartas) for b in bloques if b["id"].startswith("thoth:")],
        "bibliography": [
            {"reference": a["title"], "note": " ".join(a["texto"])}
            for b in bloques
            if b["id"] == "bibliografia"
            for a in b["apartados"]
        ],
    }


def serializar(datos: dict) -> str:
    return json.dumps(datos, ensure_ascii=False, indent=1) + "\n"


if __name__ == "__main__":
    datos = construir()
    SALIDA.write_text(serializar(datos), encoding="utf-8", newline="\n")
    palabras = len(re.findall(r"\w+", serializar(datos)))
    print(f"{len(datos['gods'])} dioses, {len(datos['cards'])} cartas, ~{palabras} palabras")
