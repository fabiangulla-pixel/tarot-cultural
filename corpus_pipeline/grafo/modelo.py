"""Esquema del grafo (versión 1) y su validación.

Un grafo es ``{"schemaVersion", "nodes", "assertions"}``:

- nodo: ``{"id": "tipo:slug", "type", "label", "description"?}``; las obras
  llevan además ``citation``, ``url`` (o null) y ``rights``. Los nodos de carta
  (``card:<cardId>``) NO van en el archivo: la app los crea desde su catálogo,
  que es la única fuente de nombres.
- afirmación: ``{"id", "type", "from", "to", "directed", "tradition", "deck",
  "evidence": [{"work", "locator"}], "status", "origin", "version", "note"?}``.
  ``evidence`` vacía significa «sin fuente citada», nunca se rellena con
  suposiciones; ``locator`` null significa «sin localizador» (página, capítulo
  o marca de tiempo desconocidos).
"""

from __future__ import annotations

import re

SCHEMA_VERSION = 1

TIPOS_NODO = {
    "card",
    "concept",
    "symbol",
    "tradition",
    "deck",
    "author",
    "work",
    "fragment",
    "letter",
    "path",
    "sefira",
    "planet",
    "sign",
    "element",
    "suit",
    "decan",
    "pillar",
    "archetype",
    "deity",
}

# tipo de relación -> (tipo de origen, tipo de destino, dirigida)
TIPOS_RELACION: dict[str, tuple[str, str, bool]] = {
    "tiene_tema": ("card", "concept", True),
    "opuesto_a": ("concept", "concept", False),
    "tiene_simbolo": ("card", "symbol", True),
    "simbolo_del_palo": ("suit", "symbol", True),
    "letra_hebrea": ("card", "letter", True),
    "letra_del_palo": ("suit", "letter", True),
    "sendero": ("card", "path", True),
    "une": ("path", "sefira", True),
    "astrologia": ("card", "*", True),
    "sefira": ("card", "sefira", True),
    "decanato": ("card", "decan", True),
    "planeta_del_decanato": ("decan", "planet", True),
    "signo_del_decanato": ("decan", "sign", True),
    "palo": ("card", "suit", True),
    "elemento": ("suit", "element", True),
    "estudiada_en": ("card", "work", True),
    "escrita_por": ("work", "author", True),
    "creado_por": ("deck", "author", True),
    "sigue_sistema": ("deck", "tradition", True),
    "comentadas_juntas": ("card", "card", False),
    # Cábala
    "letra_astro": ("letter", "*", True),
    "letra_en_sefira": ("letter", "sefira", True),
    "sefira_astro": ("sefira", "planet", True),
    "pilar": ("sefira", "pillar", True),
    "fuerza_del_nombre": ("card", "letter", True),
    # Entre cartas
    "hijo_de": ("card", "card", True),
    "trono_de": ("card", "card", True),
    "intercambio": ("card", "card", False),
    # Imagen, psicología y obras de creación
    "muestra": ("card", "symbol", True),
    "arquetipo": ("card", "archetype", True),
    "aparece_en": ("card", "work", True),
    # Egipto
    "evoca_dios": ("card", "deity", True),
    "hijo_divino": ("deity", "deity", True),
    "pareja_divina": ("deity", "deity", False),
    "fusion_divina": ("deity", "deity", False),
    "forma_de": ("deity", "deity", True),
    "enemigo_de": ("deity", "deity", False),
    "astro_divino": ("deity", "*", True),
}

ESTADOS = {"propuesta", "revisada", "rechazada"}
ORIGENES = {"fuente", "curaduria", "inferencia"}
DERECHOS = {
    "dominio_publico",
    "derechos_vigentes",
    "enciclopedia",
    "privado",
    "imagen",
    "obra_de_creacion",
}

_ID = re.compile(r"^[a-z_]+:[a-z0-9_]+$")


def slug(texto: str) -> str:
    """«Kéter» -> «keter», «He final» -> «he_final»."""
    import unicodedata

    plano = unicodedata.normalize("NFD", texto)
    plano = "".join(c for c in plano if unicodedata.category(c) != "Mn").lower()
    return re.sub(r"[^a-z0-9]+", "_", plano).strip("_")


def tipo_de(node_id: str) -> str:
    return node_id.split(":", 1)[0]


def validar(grafo: dict, cartas: set[str]) -> list[str]:
    """Errores de integridad; lista vacía si el grafo es publicable."""
    errores: list[str] = []
    if grafo.get("schemaVersion") != SCHEMA_VERSION:
        errores.append(f"schemaVersion {grafo.get('schemaVersion')!r} != {SCHEMA_VERSION}")
    nodos: dict[str, dict] = {}
    for n in grafo.get("nodes", []):
        nid = n.get("id", "")
        if not _ID.match(nid):
            errores.append(f"id de nodo mal formado: {nid!r}")
        if n.get("type") != tipo_de(nid) or n.get("type") not in TIPOS_NODO:
            errores.append(f"{nid}: tipo {n.get('type')!r} no coincide con el prefijo")
        if n.get("type") == "card":
            errores.append(f"{nid}: los nodos de carta los crea la app, no el archivo")
        if not str(n.get("label", "")).strip():
            errores.append(f"{nid}: sin etiqueta")
        if n.get("type") == "work":
            if not n.get("citation"):
                errores.append(f"{nid}: obra sin cita")
            if n.get("rights") not in DERECHOS:
                errores.append(f"{nid}: derechos {n.get('rights')!r} desconocidos")
        if nid in nodos:
            errores.append(f"nodo repetido: {nid}")
        nodos[nid] = n

    existe = set(nodos) | {f"card:{c}" for c in cartas}
    vistos: set[str] = set()
    for a in grafo.get("assertions", []):
        aid = a.get("id", "?")
        if aid in vistos:
            errores.append(f"afirmación repetida: {aid}")
        vistos.add(aid)
        tipo = a.get("type")
        if tipo not in TIPOS_RELACION:
            errores.append(f"{aid}: tipo de relación desconocido {tipo!r}")
            continue
        t_origen, t_destino, dirigida = TIPOS_RELACION[tipo]
        for extremo, esperado in (("from", t_origen), ("to", t_destino)):
            nid = a.get(extremo, "")
            if nid not in existe:
                errores.append(f"{aid}: {extremo} {nid!r} no existe")
            elif esperado != "*" and tipo_de(nid) != esperado:
                errores.append(f"{aid}: {extremo} debe ser {esperado}, es {tipo_de(nid)}")
        if a.get("directed") != dirigida:
            errores.append(f"{aid}: directed debe ser {dirigida}")
        if a.get("status") not in ESTADOS:
            errores.append(f"{aid}: estado {a.get('status')!r}")
        if a.get("origin") not in ORIGENES:
            errores.append(f"{aid}: origen {a.get('origin')!r}")
        if not isinstance(a.get("version"), int) or a["version"] < 1:
            errores.append(f"{aid}: version debe ser un entero >= 1")
        for ev in a.get("evidence", []):
            obra = ev.get("work")
            if obra not in nodos or tipo_de(obra) not in {"work", "fragment"}:
                errores.append(
                    f"{aid}: evidencia {obra!r} no es una obra ni un fragmento del grafo"
                )
            elif nodos[obra].get("rights") == "privado":
                errores.append(f"{aid}: cita material privado ({obra}); no puede publicarse")
        if a.get("origin") == "fuente" and not a.get("evidence"):
            errores.append(f"{aid}: origen «fuente» sin evidencia")
    return errores
