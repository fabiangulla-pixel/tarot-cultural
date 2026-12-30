"""Genera app/src/main/assets/cabala.json: el Árbol, las letras, las cartas y los ensayos.

La prosa vive en los .md de esta carpeta; los datos salen de las tablas de
``fuentes/capa_esoterica.py`` (Lévi, Golden Dawn, decanatos), para que la ficha, el
grafo y este capítulo no puedan contradecirse. Uso:

    python corpus_pipeline/cabala/construir.py
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA.parent))

from fuentes.capa_esoterica import (  # noqa: E402
    DECANOS,
    GOLDEN_DAWN,
    LEVI,
    NOMBRE_MAYOR,
    PALO_ESO,
    RANGO_SEFIRA,
    SEFIROT,
    TITULO_AS,
    _de,
)
from grafo.modelo import slug  # noqa: E402

SALIDA = CARPETA.parents[1] / "app/src/main/assets/cabala.json"
ESQUEMA = 1
META = re.compile(r"^(hebreo|pilar|valor|sentido|clase|yetzira|levi|pagina|titulo|cartas):\s?(.*)$")

# Mathers, The Kabbalah Unveiled, introducción, § 53 (de la 3.ª a la 9.ª).
ASTRO_SEFIRA = {
    "Biná": "Saturno",
    "Jésed": "Júpiter",
    "Guevurá": "Marte",
    "Tiféret": "Sol",
    "Nétsaj": "Venus",
    "Hod": "Mercurio",
    "Yesod": "Luna",
}
PILARES = {
    "misericordia": "Pilar de la Misericordia",
    "rigor": "Pilar del Rigor",
    "equilibrio": "Pilar del Equilibrio",
}
# «Los treinta y dos senderos de la sabiduría» en la edición de Westcott (1893), pp. 28-31.
# El texto salta del 27.º al 29.º: falta el 28.º, y no se rellena con otra edición.
INTELIGENCIAS = {
    11: "la Inteligencia Centelleante",
    12: "la Inteligencia de la Transparencia",
    13: "la Inteligencia Unificadora",
    14: "la Inteligencia Iluminadora",
    15: "la Inteligencia Constituyente",
    16: "la Inteligencia Triunfal o Eterna",
    17: "la Inteligencia que Dispone",
    18: "la Casa de la Influencia",
    19: "la Inteligencia de las actividades de los seres espirituales",
    20: "la Inteligencia de la Voluntad",
    21: "la Inteligencia de la Conciliación",
    22: "la Inteligencia Fiel",
    23: "la Inteligencia Estable",
    24: "la Inteligencia Imaginativa",
    25: "la Inteligencia de la Prueba",
    26: "la Inteligencia Renovadora",
    27: "la Inteligencia que Excita",
    28: None,
    29: "la Inteligencia Corpórea",
    30: "la Inteligencia que Reúne",
    31: "la Inteligencia Perpetua",
    32: "la Inteligencia Administradora",
}
# Sentido general de cada número según el Libro T (The Equinox I:8, pp. 176-177).
NUMERO_LIBRO_T = {
    "ace": "la fuerza del espíritu que reúne las cuatro escalas de su elemento",
    "two": "una fuerza que se inicia y queda fecundada, pero todavía no actúa",
    "three": "la acción que empieza de manera definitiva, para bien o para mal",
    "four": "perfección y realización: un asunto que queda asentado y fijo",
    "five": "oposición, lucha y obstáculo",
    "six": "un logro definido, algo llevado a cabo",
    "seven": "una fuerza que sobrepasa el plano material y exige a alguien capaz de llevarla",
    "eight": "un éxito solitario, que no lleva mucho más allá de sí mismo",
    "nine": "una fuerza fundamental muy grande, apoyada en una base firme",
    "ten": "una fuerza fija, culminada y completa, para bien o para mal",
}
# Figuras: letra del Nombre, papel y séfira. La equivalencia de rangos es la de la nota
# de la p. 159 de The Equinox I:8; las séfiras del Nombre, Mathers, introducción, § 67.
FIGURAS = {
    "knight": ("Yod", "Yod", "el padre", "Jojmá", "va a caballo"),
    "queen": ("He", "He", "la madre", "Biná", "está en su trono"),
    "king": ("Vav", "Vav", "el hijo", "Tiféret", "va en un carro"),
    "page": ("He", "He final", "la hija", "Maljut", "está de pie"),
}
TITULO_FIGURA = {
    "knight_of_wands": "Señor de la Llama y del Relámpago, Rey de los Espíritus del Fuego",
    "queen_of_wands": "Reina de los Tronos de la Llama",
    "king_of_wands": "Príncipe del Carro de Fuego",
    "page_of_wands": "Princesa de la Llama Resplandeciente, Rosa del Palacio del Fuego",
    "knight_of_cups": "Señor de las Olas y de las Aguas, Rey de las Huestes del Mar",
    "queen_of_cups": "Reina de los Tronos de las Aguas",
    "king_of_cups": "Príncipe del Carro de las Aguas",
    "page_of_cups": "Princesa de las Aguas, Loto del Palacio de las Corrientes",
    "knight_of_swords": "Señor del Viento y de las Brisas, Rey de los Espíritus del Aire",
    "queen_of_swords": "Reina de los Tronos del Aire",
    "king_of_swords": "Príncipe del Carro de los Vientos",
    "page_of_swords": "Princesa de los Vientos Impetuosos, Loto del Palacio del Aire",
    "knight_of_pentacles": "Señor de la Tierra Ancha y Fértil, Rey de los Espíritus de la Tierra",
    "queen_of_pentacles": "Reina de los Tronos de la Tierra",
    "king_of_pentacles": "Príncipe del Carro de la Tierra",
    "page_of_pentacles": "Princesa de las Colinas Resonantes, Rosa del Palacio de la Tierra",
}
NOTA_FIGURAS = (
    "En el Libro T impreso en 1912, el jinete se llama Caballero y el príncipe del carro, Rey. "
    "ArcanApp sigue esa nota; otros autores dan la Yod al rey y la Vav al caballero."
)
RANGO_NOMBRE = {
    "ace": "ases", "two": "doses", "three": "treses", "four": "cuatros", "five": "cincos",
    "six": "seises", "seven": "sietes", "eight": "ochos", "nine": "nueves", "ten": "dieces",
}  # fmt: skip


def leer(nombre: str) -> list[tuple[str, dict, list[str], list[dict]]]:
    """[(cabecera, meta, párrafos sueltos, apartados)] de un .md de esta carpeta."""
    partes = re.split(r"^=== (.+)$", (CARPETA / nombre).read_text(encoding="utf-8"), flags=re.M)
    out = []
    for i in range(1, len(partes), 2):
        meta: dict = {}
        sueltos: list[str] = []
        apartados: list[dict] = []
        for linea in partes[i + 1].strip().splitlines():
            linea = linea.strip()
            if not linea:
                continue
            if linea.startswith("## "):
                apartados.append({"title": linea[3:], "meta": {}, "parrafos": []})
                continue
            m = META.match(linea)
            if m:
                (apartados[-1]["meta"] if apartados else meta)[m.group(1)] = m.group(2).strip()
            else:
                (apartados[-1]["parrafos"] if apartados else sueltos).append(linea)
        for a in apartados:
            a["text"] = "\n\n".join(a.pop("parrafos"))
        out.append((partes[i].strip(), meta, sueltos, apartados))
    return out


def sefirot() -> list[dict]:
    textos = {cid: (meta, aps) for cid, meta, _, aps in leer("sefirot.md")}
    out = []
    for n, (nombre, sentido) in enumerate(SEFIROT.items(), 1):
        meta, aps = textos.pop(slug(nombre))
        rango = next(r for r, s in RANGO_SEFIRA.items() if s == nombre)
        out.append(
            {
                "id": slug(nombre),
                "number": n,
                "name": nombre,
                "hebrew": meta["hebreo"],
                "meaning": sentido,
                "pillar": PILARES[meta["pilar"]],
                "column": {"rigor": -1, "equilibrio": 0, "misericordia": 1}[meta["pilar"]],
                "planet": ASTRO_SEFIRA.get(nombre),
                "sections": [{"title": a["title"], "text": a["text"]} for a in aps],
                "cards": [f"{rango}_of_{p}" for p in PALO_ESO],
            }
        )
    if textos:
        raise ValueError(f"séfiras de más: {sorted(textos)}")
    return out


def letras() -> list[dict]:
    por_gd = {v[0]: c for c, v in GOLDEN_DAWN.items()}
    por_levi = {letra: c for c, letra in LEVI.items()}
    nombres = {slug(letra): letra for letra in por_gd}
    out = []
    for lid, m, sueltos, _ in leer("letras.md"):
        nombre = nombres[lid]
        gd = por_gd[nombre]
        out.append(
            {
                "id": lid,
                "name": nombre,
                "hebrew": m["hebreo"],
                "value": int(m["valor"]),
                "meaning": m["sentido"],
                "kind": m["clase"],
                "yetzira": m["yetzira"],
                "text": " ".join(sueltos),
                "leviGloss": m["levi"],
                "leviPage": int(m["pagina"]),
                "leviCard": por_levi[nombre],
                "goldenDawnCard": gd,
                "goldenDawnAstro": GOLDEN_DAWN[gd][1],
                "path": GOLDEN_DAWN[gd][2],
            }
        )
    return out


def senderos() -> list[dict]:
    return [
        {
            "number": n,
            "from": slug(s1),
            "to": slug(s2),
            "letter": slug(letra),
            "card": card,
            "intelligence": INTELIGENCIAS[n],
        }
        for card, (letra, _, n, s1, s2) in sorted(GOLDEN_DAWN.items(), key=lambda x: x[1][2])
    ]


def _bajo(nombre: str) -> str:
    return nombre[0].lower() + nombre[1:]


def _a(nombre: str) -> str:
    """«El Loco» -> «al Loco»; «La Torre» -> «a la Torre»."""
    return "al " + nombre[3:] if nombre.startswith("El ") else "a " + _bajo(nombre)


def carta_mayor(card: str, comentario: str, por_letra: dict[str, dict]) -> dict:
    letra, astro, n, s1, s2 = GOLDEN_DAWN[card]
    lv = por_letra[LEVI[card]]
    nombre = NOMBRE_MAYOR[card]
    inteligencia = INTELIGENCIAS[n]
    arbol = (
        f"La orden le dio {_a(nombre)} la letra {letra}, {astro} y el sendero {n}, que une "
        f"{s1} ({SEFIROT[s1]}) con {s2} ({SEFIROT[s2]}). "
    )
    arbol += (
        f"En la lista antigua de los treinta y dos senderos, el {n} se llama {inteligencia}."
        if inteligencia
        else "En la edición de Westcott, la lista antigua de los treinta y dos senderos se salta "
        "justo este número."
    )
    glosa = lv["leviGloss"].rstrip(".")
    return {
        "focus": f"path:p{n}",
        "facts": [
            {"label": "Letra (Golden Dawn)", "value": letra, "node": f"letter:{slug(letra)}"},
            {"label": "Letra (Lévi)", "value": lv["name"], "node": f"letter:{lv['id']}"},
            {"label": "Sendero", "value": f"{n}, de {s1} a {s2}", "node": f"path:p{n}"},
        ],
        "sections": [
            {"title": "Lo que se ve y lo que se discute", "text": comentario},
            {
                "title": "Según Lévi (1856)",
                "text": f"Lleva la letra {lv['name']}. Su glosa dice: «{glosa}» "
                f"(Rituel, p. {lv['leviPage']}).",
            },
            {"title": "En el Árbol de la Golden Dawn (1888)", "text": arbol},
        ],
    }


def carta_menor(card: str, comentario: str | None) -> dict:
    rango, palo = card.split("_of_")
    p = PALO_ESO[palo]
    letra_palo = "la segunda He" if p["letra"] == "He final" else f"la {p['letra']}"
    palo_txt = (
        f"{p['los'][0].upper()}{p['los'][1:]} llevan {letra_palo} del Nombre divino, YHVH. La idea "
        f"es de Lévi; la Golden Dawn le añadió el elemento {p['elemento']}."
    )
    secciones = []
    if comentario:
        secciones.append({"title": "Lo que se ve en la lámina", "text": comentario})
    if rango in FIGURAS:
        letra, detalle, papel, sefira, postura = FIGURAS[rango]
        corresponde = (
            "corresponden las seis del centro, con Tiféret (la belleza) en medio"
            if letra == "Vav"
            else f"corresponde {sefira} ({SEFIROT[sefira]})"
        )
        cual = "la segunda He" if detalle == "He final" else f"la {letra}"
        secciones += [
            {
                "title": "Su lugar en la familia",
                "text": f"El Libro T ve en las cuatro figuras de cada palo a una familia que "
                f"repite el Nombre divino. Aquí le toca ser {papel}, {cual}: la figura que "
                f"{postura}. "
                f"Su título es «{TITULO_FIGURA[card]}».",
            },
            {
                "title": "Su lugar en el Árbol",
                "text": f"Mathers reparte las letras del Nombre entre las séfiras, y a {cual} le "
                f"{corresponde}. Es una deducción a partir de dos "
                "textos de la orden, no una frase del Libro T.",
            },
            {"title": "Una equivalencia discutida", "text": NOTA_FIGURAS},
        ]
        facts = [
            {"label": "Letra del Nombre", "value": detalle, "node": f"letter:{slug(letra)}"},
            {"label": "Séfira", "value": sefira, "node": f"sefira:{slug(sefira)}"},
        ]
    else:
        sefira = RANGO_SEFIRA[rango]
        if rango == "ace":
            titulo = TITULO_AS[palo][0]
            titulo = f"Se titula «{titulo[0].upper()}{titulo[1:]}»."
        else:
            planeta, signo, es, _ = DECANOS[card]
            titulo = f"Se titula «Señor {_de(es)}» y ocupa el decanato de {planeta} en {signo}."
        secciones.append(
            {
                "title": "Su lugar en el Árbol",
                "text": f"El número la sitúa en {sefira} ({SEFIROT[sefira]}), como a los otros "
                f"{RANGO_NOMBRE[rango]}. Para el Libro T, ese número significa "
                f"{NUMERO_LIBRO_T[rango]}. {titulo}",
            }
        )
        facts = [
            {"label": "Séfira", "value": sefira, "node": f"sefira:{slug(sefira)}"},
            {"label": "Letra del palo", "value": p["letra"], "node": f"suit:{palo}"},
        ]
    secciones.append({"title": "La letra de su palo", "text": palo_txt})
    return {"focus": f"sefira:{slug(sefira)}", "facts": facts, "sections": secciones}


def construir() -> dict:
    comentarios = {c: " ".join(s) for c, _, s, _ in leer("cartas.md")}
    las_letras = letras()
    por_letra = {x["name"]: x for x in las_letras}
    cartas = {c: carta_mayor(c, comentarios.pop(c), por_letra) for c in GOLDEN_DAWN}
    for palo in PALO_ESO:
        for rango in [*RANGO_SEFIRA, "page", "knight", "queen", "king"]:
            c = f"{rango}_of_{palo}"
            cartas[c] = carta_menor(c, comentarios.pop(c, None))
    if comentarios:
        raise ValueError(f"comentarios de cartas desconocidas: {sorted(comentarios)}")
    intro, ensayos, biblio = [], [], []
    for cabecera, meta, sueltos, apartados in leer("ensayos.md"):
        if cabecera == "intro":
            intro = sueltos
        elif cabecera == "bibliografia":
            biblio = [{"reference": a["title"], "note": a["text"]} for a in apartados]
        else:
            secciones = []
            for a in apartados:
                ids = [x.strip() for x in a["meta"].get("cartas", "").split(",") if x.strip()]
                if malas := [x for x in ids if x not in cartas]:
                    raise ValueError(f"{cabecera}: cartas desconocidas {malas}")
                secciones.append({"title": a["title"], "text": a["text"], "cards": ids})
            ensayos.append(
                {
                    "id": cabecera.removeprefix("ensayo:").strip(),
                    "title": meta["titulo"],
                    "sections": secciones,
                }
            )
    return {
        "schemaVersion": ESQUEMA,
        "intro": intro,
        "sefirot": sefirot(),
        "letters": las_letras,
        "paths": senderos(),
        "cards": cartas,
        "essays": ensayos,
        "bibliography": biblio,
    }


def serializar(datos: dict) -> str:
    return json.dumps(datos, ensure_ascii=False, indent=1) + "\n"


if __name__ == "__main__":
    datos = construir()
    SALIDA.write_text(serializar(datos), encoding="utf-8", newline="\n")
    palabras = len(re.findall(r"\w+", serializar(datos)))
    print(f"{len(datos['cards'])} cartas, {len(datos['letters'])} letras, ~{palabras} palabras")
