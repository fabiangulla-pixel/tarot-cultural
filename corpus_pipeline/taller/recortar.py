# ruff: noqa: E501  (las listas de coordenadas se leen mejor en bloque)
"""Recorta las piezas del taller «Crea tu propia carta» de los grabados de Jean Dodal.

Uso:
    python recortar.py <carpeta_con_los_originales> [carpeta_de_salida]

Todas las piezas salen de un solo mazo (Jean Dodal, Lyon, 1701-1715; Bibliothèque
nationale de France, dominio público, vía Wikimedia Commons), para que compartan
trazo, papel y colores. Cada una lleva un contorno aproximado marcado a mano sobre
el original; dentro de él se separa la tinta del papel, se rellena el interior de
la figura y se conserva solo la masa principal. No se dibuja ni se inventa nada.
"""

from __future__ import annotations

import json
import sys
from collections.abc import Sequence
from pathlib import Path

import cv2
import numpy as np


def caja(x0: int, y0: int, x1: int, y1: int) -> list[tuple[int, int]]:
    return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]


def elipse(cx: int, cy: int, rx: int, ry: int, techo: int = 0) -> list[tuple[int, int]]:
    """Elipse recortada por arriba en `techo`, donde el marco del grabado corta la figura."""
    a = np.linspace(0, 2 * np.pi, 120, endpoint=False)
    return [(int(cx + rx * np.cos(t)), max(techo, int(cy + ry * np.sin(t)))) for t in a]


# id -> (lámina, contorno en píxeles del original de 1533 de alto)
PIEZAS: dict[str, tuple[str, list[tuple[int, int]]]] = {
    "sol": ("the_sun", elipse(432, 405, 364, 356, techo=108)),
    "luna": ("the_moon", elipse(400, 225, 300, 272, techo=113)),
    "estrella": ("the_star", caja(195, 102, 540, 385)),
    "estrella_amarilla": ("the_star", caja(535, 440, 730, 625)),
    "estrella_azul": ("the_star", caja(285, 410, 470, 565)),
    "cupido": (
        "the_lovers",
        [(38, 112), (795, 112), (795, 660), (600, 690), (490, 740), (270, 740), (235, 770), (38, 700)],
    ),
    "angel_trompeta": (
        "judgement",
        [(38, 112), (800, 112), (800, 700), (640, 830), (430, 900), (405, 1012), (300, 1012), (330, 842),
         (150, 838), (38, 740)],
    ),
    "torre": (
        "the_tower",
        [(38, 280), (100, 170), (220, 113), (340, 113), (420, 190), (680, 113), (806, 113), (806, 230),
         (690, 260), (515, 340), (520, 1020), (806, 1020), (806, 1396), (38, 1396), (38, 1025), (208, 1025),
         (208, 440), (150, 390)],
    ),
    "paisaje_luna": ("the_moon", caja(34, 508, 804, 1430)),
    "laguna": (
        "the_moon",
        [(34, 1010), (100, 965), (240, 942), (440, 945), (620, 1000), (804, 1085), (804, 1430), (34, 1430)],
    ),
    "perro": (
        "the_moon",
        [(80, 888), (92, 845), (170, 800), (230, 740), (238, 620), (330, 555), (372, 570), (372, 640),
         (332, 690), (355, 800), (368, 890), (300, 882)],
    ),
    "loco": (
        "the_fool",
        [(200, 48), (560, 48), (640, 230), (775, 240), (775, 330), (700, 340), (790, 560), (740, 700),
         (800, 720), (795, 880), (700, 950), (612, 1240), (612, 1385), (720, 1390), (720, 1433), (412, 1433),
         (412, 1400), (478, 1235), (450, 1140), (305, 1140), (265, 1235), (212, 1370), (255, 1433),
         (95, 1433), (76, 1345), (150, 1310), (155, 1170), (75, 1205), (38, 1190), (38, 900), (80, 820),
         (66, 700), (130, 560), (60, 480), (45, 200), (120, 140), (200, 120)],
    ),
    "templanza": (
        "temperance",
        [(46, 790), (60, 350), (150, 150), (240, 122), (420, 116), (560, 118), (640, 130), (640, 290),
         (745, 300), (790, 450), (780, 560), (705, 570), (755, 760), (700, 1060), (652, 1290), (735, 1370),
         (725, 1412), (540, 1415), (400, 1434), (140, 1434), (142, 1400), (255, 1225), (300, 1060),
         (340, 950), (250, 945), (140, 870), (150, 850), (200, 790), (190, 730), (60, 800)],
    ),
    "gemelos": (
        "the_sun",
        [(195, 930), (225, 855), (335, 845), (355, 930), (392, 960), (420, 870), (500, 836), (562, 870),
         (572, 940), (640, 1010), (705, 1170), (690, 1192), (660, 1170), (592, 1065), (592, 1140),
         (565, 1250), (572, 1418), (430, 1418), (448, 1255), (350, 1255), (356, 1416), (238, 1416),
         (238, 1300), (215, 1200), (193, 1130), (203, 1000)],
    ),
    "diablo": (
        "the_devil",
        [(28, 118), (45, 108), (205, 230), (205, 96), (545, 96), (545, 220), (600, 210), (585, 100), (695, 100),
         (700, 160), (758, 300), (745, 480), (690, 580), (672, 700), (620, 700), (600, 620), (522, 580),
         (522, 1090), (545, 1150), (520, 1210), (548, 1222), (470, 1318), (320, 1318), (262, 1222),
         (298, 1205), (295, 1150), (318, 1080), (280, 700), (284, 560), (170, 632), (60, 420)],
    ),
    "corona": (
        "ace_of_swords",
        [(145, 190), (230, 195), (262, 145), (330, 140), (345, 190), (365, 100), (385, 45), (445, 45),
         (470, 190), (530, 140), (610, 190), (660, 200), (705, 200), (665, 300), (618, 385), (560, 352),
         (430, 338), (290, 352), (207, 395), (185, 320)],
    ),
    "espada": (
        "ace_of_swords",
        [(372, 345), (458, 345), (474, 1092), (620, 1070), (632, 1180), (610, 1230), (585, 1195), (474, 1185),
         (474, 1500), (370, 1500), (370, 1392), (275, 1370), (270, 1210), (240, 1190), (220, 1100),
         (368, 1095)],
    ),
    "copa": (
        "ace_of_cups",
        [(80, 120), (110, 50), (700, 50), (760, 130), (760, 690), (640, 740), (625, 870), (560, 945),
         (490, 970), (545, 1050), (500, 1110), (575, 1130), (520, 1180), (742, 1325), (640, 1505),
         (160, 1505), (55, 1325), (330, 1180), (285, 1140), (350, 1110), (300, 1060), (360, 970),
         (240, 890), (203, 760), (80, 690)],
    ),
    "oros": ("ace_of_pentacles", elipse(414, 763, 312, 286)),
    "basto": (
        "ace_of_wands",
        [(60, 215), (180, 215), (290, 300), (320, 45), (615, 45), (560, 180), (425, 420), (520, 440),
         (560, 600), (465, 620), (385, 900), (480, 860), (775, 900), (775, 1490), (372, 1490), (222, 1445),
         (262, 1285), (235, 1170), (238, 1090), (290, 1060), (240, 700), (150, 360), (60, 380)],
    ),
}  # fmt: skip


# Partes de la figura que el grabador dejó en blanco de papel y con el contorno
# abierto: se conservan enteras, que son papel del original.
RELLENOS: dict[str, list[list[tuple[int, int]]]] = {
    "espada": [
        [(262, 1185), (474, 1185), (474, 1500), (400, 1500), (395, 1385), (285, 1362), (275, 1210)]
    ],
    "laguna": [PIEZAS["laguna"][1]],
    "gemelos": [
        [(240, 1200), (345, 1200), (350, 1416), (242, 1416)],
        [(448, 1200), (560, 1200), (566, 1416), (438, 1416)],
    ],
    "perro": [[(270, 740), (345, 740), (355, 800), (364, 885), (300, 880), (240, 860)]],
    "loco": [
        [(175, 1080), (335, 1080), (265, 1230), (205, 1370), (150, 1330), (160, 1180)],
        [(400, 830), (555, 830), (600, 1240), (600, 1380), (540, 1400), (440, 1140), (410, 1100)],
        [(150, 800), (340, 800), (340, 900), (110, 890)],
    ],
}
# Cierre más amplio para contornos muy gastados.
CIERRE = {"gemelos": 25, "perro": 21, "loco": 21, "paisaje_luna": 9}


# Gotas y adornos vecinos que tocan la pieza y no son suyos.
FUERA: dict[str, list[list[tuple[int, int]]]] = {
    "luna": [caja(90, 185, 130, 232)],
    "sol": [
        caja(712, 200, 800, 345), caja(14, 262, 92, 335), caja(14, 395, 84, 460), caja(690, 555, 800, 765),
        caja(612, 692, 800, 765),
    ],
}  # fmt: skip

# id -> (nombre, clase, carta de la que sale, motivos que comparte, tamaño relativo).
# Los motivos son los de la lupa y la red (`symbol:motivo_*`).
FICHAS: dict[str, tuple[str, str, str, list[str], float]] = {
    "paisaje_luna": ("La laguna, las torres y los perros", "paisaje", "the_moon",
                     ["agua", "perro", "edificios"], 1.0),
    "laguna": ("La laguna del cangrejo", "paisaje", "the_moon", ["agua"], 1.0),
    "sol": ("El sol", "cielo", "the_sun", ["sol"], 1.0),
    "luna": ("La luna", "cielo", "the_moon", ["luna"], 1.0),
    "estrella": ("La estrella grande", "cielo", "the_star", ["estrellas"], 0.7),
    "estrella_amarilla": ("Una estrella amarilla", "cielo", "the_star", ["estrellas"], 0.35),
    "estrella_azul": ("Una estrella azul", "cielo", "the_star", ["estrellas"], 0.35),
    "corona": ("La corona", "cielo", "ace_of_swords", ["corona"], 0.9),
    "cupido": ("Cupido", "cielo", "the_lovers", [], 1.1),
    "angel_trompeta": ("El ángel de la trompeta", "cielo", "judgement", ["angel"], 1.2),
    "loco": ("El Loco", "figura", "the_fool", [], 1.0),
    "templanza": ("El ángel de la Templanza", "figura", "temperance", ["angel"], 1.0),
    "gemelos": ("Los gemelos", "figura", "the_sun", ["nino"], 0.8),
    "diablo": ("El Diablo", "figura", "the_devil", [], 1.0),
    "torre": ("La torre herida", "figura", "the_tower", ["edificios", "corona"], 1.1),
    "perro": ("El perro que aúlla", "objeto", "the_moon", ["perro"], 1.0),
    "copa": ("La copa", "objeto", "ace_of_cups", [], 1.0),
    "espada": ("La espada", "objeto", "ace_of_swords", [], 1.2),
    "basto": ("El basto", "objeto", "ace_of_wands", ["nubes"], 1.2),
    "oros": ("El oro", "objeto", "ace_of_pentacles", [], 0.9),
}  # fmt: skip


def papel(laminas: list[np.ndarray], lado: int = 110) -> np.ndarray:
    """Textura del papel: la zona más limpia de todas las láminas, igualada y en espejo."""
    mejor, zona = np.inf, None
    m = lado // 2 + 40
    for img in laminas:
        lab = cv2.cvtColor(img, cv2.COLOR_BGR2LAB).astype(np.float32)
        # Peor desviación (luz o color) dentro de cada ventana: una sola mancha la descarta.
        desvio = np.max(np.abs(lab - np.median(lab[lab[..., 0] > 215], axis=0)), axis=2)
        peor = cv2.dilate(cv2.GaussianBlur(desvio, (5, 5), 0), np.ones((lado, lado), np.uint8))
        y, x = np.unravel_index(np.argmin(peor[m:-m, m:-m]), peor[m:-m, m:-m].shape)
        if peor[y + m, x + m] < mejor:
            mejor = peor[y + m, x + m]
            y, x = y + m - lado // 2, x + m - lado // 2
            zona = img[y : y + lado, x : x + lado].astype(np.float32)
    zona = zona - cv2.GaussianBlur(zona, (0, 0), 14) + np.array([233, 243, 248], np.float32)
    zona = np.clip(zona, 0, 255).astype(np.uint8)
    fila = np.hstack([zona, zona[:, ::-1]])
    return np.vstack([fila, fila[::-1]])


def recortar(
    img: np.ndarray,
    contorno: list[tuple[int, int]],
    rellenos: Sequence[list[tuple[int, int]]] = (),
    cierre: int = 9,
    fuera: Sequence[list[tuple[int, int]]] = (),
) -> np.ndarray:
    """Devuelve la pieza en BGRA, ajustada a su caja."""
    alto, ancho = img.shape[:2]
    zona = np.zeros((alto, ancho), np.uint8)
    cv2.fillPoly(zona, [np.array(contorno, np.int32)], 255)
    lab = cv2.cvtColor(cv2.GaussianBlur(img, (3, 3), 0), cv2.COLOR_BGR2LAB).astype(int)
    croma = np.hypot(lab[..., 1] - 128, lab[..., 2] - 128)
    tinta = ((lab[..., 0] < 178) | (croma > 26)).astype(np.uint8) * 255
    tinta &= zona
    for f in fuera:
        cv2.fillPoly(tinta, [np.array(f, np.int32)], 0)
    # Cierra las interrupciones del contorno grabado antes de rellenar el interior.
    nucleo = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (cierre, cierre))
    masa = cv2.morphologyEx(tinta, cv2.MORPH_CLOSE, nucleo) & zona
    for r in rellenos:
        cv2.fillPoly(masa, [np.array(r, np.int32)], 255)
    masa &= zona
    contornos, _ = cv2.findContours(masa, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
    mayor = max(contornos, key=cv2.contourArea)
    alfa = np.zeros((alto, ancho), np.uint8)
    cv2.drawContours(alfa, [mayor], -1, 255, cv2.FILLED)
    alfa = cv2.morphologyEx(alfa, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
    alfa = cv2.GaussianBlur(alfa, (3, 3), 0)
    x, y, w, h = cv2.boundingRect(mayor)
    return np.dstack([img, alfa])[y : y + h, x : x + w]


def main() -> int:
    origen = Path(sys.argv[1])
    raiz = Path(__file__).resolve().parents[2]
    salida = Path(sys.argv[2]) if len(sys.argv) > 2 else raiz / "app/src/main/assets/taller"
    salida.mkdir(parents=True, exist_ok=True)
    fichas = []
    for pieza, (lamina, contorno) in PIEZAS.items():
        img = cv2.imread(str(origen / f"{lamina}.jpg"))
        if img is None:
            raise SystemExit(f"falta {lamina}.jpg en {origen}")
        rec = recortar(
            img, contorno, RELLENOS.get(pieza, ()), CIERRE.get(pieza, 9), FUERA.get(pieza, ())
        )
        cv2.imwrite(str(salida / f"{pieza}.webp"), rec, [cv2.IMWRITE_WEBP_QUALITY, 80])
        nombre, clase, carta, motivos, escala = FICHAS[pieza]
        fichas.append(
            {
                "id": pieza,
                "name": nombre,
                "kind": clase,
                "card": carta,
                "motifs": [f"symbol:motivo_{m}" for m in motivos],
                "scale": escala,
                "width": rec.shape[1],
                "height": rec.shape[0],
            }
        )
    fichas.sort(key=lambda f: list(FICHAS).index(f["id"]))
    laminas = [
        cv2.imread(str(origen / f"{n}.jpg")) for n in sorted({c for c, _ in PIEZAS.values()})
    ]
    cv2.imwrite(str(salida / "papel.webp"), papel(laminas), [cv2.IMWRITE_WEBP_QUALITY, 80])
    datos = {
        "schemaVersion": 1,
        "source": "Jean Dodal, Lyon, 1701-1715. Bibliothèque nationale de France. "
        "Dominio público, vía Wikimedia Commons.",
        "pieces": fichas,
    }
    texto = json.dumps(datos, ensure_ascii=False, indent=1) + "\n"
    (salida / "piezas.json").write_text(texto, encoding="utf-8", newline="\n")
    print(f"{len(fichas)} piezas")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
