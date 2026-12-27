"""Compara modelos de visión para reconocer arcanos en mazos nunca vistos.

Reglas de la medición (docs/TRASPASO_MOTOR_VISUAL.md, sección 6):
- Se retiran mazos completos, nunca cartas al azar.
- Dos mazos reservados (RESERVADOS) no se usan nunca para entrenar ni para
  elegir modelo o umbral: se miden solo al final.
- Validación: se deja fuera cada mazo de desarrollo, uno por vez.

Uso:
    python comparar.py vectores --modelo b16 --salida C:/dev/arcanapp_vision/vec_b16.npz
    python comparar.py medir C:/dev/arcanapp_vision/vec_*.npz
"""

import argparse
import csv
import random
import sys
from pathlib import Path

import numpy as np
import truststore

truststore.inject_into_ssl()

RAIZ = Path("C:/dev/arcanapp_vision")
CATALOGOS = [
    (RAIZ / "catalogo_base_v2.csv", RAIZ / "TarotCards/tarot", "720px"),
    (RAIZ / "commons/catalogo_commons.csv", RAIZ / "commons", ""),
]
RESERVADOS = {"minchiate-florence", "solesio"}
# Otra impresión de un mazo de la base: sirve para medir «mazo registrado».
SOLO_PRUEBA = {"rws-1910"}
# Mazos que son el mismo mazo (una restauración del otro): al retirar uno para
# medirlo, su gemelo tampoco entrena; si no, el «mazo nunca visto» ya se vio.
GEMELOS = {"conver-1760": {"ben-dov"}, "ben-dov": {"conver-1760"}}


# Medición estricta: se retira la familia entera (mismo grabado de base).
FAMILIAS = [{"dodal", "conver-1760", "ben-dov", "marseille"}]


def retirados(m, estricto=False):
    fuera = {m} | GEMELOS.get(m, set())
    if estricto:
        for fam in FAMILIAS:
            if m in fam:
                fuera |= fam
    return fuera


MODELOS = {
    # nombre: (biblioteca, arquitectura, pesos)
    "b16": ("open_clip", "ViT-B-16", "laion400m_e32"),
    "b32": ("open_clip", "ViT-B-32", "laion2b_s34b_b79k"),
    "siglip2": ("open_clip", "ViT-B-16-SigLIP2", "webli"),
    "siglip": ("open_clip", "ViT-B-16-SigLIP", "webli"),
    "dino_s": ("timm", "vit_small_patch14_dinov2.lvd142m", None),
    "dino_b": ("timm", "vit_base_patch14_dinov2.lvd142m", None),
}


def leer_catalogo():
    filas = []
    for csv_path, raiz, sub in CATALOGOS:
        if not csv_path.exists():
            continue
        with open(csv_path, encoding="utf-8-sig", newline="") as f:
            for x in csv.DictReader(f):
                if x["card_id"]:
                    x["ruta"] = str(raiz / x["mazo"] / sub / x["archivo"])
                    filas.append(x)
    return filas


def cargar(nombre, dispositivo):
    """Devuelve (codificar_imagenes, codificar_textos o None, tamaño, media, desv)."""
    import torch

    lib, arq, pesos = MODELOS[nombre]
    if lib == "open_clip":
        import open_clip

        if nombre == "b16" and (RAIZ / "b16.pt").exists():
            sys.path.insert(0, str(Path(__file__).parent))
            from embeber import cargar_modelo

            modelo = cargar_modelo(RAIZ / "b16.pt")
        else:
            modelo = open_clip.create_model(arq, pretrained=pesos)
        modelo = modelo.to(dispositivo).eval()
        cfg = modelo.visual.preprocess_cfg
        tam = cfg["size"] if isinstance(cfg["size"], int) else cfg["size"][0]
        tok = open_clip.get_tokenizer(arq)

        @torch.no_grad()
        def textos(frases):
            return modelo.encode_text(tok(frases).to(dispositivo)).float()

        return modelo.encode_image, textos, tam, cfg["mean"], cfg["std"]
    import timm

    modelo = timm.create_model(arq, pretrained=True, num_classes=0, img_size=224)
    modelo = modelo.to(dispositivo).eval()
    cfg = modelo.pretrained_cfg
    return modelo, None, 224, cfg["mean"], cfg["std"]


def vectores(a):
    import torch
    from PIL import Image

    sys.path.insert(0, str(Path(__file__).parent))
    from embeber import alterar, descripciones
    from fotos import foto
    from preprocesado import preparar

    dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
    imagen, texto, tam, media, desv = cargar(a.modelo, dispositivo)

    def tensor(im):
        return torch.from_numpy(preparar(np.asarray(im.convert("RGB")), tam, media, desv))

    filas = leer_catalogo()
    azar = random.Random(0)
    X, mazo, carta, copia, lote = [], [], [], [], []

    @torch.no_grad()
    def vaciar():
        if lote:
            v = imagen(torch.stack(lote).to(dispositivo)).float()
            X.append((v / v.norm(dim=-1, keepdim=True)).cpu().numpy())
            lote.clear()

    for x in filas:
        im = Image.open(x["ruta"]).convert("RGB")
        # Tamaño de trabajo fijo, como el traspaso: la foto del celular es más grande.
        im = im.resize((360, 620), Image.BICUBIC)
        for k in range(a.aumentos + 1):
            # Copias impares: alteraciones del traspaso; pares: «foto» de celular.
            if k == 0:
                v = im
            elif k % 2:
                v = alterar(im, azar)
            else:
                v = foto(im, azar)
            lote.append(tensor(v))
            mazo.append(x["mazo"])
            carta.append(x["card_id"])
            copia.append(k)
            if len(lote) == 64:
                vaciar()
    vaciar()

    T, nombres = np.zeros((0,)), []
    if texto:
        d = descripciones()
        nombres = sorted(d)
        plantillas = ["a tarot card showing ", "an old woodcut of ", "an illustration of "]
        filas_t = []
        for n in nombres:
            t = texto([q + d[n] for q in plantillas])
            t = (t / t.norm(dim=-1, keepdim=True)).mean(0)
            filas_t.append((t / t.norm()).cpu().numpy())
        T = np.stack(filas_t)
    np.savez(
        a.salida,
        X=np.concatenate(X),
        mazo=mazo,
        carta=carta,
        copia=copia,
        textos=T,
        nombres=nombres,
    )
    print(f"{a.modelo}: {len(filas)} cartas, {len(mazo)} vectores -> {a.salida}")


def es_menor(c):
    # Por el palo, no por «_of_»: wheel_of_fortune es un arcano mayor.
    return c.endswith(("_of_cups", "_of_pentacles", "_of_swords", "_of_wands"))


def softmax(s, t):
    e = np.exp((s - s.max(1, keepdims=True)) * t)
    return e / e.sum(1, keepdims=True)


def puntajes(X, carta, tr, te, clases, T):
    """Puntajes por clase de cada método para las consultas `te`."""
    from sklearn.linear_model import LogisticRegression

    out = {}
    s = X[te] @ X[tr].T
    out["vecino"] = np.stack([np.where(carta[tr] == c, s, -1).max(1) for c in clases], 1)
    lr = LogisticRegression(C=30, max_iter=1000).fit(X[tr], carta[tr])
    p = np.full((te.sum(), len(clases)), 1e-6)
    p[:, [clases.index(c) for c in lr.classes_]] = lr.predict_proba(X[te])
    out["clasif"] = p
    if T is not None:
        texto = softmax(X[te] @ T.T, 100)
        out["texto"] = texto
        out["fusión"] = 0.5 * np.log(texto + 1e-3) + np.log(p + 1e-3)
    return out


def acierto(p, verdad, clases):
    top = np.array(clases)[np.argsort(-p, 1)[:, :3]]
    bien = top == verdad[:, None]
    return bien[:, 0], bien.any(1)


def medir(rutas, final=False, estricto=False):
    for ruta in rutas:
        z = np.load(ruta)
        X, mazo, carta, copia = z["X"], z["mazo"], z["carta"], z["copia"]
        nombres = [str(n) for n in z["nombres"]]
        todas = sorted(set(carta))
        print(f"\n######## {Path(ruta).stem}  ({len(set(mazo))} mazos, {len(X)} vectores)")
        desarrollo = sorted(set(mazo) - RESERVADOS - SOLO_PRUEBA)
        for titulo, solo_mayores in [("MAYORES", True), ("78 CARTAS", False)]:
            clases = [c for c in todas if not (solo_mayores and es_menor(c))]
            alcance = np.array([not (solo_mayores and es_menor(c)) for c in carta])
            T = None
            if len(nombres):
                T = z["textos"][[nombres.index(c) for c in clases]]
            acum = {}
            filas_mazo = []
            extra = sorted(RESERVADOS & set(mazo)) if final else []
            for m in desarrollo + extra:
                te = (mazo == m) & (copia == 0) & alcance
                fuera = list(retirados(m, estricto))
                tr = ~np.isin(mazo, fuera) & np.isin(mazo, desarrollo) & alcance
                if te.sum() < 5:
                    continue
                pts = puntajes(X, carta, tr, te, clases, T)
                celdas = []
                for metodo, p in pts.items():
                    a1, a3 = acierto(p, carta[te], clases)
                    celdas.append(f"{metodo} {a1.mean():4.0%}/{a3.mean():4.0%}")
                    grupo = "reservados" if m in RESERVADOS else "desarrollo"
                    acum.setdefault((grupo, metodo), []).append((a1, a3))
                filas_mazo.append(f"  {m:20s} n={te.sum():3d}  " + "  ".join(celdas))
            print(f"\n {titulo}")
            print("\n".join(filas_mazo))
            for (grupo, metodo), lista in sorted(acum.items()):
                a1 = np.concatenate([x[0] for x in lista]).mean()
                a3 = np.concatenate([x[1] for x in lista]).mean()
                print(f"  TOTAL {grupo:10s} {metodo:7s} {a1:6.1%} / {a3:6.1%}")


def main():
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="orden", required=True)
    v = sub.add_parser("vectores")
    v.add_argument("--modelo", choices=list(MODELOS), required=True)
    v.add_argument("--salida", required=True)
    v.add_argument("--aumentos", type=int, default=8)
    m = sub.add_parser("medir")
    m.add_argument("rutas", nargs="+")
    m.add_argument("--final", action="store_true", help="incluye los mazos reservados")
    m.add_argument("--estricto", action="store_true", help="retira la familia del mazo medido")
    a = p.parse_args()
    if a.orden == "vectores":
        vectores(a)
    else:
        medir(a.rutas, a.final, a.estricto)


if __name__ == "__main__":
    main()
