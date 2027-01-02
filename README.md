# ArcanApp

> Antes llamada *Tarot Cultural*. El paquete interno (`com.tarotcultural`) y el
> nombre del repositorio se conservan por ahora.

App Android que identifica cartas del tarot con la cámara y devuelve una **ficha
histórico-cultural** (historia simbólica, tradición pictórica, ecos literarios,
contexto social) en lugar de significados adivinatorios. Si se escanean **dos o
más cartas** en una misma captura, genera además una **narración breve** que
conecta sus historias y tensiones culturales.

**Versión 0.15.0:** las **78 cartas** (22 mayores + 56 menores) con ficha
propia, identificadores canónicos agnósticos de mazo (`the_fool`,
`queen_of_cups`, …) y lectura de rótulos en siete lenguas (español, inglés,
francés, italiano, alemán, portugués y catalán, más las grafías antiguas de
Marsella). Se puede escanear con la cámara o **elegir una foto** de la galería;
si el rótulo no se lee, la carta se elige a mano (palo → carta). La interfaz
está en español. APK instalable en
`G:\Mi unidad\ArcanApp - app Android\` (el de número más alto).

Novedades desde la 0.1.0:

- **Las tiradas** (0.15.0). Cuatro esquemas históricos explicados como formas de ordenar
  un relato, sin azar ni interpretación. `assets/tiradas.json` se genera con
  `corpus_pipeline/tiradas/construir.py`, que lleva el contenido y las fuentes.
- **Portada por palos** (0.14.0). Cuatro salas con el material de cada palo. Las
  texturas de `assets/portada/` se generan con `C:\dev\arcanapp_corpus\portada_palos\tex.py`
  y se recortan a 1200 × 500.
- **Comparar cartas** (0.13.0). Desde La red, abre una carta y elige otra.
  Consulta las rutas, sus fuentes y las escenas que comparten. La red muestra
  163 relaciones entre las cartas y los motivos de la lupa.
- **Egipto y el mazo Thoth** (0.12.0). El panteón, los ensayos y 28 fichas.
  El taller reúne 103 piezas y conserva los recortes de cartas antiguas.
- **La cábala y el tarot** (0.11.0). Árbol de la Vida, letras y correspondencias.

- **Lupa de museo** (0.10.0): cada símbolo lleva el color de su fuente (Waite,
  lo que se ve, otro mazo); cartela con autoría; recorrido guiado; título de
  cada carta numerada en el *Libro T* de la Golden Dawn (1912); comparación
  con el Sola Busca (menores) o el Marsella de Conver (mayores) con una
  cortina deslizable; y saltos entre cartas que comparten un motivo (el sol,
  el perro, el monograma de Pamela Colman Smith…). 415 símbolos, ninguna
  carta con menos de 4.
- **Símbolos con lupa** (0.9.0): en las 78 cartas del Rider-Waite-Smith, la
  carta se acerca al símbolo que se toca y una nube lo explica con la frase de
  Waite (1910) y su fuente. Glosas en `corpus_pipeline/simbolos/lupa/`,
  comprobadas por `construir_lupa.py`; títulos del Libro T en
  `simbolos/libro_t.json` (`extraer_libro_t.py`).
- **Modelo de visión** (0.8.0): reconoce la carta por la imagen, sin conexión,
  aunque no tenga rótulo legible.
- **La red** (0.3.0): grafo de conocimiento que relaciona cartas, ejes,
  símbolos, correspondencias esotéricas y obras, cada relación con su fuente,
  su tradición y su estado. Se consulta desde la ficha («Relaciones en la
  red»), desde el explorador (icono de red en la cámara) y en la lectura de
  varias cartas («Lo que la documentación une»). Diseño y cobertura:
  [`docs/GRAFO.md`](docs/GRAFO.md).
- **Según la academia** (0.2.0): notas narrativas para 27 cartas redactadas a
  partir del material privado del curso; solo viajan dentro del APK.
- Fichas con mitología, tradición esotérica y lecturas externas; animaciones.

Límites conocidos:

- El reconocimiento de varias cartas usa los rótulos. El modelo visual propone
  una carta por imagen. Para varias cartas sin rótulo, añade las restantes a mano.
- Probada en emulador (Android 17, foto y cámara virtual); falta probarla en un
  teléfono con cartas físicas.

## Arquitectura

Capas `ui / domain / data` — Kotlin + Jetpack Compose, Room, CameraX,
Coroutines/Flow. Sin API externa: todo el núcleo funciona offline.

```
app/src/main/java/com/tarotcultural/
  domain/
    model/          CanonicalArcana (22) + MinorArcana (56) = TarotCatalog, MajorArcanaKnowledge,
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

### Diseño visual

Dirección «gabinete de estampas»: papel y tinta, con los colores del estarcido
marsellés (bermellón, azul, ocre) como acento; el escáner queda en «cuarto
oscuro». Tema en `ui/theme/` (`Theme.kt`: tokens `Arcan.*` y tipografía;
`Ornaments.kt`: filetes, emblemas, símbolos de los palos). Los colores de texto
cumplen WCAG AA (bermellón A9301F: 5,8:1 sobre el papel).

La ficha abre con la carta real de un mazo histórico (`ui/iconography/PlateHero.kt`)
y una regla «El paso de los siglos» para cambiar de época; resultados y lectura
usan esa misma estampa (`CardPlate.kt`). Sin imagen empaquetada —por derechos o
porque falta— queda el emblema propio, que no reproduce ningún mazo. Los dibujos
del Rider-Waite se muestran con permiso. Si se genera la app sin ellos, en su
lugar van láminas esquemáticas propias de las 78 cartas: qué elementos trae cada
escena y dónde, sin copiar el dibujo (`SchematicPlate.kt`, `esquemas_rws.json`).

La ficha incluye una «Lectura junguiana» (`assets/jung.json`): la relectura
arquetípica que hicieron autores posjunguianos en el siglo XX, presentada como
capítulo de la historia cultural del tarot. Cada concepto remite a su obra de
Jung; la asignación carta → arquetipo se atribuye a quienes la hicieron.

Fuentes, todas con SIL Open Font License (`docs/licencias/`): Cormorant Garamond
(títulos), Source Serif 4 (texto) e IBM Plex Mono (cartelas y etiquetas).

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

Requisitos: **JDK 17** (no basta un JRE: AGP necesita `jlink`) y el Android
SDK con `platforms;android-36`. AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 (wrapper
incluido), minSdk 26, targetSdk 36.

```powershell
$env:JAVA_HOME = 'C:\ruta\a\jdk-17'
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
adb install -r app\build\outputs\apk\debug\app-x86_64-debug.apk
```

`local.properties` (no versionado) debe apuntar al SDK: `sdk.dir=C\:\\...\\Sdk`.

**Modelo de visión (opcional, 96 MB, fuera del repositorio).** Antes de compilar
la versión que reconoce por imagen:

```powershell
python scripts\instalar_modelo_vision.py   # copia y verifica la huella sha256
```

Sin el modelo la app compila igual y solo lee el rótulo impreso. Los APK salen
uno por arquitectura: `app-arm64-v8a-release.apk` es el de los teléfonos.

**Compras.** Apagadas por defecto. Con `-Pventas=si` usan Google Play; con `-Pventas=prueba`,
una tienda simulada (solo debug). Ver [`docs/COBROS.md`](docs/COBROS.md).

Tests Kotlin: normalización de nombres y rótulos OCR, catálogo de 78
cartas, segmentación de transcripciones, recuperación de fichas, temas comunes,
narrativa (artículos y enumeración en español) y fallback de baja confianza.

Notas de versión de dependencias que ya costaron un fallo:

- **CameraX ≥ 1.5**: la 1.3 cierra la app en Android 15+ y la 1.4 no abre la
  cámara en Android 16+ (perfil de rango dinámico 8192 desconocido). La 1.5
  exige AGP ≥ 8.6.
- `TarotApp` limita CameraX a la cámara trasera: sin eso, en equipos sin cámara
  frontal la inicialización falla.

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

- `check.bat` (o `python scripts/check.py`): ruff (lint + formato), tests del
  pipeline, tests Kotlin y lint de Android. Busca solo un JDK 17; sin él avisa
  que Android quedó **sin verificar**.
- Hook de pre-commit: `C:\venvs\arcanapp\Scripts\python.exe scripts/install_hooks.py`
  (corre `check.py --rapido`, sin lint de Android, para no alargar cada commit).
- CI remota: GitHub Actions corre `scripts/check.py` completo en cada push a master.
- Cambios por versión: `CHANGELOG.md`.
- `gradlew lintDebug` informa de nuevas versiones de dependencias.
- El APK de lanzamiento se firma si existe la configuración local de firma.

## Licencia

- **Código:** MIT ([LICENSE](LICENSE)).
- **Textos, fichas y descripciones de símbolos, nombre e ícono:** todos los derechos
  reservados ([LICENSE-CONTENIDOS.md](LICENSE-CONTENIDOS.md)).
- **Obras de dominio público y materiales de terceros:** conservan su condición o su
  propia licencia.

## Próximos pasos

1. Probar en un teléfono con el mazo físico; calibrar el umbral 0.65.
2. Revisión humana de las afirmaciones del grafo y de las 92 propuestas del
   corpus (ver «Límites y riesgos» en `docs/GRAFO.md`).
3. Motor visual (embeddings + conteo de símbolos para los menores numerados);
   plan en `docs/PLAN_RECONOCIMIENTO_78.md`.
4. Detección de contorno (4-point transform) para multicarta robusto en mesas
   con fondo cargado — ver `magic_card_detector` como referencia.
5. Verificar la versión de lanzamiento en un teléfono físico.
6. Exportar lecturas/fichas (Markdown/PDF) para uso docente.
