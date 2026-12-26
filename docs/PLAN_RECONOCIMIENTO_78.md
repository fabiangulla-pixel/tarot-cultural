# Plan: reconocer las 78 cartas de cualquier mazo

Meta de producto (25-dic-2026): escanear con el celular **cualquier carta de
cualquier tarot o diseño**, que ArcanApp identifique cuál es —mayor o menor— y
muestre su ficha histórico-cultural. El motor actual (OCR del rótulo, solo 22
mayores) no alcanza: muchos mazos no traen rótulo y los menores de tipo Marsella
son solo pips (copas, espadas… contadas, sin escena).

## Qué hay en GitHub (revisado 25-dic-2026)

**Ningún proyecto público reconoce cartas de mazos distintos.** Todos los
clasificadores de tarot se entrenaron con *un* mazo (casi siempre
Rider-Waite-Smith) y no generalizan. Lo aprovechable:

| Proyecto | Licencia | Qué tomamos |
|---|---|---|
| [cardcorpus/pokemon-card-scanner](https://github.com/cardcorpus/pokemon-card-scanner) | Apache-2.0 | Arquitectura de referencia: detector de cartas + embeddings + índice de referencias; varias cartas por foto; un mazo nuevo se agrega al índice sin reentrenar. |
| [tmikonen/magic_card_detector](https://github.com/tmikonen/magic_card_detector) | MIT | Segmentación de la carta en la foto y corrección de perspectiva (4 puntos). |
| [facebookresearch/dinov2](https://github.com/facebookresearch/dinov2) | Apache-2.0 | Columna vertebral de embeddings visuales, robusta a cambios de estilo. |
| [metabismuth/tarot-json](https://github.com/metabismuth/tarot-json) | MIT | 78 escaneos RWS + JSON (nombre, número, palo). Primera galería de referencia. |
| [Tarotoo-com/tarotoo-tarot-dataset](https://github.com/Tarotoo-com/tarotoo-tarot-dataset) | MIT | Esqueleto estructurado de las 78 (palo, rango, elemento). Sus significados son adivinatorios: no van a la ficha cultural. |
| [Botanisti/tarot-pwa](https://github.com/Botanisti/tarot-pwa) | sin licencia (solo lectura) | Lecciones: 1 escaneo por carta + aumento sintético agresivo basta para un mazo; la validación sintética sobreestima; el preprocesado de entrenamiento y de uso debe ser idéntico. |

Descartados: `ivanovsdesign/tarot_yolo`, `mpszkudlarek/tarot-card-recognition`,
`Wannakorn-Sangthongngam/fortune-teller`, `taturazova/tarot-lens` (un solo mazo,
sin licencia o sin código útil). `alsrnv/tarot-dataset` tiene textos en español
pero sin licencia: no copiar.

## Arquitectura propuesta: varias señales, una decisión

1. **Detectar y enderezar** la carta (contorno + perspectiva; patrón de
   magic_card_detector). Varias cartas por foto, como ya hace el OCR.
2. **Canal texto** (ya existe): OCR de nombre o número romano. Resuelve la
   mayoría de mazos comerciales con rótulo.
3. **Canal visual**: embedding de la carta enderezada contra una **galería de
   referencia** (N mazos × 78 cartas), voto por vecinos más cercanos. Agregar un
   mazo = agregar sus imágenes, sin reentrenar. Afinar el extractor con
   aprendizaje métrico entre mazos para que aprenda la *iconografía* (torre +
   rayo + caída) por encima del estilo.
4. **Canal estructural para menores**: clasificar el palo (copa, espada, oro,
   basto) y **contar los pips**, más detectar figura de corte. Generaliza entre
   mazos porque los menores se definen por estructura, no por dibujo.
5. **Respaldo sin referencias**: comparación imagen-texto (tipo CLIP) contra
   los `visualMotifs` de cada ficha, para mazos que nunca vimos.
6. **Persona en el circuito** (ya existe): bajo el umbral, la app muestra el
   top-3 para confirmar. Cada confirmación queda como referencia nueva:
   la app **aprende el mazo del usuario** (opción "enrolar mi mazo": fotografiar
   las 78 una vez).

Expectativa honesta: mazos con rótulo, y las familias RWS / Marsella / Visconti
y sus clones, con alta precisión. Mazos de autor muy idiosincráticos: top-3 +
enrolamiento.

## Galería de referencia (dominio público)

- **Rider-Waite-Smith** (1909): dominio público en EE. UU. y, como Pamela
  Colman Smith murió en 1951, también en la UE desde 2022. **En Colombia el plazo
  es vida + 80 años: sus dibujos quedarían libres desde el 1-ene-2032.** Verificar
  con un abogado antes de empaquetarlos en una app publicada desde Colombia.
  Fuente: metabismuth/tarot-json.
- **Marsella**: Noblet (~1650), Dodal (~1701), Conver (1760). Wikimedia Commons.
- **Visconti-Sforza** (s. XV): fotos de museo (Morgan Library, Beinecke,
  Accademia Carrara). Commons.
- **Sola Busca** (1491, primeros menores con escenas), **Oswald Wirth** (1889),
  **Etteilla**, **Minchiate**.
- Diapositivas del curso (`C:\dev\arcanapp_corpus\diapositivas`) muestran
  Visconti, Marsella, RWS, Thoth, Dalí y otros: sirven **solo como datos de
  prueba internos**. Mazos con derechos vigentes (Thoth, Dalí) no se empaquetan.

## Contenido para las 78 fichas

**Derechos de las clases.** La diapositiva "Grabaciones" de la sesión 1 dice:
"Todo el material académico proporcionado es de carácter privado. En
consecuencia, está prohibido replicarlo, compartirlo, grabarlo o comercializarlo
fuera del ámbito del curso". Por eso:

- El corpus (videos, transcripciones, diapositivas, `rag.sqlite`) vive solo en
  `C:\dev\arcanapp_corpus` y **nunca entra al repositorio** (que es público).
- Las clases sirven como **guía de estudio** para redactar fichas propias, no
  como texto que la app reproduzca. Publicar contenido de las clases en
  ArcanApp exige permiso escrito de la docente y de la universidad.
- Lo mismo vale para cursos gratuitos de terceros: que sean gratis de ver no
  autoriza a reutilizarlos. Además suelen ser adivinatorios (significados
  "al derecho / invertida"), no histórico-culturales.

**Cobertura medida (25-dic-2026, `corpus_pipeline/cobertura.py`):** las 22
mayores tienen material de sobra (de 12 a 94 fragmentos hablados cada una).
De los 56 menores, 2 tienen material suficiente, 24 escaso y 30 ninguno; la
sesión 8 los trata **por palo** (origen en las cartas numeradas italianas del
s. XV, palos y elementos). Ficha de menor = capa común del palo + capa propia de
la carta.

- Las clases (RAG en `corpus_pipeline/indexar_rag.py` y `consultar.py`) son la
  guía principal, con citas (`[s4 1:12:30]`) para trazar de dónde sale cada idea.
- Textos de dominio público, publicables y con cita: Waite, *The Pictorial Key
  to the Tarot* (1910, Project Gutenberg; Waite murió en 1942, libre también en
  Colombia), que **describe la imagen de cada una de las 78 cartas**: la mejor
  fuente para los menores; Papus, *Le Tarot des Bohémiens* (1889); Court de
  Gébelin, *Le Monde primitif* (1781), origen del mito del tarot egipcio, que la
  app trata como episodio de historia cultural, no como origen real (los
  triunfos más antiguos conservados son italianos, s. XV).
- Colecciones de museo con acceso abierto (Morgan, Beinecke, Brera) para
  fechas, atribuciones y procedencia de las barajas históricas.
- Thoth: Crowley murió en 1947 (libre en Colombia desde 2028) y Lady Frieda
  Harris, autora de las pinturas, en 1962: sus imágenes no se empaquetan.
- Regla dura que se mantiene: la ficha y la narrativa no inventan; cada
  afirmación lleva su fuente en `sourceSegments`.

## Primer paso: medir antes de construir

Experimento en PC, antes de tocar la app: galería RWS + Marsella + Visconti;
consultas = recortes de cartas de las diapositivas + fotos de celular del mazo
del usuario. Medir top-1 y top-3 de DINOv2, CLIP y MobileCLIP **entre mazos
distintos** (referencia de un mazo, consulta de otro). Ese número decide si el
canal visual basta o si hay que afinar.
