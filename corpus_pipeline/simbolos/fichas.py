"""Lee el tesauro de símbolos y las fichas simbólicas de los arcanos mayores.

`tesauro.csv`: un símbolo por fila (id, nombre en español, frase en inglés para
el detector, código Iconclass verificado o vacío).
`mayores.md`: por carta y tradición, los símbolos que la identifican; «!» marca
los esenciales.
"""

import csv
import re
from pathlib import Path

AQUI = Path(__file__).parent
TRADICIONES = ("rws", "marsella")
MAYORES = (
    "the_fool the_magician the_high_priestess the_empress the_emperor the_hierophant "
    "the_lovers the_chariot strength the_hermit wheel_of_fortune justice the_hanged_man "
    "death temperance the_devil the_tower the_star the_moon the_sun judgement the_world"
).split()


def tesauro():
    with open(AQUI / "tesauro.csv", encoding="utf-8", newline="") as f:
        return {x["id"]: x for x in csv.DictReader(f)}


def fichas():
    """{card_id: {tradicion: [(simbolo, esencial)], "nota": str}}"""
    salida, actual = {}, None
    for linea in (AQUI / "mayores.md").read_text(encoding="utf-8").splitlines():
        if m := re.match(r"## (\w+)$", linea):
            actual = salida.setdefault(m.group(1), {})
        elif actual is not None and (m := re.match(r"(\w+): (.+)$", linea)):
            clave, valor = m.groups()
            if clave == "nota":
                actual["nota"] = valor
            else:
                actual[clave] = [
                    (s.strip().rstrip("!"), s.strip().endswith("!")) for s in valor.split(",")
                ]
    return salida


def validar():
    """Lista de problemas; vacía si las fichas están completas y usan el tesauro."""
    t, f = tesauro(), fichas()
    problemas = [f"falta la ficha de {c}" for c in MAYORES if c not in f]
    problemas += [f"carta desconocida: {c}" for c in f if c not in MAYORES]
    for c, ficha in f.items():
        for trad in TRADICIONES:
            simbolos = ficha.get(trad)
            if not simbolos:
                problemas.append(f"{c}: falta la tradición {trad}")
                continue
            if not any(e for _, e in simbolos):
                problemas.append(f"{c}/{trad}: ningún símbolo esencial")
            problemas += [
                f"{c}/{trad}: «{s}» no está en el tesauro" for s, _ in simbolos if s not in t
            ]
    return problemas


if __name__ == "__main__":
    p = validar()
    print("\n".join(p) if p else f"OK: {len(fichas())} fichas, {len(tesauro())} símbolos")
