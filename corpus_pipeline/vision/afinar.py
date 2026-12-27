"""Ajuste fino de SigLIP2 para reconocer las 78 cartas en mazos nunca vistos.

Ideas tomadas de otros problemas de visión:
- Aleatorización de estilo (generalización de dominio): cada carta de
  entrenamiento se «repinta» al azar (afiche, grabado, línea, paleta reducida,
  tonos girados), para que el modelo no se apoye en el estilo del artista sino
  en la composición y los símbolos.
- Clasificación jerárquica (como iNaturalist con la taxonomía): además de la
  carta, dos cabezas auxiliares, palo (o mayor) y rango (número o figura).
- Clasificador iniciado con los textos de cada carta, para no olvidar lo que el
  modelo ya sabía (la idea de WiSE-FT/FLYP); se mezcla con los pesos originales.
- Giro de 180° con la misma etiqueta: la carta de cabeza es la misma carta.

Entrena solo con la base de dominio público (sin los mazos reservados). Valida
con mazos de terceros (validacion_hf, solo medición) y, al final, prueba con
las fotos del usuario.

Uso:
    python afinar.py --salida C:/dev/arcanapp_vision/afinado
"""

import argparse
import copy
import csv
import random
import sys
from pathlib import Path

import numpy as np
import torch
import torch.nn.functional as F
from PIL import Image, ImageEnhance, ImageFilter, ImageOps

sys.path.insert(0, str(Path(__file__).parent))
from comparar import RESERVADOS, SOLO_PRUEBA, es_menor, leer_catalogo  # noqa: E402
from embeber import alterar  # noqa: E402
from fotos import foto  # noqa: E402
from preprocesado import caja  # noqa: E402

RAIZ = Path("C:/dev/arcanapp_vision")
RANGOS = "ace two three four five six seven eight nine ten page knight queen king".split()
PALOS = ["cups", "pentacles", "swords", "wands"]
TAM = 224


def palo_y_rango(c):
    if not es_menor(c):
        return 0, 0  # mayor / sin rango
    r, p = c.split("_of_")
    return 1 + PALOS.index(p), 1 + RANGOS.index(r)


def a_tensor(im, media, desv):
    """El mismo recorte que preparar() y reducción por área (Image.BOX)."""
    x0, y0, x1, y1 = caja(*im.size)
    im = im.crop((x0, y0, x1, y1)).resize((TAM, TAM), Image.BOX)
    x = np.asarray(im, dtype="float32") / 255
    return torch.from_numpy(((x - media) / desv).transpose(2, 0, 1))


def repintar(im, r):
    """Aleatorización de estilo sin red neuronal: cambia textura y paleta,
    conserva formas. Una de varias, o ninguna."""
    op = r.randrange(9)
    if op == 0:
        im = ImageOps.posterize(im, r.choice([2, 3]))
    elif op == 1:
        im = im.quantize(r.choice([4, 6, 8])).convert("RGB")
    elif op == 2:  # dibujo de línea
        g = ImageOps.grayscale(im).filter(ImageFilter.FIND_EDGES)
        g = ImageOps.invert(ImageOps.autocontrast(g))
        im = (
            Image.merge("RGB", [g] * 3)
            if r.random() < 0.5
            else Image.blend(im, Image.merge("RGB", [g] * 3), 0.6)
        )
    elif op == 3:  # caricatura: color plano + contornos
        plano = im.filter(ImageFilter.MedianFilter(5)).quantize(8).convert("RGB")
        bordes = (
            ImageOps.grayscale(im)
            .filter(ImageFilter.FIND_EDGES)
            .point(lambda v: 0 if v > 40 else 255)
        )
        im = Image.composite(plano, Image.new("RGB", im.size, (20, 20, 20)), bordes)
    elif op == 4:  # tonos girados
        h, s, v = im.convert("HSV").split()
        giro = r.randrange(256)
        h = h.point(lambda x: (x + giro) % 256)
        im = Image.merge("HSV", (h, s, v)).convert("RGB")
    elif op == 5:  # canales permutados
        canales = list(im.split())
        r.shuffle(canales)
        im = Image.merge("RGB", canales)
    elif op == 6:  # grabado: gris con tinte
        g = ImageOps.grayscale(im)
        im = ImageOps.colorize(
            g,
            tuple(r.randrange(80) for _ in range(3)),
            tuple(180 + r.randrange(76) for _ in range(3)),
        )
    elif op == 7:
        im = ImageOps.equalize(im)
        im = ImageEnhance.Color(im).enhance(r.uniform(1.2, 2.2))
    return im


class Base(torch.utils.data.Dataset):
    def __init__(self, filas, clases, media, desv, vueltas, semilla=0, estilo=True):
        self.imgs = [
            np.asarray(Image.open(x["ruta"]).convert("RGB").resize((360, 620), Image.BICUBIC))
            for x in filas
        ]
        self.estilo = estilo
        self.y = [clases.index(x["card_id"]) for x in filas]
        self.ps = [palo_y_rango(x["card_id"]) for x in filas]
        self.media, self.desv, self.vueltas, self.semilla = media, desv, vueltas, semilla

    def __len__(self):
        return len(self.imgs) * self.vueltas

    def __getitem__(self, i):
        k = i % len(self.imgs)
        r = random.Random(self.semilla * 1_000_003 + i)
        im = Image.fromarray(self.imgs[k])
        if self.estilo and r.random() < 0.7:
            im = repintar(im, r)
        im = alterar(im, r)
        if r.random() < 0.6:
            im = foto(im.resize((360, 620)), r)
        if r.random() < 0.5:
            im = im.rotate(180)
        p, rg = self.ps[k]
        return a_tensor(im.convert("RGB"), self.media, self.desv), self.y[k], p, rg


class Modelo(torch.nn.Module):
    def __init__(self, visual, textos, dim):
        super().__init__()
        self.visual = visual
        self.w = torch.nn.Parameter(F.normalize(textos.clone(), dim=-1))
        self.palo = torch.nn.Linear(dim, 5)
        self.rango = torch.nn.Linear(dim, 15)
        self.escala = torch.nn.Parameter(torch.tensor(30.0))

    def forward(self, x):
        v = F.normalize(self.visual(x), dim=-1)
        return self.escala * v @ F.normalize(self.w, dim=-1).T, self.palo(v), self.rango(v), v


def logp_jerarquica(salida, clases, beta):
    lc, lp, lr, _ = salida
    out = F.log_softmax(lc, -1)
    if beta:
        idx = torch.tensor([palo_y_rango(c) for c in clases], device=lc.device)
        out = out + beta * (
            F.log_softmax(lp, -1)[:, idx[:, 0]] + F.log_softmax(lr, -1)[:, idx[:, 1]]
        )
    return out


def cargar_validacion(media, desv):
    filas = []
    with open(RAIZ / "validacion_hf/etiquetas_validacion.csv", encoding="utf-8") as f:
        for x in csv.DictReader(f):
            corte = x["card_id"].split("_of_")[0] in {"page", "knight", "queen", "king"}
            if x["mazo"] == "golden-dawn-iniciatico" and corte:
                continue  # Princesa/Príncipe/Caballero no equivalen a Sota/Caballero/Rey
            im = (
                Image.open(RAIZ / "validacion_hf" / x["archivo"])
                .convert("RGB")
                .resize((360, 620), Image.BICUBIC)
            )
            filas.append((x["mazo"], x["card_id"], a_tensor(im, media, desv)))
    return filas


def cargar_fotos(media, desv):
    filas = []
    with open(RAIZ / "fotos_reales/etiquetas.csv", encoding="utf-8") as f:
        for x in csv.DictReader(f):
            if not x["card_id"]:
                continue
            im = (
                Image.open(RAIZ / "fotos_reales/recortes" / x["archivo"])
                .convert("RGB")
                .resize((360, 620), Image.BICUBIC)
            )
            filas.append(
                (
                    x["mazo"],
                    x["card_id"],
                    a_tensor(im, media, desv),
                    a_tensor(im.rotate(180), media, desv),
                )
            )
    return filas


def cifras(r):
    """«mayores  74.5%/ 91.8%  78  44.7%/ 61.1%» (primera opción / entre tres)."""
    may, todas = r["mayores"], r["78"]
    return f"mayores {may[0]:6.1%}/{may[1]:6.1%}  78 {todas[0]:6.1%}/{todas[1]:6.1%}"


@torch.no_grad()
def evaluar(modelo, filas, clases, beta, dev, con_giro=False):
    modelo.eval()
    v = np.array([f[1] for f in filas])
    lp = []
    for i in range(0, len(filas), 64):
        x = torch.stack([f[2] for f in filas[i : i + 64]]).to(dev)
        with torch.autocast("cuda", torch.bfloat16):
            p = logp_jerarquica(modelo(x), clases, beta).float()
        if con_giro:
            x2 = torch.stack([f[3] for f in filas[i : i + 64]]).to(dev)
            with torch.autocast("cuda", torch.bfloat16):
                p2 = logp_jerarquica(modelo(x2), clases, beta).float()
            p = torch.where((p.max(1).values >= p2.max(1).values)[:, None], p, p2)
        lp.append(p.cpu().numpy())
    P = np.concatenate(lp)
    res = {}
    for titulo, solo in (("mayores", True), ("78", False)):
        m = np.array([not es_menor(c) for c in v]) if solo else np.ones(len(v), bool)
        cols = [i for i, c in enumerate(clases) if not (solo and es_menor(c))]
        Q = P[m][:, cols]
        top = np.array(clases)[cols][np.argsort(-Q, 1)[:, :3]]
        res[titulo] = ((top[:, 0] == v[m]).mean(), (top == v[m][:, None]).any(1).mean())
    return res


def mezclar(original, afinado, alfa):
    """WiSE-FT: interpolación de pesos entre el modelo original y el afinado."""
    m = copy.deepcopy(afinado)
    so, sa = original.state_dict(), afinado.state_dict()
    m.load_state_dict(
        {k: (1 - alfa) * so[k] + alfa * sa[k] if so[k].is_floating_point() else sa[k] for k in sa}
    )
    return m


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--salida", required=True)
    p.add_argument("--epocas", type=int, default=8)
    p.add_argument("--vueltas", type=int, default=12, help="copias alteradas por carta y época")
    p.add_argument("--bloques", type=int, default=4, help="bloques finales del ViT que se entrenan")
    p.add_argument("--lr", type=float, default=2e-5)
    p.add_argument("--aux", type=float, default=0.5, help="peso de las cabezas de palo y rango")
    p.add_argument("--sin-estilo", action="store_true")
    a = p.parse_args()
    salida = Path(a.salida)
    salida.mkdir(parents=True, exist_ok=True)
    import open_clip

    torch.manual_seed(0)
    dev = "cuda"
    base = open_clip.create_model("ViT-B-16-SigLIP2", pretrained="webli")
    cfg = base.visual.preprocess_cfg
    media, desv = np.array(cfg["mean"], "float32"), np.array(cfg["std"], "float32")
    z = np.load(RAIZ / "vec_siglip2.npz")
    clases = [str(n) for n in z["nombres"]]
    textos = torch.from_numpy(z["textos"]).float()

    filas = [x for x in leer_catalogo() if x["mazo"] not in RESERVADOS | SOLO_PRUEBA]
    print(f"entrenamiento: {len(filas)} cartas de {len({x['mazo'] for x in filas})} mazos")
    datos = Base(filas, clases, media, desv, a.vueltas, estilo=not a.sin_estilo)
    carga = torch.utils.data.DataLoader(
        datos, batch_size=48, shuffle=True, num_workers=8, persistent_workers=True, drop_last=True
    )
    val = cargar_validacion(media, desv)
    fotos = cargar_fotos(media, desv)

    modelo = Modelo(base.visual, textos, textos.shape[1]).to(dev)
    original = copy.deepcopy(modelo).eval()
    for q in modelo.visual.parameters():
        q.requires_grad = False
    bloques = modelo.visual.trunk.blocks
    entrenables = list(bloques[-a.bloques :].parameters()) + list(
        modelo.visual.trunk.norm.parameters()
    )
    if hasattr(modelo.visual.trunk, "attn_pool") and modelo.visual.trunk.attn_pool is not None:
        entrenables += list(modelo.visual.trunk.attn_pool.parameters())
    for q in entrenables:
        q.requires_grad = True
    cabeza = [modelo.w, modelo.escala, *modelo.palo.parameters(), *modelo.rango.parameters()]
    opt = torch.optim.AdamW(
        [{"params": entrenables, "lr": a.lr}, {"params": cabeza, "lr": 1e-3}], weight_decay=0.05
    )
    pasos = a.epocas * len(carga)
    sched = torch.optim.lr_scheduler.OneCycleLR(
        opt, max_lr=[a.lr, 1e-3], total_steps=pasos, pct_start=0.1
    )

    def informe(m, etiqueta):
        for beta in (0.0, 0.5):
            rv = evaluar(m, val, clases, beta, dev)
            print(f"  {etiqueta:14s} beta={beta}: VALIDACIÓN {cifras(rv)}", flush=True)

    print("antes de entrenar (cabeza = textos):")
    informe(modelo, "original")
    mejor = (-1, None)
    for ep in range(a.epocas):
        modelo.train()
        datos.semilla = ep + 1
        total = 0.0
        for x, y, pl, rg in carga:
            x, y, pl, rg = x.to(dev), y.to(dev), pl.to(dev), rg.to(dev)
            with torch.autocast("cuda", torch.bfloat16):
                lc, lp, lr, _ = modelo(x)
                perdida = F.cross_entropy(lc.float(), y, label_smoothing=0.1)
                perdida = perdida + a.aux * (
                    F.cross_entropy(lp.float(), pl) + F.cross_entropy(lr.float(), rg)
                )
            opt.zero_grad(set_to_none=True)
            perdida.backward()
            opt.step()
            sched.step()
            total += float(perdida)
        print(f"época {ep + 1}: pérdida {total / len(carga):.3f}", flush=True)
        informe(modelo, f"época {ep + 1}")
        rv = evaluar(modelo, val, clases, 0.5, dev)
        puntaje = rv["mayores"][0] + rv["78"][0]
        if puntaje > mejor[0]:
            mejor = (puntaje, copy.deepcopy(modelo.state_dict()))
    modelo.load_state_dict(mejor[1])
    print("\nWiSE-FT (mezcla con el original), elegido en validación:")
    elegido = (-1, None, None)
    for alfa in (0.5, 0.7, 0.85, 1.0):
        m = mezclar(original, modelo, alfa)
        for beta in (0.0, 0.5, 1.0):
            rv = evaluar(m, val, clases, beta, dev)
            pt = rv["mayores"][0] + rv["78"][0]
            print(f"  alfa {alfa} beta {beta}: {cifras(rv)}")
            if pt > elegido[0]:
                elegido = (pt, alfa, beta)
    _, alfa, beta = elegido
    final = mezclar(original, modelo, alfa)
    torch.save(
        {"estado": final.state_dict(), "alfa": alfa, "beta": beta, "args": vars(a)},
        salida / "afinado.pt",
    )
    print(f"\nELEGIDO alfa={alfa} beta={beta}. PRUEBA (fotos del usuario, con giro):")
    for nombre, m in (("original", original), ("afinado", final)):
        rf = evaluar(m, fotos, clases, beta if nombre == "afinado" else 0.0, dev, con_giro=True)
        print(f"  {nombre:9s} {cifras(rf)}")


if __name__ == "__main__":
    main()
