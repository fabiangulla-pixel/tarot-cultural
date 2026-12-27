"""Retira un mazo completo, usa los demás como referencia y mide el acierto."""

import sys

import numpy as np
from sklearn.linear_model import LogisticRegression

PRUEBA = "minchiate_prueba"


def softmax(s, t):
    e = np.exp((s - s.max(1, keepdims=True)) * t)
    return e / e.sum(1, keepdims=True)


def es_menor(c):
    return c.endswith(("_of_cups", "_of_pentacles", "_of_swords", "_of_wands"))


def main(ruta):
    z = np.load(ruta)
    X, mazo, carta, copia = z["X"], z["mazo"], z["carta"], z["copia"]
    nombres, textos = [str(n) for n in z["nombres"]], z["textos"]
    menor = np.array([es_menor(c) for c in carta])

    for titulo, alcance, solo_mayores in [
        ("MAYORES", ~menor, True),
        ("78 CARTAS", np.ones(len(carta), bool), False),
    ]:
        clases = [n for n in nombres if not (solo_mayores and es_menor(n))]
        ct = np.array(clases)
        T = textos[[nombres.index(c) for c in clases]]
        suma, total = np.zeros((4, 2)), 0
        print(f"\n{titulo}   (1.ª opción / 3 primeras)")
        for m in sorted(set(mazo)):
            if m == "oswald-wirth" and not solo_mayores:
                continue  # solo tiene mayores: inflaría el promedio de las 78
            te = (mazo == m) & (copia == 0) & alcance
            tr = (mazo != m) & (mazo != PRUEBA) & alcance
            if not te.any():
                continue
            texto = softmax(X[te] @ T.T, 100)
            s = X[te] @ X[tr].T
            vecino = np.stack([np.where(carta[tr] == c, s, -1).max(1) for c in clases], 1)
            lr = LogisticRegression(C=30, max_iter=300).fit(X[tr], carta[tr])
            clasif = np.zeros((te.sum(), len(clases)))
            clasif[:, [clases.index(c) for c in lr.classes_]] = lr.predict_proba(X[te])
            fusion = 0.5 * np.log(texto + 1e-3) + np.log(clasif + 1e-3)
            linea = []
            for i, p in enumerate([texto, vecino, clasif, fusion]):
                top = ct[np.argsort(-p, 1)[:, :3]]
                bien = top == carta[te][:, None]
                r = np.array([bien[:, 0].mean(), bien.any(1).mean()])
                linea.append(f"{r[0]:4.0%}/{r[1]:4.0%}")
                if m != PRUEBA:
                    suma[i] += r * te.sum()
            total += te.sum() if m != PRUEBA else 0
            print(
                f"  {m:17s} n={te.sum():2d}  texto {linea[0]}  vecino {linea[1]}"
                f"  clasif {linea[2]}  fusión {linea[3]}"
            )
            if m == PRUEBA:
                for c, t in zip(carta[te], top, strict=True):
                    print(f"      {c}: {', '.join(t)}")
        for n, r in zip(["texto", "vecino", "clasif", "fusión"], suma / total, strict=True):
            print(f"  TOTAL {n:7s} {r[0]:.1%} / {r[1]:.1%}")

    if not (copia > 0).any():
        return
    print("\nMAZO YA EN LA BASE (imágenes alteradas, no fotos reales)")
    ref = (copia == 0) & (mazo != PRUEBA)
    for m in sorted(set(mazo) - {PRUEBA}):
        te = (mazo == m) & (copia > 0)
        cerca = carta[ref][(X[te] @ X[ref].T).argmax(1)]
        print(f"  {m:17s} {np.mean(cerca == carta[te]):.1%}")


if __name__ == "__main__":
    main(sys.argv[1])
