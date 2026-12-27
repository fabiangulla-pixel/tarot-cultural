# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

### Añadido
- Motor visual, fase 0: `corpus_pipeline/vision/` (`embeber.py`, `evaluar.py`,
  `exportar_onnx.py`) tomados de `docs/TRASPASO_MOTOR_VISUAL.md`. Datos, pesos y
  vectores viven fuera del repositorio, en `C:\dev\arcanapp_vision`.

### Corregido
- Un número romano solo («VIII», «X») ya no identifica una carta sin aviso:
  puntúa 0,5, bajo el umbral de revisión, porque la numeración cambia según el
  mazo. Se quitó el alias «XIII» de la Muerte por la misma razón (en el Grand
  Etteilla la Muerte es la 17).

### Cambiado
- `.gitignore` excluye `*.pt`, `*.pth`, `*.onnx`, `*.npz`, `*.sqlite` e imágenes
  bajo `corpus_pipeline/vision/`.

## [0.3.0] - 2026-12-26

### Añadido
- **La red**: grafo de conocimiento en memoria, sin servidor ni tablas nuevas
  (la base de datos no cambia). Nodos tipados con identificador estable
  (carta, eje, símbolo, letra hebrea, sendero, séfira, astro, signo, elemento,
  palo, decanato, obra, autor, mazo, tradición) y afirmaciones con tradición,
  evidencia (obra + localizador, o «sin localizador»), estado editorial,
  origen (fuente, curaduría, inferencia) y versión. Los desacuerdos se
  conservan: el Loco lleva Álef según la Golden Dawn y Shin según Lévi.
  - `corpus_pipeline/grafo/construir.py` genera `graph_seed.json` desde las
    tablas verificadas (442 afirmaciones; las 78 cartas cubiertas) y lo valida;
    `grafo/proponer.py` propone relaciones desde los fragmentos del curso sin
    publicarlas (fuera del repo); `grafo/curaduria.json` recoge lo revisado.
  - En la app: «Relaciones en la red» en cada ficha (filtros por tradición y
    semilla, hoja de evidencia con fuente y enlace), explorador con búsqueda,
    tipos, grado (con su advertencia) y diagrama de la red inmediata que se lee
    por formas y trazos, no solo por color; y «Lo que la documentación une» en
    la lectura: caminos cortos justificados paso a paso, primero los de una
    sola tradición, los mezclados marcados, la bibliografía sin hacer de puente.
  - Por defecto solo se muestra lo revisado con fuente verificable; la semilla
    del catálogo (ejes y símbolos sin cita) va aparte y rotulada.
  - Diseño, esquema, comandos, cobertura y límites en `docs/GRAFO.md`.

## [0.2.0] - 2026-12-26

### Añadido
- «Según la academia» con contenido: notas narrativas, en voz de clase de
  literatura, para 27 cartas (los 22 mayores y 5 menores). Se redactan a partir
  del material privado del curso, con autorización de la docente, y por eso no
  se versionan: `python -m fuentes.cargar_academia` las valida (sin teléfonos,
  correos, citas de minuto ni voseo) y genera `seed_academia.json`, que está en
  `.gitignore` y solo viaja dentro del APK. Sin ese archivo la app funciona
  igual, sin la sección.
- Reconocimiento multilingüe: alemán, portugués y catalán además de español,
  inglés, francés e italiano, en mayores y menores («Der Narr», «O Enforcado»,
  «König der Kelche», «Vuit d'Espases»); nombres del Thoth («Adjustment»,
  «The Aeon», «The Universe»); grafías antiguas de Marsella con V por U e I por
  J («LE BATELEVR», «LE IUGEMENT») y rótulos con el artículo pegado
  («LAMOVREVX»). La interfaz sigue en español.
- Movimiento: transiciones suaves entre pantallas, la carta se voltea al abrir
  su ficha, las secciones aparecen en cascada, las cartas de una lectura se
  reparten una tras otra y las esquinas del marco de la cámara «respiran».
  Todo se desactiva si el sistema tiene «Quitar animaciones».

### Cambiado
- Rediseño visual completo: tema oscuro propio (tinta, oro viejo, pergamino),
  títulos en Cormorant Garamond (SIL OFL, licencia en `docs/licencias/`),
  cámara a pantalla completa con marco de carta y obturador redondo, ficha
  como página de catálogo, selector de cartas en hoja inferior con pestañas
  por palo y emblemas propios (número romano o símbolo del palo + rango).

### Añadido
- Fichas enriquecidas (las 78): secciones «Mitología», «Tradición esotérica»
  (letras hebreas de Lévi y de la Golden Dawn, senderos del Árbol de la Vida,
  séfiras y decanatos del «Libro T», contadas como historia, no como
  adivinación) y «Para saber más» con fuentes primarias, estudios y enlaces
  verificados (`python -m fuentes.verificar_enlaces`). Contenido generado desde
  tablas en `corpus_pipeline/fuentes/capa_esoterica.py`.
- Sección «Según la academia» (vacía hasta cargar el material del curso).
- Base de datos v2 con migración: una versión nueva repone la semilla y vuelve
  a fusionar el corpus importado, sin perder nada.
- CI local en `scripts/check.py` (ruff, tests Python, tests y lint de Android);
  `check.bat` lo envuelve y encuentra solo un JDK 17.
- CI remota en GitHub Actions (`.github/workflows/ci.yml`).
- CHANGELOG.

### Corregido
- El hook de pre-commit daba falso verde: `cmd.exe /c check.bat` desde Git Bash
  no ejecutaba nada. Ahora llama a Python directamente y el instalador hace una
  prueba negativa antes de instalarlo.
- `check.bat` no encontraba `gradlew.bat` y usaba un JRE sin `jlink`.

## [0.1.0] - 2026-12-26

Primera versión funcional, compilada y probada en emulador (Android 17).

### Añadido
- Las 78 cartas: 56 arcanos menores con ficha propia, generada desde Waite
  (1911, dominio público) por `corpus_pipeline/fuentes/generar_menores.py`.
- «Elegir foto» de la galería además de la cámara.
- Selector manual en dos niveles (grupo → carta) para corregir o añadir cartas.
- Lectura OCR de rótulos sin el «of» diminuto del mazo Waite-Smith
  («QUEEN CUPS»), solo para OCR y no para menciones en transcripciones.
- Ícono adaptativo.

### Corregido
- La cámara cerraba la app (CameraX 1.3) o no abría (1.4) en Android 15+:
  CameraX 1.5.3 (requiere AGP 8.7.3) y limitación a la cámara trasera.
- «Volver a escanear» regresaba solo a los resultados.
- El contenido quedaba bajo la barra de estado (edge-to-edge de Android 15).
- Narrativa: artículos y enumeración en español («La Torre y la Reina de Copas»).
- Palabras clave sin tilde en las fichas.

### Cambiado
- La ficha ya no muestra la sección «Fuentes» (clase, minuto) al usuario final.

## Anteriores

Historial previo en `git log` (scaffolding, app inicial con 22 mayores, banco
de pruebas en PC, renombre a ArcanApp y pipeline de clases).
