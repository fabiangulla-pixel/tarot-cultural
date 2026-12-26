# ArcanApp

> Antes llamada *Tarot Cultural*. El paquete interno (`com.tarotcultural`) y el
> nombre del repositorio se conservan por ahora.

App Android que identifica cartas del tarot con la cámara y devuelve una **ficha
histórico-cultural** (historia simbólica, tradición pictórica, ecos literarios,
contexto social) en lugar de significados adivinatorios. Si se escanean **dos o
más cartas** en una misma captura, genera además una **narración breve** que
conecta sus historias y tensiones culturales.

Fase 1: **solo arcanos mayores** (22 cartas), con identificadores canónicos
agnósticos de mazo (`the_fool`, `the_tower`, …) y alias multilingües
(ES/EN/FR/IT), listos para ampliar a otros tarots.

## Arquitectura

Capas `ui / domain / data` — Kotlin + Jetpack Compose, Room, CameraX,
Coroutines/Flow. Sin API externa: todo el núcleo funciona offline.

```
app/src/main/java/com/tarotcultural/
  domain/
    model/          MajorArcanaCard (catálogo canónico 22), MajorArcanaKnowledge,
                    RecognizedTarotCard, TarotNarrative, TranscriptSegment
    normalization/  ArcanaNameNormalizer (alias multilingües + fuzzy para OCR)
    recognition/    TarotRecognitionEngine (interfaz desacoplada)
    storytelling/   ThemeLexicon (ejes y oposiciones) + RuleBasedNarrativeEngine
    repository/     interfaces CardKnowledgeRepository / CorpusRepository
    usecase/        RecognizeCards, GetCardKnowledge, BuildReading, IngestTranscript
  data/
    local/          Room (fichas + segmentos de corpus)
    parser/         TranscriptSegmenter (txt/srt/json → segmentos con cartas y temas)
    recognition/    OcrTarotRecognitionEngine (ML Kit on-device)
    repository/     implementaciones + carga de semilla desde assets
  ui/
    scan/           escaneo (CameraX) y resultados con corrección manual
    carddetail/     ficha cultural por bloques expandibles
    narrative/      narración relacional para 2+ cartas
    corpus/         importar transcripciones y ver estado de indexación
corpus_pipeline/    pipeline Python LOCAL: video/audio → Whisper → segmentos JSON
```

### Decisiones técnicas clave

- **Reconocimiento MVP = OCR del rótulo impreso** (ML Kit on-device, sin red):
  multicarta gratis (cada línea trae bounding box), multilingüe vía el catálogo
  de alias, cero entrenamiento. La interfaz `TarotRecognitionEngine` permite
  sustituirlo por un clasificador TFLite/ONNX para mazos sin rótulo
  (Visconti y otros históricos) sin tocar dominio ni UI.
- **Confianza y fallback**: bajo 0.65 la UI marca la carta "a revisar"; siempre
  se puede corregir, quitar o añadir a mano (la corrección da confianza 1.0).
- **Narrativa por reglas, no LLM**: el motor solo usa temas del léxico
  controlado y `narrativeHooks` presentes en la base — estilo literario,
  cero invención histórica. Orden narrativo por número de arcano.
- **Conocimiento trazable**: cada ficha registra en `sourceSegments` de qué
  segmentos del corpus proviene cada aporte. La app arranca con una **semilla
  curada** (`assets/seed_knowledge.json`) que el corpus de clases va
  enriqueciendo/reemplazando.
- **DI manual** (`AppContainer`): el proyecto es pequeño; Hilt sería sobrecarga.

## Compilar y ejecutar

1. Abrir la carpeta en **Android Studio** (Ladybug o posterior). El IDE genera
   el wrapper de Gradle y descarga dependencias (AGP 8.5.2, Kotlin 2.0.21).
2. `Run ▶` sobre un dispositivo con cámara (minSdk 26).
3. Tests unitarios: `gradlew test` (o desde el IDE). Cubren: normalización de
   nombres, segmentación/asignación de transcripciones, recuperación de fichas,
   temas comunes, generación narrativa (2-3 cartas) y fallback de baja confianza.

> Esta máquina de desarrollo no tiene JDK/Android SDK: el código Kotlin quedó
> escrito y razonado pero **sin compilar**; la primera apertura en Android
> Studio puede pedir ajustes menores. `check.bat` corre lo verificable local
> (lint + tests Python) y añade los tests Kotlin cuando detecta JDK.

## Corpus de clases grabadas (el corazón del proyecto)

Los videos se procesan **en el PC, gratis y sin subir nada a ninguna API**:

```bash
cd corpus_pipeline
pip install -r requirements.txt          # faster-whisper (Whisper local)
python transcribir.py "D:/clases/*.mp4" -o salida/
python segmentar.py salida/*.transcripcion.json -o salida/
```

Luego, en la app: **Corpus → Importar transcripción** → elegir el
`.corpus.json`. La app segmenta/asigna, fusiona el contenido en las fichas por
sección (literaria/pictórica/histórica/social) y muestra el estado de
indexación (arcanos con material propio N/22). Detalle completo en
[docs/PIPELINE_CORPUS.md](docs/PIPELINE_CORPUS.md).

### Diapositivas y RAG de las clases

Con Python 3.12 y la GPU (todo local, costo $0):

```bash
python transcribir.py videos/*.mp4 -o corpus/transcripciones --modelo large-v3 --dispositivo cuda
python extraer_diapositivas.py videos/*.mp4 -o corpus/diapositivas   # 1 imagen por diapositiva
python describir_diapositivas.py corpus/diapositivas                 # visión local (Ollama qwen3.5:9b)
python indexar_rag.py --corpus corpus                                # SQLite FTS5 + e5-large
python consultar.py "¿qué se dijo de la Rueda de la Fortuna?" --responder
python cobertura.py -o corpus/cobertura.md                           # material por cada una de las 78
```

Cada fragmento hablado queda ligado a la diapositiva en pantalla, y las
respuestas citan clase y minuto (`[s2 1:15:41]`); las citas que no
corresponden a la evidencia se marcan con un aviso. El corpus de clases es
material privado del curso: vive fuera del repositorio y no se publica (ver
[docs/PLAN_RECONOCIMIENTO_78.md](docs/PLAN_RECONOCIMIENTO_78.md)).

## Pruebas en el PC (antes de empaquetar para Android)

`corpus_pipeline/` incluye un banco de pruebas que simula el corazón de la app
(mismas reglas; los `.kt` son la fuente de verdad):

```bash
cd corpus_pipeline
python demo_lectura.py "El Loco" "La Torre" "La Estrella"  # ficha + narrativa
python probar_ocr.py foto_de_tus_cartas.jpg                # valida reconocimiento
python probar_ocr.py --sintetica                           # autoprueba sin fotos
python -m unittest test_segmentar test_narrador            # 16 tests
```

`demo_lectura.py` lee la misma `seed_knowledge.json` de la app y muestra la
ficha y la narrativa exactas que generará el móvil. `probar_ocr.py` reproduce
la estrategia del motor de reconocimiento (OCR de rótulos + normalización
fuzzy + n-gramas para varias cartas por línea) con Tesseract, para calibrar
con fotos del mazo real. Hallazgo ya incorporado: varias cartas alineadas caen
en una sola línea de OCR → matching por n-gramas en ambos motores.

## Calidad

- `check.bat` — ruff (lint+formato) + tests del pipeline (+ `gradlew test` si hay JDK).
- Hook de pre-commit: `python scripts/install_hooks.py`.
- Deuda consciente: sin ktlint/detekt (requieren JDK local); wrapper de Gradle
  sin jar embebido (lo genera Android Studio).

## Próximos pasos

1. **Compilar en Android Studio** y correr los 6 grupos de tests Kotlin.
2. Transcribir las clases reales con el pipeline y medir cobertura (22/22).
3. Probar el OCR con el mazo físico del usuario; calibrar umbral 0.65.
4. Clasificador visual TFLite (22 clases) para mazos sin rótulo; la interfaz ya existe.
5. Detección de contorno (4-point transform) para multicarta robusto en mesas
   con fondo cargado — ver `magic_card_detector` como referencia.
6. Arcanos menores y mazos adicionales: ampliar catálogo + alias (el dominio no cambia).
7. Exportar lecturas/fichas (Markdown/PDF) para uso docente.
