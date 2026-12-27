"""Mide los modelos sobre fotos reales de mazos que la base no tiene.

Las fotos (y sus recortes) son de mazos con derechos de autor: solo sirven para
medir. Nunca entran al repositorio, a la app ni a la base de entrenamiento.

La referencia es toda la base de desarrollo (sin los mazos reservados), con sus
copias alteradas. Cada recorte se prueba derecho y girado 180°: gana la
orientación con el puntaje más alto, como haría la app.

Uso:
    python medir_fotos.py C:/dev/arcanapp_vision/fotos_reales/etiquetas.csv \
        C:/dev/arcanapp_vision/vec_siglip2.npz --modelo siglip2
"""

import argparse
import csv
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from comparar import RESERVADOS, cargar, es_menor, puntajes  # noqa: E402
from preprocesado import preparar  # noqa: E402


def vectores_recortes(filas, carpeta, modelo):
    import torch
    from PIL import Image

    dispositivo = "cuda" if torch.cuda.is_available() else "cpu"
    imagen, _, tam, media, desv = cargar(modelo, dispositivo)
    salida = {0: [], 180: []}
    with torch.no_grad():
        for x in filas:
            im = Image.open(carpeta / x["archivo"]).convert("RGB").resize((360, 620), Image.BICUBIC)
            for giro in salida:
                v = im.rotate(giro) if giro else im
                t = torch.from_numpy(preparar(np.asarray(v), tam, media, desv))[None]
                e = imagen(t.to(dispositivo)).float()
                salida[giro].append((e / e.norm(dim=-1, keepdim=True)).cpu().numpy()[0])
    return {g: np.stack(v) for g, v in salida.items()}


def main():
    p = argparse.ArgumentParser()
    p.add_argument("etiquetas")
    p.add_argument("vectores")
    p.add_argument("--modelo", required=True)
    a = p.parse_args()
    ruta = Path(a.etiquetas)
    with open(ruta, encoding="utf-8") as f:
        filas = [x for x in csv.DictReader(f) if x["card_id"]]
    Q = vectores_recortes(filas, ruta.parent / "recortes", a.modelo)
    verdad = np.array([x["card_id"] for x in filas])
    mazo_q = np.array([x["mazo"] for x in filas])

    z = np.load(a.vectores)
    tr = ~np.isin(z["mazo"], list(RESERVADOS))
    X, carta = z["X"][tr], z["carta"][tr]
    nombres = [str(n) for n in z["nombres"]]
    print(f"{Path(a.vectores).stem}: referencia {tr.sum()} vectores, {len(filas)} recortes")

    for titulo, solo_mayores in [("MAYORES", True), ("78 CARTAS", False)]:
        clases = sorted(c for c in set(carta) if not (solo_mayores and es_menor(c)))
        alcance = np.array([not (solo_mayores and es_menor(c)) for c in verdad])
        en_ref = np.array([not (solo_mayores and es_menor(c)) for c in carta])
        T = z["textos"][[nombres.index(c) for c in clases]] if len(nombres) else None
        # Una sola matriz: referencia + consultas en las dos orientaciones.
        q0, q180 = Q[0][alcance], Q[180][alcance]
        Xall = np.concatenate([X[en_ref], q0, q180])
        call = np.concatenate([carta[en_ref], verdad[alcance], verdad[alcance]])
        n_ref = en_ref.sum()
        trm = np.zeros(len(Xall), bool)
        trm[:n_ref] = True
        res = {}
        for giro, desde in ((0, n_ref), (180, n_ref + len(q0))):
            te = np.zeros(len(Xall), bool)
            te[desde : desde + len(q0)] = True
            res[giro] = puntajes(Xall, call, trm, te, clases, T)
        print(f"\n {titulo}")
        for metodo in res[0]:
            p0, p180 = res[0][metodo], res[180][metodo]
            # Se queda con la orientación cuya mejor clase puntúa más.
            p = np.where((p0.max(1) >= p180.max(1))[:, None], p0, p180)
            top = np.array(clases)[np.argsort(-p, 1)[:, :3]]
            v = verdad[alcance]
            a1, a3 = top[:, 0] == v, (top == v[:, None]).any(1)
            celdas = [f"todos {a1.mean():5.1%}/{a3.mean():5.1%} (n={len(v)})"]
            for m in sorted(set(mazo_q)):
                s = mazo_q[alcance] == m
                celdas.append(f"{m} {a1[s].mean():5.1%}/{a3[s].mean():5.1%}")
            print(f"  {metodo:7s} " + "   ".join(celdas))


if __name__ == "__main__":
    main()
