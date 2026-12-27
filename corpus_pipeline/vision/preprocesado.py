"""Preprocesado canónico de una carta, idéntico en Python y en Kotlin.

La app (VisualPreprocessor.kt) hace exactamente estas cuentas, y una prueba
compara su salida con la de este archivo para una imagen de referencia. No
se usa el redimensionado de PIL porque Android no lo puede replicar: aquí el
recorte y la reducción por promedio de área están escritos a mano.

1. Recorte de las franjas del rótulo: 6 % a cada lado, 11 % arriba y abajo.
2. Reducción a TAM x TAM por promedio de área (cada píxel de salida es la
   media ponderada de los píxeles de origen que cubre).
3. Normalización por canal: (x / 255 - media) / desv, en formato CHW.
"""

import numpy as np

MARGEN_X = 0.06
MARGEN_Y = 0.11


def caja(ancho, alto):
    """Caja de recorte en píxeles enteros (izq, arriba, der, abajo)."""
    return (
        int(ancho * MARGEN_X),
        int(alto * MARGEN_Y),
        int(ancho * (1 - MARGEN_X)),
        int(alto * (1 - MARGEN_Y)),
    )


def pesos_area(n_origen, n_destino):
    """Matriz (n_destino x n_origen) de promedio de área."""
    escala = n_origen / n_destino
    w = np.zeros((n_destino, n_origen), dtype="float64")
    for o in range(n_destino):
        ini, fin = o * escala, (o + 1) * escala
        for s in range(int(ini), min(int(np.ceil(fin)), n_origen)):
            w[o, s] = min(fin, s + 1) - max(ini, s)
        w[o] /= w[o].sum()
    return w


def preparar(rgb, tam, media, desv):
    """rgb: array uint8 (alto, ancho, 3) de la carta completa. Devuelve float32 (3, tam, tam)."""
    alto, ancho = rgb.shape[:2]
    x0, y0, x1, y1 = caja(ancho, alto)
    recorte = rgb[y0:y1, x0:x1].astype("float64")
    wy = pesos_area(recorte.shape[0], tam)
    wx = pesos_area(recorte.shape[1], tam)
    # Dos productos de matrices (filas, luego columnas). Un einsum de tres
    # operandos sin optimizar recorre los cuatro índices a la vez: 37 s por carta.
    filas = np.einsum("oy,yxc->oxc", wy, recorte)
    reducida = np.einsum("oxc,px->opc", filas, wx)
    x = reducida / 255.0
    x = (x - np.asarray(media)) / np.asarray(desv)
    return x.transpose(2, 0, 1).astype("float32")
