"""Lista y descarga archivos de categorías de Wikimedia Commons con su licencia.

La verificación TLS se mantiene: truststore usa el almacén de Windows, donde
el antivirus instala su raíz. Nunca se desactiva la verificación.
"""

import json
import sys
import time
from pathlib import Path

import requests
import truststore

truststore.inject_into_ssl()

API = "https://commons.wikimedia.org/w/api.php"
SESION = requests.Session()
SESION.headers["User-Agent"] = "tarot-research-script/0.1"


def api(**params):
    params |= {"format": "json", "formatversion": 2}
    for intento in range(8):
        time.sleep(1.0)
        r = SESION.get(API, params=params, timeout=60)
        if r.status_code == 429:
            time.sleep(10 * (intento + 1))
            continue
        r.raise_for_status()
        return r.json()
    raise RuntimeError("Commons no responde")


def miembros(categoria, tipo="file"):
    """Títulos de los miembros de una categoría (file o subcat)."""
    out, cont = [], {}
    while True:
        d = api(
            action="query",
            list="categorymembers",
            cmtitle=categoria,
            cmtype=tipo,
            cmlimit=500,
            **cont,
        )
        out += [m["title"] for m in d["query"]["categorymembers"]]
        if "continue" not in d:
            return out
        cont = d["continue"]


def info(titulos, ancho=500):
    """URL de miniatura, licencia y autor de cada archivo."""
    res = {}
    for i in range(0, len(titulos), 40):
        d = api(
            action="query",
            titles="|".join(titulos[i : i + 40]),
            prop="imageinfo",
            iiprop="url|extmetadata|size",
            iiurlwidth=ancho,
        )
        for p in d["query"]["pages"]:
            ii = (p.get("imageinfo") or [{}])[0]
            meta = ii.get("extmetadata", {})
            res[p["title"]] = {
                "url": ii.get("thumburl") or ii.get("url"),
                "pagina": ii.get("descriptionurl"),
                "licencia": meta.get("LicenseShortName", {}).get("value", ""),
                "artista": meta.get("Artist", {}).get("value", "")[:200],
                "ancho": ii.get("width"),
                "alto": ii.get("height"),
            }
    return res


def descargar(url, destino):
    destino = Path(destino)
    if destino.exists() and destino.stat().st_size > 0:
        return
    for intento in range(10):
        # Más rápido que esto, upload.wikimedia.org bloquea la IP por 10 minutos.
        time.sleep(4)
        r = SESION.get(url, timeout=120)
        if r.status_code in (429, 503):
            espera = r.headers.get("Retry-After", "")
            time.sleep(int(espera) if espera.isdigit() else 20 * (intento + 1))
            continue
        r.raise_for_status()
        destino.parent.mkdir(parents=True, exist_ok=True)
        destino.write_bytes(r.content)
        return
    raise RuntimeError(f"no se pudo descargar {url}")


if __name__ == "__main__":
    for cat in sys.argv[1:]:
        f = miembros(cat)
        s = miembros(cat, "subcat")
        print(
            json.dumps(
                {"cat": cat, "archivos": len(f), "subcats": s, "ej": f[:6]}, ensure_ascii=False
            )
        )
