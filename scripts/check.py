"""CI local de ArcanApp: lint + formato + tests Python, y tests + lint de Android.

Uso:
    python scripts/check.py            # todo (lo que corre check.bat)
    python scripts/check.py --rapido   # sin lint de Android (lo que corre el hook)

Está en Python y no en .bat para que el hook de pre-commit lo llame directo:
desde el sh de Git Bash, `cmd.exe /c check.bat` termina con éxito sin haber
ejecutado nada (MSYS convierte `/c` en una ruta). Un falso verde es peor que
no tener hook.

Gradle necesita un JDK 17 completo (con jlink), no un JRE. Si JAVA_HOME no
apunta a uno, se busca en las rutas habituales; si no hay, los pasos de
Android se saltan con un aviso y el resultado final lo dice.
"""

from __future__ import annotations

import argparse
import os
import subprocess
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
PIPELINE = RAIZ / "corpus_pipeline"


def paso(titulo: str, comando: list[str], cwd: Path = RAIZ, env: dict | None = None) -> bool:
    print(f"\n[..] {titulo}", flush=True)
    resultado = subprocess.run(comando, cwd=cwd, env=env)
    ok = resultado.returncode == 0
    print(f"[{'OK' if ok else 'FALLO'}] {titulo}", flush=True)
    return ok


def tiene_jlink(java_home: Path) -> bool:
    return any((java_home / "bin" / nombre).is_file() for nombre in ("jlink", "jlink.exe"))


def buscar_jdk() -> Path | None:
    """JAVA_HOME si es un JDK; si no, el JDK 17 más reciente en rutas conocidas."""
    actual = os.environ.get("JAVA_HOME")
    if actual and tiene_jlink(Path(actual)):
        return Path(actual)
    candidatos: list[Path] = []
    for base in (
        Path(os.environ.get("LOCALAPPDATA", "")) / "Programs",
        Path("C:/Program Files/Eclipse Adoptium"),
        Path("C:/Program Files/Java"),
        Path("C:/Program Files/Microsoft"),
        Path("/usr/lib/jvm"),
    ):
        if base.is_dir():
            candidatos += [p for p in base.glob("jdk-17*") if tiene_jlink(p)]
    return sorted(candidatos)[-1] if candidatos else None


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--rapido", action="store_true", help="omite el lint de Android")
    args = parser.parse_args()

    py = sys.executable
    resultados = [
        paso("ruff check", [py, "-m", "ruff", "check", "corpus_pipeline", "scripts"]),
        paso(
            "ruff format --check",
            [py, "-m", "ruff", "format", "--check", "corpus_pipeline", "scripts"],
        ),
        paso(
            "tests del pipeline (Python)",
            [py, "-m", "unittest", "discover", "-s", ".", "-p", "test_*.py"],
            cwd=PIPELINE,
        ),
    ]

    jdk = buscar_jdk()
    android_omitido = jdk is None
    if jdk is None:
        print("\n[AVISO] No hay JDK 17 (con jlink): se omiten tests y lint de Android.")
    else:
        env = dict(os.environ, JAVA_HOME=str(jdk))
        gradlew = RAIZ / ("gradlew.bat" if os.name == "nt" else "gradlew")
        tareas = ["testDebugUnitTest"] if args.rapido else ["testDebugUnitTest", "lintDebug"]
        resultados.append(
            paso(
                "Android: " + " + ".join(tareas),
                [str(gradlew), *tareas, "--quiet", "--console=plain"],
                env=env,
            )
        )

    if not all(resultados):
        print("\n[FALLO] Revisa la salida anterior.")
        return 1
    if android_omitido:
        print("\n[OK] Python verificado; Android SIN verificar (falta JDK 17).")
    else:
        print("\n[OK] Todas las verificaciones pasaron.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
