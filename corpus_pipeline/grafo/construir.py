"""Genera ``app/src/main/assets/graph_seed.json`` desde las tablas verificadas de
``fuentes/capa_esoterica.py`` y las afirmaciones revisadas de ``curaduria.json``.

No inventa relaciones: cada afirmación traduce una fila de tabla que ya se
publica en las fichas, con la obra que la respalda. Lo que no tiene fuente va
con ``evidence`` vacía; lo que no tiene localizador, con ``locator`` null.

Las relaciones de la semilla del catálogo (carta -> eje temático, oposiciones
entre ejes, símbolos) NO están aquí: la app las deriva de su propio catálogo,
que es su única fuente, y las marca como «curaduría sin cita».

Es idempotente: misma entrada, mismo archivo byte a byte (orden estable).
Uso, desde corpus_pipeline:

    python -m grafo.construir
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

from fuentes.capa_esoterica import (
    DECANOS,
    GOLDEN_DAWN,
    LECTURAS_MAYORES_COMUNES,
    LEVI,
    MAYORES,
    PALO_ESO,
    RANGO_SEFIRA,
    REFERENCIAS,
    SEFIROT,
)

from .modelo import SCHEMA_VERSION, slug, validar

RAIZ = Path(__file__).resolve().parents[2]
ASSETS = RAIZ / "app" / "src" / "main" / "assets"
DESTINO = ASSETS / "graph_seed.json"
CURADURIA = Path(__file__).with_name("curaduria.json")

# Obras de consulta general: «se estudia en» con ellas uniría todas las cartas
# sin decir nada de ninguna, así que no se convierten en relaciones.
OBRAS_GENERALES = set(LECTURAS_MAYORES_COMUNES) | {"w_tarot", "w_mayores", "w_menores"}

GD = "golden_dawn"
LV = "levi"
LIBRO_T = "«Libro T»"

AUTORES: dict[str, list[tuple[str, str]]] = {
    "waite": [("waite", "Arthur Edward Waite")],
    "levi": [("levi", "Éliphas Lévi")],
    "gebelin": [("gebelin", "Antoine Court de Gébelin")],
    "papus": [("papus", "Papus (Gérard Encausse)")],
    "mathers": [("mathers", "Samuel L. MacGregor Mathers")],
    "ripa": [("ripa", "Cesare Ripa")],
    "boecio": [("boecio", "Boecio")],
    "dummett": [("dummett", "Michael Dummett")],
    "wicked": [
        ("decker", "Ronald Decker"),
        ("depaulis", "Thierry Depaulis"),
        ("dummett", "Michael Dummett"),
    ],
    "farley": [("farley", "Helen Farley")],
    "seznec": [("seznec", "Jean Seznec")],
    "scholem": [("scholem", "Gershom Scholem")],
    "regardie": [("regardie", "Israel Regardie")],
    "crowley": [("crowley", "Aleister Crowley")],
    "weston": [("weston", "Jessie L. Weston")],
}


def derechos(clave: str) -> str:
    if clave.startswith("w_"):
        return "enciclopedia"
    return "dominio_publico" if REFERENCIAS[clave][1] else "derechos_vigentes"


def etiqueta_obra(clave: str, cita: str) -> str:
    """Nombre corto para listas: «A. E. Waite, The Pictorial Key to the Tarot»."""
    if clave.startswith("w_"):
        return cita
    return re.split(r" \(|, trad\.|: ", cita)[0]


def astro(atribucion: str) -> tuple[str, str]:
    """«el planeta Mercurio» -> ("planet:mercurio", "Mercurio")."""
    for prefijo, tipo in (
        ("el elemento ", "element"),
        ("el planeta ", "planet"),
        ("el signo de ", "sign"),
    ):
        if atribucion.startswith(prefijo):
            nombre = atribucion[len(prefijo) :]
            return f"{tipo}:{slug(nombre)}", nombre[0].upper() + nombre[1:]
    # luminares: «la Luna», «el Sol»
    nombre = atribucion.split(" ", 1)[1]
    return f"planet:{slug(nombre)}", nombre


def planeta(nombre: str) -> tuple[str, str]:
    limpio = nombre.removeprefix("la ").removeprefix("el ")
    return f"planet:{slug(limpio)}", limpio


class Constructor:
    def __init__(self) -> None:
        self.nodos: dict[str, dict] = {}
        self.afirmaciones: dict[str, dict] = {}

    def nodo(self, nid: str, label: str, **extra) -> str:
        if nid not in self.nodos:
            self.nodos[nid] = {"id": nid, "type": nid.split(":", 1)[0], "label": label, **extra}
        return nid

    def obra(self, clave: str) -> str:
        cita, url = REFERENCIAS[clave]
        if f"work:{clave}" in self.nodos:
            return f"work:{clave}"
        nid = self.nodo(
            f"work:{clave}",
            etiqueta_obra(clave, cita),
            citation=cita,
            url=url,
            rights=derechos(clave),
        )
        for autor_slug, nombre in AUTORES.get(clave, []):
            autor = self.nodo(f"author:{autor_slug}", nombre)
            self.relacion("escrita_por", nid, autor, None, [(clave, None)], "fuente")
        return nid

    def relacion(
        self,
        tipo: str,
        origen: str,
        destino: str,
        tradicion: str | None,
        evidencia: list[tuple[str, str | None]],
        procedencia: str,
        nota: str | None = None,
        dirigida: bool = True,
    ) -> None:
        aid = f"{tradicion or 'base'}:{tipo}:{origen}->{destino}"
        a = {
            "id": aid,
            "type": tipo,
            "from": origen,
            "to": destino,
            "directed": dirigida,
            "tradition": tradicion,
            "deck": None,
            "evidence": [{"work": self.obra(c), "locator": loc} for c, loc in evidencia],
            "status": "revisada",
            "origin": procedencia,
            "version": 1,
        }
        if nota:
            a["note"] = nota
        self.afirmaciones[aid] = a

    def construir(self) -> dict:
        self.nodo("tradition:golden_dawn", "Golden Dawn («Libro T»)")
        self.nodo("tradition:levi", "Sistema francés (Lévi, Papus, Wirth)")
        for s, sentido in SEFIROT.items():
            self.nodo(f"sefira:{slug(s)}", s, description=sentido)

        # Mayores
        for card, (letra, atribucion, sendero, s1, s2) in GOLDEN_DAWN.items():
            c = f"card:{card}"
            libro_t = [("regardie", LIBRO_T)]
            le = self.nodo(f"letter:{slug(letra)}", letra)
            self.relacion("letra_hebrea", c, le, GD, libro_t, "fuente")
            p = self.nodo(f"path:p{sendero}", f"Sendero {sendero}")
            self.relacion("sendero", c, p, GD, libro_t, "fuente")
            for s in (s1, s2):
                self.relacion(
                    "une",
                    p,
                    f"sefira:{slug(s)}",
                    GD,
                    [("regardie", LIBRO_T), ("w_arbol", None)],
                    "fuente",
                )
            aid, alabel = astro(atribucion)
            self.nodo(aid, alabel)
            self.relacion("astrologia", c, aid, GD, libro_t, "fuente")
        for card, letra in LEVI.items():
            le = self.nodo(f"letter:{slug(letra)}", letra)
            nota = "Lévi pone al Loco entre el XX y el XXI." if card == "the_fool" else None
            self.relacion("letra_hebrea", f"card:{card}", le, LV, [("levi", None)], "fuente", nota)
        for card, datos in MAYORES.items():
            for clave in datos["lecturas"]:
                if clave in OBRAS_GENERALES:
                    continue
                self.relacion(
                    "estudiada_en",
                    f"card:{card}",
                    self.obra(clave),
                    None,
                    [(clave, None)],
                    "curaduria",
                )

        # Palos
        for palo, p in PALO_ESO.items():
            su = self.nodo(f"suit:{palo}", p["nombre"])
            el = self.nodo(f"element:{slug(p['elemento'])}", p["elemento"].capitalize())
            self.relacion("elemento", su, el, GD, [("regardie", LIBRO_T)], "fuente")
            letra = "He" if p["letra"] == "He final" else p["letra"]
            le = self.nodo(f"letter:{slug(letra)}", letra)
            nota = "La segunda He del nombre YHVH." if p["letra"] == "He final" else None
            self.relacion("letra_del_palo", su, le, LV, [("levi", None)], "fuente", nota)
            self.relacion("letra_del_palo", su, le, GD, [("regardie", LIBRO_T)], "fuente", nota)

        # Menores
        for palo in PALO_ESO:
            for rango in (
                "ace two three four five six seven eight nine ten page knight queen king"
            ).split():
                card = f"{rango}_of_{palo}"
                c = f"card:{card}"
                self.relacion("palo", c, f"suit:{palo}", None, [("w_menores", None)], "fuente")
                if rango in RANGO_SEFIRA:
                    s = f"sefira:{slug(RANGO_SEFIRA[rango])}"
                    self.relacion("sefira", c, s, GD, [("regardie", LIBRO_T)], "fuente")
                if card in DECANOS:
                    pl, signo, _, _ = DECANOS[card]
                    pid, plabel = planeta(pl)
                    self.nodo(pid, plabel)
                    sid = self.nodo(f"sign:{slug(signo)}", signo)
                    dec = self.nodo(
                        f"decan:{slug(plabel)}_en_{slug(signo)}", f"{plabel} en {signo}"
                    )
                    self.relacion("decanato", c, dec, GD, [("regardie", LIBRO_T)], "fuente")
                    self.relacion(
                        "planeta_del_decanato", dec, pid, GD, [("regardie", LIBRO_T)], "fuente"
                    )
                    self.relacion(
                        "signo_del_decanato", dec, sid, GD, [("regardie", LIBRO_T)], "fuente"
                    )

        # Mazos documentados (autoría y sistema que siguen)
        rws = self.nodo("deck:rider_waite_smith", "Rider-Waite-Smith (1909)")
        for autor, nombre in (("waite", "Arthur Edward Waite"), ("smith", "Pamela Colman Smith")):
            self.nodo(f"author:{autor}", nombre)
            self.relacion("creado_por", rws, f"author:{autor}", None, [("w_rws", None)], "fuente")
        self.relacion(
            "sigue_sistema", rws, "tradition:golden_dawn", None, [("w_rws", None)], "fuente"
        )
        thoth = self.nodo("deck:thoth", "Thoth (Crowley y Harris, 1944)")
        self.nodo("author:harris", "Frieda Harris")
        self.relacion(
            "creado_por",
            thoth,
            "author:crowley",
            None,
            [("crowley", None), ("w_thoth", None)],
            "fuente",
        )
        self.relacion("creado_por", thoth, "author:harris", None, [("w_thoth", None)], "fuente")
        return self.resultado()

    def curaduria(self, ruta: Path) -> None:
        """Añade las afirmaciones REVISADAS de un archivo de curaduría."""
        if not ruta.exists():
            return
        datos = json.loads(ruta.read_text(encoding="utf-8"))
        for n in datos.get("nodes", []):
            self.nodos.setdefault(n["id"], n)
        for a in datos.get("assertions", []):
            if a.get("status") == "revisada":
                self.afirmaciones[a["id"]] = a

    def resultado(self) -> dict:
        return {
            "schemaVersion": SCHEMA_VERSION,
            "generatedBy": "corpus_pipeline/grafo/construir.py",
            "nodes": sorted(self.nodos.values(), key=lambda n: n["id"]),
            "assertions": sorted(self.afirmaciones.values(), key=lambda a: a["id"]),
        }


def cartas_validas() -> set[str]:
    ids: set[str] = set()
    for nombre in ("seed_knowledge.json", "seed_minors.json"):
        ids |= {f["cardId"] for f in json.loads((ASSETS / nombre).read_text(encoding="utf-8"))}
    return ids


def generar(curaduria: Path = CURADURIA) -> dict:
    b = Constructor()
    b.construir()
    b.curaduria(curaduria)
    grafo = b.resultado()
    errores = validar(grafo, cartas_validas())
    if errores:
        raise ValueError("\n".join(errores))
    return grafo


def serializar(grafo: dict) -> str:
    return json.dumps(grafo, ensure_ascii=False, indent=1) + "\n"


def main() -> int:
    grafo = generar()
    DESTINO.write_text(serializar(grafo), encoding="utf-8", newline="\n")
    print(
        f"[OK] {len(grafo['nodes'])} nodos y {len(grafo['assertions'])} afirmaciones -> {DESTINO}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
