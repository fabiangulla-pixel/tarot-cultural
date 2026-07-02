"""Prototipo en Python del motor narrativo de la app.

Espejo de RuleBasedNarrativeEngine.kt (la app es la fuente de verdad):
mismas reglas, mismas plantillas. Sirve para PROBAR en el PC la narrativa
que generará la app, antes de empaquetar para Android.
"""

from arcanos import plegar
from lexico import DISPARADORES, NUMERO_POR_ARCANO, TEMAS_POR_ARCANO, legible, opuestos


def detectar_temas(texto: str) -> set[str]:
    plano = plegar(texto)
    return {tema for tema, palabras in DISPARADORES.items() if any(p in plano for p in palabras)}


def temas_de_ficha(ficha: dict) -> set[str]:
    texto = " ".join(
        ficha.get("symbolicKeywords", [])
        + ficha.get("narrativeHooks", [])
        + ficha.get("visualMotifs", [])
    )
    return set(TEMAS_POR_ARCANO.get(ficha["cardId"], [])) | detectar_temas(texto)


def temas_compartidos(temas_por_carta: dict[str, set[str]]) -> list[str]:
    conteo: dict[str, int] = {}
    for temas in temas_por_carta.values():
        for t in temas:
            conteo[t] = conteo.get(t, 0) + 1
    return sorted((t for t, n in conteo.items() if n >= 2), key=lambda t: -conteo[t])


def contrastes(temas_por_carta: dict[str, set[str]]) -> list[tuple[str, str]]:
    """Pares opuestos entre cartas, ordenados por peso en el grupo: la tensión
    que más cartas tocan es la central de la lectura (no un eje anecdótico)."""
    conteo: dict[str, int] = {}
    for temas in temas_por_carta.values():
        for t in temas:
            conteo[t] = conteo.get(t, 0) + 1
    entradas = list(temas_por_carta.items())
    vistos: list[tuple[str, str]] = []
    for i in range(len(entradas)):
        for j in range(i + 1, len(entradas)):
            for a in sorted(entradas[i][1]):
                for b in sorted(entradas[j][1]):
                    if opuestos(a, b) and (a, b) not in vistos and (b, a) not in vistos:
                        vistos.append((a, b))
    return sorted(vistos, key=lambda par: -(conteo.get(par[0], 0) + conteo.get(par[1], 0)))


def _gancho(ficha: dict) -> str | None:
    hooks = ficha.get("narrativeHooks", [])
    if not hooks:
        return None
    g = hooks[0].strip().rstrip(".") + "."
    return g[0].lower() + g[1:] if g else None


def construir_narrativa(fichas: list[dict]) -> dict:
    """Devuelve {titulo, resumen, narrativa, temas_conectivos} para 2+ cartas."""
    if len(fichas) < 2:
        raise ValueError("La narrativa relacional requiere al menos 2 cartas")

    orden = sorted(fichas, key=lambda f: NUMERO_POR_ARCANO.get(f["cardId"], 99))
    temas_por_carta = {f["cardId"]: temas_de_ficha(f) for f in orden}
    compartidos = temas_compartidos(temas_por_carta)
    tensiones = contrastes(temas_por_carta)
    nombres = [f["canonicalName"] for f in orden]

    if tensiones:
        a, b = tensiones[0]
        eje = f"entre {legible(a)} y {legible(b)}"
        resumen = (
            f"{', '.join(nombres)} componen una secuencia tensada "
            f"entre {legible(a)} y {legible(b)}."
        )
    elif compartidos:
        eje = f"bajo el signo de {legible(compartidos[0])}"
        resumen = f"{', '.join(nombres)} convergen en torno a {legible(compartidos[0])}."
    else:
        eje = "en diálogo"
        resumen = f"{', '.join(nombres)} se leen aquí como estaciones de un mismo recorrido."

    parrafos = []

    primera = orden[0]
    apertura = ", ".join(nombres)
    apertura += (
        " se encuentran en esta lectura como dos figuras de un mismo relato cultural. "
        if len(orden) == 2
        else (
            " componen una secuencia que la tradición de los triunfos"
            " permite leer como un recorrido. "
        )
    )
    apertura += f"{primera['canonicalName']} abre la escena"
    gancho = _gancho(primera)
    apertura += f": {gancho}" if gancho else "."
    parrafos.append(apertura)

    desarrollo = ""
    for ficha in orden[1:]:
        gancho = _gancho(ficha)
        desarrollo += f"{ficha['canonicalName']} responde"
        desarrollo += f": {gancho} " if gancho else ". "
    if tensiones:
        a, b = tensiones[0]
        desarrollo += (
            f"Entre ambas orillas se abre la tensión entre {legible(a)} y {legible(b)}, "
            "uno de los ejes que la tradición iconográfica del tarot ha vuelto a poner "
            "en escena una y otra vez."
        )
    if desarrollo.strip():
        parrafos.append(desarrollo.strip())

    if compartidos:
        legibles = ", ".join(legible(t) for t in compartidos[:3])
        parrafos.append(
            "Leídas juntas, estas cartas no predicen: conversan. Comparten "
            f"{legibles}, y en esa conversación el conjunto reorienta lo que cada "
            "imagen dice por separado hacia una historia común."
        )

    conectivos = list(compartidos)
    for a, b in tensiones:
        for t in (a, b):
            if t not in conectivos:
                conectivos.append(t)

    return {
        "titulo": f"{', '.join(nombres)}: {eje}",
        "resumen": resumen,
        "narrativa": "\n\n".join(parrafos[:3]),
        "temas_conectivos": [legible(t) for t in conectivos],
    }
