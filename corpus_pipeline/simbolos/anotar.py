"""Propone los recuadros de cada símbolo en las mayores de los mazos canónicos.

Para cada carta se buscan solo los símbolos de su ficha (la ficha dice qué debe
haber; el detector, dónde). Las propuestas se revisan en hojas de contacto antes
de entrar al índice.

Uso:
    python anotar.py C:/dev/arcanapp_vision/simbolos   # escribe propuestas.json y hojas
"""

import json
import sys
from pathlib import Path

import torch
from PIL import Image, ImageDraw, ImageFont

AQUI = Path(__file__).parent
sys.path.insert(0, str(AQUI))
sys.path.insert(0, str(AQUI.parent / "vision"))
from comparar import leer_catalogo  # noqa: E402
from fichas import fichas, tesauro  # noqa: E402

MAZOS = {"rider-waite": "rws", "dodal": "marsella"}
MODELO = "google/owlv2-base-patch16-ensemble"


class Detector:
    def __init__(self, dispositivo="cuda"):
        from transformers import Owlv2ForObjectDetection, Owlv2Processor

        self.proc = Owlv2Processor.from_pretrained(MODELO)
        self.mod = Owlv2ForObjectDetection.from_pretrained(MODELO).to(dispositivo).eval()
        self.dev = dispositivo

    @torch.no_grad()
    def mapa(self, imagen):
        """Cajas (cx, cy, w, h relativas al lienzo cuadrado) y sus vectores de clase."""
        pv = self.proc(images=imagen, return_tensors="pt")["pixel_values"].to(self.dev)
        fmap = self.mod.image_embedder(pixel_values=pv)[0]
        b, h, w, d = fmap.shape
        feats = fmap.reshape(b, h * w, d)
        cajas = self.mod.box_predictor(feats, fmap)[0]
        _, emb = self.mod.class_predictor(feats)
        emb = emb[0] / emb[0].norm(dim=-1, keepdim=True)
        objetividad = self.mod.objectness_predictor(feats)[0].sigmoid()
        return cajas.cpu(), emb, feats, objetividad.cpu()

    @torch.no_grad()
    def textos(self, frases):
        tok = self.proc(text=[frases], return_tensors="pt").to(self.dev)
        q = self.mod.owlv2.get_text_features(
            input_ids=tok["input_ids"], attention_mask=tok["attention_mask"]
        )
        return getattr(q, "pooler_output", q)

    @torch.no_grad()
    def puntaje_texto(self, feats, q):
        logits, _ = self.mod.class_predictor(feats, q[None])
        return logits[0].sigmoid().cpu()  # (cajas, frases)


def lado_cuadrado(imagen):
    """OWLv2 rellena la imagen a un cuadrado por abajo y a la derecha."""
    return max(imagen.size)


def a_pixeles(caja, lado):
    cx, cy, w, h = (float(v) * lado for v in caja)
    return [cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2]


def main(salida):
    salida = Path(salida)
    salida.mkdir(parents=True, exist_ok=True)
    t, f = tesauro(), fichas()
    det = Detector()
    propuestas = []
    fuente = ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf", 16)
    for x in leer_catalogo():
        trad = MAZOS.get(x["mazo"])
        if not trad or x["card_id"] not in f:
            continue
        im = Image.open(x["ruta"]).convert("RGB")
        cajas, _, feats, _ = det.mapa(im)
        simbolos = f[x["card_id"]][trad]
        q = det.textos([t[s]["en"] for s, _ in simbolos])
        p = det.puntaje_texto(feats, q)
        lado = lado_cuadrado(im)
        lienzo = im.copy()
        d = ImageDraw.Draw(lienzo)
        for k, (s, esencial) in enumerate(simbolos):
            i = int(p[:, k].argmax())
            caja = a_pixeles(cajas[i], lado)
            propuestas.append(
                {
                    "mazo": x["mazo"],
                    "archivo": x["ruta"],
                    "card_id": x["card_id"],
                    "simbolo": s,
                    "esencial": esencial,
                    "caja": [round(v, 1) for v in caja],
                    "puntaje": round(float(p[i, k]), 3),
                }
            )
            color = "red" if esencial else "blue"
            d.rectangle(caja, outline=color, width=3)
            d.text((caja[0] + 3, caja[1] + 2), f"{s} {float(p[i, k]):.2f}", fill=color, font=fuente)
        lienzo.thumbnail((520, 900))
        lienzo.save(salida / f"{x['mazo']}_{x['card_id']}.jpg", quality=85)
        print(x["mazo"], x["card_id"], len(simbolos))
    (salida / "propuestas.json").write_text(
        json.dumps(propuestas, ensure_ascii=False, indent=1), "utf-8"
    )
    print(f"{len(propuestas)} propuestas -> {salida}")


if __name__ == "__main__":
    main(sys.argv[1])
