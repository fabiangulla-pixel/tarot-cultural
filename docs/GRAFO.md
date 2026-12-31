# Grafo de conocimiento

ArcanApp relaciona cartas, ejes temáticos, símbolos, correspondencias esotéricas,
obras y autores en un grafo pequeño que vive en el teléfono. Cada relación es una
**afirmación** con su tradición, su evidencia, su estado editorial y su origen.
La app distingue tres cosas: lo que una obra afirma, lo que estableció la curaduría
del proyecto y lo que el grafo infiere al recorrer caminos.

## Vía completa

```
fuente (tablas de capa_esoterica.py, con su obra)      fragmentos del curso (rag.sqlite, privado)
        │                                                      │
        ▼                                                      ▼
grafo/construir.py ── valida ──► graph_seed.json        grafo/proponer.py ──► propuestas.json
        ▲                         (asset, en el repo)          (fuera del repo, status «propuesta»)
        │                                                      │
grafo/curaduria.json ◄──── revisión humana ────────────────────┘
(solo entra lo «revisada»)
                                   │
                                   ▼
          GraphLoader (app) = asset + semilla del catálogo (ejes, oposiciones, símbolos)
                                   │
                                   ▼
          KnowledgeGraph: relationsOf · degree · search · shortestPaths · sharedNeighbors
                                   │
               ┌───────────────────┼─────────────────────────┐
               ▼                   ▼                         ▼
   Ficha: «Relaciones en la red»   La red (explorador)   Lectura: «Lo que la documentación une»
```

## Decisión de almacenamiento

El grafo está **en memoria**, armado una vez desde el asset y el catálogo; no hay
servidor, motor de grafos ni tablas nuevas en Room. Los motivos:

- es pequeño (515 nodos, 1533 afirmaciones contando la semilla) y se carga en
  milisegundos, fuera del hilo principal;
- es de solo lectura y no contiene datos del usuario, así que no hay nada que migrar:
  la base de datos (v2) queda intacta;
- reconstruirlo en cada arranque desde el asset es idempotente por construcción;
- funciona sin red.

Si un día el usuario puede anotar o proponer relaciones desde la app, eso sí debería
ir a Room, en tablas propias y con su migración.

## Esquema (versión 1)

`app/src/main/assets/graph_seed.json`:

```json
{
  "schemaVersion": 1,
  "nodes": [
    {"id": "letter:pe", "type": "letter", "label": "Pe"},
    {"id": "work:regardie", "type": "work", "label": "Israel Regardie, The Golden Dawn",
     "citation": "Israel Regardie, The Golden Dawn (1937-1940): …", "url": null,
     "rights": "derechos_vigentes"}
  ],
  "assertions": [
    {"id": "golden_dawn:letra_hebrea:card:the_tower->letter:pe",
     "type": "letra_hebrea", "from": "card:the_tower", "to": "letter:pe",
     "directed": true, "tradition": "golden_dawn", "deck": null,
     "evidence": [{"work": "work:regardie", "locator": "«Libro T»"}],
     "status": "revisada", "origin": "fuente", "version": 1}
  ]
}
```

- **Identificadores estables y tipados** (`tipo:slug`): `card`, `concept`, `symbol`,
  `tradition`, `deck`, `author`, `work`, `fragment`, `letter`, `path`, `sefira`,
  `planet`, `sign`, `element`, `suit`, `decan`, `pillar`, `archetype`.
- **Carta abstracta ≠ su dibujo en un mazo.** `card:the_tower` es la carta. Los
  mazos son nodos `deck:` y una afirmación puede limitarse a un mazo con `deck`.
- **Nodos de carta.** No van en el archivo: la app los crea desde su catálogo, que
  es la única fuente de nombres.
- **Desacuerdos.** Dos afirmaciones distintas sobre los mismos nodos conviven. Por
  ejemplo, el Loco lleva Álef según la Golden Dawn y Shin según Lévi; no se fusionan.
- **Evidencia vacía** significa «sin fuente citada», nunca se rellena con
  suposiciones.
- **Localizador.** `locator: null` significa «sin localizador»: la página, el
  capítulo o la marca de tiempo no están registrados.
- **Estados:** `propuesta`, `revisada` y `rechazada`. Solo lo `revisada` se publica.
- **Orígenes:**
  - `fuente`: lo formula la obra citada.
  - `curaduria`: lo decidió el equipo editorial.
  - `inferencia`: lo dedujeron los datos.
- **Derechos de cada obra:** `dominio_publico`, `derechos_vigentes`, `enciclopedia`,
  `imagen` (se ve en la lámina), `obra_de_creacion` (novela, disco, película…) o `privado`. El validador rechaza publicar una afirmación que cite material
  `privado`.

Los tipos de relación y sus frases en ambos sentidos están en
`domain/graph/GraphModel.kt` (`RelationType`), y su forma esperada en
`corpus_pipeline/grafo/modelo.py` (`TIPOS_RELACION`).

## Qué se publica

- **Por defecto, la app muestra solo afirmaciones revisadas con evidencia
  verificable.** «Verificable» quiere decir que cita al menos una obra identificada
  y ninguna es privada.
- **La semilla del catálogo va aparte.** Son 401 relaciones carta → eje temático,
  oposiciones entre ejes y símbolos, curadas por el proyecto sin cita por relación.
  - Solo aparece si se activa «Incluir semilla sin cita».
  - Siempre se rotula «sin cita».
  - En el explorador se dibuja con trazo discontinuo.
- **Las inferencias se presentan como inferencias.** Un camino entre dos cartas se
  muestra como «camino en la red, inferido», nunca como interpretación. Si mezcla
  tradiciones, la app lo advierte.

- **Los arquetipos van sin cita.** Jung no escribió sobre cada carta: es una lectura
  posterior y solo aparece con «Incluir semilla sin cita».
- **Las cartas afines son una deducción** (`KnowledgeGraph.kindred`). Dos cartas se
  acercan si comparten vecinos dentro de la misma tradición; el decanato aporta su
  planeta y su signo, y el sendero, sus dos séfiras. Cada vecino pesa menos cuantas más
  cartas lo comparten. Obras, palos y mazos no cuentan. La app dice qué comparten.

## Comandos

Todos se ejecutan desde `corpus_pipeline`.

```bash
python -m grafo.construir                    # tablas + curaduria.json -> graph_seed.json (valida)
python -m grafo.proponer [rag.sqlite] [out]  # fragmentos -> propuestas (no publica)
python -m unittest test_grafo                # integridad, idempotencia, desacuerdos, privacidad
```

**Para añadir una relación a mano:**
1. Escríbela en `grafo/curaduria.json` con `status: "revisada"` y la obra que la
   respalda. Si hace falta, añade el nodo de esa obra.
2. Ejecuta `python -m grafo.construir`.

El validador rechaza:
- extremos inexistentes o de un tipo equivocado;
- identificadores repetidos;
- origen `fuente` sin evidencia;
- cualquier cita a material privado.

**Para revisar propuestas del corpus:**
1. Abre `propuestas.json`; por defecto está en `C:/dev/arcanapp_corpus/grafo/`.
2. Lee los fragmentos citados. El localizador es la marca de tiempo de la clase.
3. Si la relación se sostiene, cópiala a `curaduria.json` como `revisada`, con una
   **fuente pública** que la respalde. El fragmento de clase no puede publicarse.

## Consultas de ejemplo (Kotlin)

```kotlin
val g = container.knowledgeGraph
g.relationsOf("card:the_tower")                                  // con fuente
g.relationsOf("card:the_tower", GraphFilter.WITH_SEED)           // + semilla
g.relationsOf("card:the_fool", GraphFilter(traditions = setOf("levi")))
g.degree("planet:marte")                                         // depende de los filtros
g.shortestPaths("card:death", "card:the_star", maxDepth = 4, limit = 3)
Connections.forReading(g, listOf("the_tower", "the_emperor"))
```

Las cartas no pueden ser nodos intermedios de un camino. En las lecturas, las obras,
los autores y los mazos tampoco sirven de puente: «ambas se estudian en Waite» no une
nada, porque Waite trata todas las cartas. Los caminos de una sola tradición salen
primero.

**Dioses de Egipto.** Los nodos `deity:*` salen de `corpus_pipeline/egipto/`. Un dios se
une a una carta (`evoca_dios`) solo si un autor lo escribió, y la relación lleva su
tradición: `gebelin`, `mellet`, `levi`, `papus`, `falconnier`, `waite` o `crowley`. Es
historia de lo que se dijo, no una prueba de que el tarot venga de Egipto. El parentesco
entre dioses (`hijo_divino`, `pareja_divina`, `fusion_divina`, `forma_de`, `enemigo_de`)
y sus astros (`astro_divino`) citan sobre todo a Budge.

## Cobertura real (30-dic-2026)

| | |
|---|---|
| Nodos | 515 (78 cartas, 43 ejes, 93 símbolos de la semilla, 301 del asset) |
| Afirmaciones del asset | 1132 (988 con evidencia y 144 asociaciones con arquetipos sin cita) |
| Con evidencia, por origen | 913 de `fuente`, 75 de `curaduria` |
| Con localizador | 641 de 988 |
| Semilla sin cita | 401 |
| Cartas con al menos una relación documentada | 78 de 78 (22 mayores y 56 menores) |
| Propuestas del corpus sin publicar | 92 pares de cartas comentadas juntas |

**Comparación.** La red permite elegir otra carta desde cualquier carta.
Agrupa rutas por nodos intermedios y muestra las atribuciones alternativas en cada
paso. Las obras creativas aparecen aparte, con el papel de cada carta. Entre los
3003 pares, 2277 tienen una relación directa o una ruta de hasta cuatro pasos.
Al incluir las obras comunes, 2368 pares tienen al menos un vínculo con fuente.

- **La Torre y el Emperador.** Hay un camino Golden Dawn de 4 pasos: la Torre → Marte
  → «Marte en Aries» → Aries → el Emperador. Además, según la semilla, comparten «el
  orden».
- **Cuatro de Oros y el Papa.** Hay un camino Golden Dawn por la séfira Jésed y el
  sendero 16. Hay otro, del sistema de Lévi, por la letra He.
- **El Loco y el Juicio.** Crowley los relaciona con Horus. La ruta por Shin
  combina la atribución de Lévi al Loco y la de la Golden Dawn al Juicio.

## Límites y riesgos

- **Estado «revisada» sin revisión humana.** Las afirmaciones del asset se marcan así
  porque traducen tablas que ya se publican en las fichas y que tienen sus pruebas.
  Pero ninguna persona las ha revisado una por una en este formato. Conviene decidir
  quién revisa y, si hace falta, bajar el estado a `propuesta` hasta entonces.
- **Localizadores desiguales.** Las letras de Lévi llevan la página; parte de la Golden
  Dawn sigue citando «Libro T», que es una sección. No se inventan páginas.
- **Mazos con poca representación.** No hay afirmaciones del tipo «la carta X aparece
  así en el mazo Y». Por ejemplo, no existe la Torre del Visconti-Sforza. Se dejó
  fuera para no afirmar lo que no se ha comprobado.
- **La red no cubre todo.** Está cerca de cubrir las correspondencias de la Golden
  Dawn y la bibliografía de las fichas. Le faltan otras tradiciones (Thoth, Etteilla,
  Wirth) e iconografía comparada.
- **El grado no mide importancia.** La app lo dice cada vez que lo muestra.

## Ampliación posible (no es requisito de esta fase)

- **Notas de la academia.** Publicar relaciones respaldadas por las notas en un asset
  privado paralelo, como `seed_academia.json`, con la misma validación pero
  `rights: "privado"` permitido solo ahí.
- **GraphRAG o modelo local.** Solo tendría sentido si el corpus revisado crece lo
  bastante. Los fragmentos ya están indexados en `rag.sqlite` con embeddings, así que
  una consulta podría recuperar fragmentos y caminos del grafo para un modelo local.
  Hoy no lo justifica: las relaciones revisadas salen de tablas, no de texto libre.
