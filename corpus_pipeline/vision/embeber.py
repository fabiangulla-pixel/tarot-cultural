"""Calcula los vectores de cada carta del catálogo y de las descripciones en texto."""

import argparse
import csv
import random
from pathlib import Path

import numpy as np
import open_clip
import torch
from PIL import Image, ImageEnhance, ImageFilter

MEDIA = np.array([0.48145466, 0.4578275, 0.40821073], dtype="float32")
DESV = np.array([0.26862954, 0.26130258, 0.27577711], dtype="float32")
DISPOSITIVO = "cuda" if torch.cuda.is_available() else "cpu"

MAYORES = {
    "the_fool": "a fool, a ragged beggar or jester wandering with a stick and bundle",
    "the_magician": "a magician or juggler standing behind a table with tools",
    "the_high_priestess": "a seated female pope with a veil and a book",
    "the_empress": "a crowned empress on a throne with a shield and sceptre",
    "the_emperor": "a bearded emperor on a throne with sceptre and orb",
    "the_hierophant": "a pope with a triple crown blessing kneeling monks",
    "the_lovers": "a couple of lovers beneath cupid or an angel",
    "the_chariot": "a triumphal chariot pulled by two horses with a rider",
    "justice": "a woman holding a sword and a pair of scales",
    "the_hermit": "an old bearded hermit in a cloak with a lantern or hourglass",
    "wheel_of_fortune": "a wheel of fortune with figures rising and falling",
    "strength": "a person taming a lion or breaking a column",
    "the_hanged_man": "a man hanging upside down by one foot",
    "death": "a skeleton, death with a scythe or bow",
    "temperance": "a woman pouring liquid between two jugs",
    "the_devil": "a horned devil with bat wings",
    "the_tower": "a tower struck by lightning with falling people",
    "the_star": "a woman with a bright star",
    "the_moon": "the moon in the night sky",
    "the_sun": "a big radiant sun with a face and children",
    "judgement": "angels blowing trumpets and the dead rising from tombs",
    "the_world": "a dancing figure within a wreath, or a city within a globe",
}
PALOS = {
    "cups": "cups, chalices or goblets",
    "pentacles": "coins or gold discs",
    "swords": "swords",
    "wands": "wooden clubs, wands or batons",
}
CANTIDAD = {"ace": "an ace: one single"} | {
    n: n for n in "two three four five six seven eight nine ten".split()
}
FIGURA = {
    "page": "a standing young page holding",
    "knight": "a knight on horseback holding",
    "queen": "a queen on a throne holding",
    "king": "a king on a throne holding",
}


def descripciones():
    d = dict(MAYORES)
    for palo, objeto in PALOS.items():
        d |= {f"{r}_of_{palo}": f"{t} {objeto}" for r, t in CANTIDAD.items()}
        d |= {f"{r}_of_{palo}": f"{t} one of {objeto}" for r, t in FIGURA.items()}
    return d


def cargar_modelo(pesos, arquitectura="ViT-B-16"):
    modelo = open_clip.create_model(arquitectura, pretrained=None)
    # weights_only=False puede ejecutar código: usar solo los pesos oficiales de open_clip.
    estado = torch.load(pesos, map_location="cpu", weights_only=False)
    estado = estado.get("state_dict", estado)
    estado = {
        k.removeprefix("module."): v.float() if v.is_floating_point() else v
        for k, v in estado.items()
    }
    modelo.load_state_dict(estado)
    return modelo.eval()


def sin_rotulo(im):
    """Normaliza el tamaño y recorta las franjas de rótulo y número."""
    im = im.convert("RGB").resize((360, 620))
    w, h = im.size
    return im.crop((int(w * 0.06), int(h * 0.11), int(w * 0.94), int(h * 0.89)))


def alterar(im, r):
    """Imita defectos de una foto: recorte, giro, luz, color y desenfoque."""
    w, h = im.size
    caja = (
        r.uniform(0, 0.1) * w,
        r.uniform(0, 0.1) * h,
        w - r.uniform(0, 0.1) * w,
        h - r.uniform(0, 0.1) * h,
    )
    fondo = tuple(r.randrange(256) for _ in range(3))
    im = im.crop(tuple(map(int, caja))).rotate(r.uniform(-8, 8), Image.BICUBIC, fillcolor=fondo)
    im = ImageEnhance.Color(im).enhance(r.choice([0, 0.4, 0.8, 1, 1.3]))
    im = ImageEnhance.Brightness(im).enhance(r.uniform(0.6, 1.3))
    im = ImageEnhance.Contrast(im).enhance(r.uniform(0.7, 1.3))
    if r.random() < 0.3:
        im = im.filter(ImageFilter.GaussianBlur(r.uniform(0.5, 2.5)))
    return im


def tensor(im):
    x = np.asarray(im.resize((224, 224), Image.BICUBIC), dtype="float32") / 255
    return torch.from_numpy(((x - MEDIA) / DESV).transpose(2, 0, 1))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--catalogo", required=True)
    p.add_argument("--mazos", required=True, help="carpeta TarotCards/tarot")
    p.add_argument("--pesos", required=True)
    p.add_argument("--salida", required=True)
    p.add_argument("--aumentos", type=int, default=8)
    p.add_argument("--minchiate", help="imagen con las tres cartas de prueba")
    a = p.parse_args()

    modelo = cargar_modelo(a.pesos).to(DISPOSITIVO)
    azar = random.Random(0)
    lote, vectores, mazo, carta, copia = [], [], [], [], []

    @torch.no_grad()
    def vaciar():
        if lote:
            v = modelo.encode_image(torch.stack(lote).to(DISPOSITIVO))
            vectores.append((v / v.norm(dim=-1, keepdim=True)).cpu().numpy())
            lote.clear()

    def agregar(im, m, c, k):
        lote.append(tensor(im))
        mazo.append(m)
        carta.append(c)
        copia.append(k)
        if len(lote) == 32:
            vaciar()

    with open(a.catalogo, encoding="utf-8-sig", newline="") as f:
        filas = [x for x in csv.DictReader(f) if x["card_id"]]
    for x in filas:
        im = sin_rotulo(Image.open(Path(a.mazos) / x["mazo"] / "720px" / x["archivo"]))
        for k in range(a.aumentos + 1):
            agregar(im if k == 0 else alterar(im, azar), x["mazo"], x["card_id"], k)

    if a.minchiate:
        im = Image.open(a.minchiate).convert("RGB")
        ex, ey = im.width / 1280, im.height / 700  # cajas medidas sobre 1280 x 700
        cajas = {"the_chariot": (66, 450), "the_fool": (479, 840), "knight_of_wands": (863, 1214)}
        for c, (x0, x1) in cajas.items():
            recorte = im.crop((int(x0 * ex), int(28 * ey), int(x1 * ex), int(675 * ey)))
            agregar(sin_rotulo(recorte), "minchiate_prueba", c, 0)
    vaciar()

    tokenizar = open_clip.get_tokenizer("ViT-B-16")
    d, textos = descripciones(), []
    nombres = sorted(d)
    plantillas = ["a tarot card showing ", "an old woodcut of ", "an illustration of "]
    with torch.no_grad():
        for n in nombres:
            t = modelo.encode_text(tokenizar([q + d[n] for q in plantillas]).to(DISPOSITIVO))
            t = (t / t.norm(dim=-1, keepdim=True)).mean(0)
            textos.append((t / t.norm()).cpu().numpy())

    np.savez(
        a.salida,
        X=np.concatenate(vectores),
        mazo=mazo,
        carta=carta,
        copia=copia,
        textos=np.stack(textos),
        nombres=nombres,
    )
    print(f"{len(filas)} cartas, {len(mazo)} vectores -> {a.salida}")


if __name__ == "__main__":
    main()
