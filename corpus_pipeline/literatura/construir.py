"""Genera app/src/main/assets/literatura.json a partir de obras.md.

Cada obra es una ficha con su escena; cada carta remite a las obras donde aparece y
dice qué papel cumple en ellas. Uso:

    python corpus_pipeline/literatura/construir.py
"""

import json
import re
import sys
from pathlib import Path

CARPETA = Path(__file__).parent
SALIDA = CARPETA.parents[1] / "app/src/main/assets/literatura.json"
ESQUEMA = 1
AMBITOS = ("literatura", "filosofia", "popular")
OBLIGATORIOS = ("titulo", "autor", "año", "tipo", "ambito", "fuente", "escena")
CLAVES = {
    "titulo": "title", "autor": "author", "año": "year", "tipo": "kind",
    "ambito": "scope", "fuente": "source", "escena": "scene",
}  # fmt: skip

sys.path.insert(0, str(CARPETA.parent / "jung"))
from construir import MAYORES, MENORES  # noqa: E402

CARTAS = set(MAYORES) | set(MENORES)


def obras(texto=None):
    """[(id, campos, [(card_id, papel)])] en el orden del archivo."""
    if texto is None:
        texto = (CARPETA / "obras.md").read_text(encoding="utf-8")
    partes = re.split(r"^## (\w+)\s*$", texto, flags=re.M)
    salida = []
    for i in range(1, len(partes), 2):
        campos, cartas = {}, []
        for linea in partes[i + 1].strip().splitlines():
            m = re.match(r"^carta (\w+):\s*(.+)$", linea)
            if m:
                cartas.append((m.group(1), m.group(2).strip()))
                continue
            m = re.match(r"^(\w+):\s*(.+)$", linea)
            if m and m.group(1) in CLAVES:
                campos[m.group(1)] = m.group(2).strip()
            elif linea.strip():
                raise ValueError(f"{partes[i]}: línea no reconocida: {linea[:60]}")
        salida.append((partes[i], campos, cartas))
    return salida


def problemas(lista):
    out, vistos = [], set()
    for oid, campos, cartas in lista:
        if oid in vistos:
            out.append(f"{oid}: id repetido")
        vistos.add(oid)
        out += [f"{oid}: falta «{k}»" for k in OBLIGATORIOS if not campos.get(k)]
        if campos.get("ambito") not in AMBITOS:
            out.append(f"{oid}: ámbito «{campos.get('ambito')}» no es {AMBITOS}")
        if not cartas:
            out.append(f"{oid}: no remite a ninguna carta")
        ids = [c for c, _ in cartas]
        out += [f"{oid}: carta desconocida «{c}»" for c in ids if c not in CARTAS]
        out += [f"{oid}: carta repetida «{c}»" for c in set(ids) if ids.count(c) > 1]
    return out


def construir():
    lista = obras()
    errores = problemas(lista)
    if errores:
        raise ValueError("\n".join(errores))
    works, cards = {}, {}
    for oid, campos, cartas in lista:
        works[oid] = {CLAVES[k]: v for k, v in campos.items()}
        for cid, papel in cartas:
            cards.setdefault(cid, []).append({"work": oid, "role": papel})
    orden = {c: i for i, c in enumerate(MAYORES + MENORES)}
    return {
        "schemaVersion": ESQUEMA,
        "works": works,
        "cards": dict(sorted(cards.items(), key=lambda kv: orden[kv[0]])),
    }


if __name__ == "__main__":
    datos = construir()
    SALIDA.write_text(json.dumps(datos, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{len(datos['works'])} obras, {len(datos['cards'])} cartas -> {SALIDA}")
