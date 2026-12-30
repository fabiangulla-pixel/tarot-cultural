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

from cabala.construir import (
    ASTRO_SEFIRA,
    FIGURAS,
    INTELIGENCIAS,
    NOTA_FIGURAS,
    NUMERO_LIBRO_T,
    TITULO_FIGURA,
    letras,
    sefirot,
)
from egipto.construir import VOCES, panteon
from egipto.construir import cartas as cartas_egipto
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
    TITULO_AS,
    _de,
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
YZ = "yetzira"
MT = "mathers"
EQUINOX = "equinox"
LUPA = ASSETS / "iconografia" / "lupa_rws.json"
# Marcas del naipe, no motivos de la escena: enlazarlas no diría nada de las cartas.
NO_SON_MOTIVO = {"monograma", "rotulo"}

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
    "falconnier": [("falconnier", "Robert Falconnier")],
    "budge": [("budge", "E. A. Wallis Budge")],
    "westcott": [("westcott", "W. Wynn Westcott")],
    "kabbalah_unveiled": [("mathers", "Samuel L. MacGregor Mathers")],
}


def derechos(clave: str) -> str:
    if clave.startswith("w_"):
        return "enciclopedia"
    libre = REFERENCIAS[clave][1] or clave in {"falconnier"}  # 1896, sin enlace estable
    return "dominio_publico" if libre else "derechos_vigentes"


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
        if f"work:{clave}" in self.nodos:
            return f"work:{clave}"
        cita, url = REFERENCIAS[clave]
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
        self.letra = {x["name"]: x for x in letras()}

        # Mayores
        for card, (letra, atribucion, sendero, s1, s2) in GOLDEN_DAWN.items():
            c = f"card:{card}"
            libro_t = [("regardie", LIBRO_T)]
            le = self.nodo(f"letter:{slug(letra)}", letra)
            nota_letra = f"{letra} significa «{self.letra[letra]['meaning']}»."
            if LEVI[card] != letra:
                nota_letra += f" Lévi le había dado otra: {LEVI[card]}."
            else:
                nota_letra += " Es la única carta en la que Lévi da la misma letra."
            self.relacion("letra_hebrea", c, le, GD, libro_t, "fuente", nota_letra)
            inteligencia = INTELIGENCIAS[sendero]
            p = self.nodo(
                f"path:p{sendero}",
                f"Sendero {sendero}",
                description=f"Une {s1} con {s2}."
                + (
                    f" En los «Treinta y dos senderos de la sabiduría» se llama {inteligencia}."
                    if inteligencia
                    else ""
                ),
            )
            nota_sendero = f"Une {s1} ({SEFIROT[s1]}) con {s2} ({SEFIROT[s2]})."
            self.relacion("sendero", c, p, GD, libro_t, "fuente", nota_sendero)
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
            clase = self.letra[letra]["kind"]
            nota_astro = {
                "madre": f"{letra} es una letra madre, y las madres son elementos.",
                "doble": f"{letra} es una letra doble, y las dobles son planetas.",
                "simple": f"{letra} es una letra simple, y las simples son signos del zodiaco.",
            }[clase]
            self.relacion("astrologia", c, aid, GD, libro_t, "fuente", nota_astro)
            self.relacion("letra_astro", le, aid, GD, libro_t, "fuente", nota_astro)
        for card, letra in LEVI.items():
            le = self.nodo(f"letter:{slug(letra)}", letra)
            d = self.letra[letra]
            nota = f"Glosa de Lévi: «{d['leviGloss'].rstrip('.')}»."
            if card == "the_fool":
                nota = "Lévi pone al Loco entre el XX y el XXI. " + nota
            pagina = [("levi", f"Rituel, cap. XXII, p. {d['leviPage']}")]
            self.relacion("letra_hebrea", f"card:{card}", le, LV, pagina, "fuente", nota)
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
                    titulo = (
                        TITULO_AS[palo][0] if rango == "ace" else f"Señor {_de(DECANOS[card][2])}"
                    )
                    nota = (
                        f"Por su número. Para el Libro T significa {NUMERO_LIBRO_T[rango]}. "
                        f"Su título es «{titulo[0].upper()}{titulo[1:]}»."
                    )
                    ev = [("regardie", LIBRO_T), (EQUINOX, "pp. 153 y 176-177")]
                    self.relacion("sefira", c, s, GD, ev, "fuente", nota)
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

        self.cabala()
        self.entre_cartas()
        self.motivos()
        self.obras_de_creacion()
        self.arquetipos()
        self.egipto()

        # Mazos documentados (autoría y sistema que siguen)
        rws = self.nodo("deck:rider_waite_smith", "Rider-Waite-Smith (1909)")
        for autor, nombre in (("waite", "Arthur Edward Waite"), ("smith", "Pamela Colman Smith")):
            self.nodo(f"author:{autor}", nombre)
            self.relacion("creado_por", rws, f"author:{autor}", None, [("w_rws", None)], "fuente")
        self.relacion(
            "sigue_sistema",
            rws,
            "tradition:golden_dawn",
            None,
            [("w_rws", None)],
            "fuente",
            "Solo en parte: Waite tomó el orden de la Fuerza y la Justicia y varios detalles, pero "
            "en 1910 escribió que no adoptaba la correspondencia con el alfabeto hebreo.",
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

    def cabala(self) -> None:
        """Séfiras, pilares, letras y las lecturas de Mellet, Lévi, Waite y Westcott."""
        for s in sefirot():
            sid = f"sefira:{s['id']}"
            pid = self.nodo(f"pillar:{slug(s['pillar'])}", s["pillar"])
            intro = [("kabbalah_unveiled", "Introducción, § 54")]
            self.relacion("pilar", sid, pid, MT, intro, "fuente")
            if astro_s := ASTRO_SEFIRA.get(s["name"]):
                self.relacion(
                    "sefira_astro",
                    sid,
                    self.nodo(f"planet:{slug(astro_s)}", astro_s),
                    MT,
                    [("kabbalah_unveiled", "Introducción, § 53")],
                    "fuente",
                )
        capitulo = {"madre": "cap. III", "doble": "cap. IV", "simple": "cap. V"}
        for x in self.letra.values():
            lid = f"letter:{x['id']}"
            self.nodos[lid]["description"] = (
                f"Letra {x['kind']}, de valor {x['value']}. Su nombre significa «{x['meaning']}»."
            )
            if x["yetzira"] not in self.nodos:
                raise ValueError(f"{x['id']}: {x['yetzira']} no es un astro del grafo")
            nota = None
            cap = capitulo[x["kind"]]
            if x["kind"] != "madre":
                cap = f"suplemento al {cap}"
                nota = (
                    "Está en el suplemento de Westcott, que él mismo presenta como una "
                    "ilustración moderna, ausente de los manuscritos antiguos."
                )
            self.relacion("letra_astro", lid, x["yetzira"], YZ, [("westcott", cap)], "fuente", nota)
        nombre = [("kabbalah_unveiled", "Introducción, § 67")]
        for letra, s, nota in (
            ("yod", "jojma", "La primera letra del Nombre divino, YHVH: el Padre."),
            ("he", "bina", "La primera He del Nombre divino: la Madre superior."),
            ("he", "maljut", "La segunda He del Nombre divino: la Novia, o la He inferior."),
            ("vav", "tiferet", "La Vav vale seis y reúne seis séfiras, con Tiféret en el centro."),
        ):
            self.relacion(
                "letra_en_sefira", f"letter:{letra}", f"sefira:{s}", MT, nombre, "fuente", nota
            )
        # El primer texto que une triunfos y letras (1781) solo es explícito con el Loco.
        self.relacion(
            "letra_hebrea",
            "card:the_fool",
            "letter:tav",
            "mellet",
            [("gebelin", "Conde de Mellet, «Recherches sur les Tarots», p. 400, nota 1")],
            "fuente",
            "«No tiene rango: completa el alfabeto sagrado y responde a la Tav».",
        )
        for card, s, pagina, nota in (
            ("the_lovers", "tiferet", 348, "Por ser la sexta: la belleza y el ideal."),
            ("the_world", "keter", 354, "Llama a la guirnalda «la corona cabalística»."),
        ):
            ev = [("levi", f"Rituel, cap. XXII, p. {pagina}")]
            self.relacion("sefira", f"card:{card}", f"sefira:{s}", LV, ev, "fuente", nota)
        for card, planeta_id, pagina, nota in (
            ("death", "jupiter", 351, "Lévi escribe «el cielo de Júpiter y de Marte»."),
            ("death", "marte", 351, "Lévi escribe «el cielo de Júpiter y de Marte»."),
            ("temperance", "sol", 352, "Lévi escribe «el cielo del Sol»."),
            ("the_devil", "mercurio", 352, "Lévi escribe «el cielo de Mercurio»."),
            ("the_tower", "luna", 352, "Lévi escribe «el cielo de la Luna»."),
        ):
            ev = [("levi", f"Rituel, cap. XXII, p. {pagina}")]
            self.relacion(
                "astrologia", f"card:{card}", f"planet:{planeta_id}", LV, ev, "fuente", nota
            )
        for card, s, donde, nota in (
            (
                "the_high_priestess",
                "bina",
                "parte II, The High Priestess",
                "Es la Shejiná de arriba, «el Entendimiento superior».",
            ),
            (
                "the_high_priestess",
                "maljut",
                "parte II, The High Priestess",
                "Es la Shejiná de abajo, la gloria que habita en el Reino.",
            ),
            (
                "the_star",
                "bina",
                "parte II, The Star",
                "«Es en realidad la Gran Madre de la séfira cabalística Biná». "
                "Contradice el lugar que le daba la Golden Dawn.",
            ),
        ):
            ev = [("waite", donde)]
            self.relacion("sefira", f"card:{card}", f"sefira:{s}", "waite", ev, "fuente", nota)

    def entre_cartas(self) -> None:
        """Relaciones directas entre cartas: la familia de cada palo y los intercambios."""
        familia = [(EQUINOX, "pp. 156-159")]
        for palo in PALO_ESO:
            for rango, (letra, detalle, papel, _, postura) in FIGURAS.items():
                c = f"{rango}_of_{palo}"
                cual = "la segunda He" if detalle == "He final" else f"la {letra}"
                self.relacion(
                    "fuerza_del_nombre",
                    f"card:{c}",
                    f"letter:{slug(letra)}",
                    GD,
                    familia,
                    "fuente",
                    f"Es {papel}, {cual} del Nombre divino: la figura que {postura}. "
                    f"Su título es «{TITULO_FIGURA[c]}». {NOTA_FIGURAS}",
                )
            for hijo, quien in (("king", "El príncipe"), ("page", "La princesa")):
                for padre in ("knight", "queen"):
                    self.relacion(
                        "hijo_de",
                        f"card:{hijo}_of_{palo}",
                        f"card:{padre}_of_{palo}",
                        GD,
                        familia,
                        "fuente",
                        f"{quien} nace de la unión del jinete y la reina. {NOTA_FIGURAS}",
                    )
            self.relacion(
                "trono_de",
                f"card:page_of_{palo}",
                f"card:ace_of_{palo}",
                GD,
                [(EQUINOX, "p. 158")],
                "fuente",
                "Las cuatro princesas «forman los tronos de los poderes de los cuatro ases».",
            )
        self.relacion(
            "intercambio",
            "card:strength",
            "card:justice",
            None,
            [("waite", "parte II, Strength")],
            "fuente",
            "En Marsella, la Justicia es el VIII y la Fuerza, el XI. Waite las cambió «por razones "
            "que me satisfacen»; el cambio pone a Leo y a Libra en el orden del zodiaco.",
            dirigida=False,
        )
        self.relacion(
            "intercambio",
            "card:the_emperor",
            "card:the_star",
            "crowley",
            [("crowley", None)],
            "fuente",
            "Crowley intercambió sus letras en 1944: la Tsadi para el Emperador y la He para la "
            "Estrella.",
            dirigida=False,
        )

    def motivos(self) -> None:
        """Lo que se ve en cada lámina del Rider-Waite, según la lupa."""
        lupa = json.loads(LUPA.read_text(encoding="utf-8"))
        nombres = lupa["motifs"]
        for card, datos in lupa["cards"].items():
            vistos: set[str] = set()
            for p in datos["spots"]:
                m = p["motif"]
                if not m or m in NO_SON_MOTIVO or m in vistos:
                    continue
                vistos.add(m)
                nombre = nombres[m]
                nid = self.nodo(f"symbol:motivo_{slug(m)}", nombre[0].upper() + nombre[1:])
                if p["kind"] == "waite":
                    ev = [("waite", p["source"].rsplit("), ", 1)[-1])]
                else:
                    self.nodos.setdefault(
                        "work:laminas_rws",
                        {
                            "id": "work:laminas_rws",
                            "type": "work",
                            "label": "Láminas del Rider-Waite-Smith",
                            "citation": "Pamela Colman Smith, láminas del Rider-Waite-Smith "
                            "(Londres, 1909). Observación directa",
                            "url": None,
                            "rights": "imagen",
                        },
                    )
                    ev = [("laminas_rws", p["title"])]
                nota = f"{p['title'].rstrip('.')}: {p['text']}"
                self.relacion("muestra", f"card:{card}", nid, None, ev, "fuente", nota)

    def obras_de_creacion(self) -> None:
        """Novelas, poemas, películas y juegos que usan una carta, con la escena."""
        datos = json.loads((ASSETS / "literatura.json").read_text(encoding="utf-8"))
        for clave, w in datos["works"].items():
            self.nodo(
                f"work:obra_{slug(clave)}",
                w["title"],
                description=f"{w['kind']} de {w['author']}, {w['year']}.",
                citation=w["source"],
                url=None,
                rights="obra_de_creacion",
            )
        for card, usos in datos["cards"].items():
            for u in usos:
                clave = f"obra_{slug(u['work'])}"
                self.relacion(
                    "aparece_en",
                    f"card:{card}",
                    f"work:{clave}",
                    None,
                    [(clave, None)],
                    "fuente",
                    u["role"],
                )

    def arquetipos(self) -> None:
        """Lectura posjunguiana. La asignación carta por carta es del proyecto: va sin cita."""
        jung = json.loads((ASSETS / "jung.json").read_text(encoding="utf-8"))
        for card, lectura in jung["cards"].items():
            for a in lectura["archetypes"]:
                concepto = jung["archetypes"][a]
                nid = self.nodo(
                    f"archetype:{slug(a)}", concepto["name"], description=concepto["definition"]
                )
                self.relacion("arquetipo", f"card:{card}", nid, "posjunguiana", [], "curaduria")

    def egipto(self) -> None:
        """Los dioses de Egipto: quién los vio en cada carta y qué los une entre sí."""
        nombres = {b["id"]: b["meta"]["nombre"] for b in panteon()}
        for b in panteon():
            self.nodo(
                f"deity:{b['id']}",
                nombres[b["id"]],
                description=f"{b['meta']['resumen']}. {' '.join(b['texto'])}",
            )
        lazos = {
            "hijo_de": ("hijo_divino", True),
            "hija_de": ("hijo_divino", True),
            "pareja": ("pareja_divina", False),
            "fusion": ("fusion_divina", False),
            "forma_de": ("forma_de", True),
            "enemigo": ("enemigo_de", False),
        }
        for b in panteon():
            origen, meta = f"deity:{b['id']}", b["meta"]
            obra = meta.get("obra", "budge")
            for tipo, otro, nota, lugar in b["lazos"]:
                rel, dirigida = lazos[tipo]
                ev = [(obra, None if lugar == "-" else lugar)]
                self.relacion(
                    rel, origen, f"deity:{otro}", None, ev, "fuente", nota, dirigida=dirigida
                )
            ev = [(obra, meta.get("paginas"))]
            if astro_id := meta.get("astro"):
                self.relacion("astro_divino", origen, f"planet:{astro_id}", None, ev, "fuente")
            if elemento := meta.get("elemento"):
                self.relacion("astro_divino", origen, f"element:{elemento}", None, ev, "fuente")
        for card, c in cartas_egipto().items():
            for x in c.dichos:
                for d in x.dioses:
                    ev = [(VOCES[x.voz][1], x.lugar)]
                    self.relacion(
                        "evoca_dios", f"card:{card}", f"deity:{d}", x.voz, ev, "fuente", x.texto
                    )
            for d in c.crowley:
                ev = [("crowley", f"parte II, {c.thoth}")]
                self.relacion(
                    "evoca_dios", f"card:{card}", f"deity:{d}", "crowley", ev, "fuente", c.lamina
                )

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
