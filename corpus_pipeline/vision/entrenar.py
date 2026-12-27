"""Fase 3: aprendizaje métrico entre mazos sobre vectores congelados.

Entrena una capa pequeña (proyección MLP) con pérdida contrastiva supervisada:
la misma carta en dos mazos, o en dos alteraciones, debe quedar cerca; cartas
distintas, lejos. Se mide como en comparar.py, retirando mazos completos:

- Validación: cada mazo de desarrollo, uno por vez, queda fuera del
  entrenamiento y se reconoce con prototipos de los demás.
- Los mazos RESERVADOS (comparar.py) no se tocan salvo con --final, y solo
  para medir: nunca entrenan ni eligen hiperparámetros.

Uso:
    python entrenar.py C:/dev/arcanapp_vision/vec_dino_b.npz [--final]
"""

import argparse
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from comparar import RESERVADOS, SOLO_PRUEBA, es_menor, retirados, softmax  # noqa: E402


def proyector(d_in, d_out, dispositivo):
    import torch.nn as nn

    return nn.Sequential(
        nn.Linear(d_in, 1024), nn.GELU(), nn.Dropout(0.1), nn.Linear(1024, d_out)
    ).to(dispositivo)


def supcon(z, y, t=0.07, pesos=None):
    """Pérdida contrastiva supervisada (Khosla et al., 2020) sobre z normalizados."""
    import torch

    s = z @ z.T / t
    n = len(z)
    ojo = torch.eye(n, device=z.device, dtype=torch.bool)
    s = s.masked_fill(ojo, -1e9)
    pos = (y[:, None] == y[None, :]) & ~ojo
    if pesos is not None:  # más peso a los positivos de otro mazo
        w = torch.where(pos, pesos, torch.zeros_like(pesos))
    else:
        w = pos.float()
    logp = s - torch.logsumexp(s, 1, keepdim=True)
    validos = w.sum(1) > 0
    return -((w * logp).sum(1)[validos] / w.sum(1)[validos]).mean()


def entrenar(X, carta, mazo, epocas, dispositivo, semilla=0):
    import torch
    import torch.nn.functional as F

    torch.manual_seed(semilla)
    clases = sorted(set(carta))
    y = torch.tensor([clases.index(c) for c in carta], device=dispositivo)
    m_ids = sorted(set(mazo))
    m = torch.tensor([m_ids.index(x) for x in mazo], device=dispositivo)
    Xt = torch.tensor(X, device=dispositivo, dtype=torch.float32)
    red = proyector(X.shape[1], 256, dispositivo)
    opt = torch.optim.AdamW(red.parameters(), lr=1e-3, weight_decay=1e-4)
    paso_total = epocas * max(1, len(X) // 512)
    sched = torch.optim.lr_scheduler.OneCycleLR(opt, max_lr=1e-3, total_steps=paso_total)
    gen = np.random.default_rng(semilla)
    # Lotes por clase: K clases x hasta 2 mazos x 2 copias, para que haya
    # positivos de otro mazo en cada lote.
    por_clase = {}
    for i, c in enumerate(carta):
        por_clase.setdefault(c, []).append(i)
    red.train()
    for _ in range(paso_total):
        elegidas = gen.choice(clases, size=min(96, len(clases)), replace=False)
        idx = []
        for c in elegidas:
            cand = por_clase[c]
            idx += list(gen.choice(cand, size=min(6, len(cand)), replace=False))
        idx = torch.tensor(idx, device=dispositivo)
        z = F.normalize(red(Xt[idx]), dim=-1)
        otro_mazo = (m[idx][:, None] != m[idx][None, :]).float()
        loss = supcon(z, y[idx], pesos=1.0 + 2.0 * otro_mazo)
        opt.zero_grad()
        loss.backward()
        opt.step()
        sched.step()
    red.eval()
    return red


def proyectar(red, X, dispositivo):
    import torch
    import torch.nn.functional as F

    with torch.no_grad():
        z = red(torch.tensor(X, device=dispositivo, dtype=torch.float32))
        return F.normalize(z, dim=-1).cpu().numpy()


def evaluar(Ztr, ctr, Zte, clases, T=None, Xte=None):
    """Puntajes por clase: vecino más cercano y prototipo; y fusión con texto si hay."""
    s = Zte @ Ztr.T
    vecino = np.stack([np.where(ctr == c, s, -1).max(1) for c in clases], 1)
    protos = np.stack([Ztr[ctr == c].mean(0) for c in clases])
    protos /= np.linalg.norm(protos, axis=1, keepdims=True)
    proto = Zte @ protos.T
    out = {"vecino": vecino, "prototipo": proto}
    if T is not None and Xte is not None:
        texto = softmax(Xte @ T.T, 100)
        out["proto+texto"] = np.log(softmax(proto, 20) + 1e-3) + 0.5 * np.log(texto + 1e-3)
    return out


def acierto(p, verdad, clases):
    top = np.array(clases)[np.argsort(-p, 1)[:, :3]]
    bien = top == verdad[:, None]
    return bien[:, 0], bien.any(1)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("ruta")
    p.add_argument("--epocas", type=int, default=30)
    p.add_argument("--final", action="store_true", help="mide además los mazos reservados")
    p.add_argument("--estricto", action="store_true", help="retira la familia del mazo medido")
    a = p.parse_args()
    import torch

    dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
    z = np.load(a.ruta)
    X, mazo, carta, copia = z["X"], z["mazo"], z["carta"], z["copia"]
    nombres = [str(n) for n in z["nombres"]]
    desarrollo = sorted(set(mazo) - RESERVADOS - SOLO_PRUEBA)
    print(f"{Path(a.ruta).stem}: {len(X)} vectores, desarrollo {desarrollo}")
    pruebas = [(m, False) for m in desarrollo]
    if a.final:
        pruebas += [(m, True) for m in sorted(RESERVADOS & set(mazo))]
    for titulo, solo_mayores in [("MAYORES", True), ("78 CARTAS", False)]:
        alcance = np.array([not (solo_mayores and es_menor(c)) for c in carta])
        clases = sorted({c for c, ok in zip(carta, alcance, strict=True) if ok})
        T = z["textos"][[nombres.index(c) for c in clases]] if nombres else None
        acum = {}
        print(f"\n {titulo}")
        red_final = None
        for m, reservado in pruebas:
            te = (mazo == m) & (copia == 0) & alcance
            if te.sum() < 5:
                continue
            if reservado:
                # Los reservados se miden con una sola red entrenada con TODO el desarrollo.
                if red_final is None:
                    tr_all = np.isin(mazo, desarrollo) & alcance
                    red_final = entrenar(
                        X[tr_all], carta[tr_all], mazo[tr_all], a.epocas, dispositivo
                    )
                red, tr = red_final, np.isin(mazo, desarrollo) & alcance
            else:
                fuera = list(retirados(m, a.estricto))
                tr = np.isin(mazo, desarrollo) & ~np.isin(mazo, fuera) & alcance
                red = entrenar(X[tr], carta[tr], mazo[tr], a.epocas, dispositivo)
            ref = tr & (copia == 0)
            pts = evaluar(
                proyectar(red, X[ref], dispositivo), carta[ref],
                proyectar(red, X[te], dispositivo), clases, T, X[te],
            )  # fmt: skip
            celdas = []
            grupo = "reservados" if reservado else "desarrollo"
            for metodo, sc in pts.items():
                a1, a3 = acierto(sc, carta[te], clases)
                celdas.append(f"{metodo} {a1.mean():4.0%}/{a3.mean():4.0%}")
                acum.setdefault((grupo, metodo), []).append((a1, a3))
            print(f"  {m:20s} n={te.sum():3d}  " + "  ".join(celdas), flush=True)
        for (grupo, metodo), lista in sorted(acum.items()):
            a1 = np.concatenate([x[0] for x in lista]).mean()
            a3 = np.concatenate([x[1] for x in lista]).mean()
            print(f"  TOTAL {grupo:10s} {metodo:12s} {a1:6.1%} / {a3:6.1%}")


if __name__ == "__main__":
    main()
