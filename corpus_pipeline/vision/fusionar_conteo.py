"""Suma al modelo afinado la verosimilitud del conteo de objetos del palo.

Bayes ingenuo sobre los cuatro conteos de una carta (uno por palo, de contar.py):
  número r del palo p:  P_propio[r](k_p) · Π_{q≠p} P_ajeno[número](k_q)
  figura del palo p:    P_propio[figura](k_p) · Π_{q≠p} P_ajeno[figura](k_q)
  arcano mayor:         Π_q P_ajeno[mayor](k_q)
Las distribuciones se estiman en las cartas de referencia (mazos de entrenamiento);
el umbral de similitud y el peso λ se eligen SOLO en validación; las fotos del
usuario se miden al final. Con λ = 0 debe reproducir el control de fusionar.py.
"""

import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
from fusionar import metricas  # noqa: E402

RAIZ = Path("C:/dev/arcanapp_vision/afinado")
PALOS = ["cups", "pentacles", "swords", "wands"]
NUMEROS = "ace two three four five six seven eight nine ten".split()
KMAX = 12
LAMBDAS = (0.0, 0.1, 0.25, 0.5, 1.0, 2.0)


def grupo(c):
    """('mayor', None) | ('figura', palo) | (rango 1-10, palo)."""
    if not c.endswith(tuple(f"_of_{p}" for p in PALOS)):
        return "mayor", None
    r, p = c.split("_of_")
    return (NUMEROS.index(r) + 1 if r in NUMEROS else "figura"), PALOS.index(p)


def distribuciones(K, cartas):
    """Histogramas suavizados (Laplace) de conteo propio y ajeno, en log."""
    propio, ajeno = {}, {}
    for c, k in zip(cartas, np.minimum(K, KMAX), strict=True):
        g, p = grupo(c)
        ga = "mayor" if g == "mayor" else ("figura" if g == "figura" else "numero")
        for q in range(len(PALOS)):
            if q == p:
                propio.setdefault(g, np.ones(KMAX + 1))[k[q]] += 1
            else:
                ajeno.setdefault(ga, np.ones(KMAX + 1))[k[q]] += 1
    norm = lambda h: np.log(h / h.sum())  # noqa: E731
    return {g: norm(h) for g, h in propio.items()}, {g: norm(h) for g, h in ajeno.items()}


def verosimilitud(K, clases, propio, ajeno):
    """(cartas, clases) log P(conteos | clase)."""
    K = np.minimum(K, KMAX)
    L = np.zeros((len(K), len(clases)))
    for j, c in enumerate(clases):
        g, p = grupo(c)
        ga = "mayor" if g == "mayor" else ("figura" if g == "figura" else "numero")
        for q in range(len(PALOS)):
            tabla = propio[g] if q == p else ajeno[ga]
            L[:, j] += tabla[K[:, q]]
    return L


def exactitud_conteo(K, cartas):
    """Fracción de números con conteo exacto y a ±1, usando el palo verdadero."""
    ok, cerca, n = 0, 0, 0
    for c, k in zip(cartas, K, strict=True):
        g, p = grupo(c)
        if isinstance(g, int):
            n += 1
            ok += k[p] == g
            cerca += abs(int(k[p]) - g) <= 1
    return ok / n, cerca / n, n


def main():
    fz = np.load(RAIZ / "fusion_fotos.npz")
    clases = [str(c) for c in fz["clases"]]
    ref = np.load(RAIZ / "conteos_referencia.npz")
    val = np.load(RAIZ / "conteos_validacion.npz")
    fot = np.load(RAIZ / "conteos_fotos.npz")
    assert (val["carta"] == fz["v_val"]).all(), "orden de validación distinto"
    assert (val["mazo"] == fz["mazo_val"]).all(), "mazos de validación distintos"
    assert (fot["carta"] == fz["v"]).all(), "orden de fotos distinto"
    umbrales = [float(u) for u in ref["umbrales"]]

    print("conteo exacto / ±1 en números, con el palo verdadero:")
    for u, um in enumerate(umbrales):
        filas = []
        for nombre, z in (("ref", ref), ("val", val), ("fotos", fot)):
            e, c, n = exactitud_conteo(z["K"][:, :, u], z["carta"])
            filas.append(f"{nombre} {e:5.1%}/{c:5.1%} (n={n})")
        print(f"  umbral {um}: " + "  ".join(filas))

    r0 = metricas(fz["P_val"], fz["v_val"], clases)
    print(f"\ncontrol λ=0 validación: {r0['mayores'][0]:.1%} / {r0['78'][0]:.1%}")

    elegido = (-1.0, None, None)
    print("validación (elige umbral y λ), primera opción mayores / 78 · entre tres 78:")
    for u, um in enumerate(umbrales):
        propio, ajeno = distribuciones(ref["K"][:, :, u], ref["carta"])
        L = verosimilitud(val["K"][:, :, u], clases, propio, ajeno)
        for lam in LAMBDAS:
            rv = metricas(fz["P_val"] + lam * L, fz["v_val"], clases)
            pt = rv["mayores"][0] + rv["78"][0]
            print(
                f"  umbral {um} λ={lam:<4} {rv['mayores'][0]:6.1%} / {rv['78'][0]:6.1%}"
                f" · {rv['78'][1]:6.1%}"
            )
            if pt > elegido[0] + 1e-9:
                elegido = (pt, u, lam)
    _, u, lam = elegido
    propio, ajeno = distribuciones(ref["K"][:, :, u], ref["carta"])
    Lf = verosimilitud(fot["K"][:, :, u], clases, propio, ajeno)
    for nombre, peso in (("sin conteo", 0.0), (f"umbral {umbrales[u]} λ={lam}", lam)):
        rf = metricas(fz["P"] + peso * Lf, fz["v"], clases)
        print(
            f"FOTOS {nombre}: mayores {rf['mayores'][0]:.1%}/{rf['mayores'][1]:.1%}"
            f"  78 {rf['78'][0]:.1%}/{rf['78'][1]:.1%}"
        )


if __name__ == "__main__":
    main()
