"""Alteraciones que imitan una foto de celular de una carta física.

`alterar` (de embeber.py) ya cubre recorte, giro leve, color, luz y desenfoque.
Aquí se suma lo que trae una cámara real: perspectiva (la carta no queda
paralela al sensor), sombra o luz desigual, ruido del sensor y compresión JPEG.
Sigue sin ser una foto real: los números que salen de aquí son optimistas.
"""

import io
import random

import numpy as np
from PIL import Image, ImageEnhance, ImageFilter


def perspectiva(im, r, fuerza=0.08):
    w, h = im.size
    d = lambda: r.uniform(0, fuerza)  # noqa: E731
    # Esquinas de destino desplazadas hacia dentro: la carta inclinada.
    destino = [
        (d() * w, d() * h),
        (w - d() * w, d() * h),
        (w - d() * w, h - d() * h),
        (d() * w, h - d() * h),
    ]
    origen = [(0, 0), (w, 0), (w, h), (0, h)]
    coef = _coeficientes(destino, origen)
    fondo = tuple(r.randrange(40, 220) for _ in range(3))
    return im.transform((w, h), Image.PERSPECTIVE, coef, Image.BICUBIC, fillcolor=fondo)


def _coeficientes(pa, pb):
    a = []
    for (x, y), (u, v) in zip(pa, pb, strict=True):
        a.append([x, y, 1, 0, 0, 0, -u * x, -u * y])
        a.append([0, 0, 0, x, y, 1, -v * x, -v * y])
    b = np.array(pb).reshape(8)
    return np.linalg.solve(np.array(a, dtype="float64"), b).tolist()


def sombra(im, r):
    """Gradiente de luz: una mitad más oscura, como bajo una lámpara."""
    w, h = im.size
    ang = r.uniform(0, 2 * np.pi)
    yy, xx = np.mgrid[0:h, 0:w]
    t = (np.cos(ang) * (xx / w - 0.5) + np.sin(ang) * (yy / h - 0.5)) + 0.5
    factor = 1 - r.uniform(0.15, 0.45) * np.clip(t, 0, 1)
    arr = np.asarray(im, dtype="float32") * factor[..., None]
    return Image.fromarray(np.clip(arr, 0, 255).astype("uint8"))


def ruido_y_jpeg(im, r):
    arr = np.asarray(im, dtype="float32")
    arr = arr + np.random.default_rng(r.randrange(1 << 30)).normal(0, r.uniform(2, 8), arr.shape)
    im = Image.fromarray(np.clip(arr, 0, 255).astype("uint8"))
    buf = io.BytesIO()
    im.save(buf, "JPEG", quality=r.randint(45, 85))
    buf.seek(0)
    return Image.open(buf).convert("RGB")


def foto(im, r: random.Random):
    """Una versión «fotografiada» de la carta completa (con su borde)."""
    im = im.convert("RGB")
    w, h = im.size
    # Encuadre imperfecto: un poco de mesa alrededor o la carta algo cortada.
    m = r.uniform(-0.04, 0.06)
    fondo = Image.new(
        "RGB",
        (int(w * (1 + 2 * m)), int(h * (1 + 2 * m))),
        tuple(r.randrange(30, 230) for _ in range(3)),
    )
    if m >= 0:
        fondo.paste(im, (int(w * m), int(h * m)))
        im = fondo
    else:
        im = im.crop((int(-m * w), int(-m * h), int(w * (1 + m)), int(h * (1 + m))))
    im = perspectiva(im, r)
    im = im.rotate(
        r.uniform(-6, 6),
        Image.BICUBIC,
        expand=False,
        fillcolor=tuple(r.randrange(256) for _ in range(3)),
    )
    im = ImageEnhance.Brightness(im).enhance(r.uniform(0.65, 1.25))
    im = ImageEnhance.Contrast(im).enhance(r.uniform(0.75, 1.2))
    im = ImageEnhance.Color(im).enhance(r.uniform(0.7, 1.2))
    # Luz cálida o fría.
    tinte = np.array([r.uniform(0.9, 1.1), 1.0, r.uniform(0.9, 1.1)], dtype="float32")
    im = Image.fromarray(np.clip(np.asarray(im, dtype="float32") * tinte, 0, 255).astype("uint8"))
    if r.random() < 0.6:
        im = sombra(im, r)
    if r.random() < 0.35:
        im = im.filter(ImageFilter.GaussianBlur(r.uniform(0.4, 1.8)))
    return ruido_y_jpeg(im, r)
