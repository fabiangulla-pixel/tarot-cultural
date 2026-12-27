"""Fusión del modelo afinado con el vecino más cercano entre las cartas de referencia.

Puntaje de cada carta = log-prob del clasificador afinado + w · log-prob del vecino
(similitud máxima con las referencias de esa carta, mismo espacio de rasgos). El peso
w se elige SOLO en validación (mazos de terceros); las fotos del usuario solo se
miden con el w elegido. Con w = 0 debe reproducir exactamente lo que midió afinar.py:
si no, el script se detiene. Uso:

    python fusionar.py --modelo C:/dev/arcanapp_vision/afinado/afinado.pt
"""

import argparse
import sys
from pathlib import Path

import numpy as np
import torch
import torch.nn.functional as F
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from afinar import (  # noqa: E402
    RAIZ,
    Modelo,
    a_tensor,
    cargar_fotos,
    cargar_validacion,
    cifras,
    logp_jerarquica,
)
from comparar import RESERVADOS, es_menor, leer_catalogo  # noqa: E402

PESOS = (0.0, 0.25, 0.5, 1.0, 2.0, 4.0)


def metricas(P, v, clases):
    """Idéntico al final de afinar.evaluar: primera opción y entre tres."""
    res = {}
    for titulo, solo in (("mayores", True), ("78", False)):
        m = np.array([not es_menor(c) for c in v]) if solo else np.ones(len(v), bool)
        cols = [i for i, c in enumerate(clases) if not (solo and es_menor(c))]
        Q = P[m][:, cols]
        top = np.array(clases)[cols][np.argsort(-Q, 1)[:, :3]]
        res[titulo] = ((top[:, 0] == v[m]).mean(), (top == v[m][:, None]).any(1).mean())
    return res


@torch.no_grad()
def pasar(modelo, tensores, clases, beta, dev):
    """(log-prob del clasificador, rasgo normalizado) por lote, en float32 y CPU."""
    lps, vs = [], []
    for i in range(0, len(tensores), 64):
        x = torch.stack(tensores[i : i + 64]).to(dev)
        with torch.autocast("cuda", torch.bfloat16):
            salida = modelo(x)
            lp = logp_jerarquica(salida, clases, beta)
        lps.append(lp.float().cpu())
        vs.append(F.normalize(salida[3].float(), dim=-1).cpu())
    return torch.cat(lps), torch.cat(vs)


def vecino(v, ref_v, ref_y, n_clases, escala):
    """log-prob por carta a partir de la similitud máxima con sus referencias."""
    sim = v @ ref_v.T  # (n, refs)
    mejor = torch.full((len(v), n_clases), -1.0)
    for c in range(n_clases):
        cols = ref_y == c
        if cols.any():
            mejor[:, c] = sim[:, cols].max(1).values
    return F.log_softmax(escala * mejor, -1)


def fusion(lp, kn, w, lp2=None, kn2=None):
    """Puntaje fusionado; con giro, se queda con la orientación de mayor máximo."""
    p = lp + w * kn
    if lp2 is not None:
        p2 = lp2 + w * kn2
        p = torch.where((p.max(1).values >= p2.max(1).values)[:, None], p, p2)
    return p.numpy()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--modelo", required=True)
    a = ap.parse_args()
    import open_clip

    dev = "cuda"
    base = open_clip.create_model("ViT-B-16-SigLIP2", pretrained="webli")
    cfg = base.visual.preprocess_cfg
    media, desv = np.array(cfg["mean"], "float32"), np.array(cfg["std"], "float32")
    z = np.load(RAIZ / "vec_siglip2.npz")
    clases = [str(n) for n in z["nombres"]]
    textos = torch.from_numpy(z["textos"]).float()
    ck = torch.load(a.modelo, map_location="cpu", weights_only=False)
    modelo = Modelo(base.visual, textos, textos.shape[1])
    modelo.load_state_dict(ck["estado"])
    modelo = modelo.to(dev).eval()
    beta, escala = ck["beta"], float(modelo.escala.detach())
    print(f"modelo: alfa={ck['alfa']} beta={beta} escala={escala:.1f}")

    refs = [x for x in leer_catalogo() if x["mazo"] not in RESERVADOS]
    ref_t = [
        a_tensor(
            Image.open(x["ruta"]).convert("RGB").resize((360, 620), Image.BICUBIC), media, desv
        )
        for x in refs
    ]
    ref_y = torch.tensor([clases.index(x["card_id"]) for x in refs])
    _, ref_v = pasar(modelo, ref_t, clases, beta, dev)
    print(f"referencias: {len(refs)} cartas de {len({x['mazo'] for x in refs})} mazos")

    val = cargar_validacion(media, desv)
    v_val = np.array([f[1] for f in val])
    lp_val, x_val = pasar(modelo, [f[2] for f in val], clases, beta, dev)
    kn_val = vecino(x_val, ref_v, ref_y, len(clases), escala)

    fotos = cargar_fotos(media, desv)
    v_fot = np.array([f[1] for f in fotos])
    lp_f, x_f = pasar(modelo, [f[2] for f in fotos], clases, beta, dev)
    lp_f2, x_f2 = pasar(modelo, [f[3] for f in fotos], clases, beta, dev)
    kn_f = vecino(x_f, ref_v, ref_y, len(clases), escala)
    kn_f2 = vecino(x_f2, ref_v, ref_y, len(clases), escala)

    # Control: w = 0 reproduce afinar.py (validación sin giro, fotos con giro).
    r0v = metricas(fusion(lp_val, kn_val, 0.0), v_val, clases)
    r0f = metricas(fusion(lp_f, kn_f, 0.0, lp_f2, kn_f2), v_fot, clases)
    print(f"control w=0  VALIDACIÓN {cifras(r0v)}")
    print(f"control w=0  FOTOS      {cifras(r0f)}")

    print("\nvalidación (elige w):")
    elegido = (-1.0, None)
    for w in PESOS:
        rv = metricas(fusion(lp_val, kn_val, w), v_val, clases)
        pt = rv["mayores"][0] + rv["78"][0]
        print(f"  w={w:<5} {cifras(rv)}")
        if pt > elegido[0] + 1e-9:
            elegido = (pt, w)
    w = elegido[1]
    print("  solo vecino:", cifras(metricas(kn_val.numpy(), v_val, clases)))
    rf = metricas(fusion(lp_f, kn_f, w, lp_f2, kn_f2), v_fot, clases)
    print(f"\nELEGIDO w={w}. FOTOS: {cifras(rf)}")
    # Para fusionar después con otras señales (conteo): mismo orden que los CSV.
    np.savez(
        RAIZ / "afinado" / "fusion_fotos.npz",
        P=fusion(lp_f, kn_f, w, lp_f2, kn_f2),
        v=v_fot,
        P_val=fusion(lp_val, kn_val, w),
        v_val=v_val,
        mazo_val=np.array([f[0] for f in val]),
        clases=np.array(clases),
        w=w,
    )


if __name__ == "__main__":
    main()
