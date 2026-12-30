"""Genera la línea de tiempo iconográfica que muestra la app en cada ficha.

Salida, dentro de app/src/main/assets/iconografia/:
- indice.json: mazos (fecha, lugar, taller, colección, licencia) y, por carta,
  qué mazos la muestran, con su variante y su fuente. Se versiona.
- img/<mazo>/<card_id>.webp: miniaturas. NO se versionan (.gitignore): el
  repositorio es público y la regla del proyecto es no subir imágenes de cartas.
  Se generan antes de compilar el APK; sin ellas la app muestra solo el texto.

Solo entran imágenes de dominio público o con licencia CC que permite
redistribuir, con su crédito. El Rider-Waite depende de RWS_CON_IMAGEN: los
dibujos de Pamela Colman Smith podrían seguir protegidos en Colombia hasta
2032; sin imagen, la app muestra una lámina esquemática propia.

Uso:
    python linea_tiempo.py
"""

import csv
import json
from pathlib import Path

from PIL import Image

RAIZ = Path("C:/dev/arcanapp_vision")
REPO = Path(__file__).resolve().parents[2]
SALIDA = REPO / "app/src/main/assets/iconografia"
CATALOGOS = [
    (RAIZ / "catalogo_base_v2.csv", RAIZ / "TarotCards/tarot", "720px"),
    (RAIZ / "commons/catalogo_commons.csv", RAIZ / "commons", ""),
]
LICENCIAS_LIBRES = {"Public domain", "CC0", "CC BY 3.0", "CC BY 4.0", "CC BY-SA 4.0"}
ANCHO = 400
# La lupa amplía 2,6 veces: para ella, el Rider-Waite va en su escaneo grande
# (mismo encuadre que el de 720 px, así que los puntos de lupa_rws.json valen).
ANCHO_LUPA = 900
ORIGEN_LUPA = RAIZ / "TarotCards/tarot/rider-waite/full"

# Beta privada (decisión del usuario, 27-dic-2026): se muestran las cartas
# originales del Rider-Waite mientras un ilustrador hace las propias. Antes de
# publicar en Google Play para todo el público: False y volver a construir el
# índice (las láminas esquemáticas vuelven solas).
RWS_CON_IMAGEN = True

# Datos de cada mazo: los de la página de Commons de sus archivos (descripción,
# fecha, autor, crédito). Lo que Commons no dice no se afirma.
MAZOS = {
    "cary-yale": {
        "nombre": "Visconti di Modrone o Cary-Yale",
        "fecha": "mediados del siglo XV",
        "orden": 1445,
        "lugar": "Milán",
        "taller": "atribuido a Bonifacio Bembo",
        "coleccion": "Beinecke Rare Book & Manuscript Library, Universidad de Yale",
        "tradicion": "Tarots de la corte de Milán",
        "nota": "Mazo pintado a mano para los Visconti, con más figuras que el tarot "
        "posterior: amazonas y doncellas en las cortes, y las virtudes teologales.",
    },
    "visconti-sforza": {
        "nombre": "Visconti-Sforza",
        "fecha": "c. 1450-1470",
        "orden": 1460,
        "lugar": "Milán",
        "taller": "Bonifacio Bembo",
        "coleccion": "Morgan Library, Accademia Carrara y colección Colleoni",
        "tradicion": "Tarots de la corte de Milán",
        "nota": "El mazo de lujo más completo del siglo XV. Faltan el Diablo y la Torre, "
        "perdidos. Imagen: facsímil de AGMüller escaneado por David Madore.",
    },
    "sola-busca": {
        "nombre": "Sola Busca",
        "fecha": "c. 1491",
        "orden": 1491,
        "lugar": "Italia",
        "taller": "grabador anónimo",
        "coleccion": "Pinacoteca di Brera, Milán",
        "tradicion": "Tarot grabado del Renacimiento",
        "nota": "El primer mazo conocido con escenas en todas las cartas numeradas, "
        "precedente de los menores ilustrados.",
    },
    "vieville": {
        "nombre": "Jacques Viéville",
        "fecha": "c. 1650",
        "orden": 1650,
        "lugar": "París",
        "taller": "Jacques Viéville",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarots franceses del siglo XVII",
        "nota": "Un patrón propio, distinto del de Marsella: varias cartas cambian de escena.",
    },
    "dodal": {
        "nombre": "Jean Dodal",
        "fecha": "1701-1715",
        "orden": 1708,
        "lugar": "Lyon",
        "taller": "Jean Dodal",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarot de Marsella",
        "nota": "Uno de los tarots de Marsella más antiguos que se conservan completos.",
    },
    "conver-1760": {
        "nombre": "Nicolas Conver",
        "fecha": "1760",
        "orden": 1760,
        "lugar": "Marsella",
        "taller": "Nicolas Conver",
        "coleccion": "Imagen: reimpresión de Reality Publishing (2020), foto de "
        "Tarot World Project",
        "tradicion": "Tarot de Marsella",
        "nota": "Llegó a ser el modelo de referencia del tarot de Marsella.",
    },
    "ben-dov": {
        "nombre": "Conver restaurado por Yoav Ben-Dov",
        "fecha": "1760, restauración contemporánea",
        "orden": 1761,
        "lugar": "Marsella",
        "taller": "Nicolas Conver; restauración de Yoav Ben-Dov",
        "coleccion": "cbdtarot.com",
        "tradicion": "Tarot de Marsella",
        "nota": "Reconstrucción fiel del Conver de 1760, con el color limpio.",
    },
    "solesio": {
        "nombre": "Tarot piamontés de F. F. Solesio",
        "fecha": "1865",
        "orden": 1865,
        "lugar": "Piamonte",
        "taller": "F. F. Solesio, editor",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarot piamontés",
        "nota": "Heredero del patrón de Marsella en el norte de Italia.",
    },
    "minchiate-florence": {
        "nombre": "Minchiate florentina",
        "fecha": "1860-1890",
        # El primer año, como los demás intervalos: la regla de la ficha
        # muestra «1860» y debe ir antes del Solesio (1865).
        "orden": 1860,
        "lugar": "Florencia",
        "taller": "A. Baragioli, editor",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Minchiate",
        "nota": "Juego florentino de 97 cartas: suma virtudes, elementos y los doce "
        "signos del Zodiaco. Su numeración no coincide con la del tarot.",
    },
    "etteilla": {
        "nombre": "Grand Etteilla",
        "fecha": "c. 1880-1890",
        "orden": 1885,
        "lugar": "París",
        "taller": "según el modelo de Etteilla",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarot adivinatorio de Etteilla",
        "nota": "El primer tarot pensado solo para adivinar: renumera y renombra las cartas.",
    },
    "oswald-wirth": {
        "nombre": "Oswald Wirth",
        "fecha": "1889",
        "orden": 1889,
        "lugar": "París",
        "taller": "Oswald Wirth",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarot ocultista francés",
        "nota": "Los 22 mayores redibujados con simbolismo ocultista, bajo la influencia "
        "de Stanislas de Guaita.",
    },
    "marseille": {
        "nombre": "Lequart (patrón de Besanzón)",
        "fecha": "c. 1890",
        "orden": 1890,
        "lugar": "París",
        "taller": "Lequart",
        "coleccion": "Bibliothèque nationale de France",
        "tradicion": "Tarot de Besanzón",
        "nota": "Variante del patrón de Marsella en la que Juno y Júpiter reemplazan a la "
        "Papisa y al Papa.",
    },
    "rider-waite": {
        "nombre": "Rider-Waite-Smith",
        "fecha": "1909",
        "orden": 1909,
        "lugar": "Londres",
        "taller": "Pamela Colman Smith, bajo la dirección de A. E. Waite",
        "coleccion": "William Rider & Son",
        "tradicion": "Tarot ocultista inglés",
        "nota": "Dibujos de Pamela Colman Smith. Son de dominio público en Estados Unidos, "
        "pero podrían seguir protegidos en Colombia hasta 2032.",
        "sin_imagen": not RWS_CON_IMAGEN,
    },
}
if not RWS_CON_IMAGEN:
    MAZOS["rider-waite"]["nota"] += (
        " En su lugar va una lámina esquemática propia con los elementos de la escena."
    )
# Mazos de la base que no entran: generado con IA (no es patrimonio) o con
# triunfos sin equivalencia.
EXCLUIDOS = {"soimoi", "rws-1910", "tarot-nouveau"}


def leer():
    """Filas etiquetadas de los catálogos que existan. Un catálogo que falta o
    una imagen aún sin descargar se saltan: el índice se puede generar con lo
    que haya y volver a generar cuando lleguen más mazos."""
    for csv_path, raiz, sub in CATALOGOS:
        if not csv_path.exists():
            print(f"(sin catálogo todavía: {csv_path})")
            continue
        with open(csv_path, encoding="utf-8-sig", newline="") as f:
            for x in csv.DictReader(f):
                if x["card_id"] and x["mazo"] in MAZOS:
                    x["ruta"] = raiz / x["mazo"] / sub / x["archivo"]
                    if not x["ruta"].exists():
                        continue
                    yield x


def miniatura(origen, destino):
    im = Image.open(origen).convert("RGB")
    ancho = min(ANCHO, im.width)  # nunca agrandar: inventaría detalle
    im = im.resize((ancho, round(im.height * ancho / im.width)), Image.LANCZOS)
    destino.parent.mkdir(parents=True, exist_ok=True)
    im.save(destino, "WEBP", quality=78, method=6)


def lupas():
    """img/rider-waite/lupa/<card_id>.webp para la lupa de símbolos."""
    n = 0
    for x in leer():
        if x["mazo"] != "rider-waite" or not RWS_CON_IMAGEN:
            continue
        origen = ORIGEN_LUPA / x["archivo"]
        if not origen.exists():
            print(f"(sin escaneo grande: {origen.name})")
            continue
        im = Image.open(origen).convert("RGB")
        ancho = min(ANCHO_LUPA, im.width)
        im = im.resize((ancho, round(im.height * ancho / im.width)), Image.LANCZOS)
        destino = SALIDA / "img/rider-waite/lupa" / f"{x['card_id']}.webp"
        destino.parent.mkdir(parents=True, exist_ok=True)
        im.save(destino, "WEBP", quality=65, method=6)
        n += 1
    print(f"[OK] {n} imágenes de lupa")


def construir(con_imagenes=True):
    entradas = {}
    for x in leer():
        meta = MAZOS[x["mazo"]]
        libre = x["licencia"] in LICENCIAS_LIBRES
        con_imagen = libre and not meta.get("sin_imagen")
        clave = (x["card_id"], x["mazo"])
        previa = entradas.get(clave)
        # Duplicados en la fuente (las amazonas y doncellas del Cary-Yale):
        # gana la figura canónica, sin variante; si no, la primera.
        if previa and (not previa["variant"] or x["variante"]):
            continue
        imagen = f"img/{x['mazo']}/{x['card_id']}.webp" if con_imagen else None
        if imagen and con_imagenes:
            miniatura(x["ruta"], SALIDA / imagen)
        entradas[clave] = {
            "deckId": x["mazo"],
            "image": imagen,
            "variant": x["variante"].removeprefix("Variante: ") or None,
            "license": x["licencia"],
            "sourceUrl": x["url_fuente"] or None,
        }
    cartas = {}
    for (card_id, _), e in entradas.items():
        cartas.setdefault(card_id, []).append(e)
    for lista in cartas.values():
        lista.sort(key=lambda e: MAZOS[e["deckId"]]["orden"])
    mazos = [
        {
            "id": k,
            "name": v["nombre"],
            "date": v["fecha"],
            "sortYear": v["orden"],
            "place": v["lugar"],
            "maker": v["taller"],
            "holding": v["coleccion"],
            "tradition": v["tradicion"],
            "note": v["nota"],
        }
        for k, v in sorted(MAZOS.items(), key=lambda kv: kv[1]["orden"])
        if any(e["deckId"] == k for lista in cartas.values() for e in lista)
    ]
    indice = {
        "schemaVersion": 1,
        "decks": mazos,
        "cards": {k: cartas[k] for k in sorted(cartas)},
    }
    SALIDA.mkdir(parents=True, exist_ok=True)
    (SALIDA / "indice.json").write_text(
        json.dumps(indice, ensure_ascii=False, indent=1) + "\n", encoding="utf-8"
    )
    return indice


if __name__ == "__main__":
    i = construir()
    n = sum(len(v) for v in i["cards"].values())
    con = sum(1 for v in i["cards"].values() for e in v if e["image"])
    print(f"{len(i['cards'])} cartas, {n} entradas, {con} con imagen -> {SALIDA}")
    lupas()
