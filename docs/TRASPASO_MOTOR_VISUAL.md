# ArcanApp: traspaso para el motor visual

Fecha: 26 de diciembre de 2026. Repositorio: `fabiangulla-pixel/tarot-cultural`, rama `master`, revisado en el commit `5e0fbfa`.
Este documento es para continuar en VS Code con Claude Code. **Nada de lo descrito aquí está integrado ni subido al repositorio.**

## 1. Cómo empezar

1. Copie este archivo a `docs/TRASPASO_MOTOR_VISUAL.md`.
2. Cree `C:\dev\arcanapp_vision\` y ponga allí los dos archivos que recibió en el chat, `ArcanApp_base_cartas.sqlite` y `ArcanApp_catalogo_cartas.csv`, y la imagen de las tres cartas de Minchiate con el nombre `minchiate_3.jpg`. Esa carpeta queda fuera del repositorio, que es público.
3. Abra el repositorio en VS Code y pegue esto en Claude Code:

```text
Lee docs/TRASPASO_MOTOR_VISUAL.md completo, y después README.md y docs/PLAN_RECONOCIMIENTO_78.md.
Vamos a construir el motor visual de ArcanApp. Trátame de usted.
Empieza por la fase 0: comprueba el entorno, extrae los tres scripts de la sección 7 a
corpus_pipeline/vision/ y reproduce la tabla de la sección 4. Muéstrame los resultados
antes de pasar a la fase 1. No integres un modelo en la app mientras no cumpla los
criterios de la sección 6. No hagas push sin mi aprobación.
```

## 2. Qué se quiere

Decisiones de Gulla:

- La app debe **mirar la imagen** y reconocer el arcano por sus detalles pictóricos. El OCR del rótulo no basta.
- Debe servir con **cualquier mazo**, no solo con el Rider-Waite.
- El modelo corre **en el teléfono**. No usar IA en línea.
- Debe haber una **base de cartas** de muchos mazos, etiquetada e indizada. La meta expresada es «todos los mazos existentes».

Propuestas de Claude, aún sin confirmar:

- Cubrir las grandes familias históricas y permitir que el usuario fotografíe su propio mazo, porque reunir todos los mazos no es viable: son miles y muchos tienen derechos vigentes.
- Mostrar las tres opciones más probables cuando el modelo dude.
- Dejar el OCR como señal secundaria.

## 3. Estado actual de la app

- Versión 0.1.0: Kotlin, Jetpack Compose, Room y CameraX. Fichas para las 78 cartas. Probada en emulador, no en teléfono.
- `OcrTarotRecognitionEngine` es el único motor y solo lee texto. Por eso no vio las tres cartas de Minchiate, que no traen nombre impreso.

**Error pendiente.** `ArcanaNameNormalizer.normalizeFuzzy` convierte un número romano solo en arcano con confianza 0,70. El umbral de revisión es 0,65, así que la carta pasa sin aviso. La numeración cambia según el mazo: el X es la Rueda en Marsella y el Carro en Minchiate; VIII y XI se intercambian entre Marsella y Waite; Viéville usa otro orden. Un número solo debe quedar siempre «a revisar». Se encontró leyendo el código; falta escribir la prueba que lo reproduzca.

### Puntos de integración

Rutas bajo `app/src/main/java/com/tarotcultural/`:

| Archivo | Qué cambia |
|---|---|
| `domain/recognition/TarotRecognitionEngine.kt` | Interfaz `recognize(Bitmap): List<RecognizedTarotCard>`. Se puede conservar. |
| `data/recognition/` | Aquí va el nuevo motor visual y el que combine imagen y OCR. |
| `di/AppContainer.kt` | `recognitionEngine` crea hoy el motor OCR. |
| `domain/model/Models.kt` | `RecognizedTarotCard` no guarda alternativas; hay que añadirlas para mostrar tres opciones. |
| `ui/scan/RecognitionResultScreen.kt` | Mostrar las tres opciones. |
| `domain/normalization/ArcanaNameNormalizer.kt` | Corregir el número romano. |

## 4. Lo que se midió

Modelo: CLIP ViT-B/16 (`laion400m_e32`, de `open_clip`), sin entrenarlo con cartas. Se recortó el 11 % superior e inferior de cada imagen para quitar casi todo el rótulo y el número. En algunas cartas puede quedar un resto.

**Mazo nunca visto:** se retira un mazo completo, se usan los demás como referencia y se intenta reconocer el retirado.

| Método | Mayores, 1.ª | Mayores, 3 primeras | 78 cartas, 1.ª | 78 cartas, 3 primeras |
|---|---:|---:|---:|---:|
| Descripción en texto | 53,8 % | 75,4 % | 22,6 % | 41,3 % |
| Vecino más cercano | 55,4 % | 73,1 % | 30,6 % | 48,8 % |
| Clasificador lineal | 65,4 % | 80,0 % | 33,2 % | 54,3 % |
| **Fusión de texto y clasificador** | **67,7 %** | **87,7 %** | **35,6 %** | **59,7 %** |

Mayores: 130 cartas de 6 mazos. Las 78: 385 cartas de 5 mazos.

**Mayores por mazo, con la fusión (1.ª / 3 primeras):** Marsella 86/91, Viéville 68/86, Visconti-Sforza 55/85, Oswald Wirth 86/100, Rider-Waite 64/95, Soimoi 45/68.

**Efecto de añadir mazos, en mayores:**

| Mazos de referencia | 1 | 2 | 3 | 4 | 5 |
|---|---:|---:|---:|---:|---:|
| 1.ª opción | 57,9 % | 61,4 % | 63,8 % | 65,7 % | 67,5 % |
| 3 primeras | 79,3 % | 83,0 % | 85,4 % | 86,5 % | 87,7 % |

Aquí se promedia por mazo, no por carta; por eso el último valor difiere un poco de 67,7 %.

**Mazo que ya está en la base:** entre 83 % (Visconti) y 99,8 % (Soimoi). Las consultas eran las mismas imágenes con giro, cambios de luz, recorte y desenfoque. **No son fotos reales** y el resultado con cámara puede ser peor.

**Las tres cartas de Minchiate:** la fusión solo acertó el Loco. El Carro y el Caballo de Bastos no quedaron ni entre las tres primeras. La descripción en texto por sí sola sí acertó el Carro y el Loco. Las identificaciones correctas se hicieron a ojo; conviene confirmarlas con un catálogo, sobre todo la del Caballo.

**Exportación al teléfono (solo la parte de imagen):**

| Formato | Tamaño | Vecino más cercano, mayores |
|---|---:|---:|
| ONNX de 32 bits | 345 MB | 54,6 % |
| ONNX de 8 bits, dinámico | 89 MB | 45,4 % |

El de 32 bits da los mismos vectores que PyTorch. La compresión simple a 8 bits cuesta unos 9 puntos, así que hay que probar otras opciones. La velocidad en un teléfono no se ha medido.

### Qué se concluye

1. El modelo sin entrenar no alcanza para «cualquier mazo».
2. Añadir mazos ayuda, pero cada uno aporta menos. Hace falta también entrenar.
3. Los menores son el punto débil. Las cartas numeradas necesitan un detector de palo y cantidad.
4. La descripción en texto aporta justo en los mazos más distintos. Conviene conservarla.

## 5. La base de cartas

638 cartas de 9 mazos: **407 etiquetadas** y 231 pendientes.

| Mazo (`mazo_id`) | Cartas | Estado |
|---|---:|---|
| `marseille` (Lequart, París) | 78 | Etiquetado |
| `vieville` (c. 1650) | 78 | Etiquetado |
| `visconti-sforza` (c. 1450-1470) | 73 | Etiquetado; incompleto en la fuente |
| `oswald-wirth` (1889) | 22 | Etiquetado; solo mayores |
| `rider-waite` (1909) | 78 | Etiquetado |
| `soimoi` (2025) | 78 | Etiquetado; imágenes generadas con IA |
| `sola-busca` (c. 1491) | 78 | Pendiente |
| `etteilla` (c. 1880-1890) | 75 | Pendiente; numeración propia |
| `tarot-nouveau` (1898) | 78 | Pendiente; triunfos con escenas de género |

- Los `card_id` siguen el formato de la app: `the_fool`, `ace_of_cups`, `knight_of_wands`, `ten_of_pentacles`.
- Tabla `mazo`: `id`, `nombre`, `tradicion`, `licencia`.
- Tabla `carta`: `mazo_id`, `archivo`, `card_id`, `arcano`, `variante`, `estado`, `licencia`, `url_fuente`, `embedding`.
- `embedding`: 512 números `float32` normalizados, del modelo de la sección 4. **Si cambia el modelo o el recorte, hay que recalcularlos todos.**
- La base no contiene las imágenes. Se descargan de <https://github.com/mixvlad/TarotCards>.

**Trampas en las etiquetas**

- En el Marsella de esa fuente, los archivos `11` son caballeros y los `12` sotas, al revés que en los demás. El catálogo ya trae corregidas esas ocho cartas. **No deduzca etiquetas del nombre del archivo; use el CSV.**
- Ese Marsella trae a Juno y Júpiter en lugar de la Papisa y el Papa.
- Hay 11 variantes anotadas. Las 407 se revisaron en miniatura, no una por una; las cantidades de los menores no se contaron.

**Derechos**

- La fuente marca los mazos históricos como dominio público. Soimoi es CC BY 4.0 y exige crédito a Mike Koz.
- `docs/PLAN_RECONOCIMIENTO_78.md` advierte que los dibujos del Rider-Waite podrían seguir protegidos en Colombia hasta 2032. Consúltelo antes de publicar imágenes o de distribuir la app.
- Las diapositivas y grabaciones del curso son privadas: no entran al repositorio ni a la app.
- Confirme la licencia del modelo que elija antes de distribuirlo.

## 6. Plan de trabajo

### Fase 0. Reproducir

- [ ] Crear el entorno, extraer los scripts de la sección 7 y obtener cifras cercanas a las de la sección 4.
- [ ] Corregir el error del número romano, con su prueba.

### Fase 1. Ampliar la base

- [ ] Añadir la Minchiate completa desde Wikimedia Commons o una biblioteca, registrando fuente y licencia de cada imagen.
- [ ] Decidir cómo representar sus 97 cartas. Virtudes, elementos y signos del Zodiaco no caben en el catálogo de 78. No forzarlas a un arcano equivocado.
- [ ] Añadir otras familias: Noblet, Dodal, Conver, Besançon y otros Visconti.
- [ ] Revisar una por una las etiquetas y completar Sola Busca, Etteilla y Tarot Nouveau donde haya equivalencia real. Lo demás queda sin equivalencia.

### Fase 2. Conjunto de prueba real

- [ ] Fotografiar con el teléfono cartas físicas de varios mazos, con luces y ángulos distintos.
- [ ] Reservar dos mazos que nunca se usen para entrenar ni para ajustar umbrales.

### Fase 3. Mejorar el modelo

- [ ] Probar modelos más pequeños o mejores que CLIP B/16, por ejemplo DINOv2, SigLIP o MobileCLIP.
- [ ] Entrenar una capa sobre los vectores, con aprendizaje métrico entre mazos: la misma carta de dos mazos debe quedar cerca.
- [ ] Hacer aparte el detector de menores: palo, cantidad y figura.
- [ ] Fusionar imagen, descripción en texto y OCR, y calibrar la confianza.
- [ ] Medir siempre retirando mazos completos, nunca repartiendo cartas al azar.

### Fase 4. Llevarlo a Android

- [ ] Comparar compresión a 16 bits, 8 bits por canal y 8 bits con calibración.
- [ ] Detectar, separar y enderezar cada carta de la foto. El motor debe aceptar varias por imagen.
- [ ] Igualar exactamente el recorte y la normalización entre Python y Kotlin, y comprobarlo con un vector de referencia.
- [ ] Integrar el motor en `AppContainer` y mostrar las tres opciones.
- [ ] Añadir «Registrar mi mazo»: fotografiar las cartas una vez y guardar sus vectores en el teléfono.

### Criterios sugeridos para integrarlo

Son una propuesta; ajústelos antes de empezar.

- Mayores de un mazo nunca visto: al menos 85 % a la primera y 95 % entre tres.
- Las 78 de un mazo nunca visto: al menos 65 % a la primera y 85 % entre tres.
- Mazo registrado, con fotos reales: al menos 95 % a la primera.
- Las tres cartas de Minchiate entre las tres primeras opciones.
- Modelo de menos de 100 MB y respuesta en menos de 2 segundos en un teléfono de gama media.

## 7. Código de las pruebas

Requiere Python 3.12. Desde el repositorio, en PowerShell:

```powershell
py -3.12 -m venv C:\venvs\arcanapp_vision
C:\venvs\arcanapp_vision\Scripts\activate
pip install torch torchvision open_clip_torch scikit-learn pillow numpy onnx onnxruntime
cd C:\dev\arcanapp_vision
git clone --depth 1 https://github.com/mixvlad/TarotCards
curl.exe -L -o b16.pt https://github.com/mlfoundations/open_clip/releases/download/v0.2-weights/vit_b_16-laion400m_e32-55e67d44.pt
$v = "C:\ruta\al\repo\corpus_pipeline\vision"
python $v\embeber.py --catalogo ArcanApp_catalogo_cartas.csv --mazos TarotCards\tarot --pesos b16.pt --salida b16.npz --minchiate minchiate_3.jpg
python $v\evaluar.py b16.npz
python $v\exportar_onnx.py --pesos b16.pt --salida vision_b16.onnx
```

El archivo de pesos usa un formato antiguo que obliga a cargarlo con `weights_only=False`, que puede ejecutar código. Use solo el del enlace oficial. Con dos núcleos y sin GPU, el primer script tardó unos 9 minutos.

### `embeber.py`

```python
"""Calcula los vectores de cada carta del catálogo y de las descripciones en texto."""

import argparse
import csv
import random
from pathlib import Path

import numpy as np
import open_clip
import torch
from PIL import Image, ImageEnhance, ImageFilter

MEDIA = np.array([0.48145466, 0.4578275, 0.40821073], dtype="float32")
DESV = np.array([0.26862954, 0.26130258, 0.27577711], dtype="float32")
DISPOSITIVO = "cuda" if torch.cuda.is_available() else "cpu"

MAYORES = {
    "the_fool": "a fool, a ragged beggar or jester wandering with a stick and bundle",
    "the_magician": "a magician or juggler standing behind a table with tools",
    "the_high_priestess": "a seated female pope with a veil and a book",
    "the_empress": "a crowned empress on a throne with a shield and sceptre",
    "the_emperor": "a bearded emperor on a throne with sceptre and orb",
    "the_hierophant": "a pope with a triple crown blessing kneeling monks",
    "the_lovers": "a couple of lovers beneath cupid or an angel",
    "the_chariot": "a triumphal chariot pulled by two horses with a rider",
    "justice": "a woman holding a sword and a pair of scales",
    "the_hermit": "an old bearded hermit in a cloak with a lantern or hourglass",
    "wheel_of_fortune": "a wheel of fortune with figures rising and falling",
    "strength": "a person taming a lion or breaking a column",
    "the_hanged_man": "a man hanging upside down by one foot",
    "death": "a skeleton, death with a scythe or bow",
    "temperance": "a woman pouring liquid between two jugs",
    "the_devil": "a horned devil with bat wings",
    "the_tower": "a tower struck by lightning with falling people",
    "the_star": "a woman with a bright star",
    "the_moon": "the moon in the night sky",
    "the_sun": "a big radiant sun with a face and children",
    "judgement": "angels blowing trumpets and the dead rising from tombs",
    "the_world": "a dancing figure within a wreath, or a city within a globe",
}
PALOS = {
    "cups": "cups, chalices or goblets",
    "pentacles": "coins or gold discs",
    "swords": "swords",
    "wands": "wooden clubs, wands or batons",
}
CANTIDAD = {"ace": "an ace: one single"} | {
    n: n for n in "two three four five six seven eight nine ten".split()
}
FIGURA = {
    "page": "a standing young page holding",
    "knight": "a knight on horseback holding",
    "queen": "a queen on a throne holding",
    "king": "a king on a throne holding",
}


def descripciones():
    d = dict(MAYORES)
    for palo, objeto in PALOS.items():
        d |= {f"{r}_of_{palo}": f"{t} {objeto}" for r, t in CANTIDAD.items()}
        d |= {f"{r}_of_{palo}": f"{t} one of {objeto}" for r, t in FIGURA.items()}
    return d


def cargar_modelo(pesos, arquitectura="ViT-B-16"):
    modelo = open_clip.create_model(arquitectura, pretrained=None)
    # weights_only=False puede ejecutar código: usar solo los pesos oficiales de open_clip.
    estado = torch.load(pesos, map_location="cpu", weights_only=False)
    estado = estado.get("state_dict", estado)
    estado = {
        k.removeprefix("module."): v.float() if v.is_floating_point() else v
        for k, v in estado.items()
    }
    modelo.load_state_dict(estado)
    return modelo.eval()


def sin_rotulo(im):
    """Normaliza el tamaño y recorta las franjas de rótulo y número."""
    im = im.convert("RGB").resize((360, 620))
    w, h = im.size
    return im.crop((int(w * 0.06), int(h * 0.11), int(w * 0.94), int(h * 0.89)))


def alterar(im, r):
    """Imita defectos de una foto: recorte, giro, luz, color y desenfoque."""
    w, h = im.size
    caja = (
        r.uniform(0, 0.1) * w,
        r.uniform(0, 0.1) * h,
        w - r.uniform(0, 0.1) * w,
        h - r.uniform(0, 0.1) * h,
    )
    fondo = tuple(r.randrange(256) for _ in range(3))
    im = im.crop(tuple(map(int, caja))).rotate(r.uniform(-8, 8), Image.BICUBIC, fillcolor=fondo)
    im = ImageEnhance.Color(im).enhance(r.choice([0, 0.4, 0.8, 1, 1.3]))
    im = ImageEnhance.Brightness(im).enhance(r.uniform(0.6, 1.3))
    im = ImageEnhance.Contrast(im).enhance(r.uniform(0.7, 1.3))
    if r.random() < 0.3:
        im = im.filter(ImageFilter.GaussianBlur(r.uniform(0.5, 2.5)))
    return im


def tensor(im):
    x = np.asarray(im.resize((224, 224), Image.BICUBIC), dtype="float32") / 255
    return torch.from_numpy(((x - MEDIA) / DESV).transpose(2, 0, 1))


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--catalogo", required=True)
    p.add_argument("--mazos", required=True, help="carpeta TarotCards/tarot")
    p.add_argument("--pesos", required=True)
    p.add_argument("--salida", required=True)
    p.add_argument("--aumentos", type=int, default=8)
    p.add_argument("--minchiate", help="imagen con las tres cartas de prueba")
    a = p.parse_args()

    modelo = cargar_modelo(a.pesos).to(DISPOSITIVO)
    azar = random.Random(0)
    lote, vectores, mazo, carta, copia = [], [], [], [], []

    @torch.no_grad()
    def vaciar():
        if lote:
            v = modelo.encode_image(torch.stack(lote).to(DISPOSITIVO))
            vectores.append((v / v.norm(dim=-1, keepdim=True)).cpu().numpy())
            lote.clear()

    def agregar(im, m, c, k):
        lote.append(tensor(im))
        mazo.append(m)
        carta.append(c)
        copia.append(k)
        if len(lote) == 32:
            vaciar()

    with open(a.catalogo, encoding="utf-8-sig", newline="") as f:
        filas = [x for x in csv.DictReader(f) if x["card_id"]]
    for x in filas:
        im = sin_rotulo(Image.open(Path(a.mazos) / x["mazo"] / "720px" / x["archivo"]))
        for k in range(a.aumentos + 1):
            agregar(im if k == 0 else alterar(im, azar), x["mazo"], x["card_id"], k)

    if a.minchiate:
        im = Image.open(a.minchiate).convert("RGB")
        ex, ey = im.width / 1280, im.height / 700  # cajas medidas sobre 1280 x 700
        cajas = {"the_chariot": (66, 450), "the_fool": (479, 840), "knight_of_wands": (863, 1214)}
        for c, (x0, x1) in cajas.items():
            recorte = im.crop((int(x0 * ex), int(28 * ey), int(x1 * ex), int(675 * ey)))
            agregar(sin_rotulo(recorte), "minchiate_prueba", c, 0)
    vaciar()

    tokenizar = open_clip.get_tokenizer("ViT-B-16")
    d, textos = descripciones(), []
    nombres = sorted(d)
    plantillas = ["a tarot card showing ", "an old woodcut of ", "an illustration of "]
    with torch.no_grad():
        for n in nombres:
            t = modelo.encode_text(tokenizar([q + d[n] for q in plantillas]).to(DISPOSITIVO))
            t = (t / t.norm(dim=-1, keepdim=True)).mean(0)
            textos.append((t / t.norm()).cpu().numpy())

    np.savez(
        a.salida,
        X=np.concatenate(vectores),
        mazo=mazo,
        carta=carta,
        copia=copia,
        textos=np.stack(textos),
        nombres=nombres,
    )
    print(f"{len(filas)} cartas, {len(mazo)} vectores -> {a.salida}")


if __name__ == "__main__":
    main()
```

### `evaluar.py`

```python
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
```

### `exportar_onnx.py`

```python
"""Exporta la parte visual a ONNX y crea una versión comprimida a 8 bits."""

import argparse
from pathlib import Path

import numpy as np
import onnxruntime as ort
import torch
from onnxruntime.quantization import QuantType, quantize_dynamic

from embeber import cargar_modelo

p = argparse.ArgumentParser()
p.add_argument("--pesos", required=True)
p.add_argument("--salida", required=True)
a = p.parse_args()

visual = cargar_modelo(a.pesos).visual
x = torch.randn(1, 3, 224, 224)
torch.onnx.export(
    visual,
    x,
    a.salida,
    input_names=["imagen"],
    output_names=["embedding"],
    opset_version=17,
    dynamo=False,
)
chico = str(Path(a.salida).with_suffix(".int8.onnx"))
quantize_dynamic(
    a.salida, chico, weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gemm"]
)

with torch.no_grad():
    esperado = visual(x).numpy()[0]
for ruta in (a.salida, chico):
    v = ort.InferenceSession(ruta).run(None, {"imagen": x.numpy()})[0][0]
    cos = v @ esperado / np.linalg.norm(v) / np.linalg.norm(esperado)
    print(f"{ruta}: {Path(ruta).stat().st_size / 1e6:.0f} MB, similitud {cos:.4f}")
```

El vector que produce ONNX **no viene normalizado**: hay que dividirlo por su norma antes de comparar, también en Kotlin.

## 8. Reglas del proyecto

- Antes de cada commit, ejecutar `check.bat`. El CI de GitHub corre lo mismo.
- Registrar los cambios en `CHANGELOG.md`.
- No subir al repositorio imágenes de cartas, modelos, vectores ni material del curso. Hoy `.gitignore` no cubre `*.pt`, `*.onnx`, `*.npz` ni `*.sqlite`: añádalos.
- Conservar CameraX 1.5 o superior; las versiones anteriores fallan en Android reciente, según el README.
- Las fichas son histórico-culturales, no adivinatorias, y no se inventan fuentes.
