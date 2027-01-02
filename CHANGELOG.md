# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

## [Sin publicar]

- «ArcanApp completa»: compra única con Google Play. Abre la línea de tiempo entera, la red
  y la lectura de varias cartas. Viene apagada: se enciende al compilar con `-Pventas=si`
  (ver `docs/COBROS.md`).
- Las condiciones y la política de privacidad explican las compras.

## [0.15.0] - 2026-12-31

- Las tiradas, capítulo nuevo en la sala de Espadas: tres cartas, la cruz de cinco, la
  de siete y la cruz celta. Cada lugar explica su papel según la fuente original y
  lo ilustra con una historia conocida. No baraja, no saca cartas y no interpreta.
- Cinco ensayos: el método de 1781, las tiradas largas, los escritores y cineastas que
  usaron una tirada para contar, un ejercicio de clase y lo que no está probado.

## [0.14.0] - 2026-12-31

- Portada por palos: las ocho entradas de igual peso se reparten en cuatro salas,
  cada una con su material y su emblema. Oros, La colección; Copas, Las tradiciones;
  Espadas, Leer las imágenes; Bastos, El taller. Con letra grande, los recuadros que
  no caben en una fila pasan a lista.
- Página de Créditos al pie, con las atribuciones que antes ocupaban la portada, el
  origen de los emblemas y las licencias de las tipografías. Notas de clase pasa al pie.

## [0.13.0] - 2026-12-30

- La red permite comparar dos cartas y consultar los pasos, las atribuciones
  alternativas y las obras en común. Se conservan las búsquedas al volver.
- 49 vínculos nuevos de motivos de la lupa. El dibujo permite recorrer todos
  los vecinos y cambia a una lista con letra ampliada o poco espacio.
- El taller conserva los recortes antiguos de Dodal y guarda los fondos de color.
  Solo la acción de borrado explícita elimina cartas guardadas.
- La galería está disponible antes de solicitar acceso a la cámara. La pantalla
  de resultados explica la puntuación visual y avisa de las cartas repetidas.
- Correcciones de redacción y de las fichas de El Loco, La Justicia y La Luna.
- El número romano de una carta ya no añade otra a los resultados si se leyó el
  nombre: El Ermitaño («VIIII») o la Fuerza de Waite («VIII») sumaban La Justicia.
- La app ocupa menos: el modelo de visión se lee del propio paquete, sin copiarlo
  (96 MB menos en el teléfono), y la versión de lanzamiento no lleva código sin usar.
- Los dibujos del Rider-Waite figuran «Con permiso», en la línea de tiempo y en las
  condiciones, y no como de dominio público.

## [0.12.0] - 2026-12-30

El taller, rehecho; y un capítulo sobre los dioses de Egipto y el mazo Thoth.

### Añadido
- **Egipto y el mazo Thoth** (entrada V de la portada): panteón de 21 dioses con
  láminas de Budge (1904) y Champollion (1823), cómo se reconocen y en qué cartas
  los vieron los autores del tarot; ensayos sobre el mito del origen egipcio y
  sobre la baraja de Crowley y Harris, con sus veintidós mayores una por una. Las
  cartas Thoth se describen, pero no se muestran: siguen con derechos de autor.
- **Capítulo «Egipto y el mazo Thoth»** en 28 fichas: los 22 mayores y 6 menores.
- **La red** suma 21 dioses y pasa de 1002 a 1083 afirmaciones.
- Taller: cinco fondos de color, dioses egipcios y carta al azar.

### Cambiado
- **Crea tu propia carta**, de 20 piezas a 103, recortadas de nuevo de un
  Minchiate de Florencia y de las láminas de Budge y Champollion. Tienen borde de
  papel y sombra, como un collage, y la carta lleva la orla del minchiate.
- Las piezas del tarot de Dodal salen del taller. En las cartas ya guardadas, las
  que tienen equivalente se sustituyen; el Loco, la torre y Cupido desaparecen.

## [0.11.0] - 2026-12-30

La cábala, explicada; una red con más relaciones y con sus razones; y un taller
para componer cartas propias.

### Añadido
- **Crea tu propia carta** (entrada VII de la portada): un taller con veinte
  piezas recortadas del tarot de Jean Dodal (Lyon, 1701-1715, dominio público).
  Cada pieza que se suma busca su sitio; después se puede mover, agrandar,
  girar, reflejar o cambiar de capa. Lleva número y nombre, se guarda en el
  teléfono y se comparte como imagen. La cartela dice de qué carta sale cada
  pieza y qué otras cartas comparten sus símbolos. Sin IA generativa: los
  recortes los hace `corpus_pipeline/taller/recortar.py` sobre los originales.
- **La cábala y el tarot** (entrada IV de la portada): Árbol de la Vida que se
  toca, con las diez séfiras y los veintidós senderos; ensayos sobre el origen
  de la correspondencia, el Séfer Yetzirá, las cartas menores y lo que objetan
  los historiadores; tabla de las letras con Lévi frente a la Golden Dawn, y
  bibliografía comentada.
- **Capítulo «Cábala» en las 78 fichas**, con enlace a su lugar en el Árbol.
- **Cartas afines**: en la red y en cada ficha, las cartas que más comparten
  con la elegida y qué comparten. Se rotula como deducción de la app.
- **La red pasa de 442 a 1002 afirmaciones**: motivos que comparten las láminas,
  obras donde aparece cada carta, familia de la corte según el Libro T, astros
  de las letras y las séfiras, pilares y arquetipos (estos, sin cita).
- Cada relación muestra **su porqué** sin abrir la fuente.

### Corregido
- La app decía que Waite siguió el reparto de letras de la Golden Dawn. Es
  falso: en 1910 escribió que no lo adoptaba.
- Las letras de Lévi citan ahora la página del *Rituel*.
- El dibujo de la red reparte sus vecinos entre clases de relación.
- El buscador de la red cortaba en 200 resultados.
- El CI fallaba porque una prueba pedía imágenes que no están en el repositorio.

## [0.10.0] - 2026-12-29

La lupa pasa a funcionar como la cartela de un museo digital.

### Añadido
- **Color según la fuente**: cada número de la lupa dice de dónde sale lo que
  explica: aro ocre para la glosa de Waite, discontinuo para lo que solo se ve
  y azul para la comparación con otro mazo. Una leyenda lo recuerda y la nube
  lo rotula («Según Waite», «Se ve · Waite no lo comenta», «Comparación»).
- **Cartela**: título, mazo, lugar y fecha, y autoría (Pamela Colman Smith,
  bajo la dirección de A. E. Waite).
- **Recorrido guiado**: la lupa pasa sola de símbolo en símbolo, el tiempo de
  leer cada uno; se pausa con un toque.
- **Golden Dawn**: las 36 cartas numeradas (del dos al diez) muestran su
  título en el *Libro T* («Señor de la Ruina», «Señor de la Opresión»…) y su
  decanato. Fuente: *The Equinox*, vol. I, n.º 8 (Londres, 1912), dominio
  público; extraído por `extraer_libro_t.py`.
- **Comparar**: una cortina deslizable pone la carta sobre su precedente: el
  Sola Busca (c. 1491) para los menores y el Marsella de Nicolas Conver (1760)
  para los mayores. En el Tres de Espadas, la nota recuerda que el corazón
  atravesado viene casi literalmente del Sola Busca.
- **También en otras cartas**: 27 motivos (el sol, la luna, el agua, el
  perro, las coronas, el monograma de la ilustradora…) enlazan los símbolos;
  al tocar una carta, la lupa salta a ese detalle y «‹ Volver a…» regresa.
  Las cartas se muestran todas, en renglones.

### Cambiado
- **Menores completados**: 59 símbolos nuevos en las 17 cartas que tenían dos
  o tres (Diez de Espadas, Diez de Bastos, Ocho de Oros…). Solo lo que se ve
  en la imagen, sin atribuirle significados. Ninguna carta baja ya de cuatro
  símbolos (415 en total).
- Los 28 símbolos que solo decían «Waite no lo comenta» describen ahora lo que
  se ve; la etiqueta ya avisa que no hay glosa.
- La nube aprovecha todo el alto libre hasta el aro del zoom, y un
  desvanecido avisa cuando queda texto por leer.

### Corregido
- Con letra grande, «Rider-Waite-Smith» se partía letra a letra («Smit / h»)
  en la estampa del día.

### Pendiente
- Probar `ArcanApp-0.10.0.apk` en un teléfono real: lupa, recorrido,
  comparación y saltos por motivo.
- Más símbolos «se ve» en los mayores que tienen cuatro o cinco. Comprobar
  cada punto con recortes a la escala del zoom: el aro cubre un 5 % del ancho
  de la carta.

## [0.9.1] - 2026-12-28

Segunda auditoría visual. Se revisaron a ojo los 356 símbolos de la lupa y se
recorrió toda la app en un teléfono angosto (360 dp) con la letra del sistema al
130 %.

### Corregido
- **Lupa**: cinco símbolos no caían sobre su detalle:
  - La Muerte, el sol entre las columnas;
  - Reina de Copas, el agua;
  - Nueve de Oros, la casa señorial;
  - Reina de Oros, el rostro;
  - El Sol, el niño.
- **Lectura de varias cartas**: si un camino mezclaba dos tradiciones, la
  segunda etiqueta se aplastaba a una letra por renglón y abría un hueco en
  blanco enorme que ocultaba los pasos.
- **Hojas inferiores** (fuente de una relación, detalles de una versión,
  arquetipo de Jung):
  - el texto ya no sube por detrás del reloj;
  - la de Jung se cierra con un solo «Atrás».
- **Con letra grande**:
  - la estampa del día cede ancho al texto (ya no parte «Nicolas / Conver»,
    ni deja solo el «19»);
  - el «III» de la portada ya no toca el título;
  - las 78 cartas pasan a tres columnas, para que los nombres no se corten;
  - «Galería» ya no se parte en dos líneas;
  - las alternativas «¿O es…?» saltan de línea en vez de cortarse;
  - la red crece con los rótulos;
  - las etiquetas de las fichas técnicas ya no tocan su valor.
- La licencia «Public domain» se muestra como «Dominio público».
- «Ver la fuente» de la hoja de versión va en bermellón, como los demás
  enlaces, con área de toque de 48 dp.
- Los mensajes nuevos de la lupa y la red tuteaban a medias: ahora todos usan
  el tú del resto de la app.

## [0.9.0] - 2026-12-28

### Añadido
- **Símbolos con lupa** en las 78 cartas del Rider-Waite-Smith. Desde la ficha
  (botón bajo la estampa, o en la versión RWS de «El paso de los siglos») se
  abre la carta a pantalla completa con sus símbolos numerados: 356 en total.
  Al tocar uno, la carta se acerca 2,6 veces hasta el detalle, un aro lo señala
  y una nube explica qué es, con la frase de Waite en inglés y la fuente.
  Flechas para recorrerlos en orden; «La carta en conjunto» da la lectura
  general. La nube nunca tapa el detalle: va a la mitad contraria.
  - Las glosas parafrasean a Waite, *The Pictorial Key to the Tarot* (1910):
    parte II para los mayores; parte III, sin los «Divinatory Meanings», para
    los menores. Donde Waite calla, la nube lo dice. No se inventa ningún
    significado. `corpus_pipeline/simbolos/construir_lupa.py` comprueba que
    cada cita esté literalmente en el texto de Waite, que ninguna coordenada se
    salga de la carta y que ningún par de símbolos quede a menos de 40 dp.
  - Imágenes de 900 px para el zoom (17 MB en el APK, fuera del repositorio;
    las genera `corpus_pipeline/vision/linea_tiempo.py`).
- **La red, dibujada en la ficha**: «Relaciones en la red» muestra ahora el
  grafo de la carta antes de la lista.

### Cambiado
- **El grafo de relaciones, rehecho.**
  - Los nodos van rellenos y las aristas acaban en su borde. El centro es una
    píldora con el nombre entero, sin líneas encima.
  - Los rótulos ocupan hasta dos líneas sobre fondo de papel, en vez de
    cortarse a los 15 caracteres.
  - El color dice la clase de relación (correspondencias, obras, ejes,
    símbolos), igual en el dibujo, la leyenda y los títulos de la lista.
  - Tocar un nodo lo resalta y muestra la frase que lo une al centro, con «Ver
    la fuente» y «Explorar»; antes saltaba de pantalla sin decir por qué.
  - Alto según el número de vecinos; como mucho 8 en el dibujo, primero los
    que tienen fuente. La lista tiene todos.
  - Los filtros caben en una fila deslizable. Las filas de relación dicen la
    tradición y «ver la fuente» en texto llano, y una flecha lleva al nodo.
- «Semilla» desaparece de la interfaz: ahora es «sin fuente» o «asociación del
  catálogo».
- Rendimiento del grafo:
  - grados por filtro calculados una vez;
  - etiquetas normalizadas para la búsqueda una sola vez, no en cada tecla;
  - verificabilidad de cada afirmación precalculada;
  - el dibujo ya no escribe estado mientras pinta.

### Corregido (auditoría visual en emulador, pantalla por pantalla)
- «Los mazos» y la portada: el título largo tocaba el «›».
- Reconocimiento: el «%» de «segura (100 %)» quedaba solo en otra línea.
- Jung: el «+» de cada capítulo quedaba pegado al subtítulo, y el subtítulo
  se cortaba sin puntos suspensivos.
- La lupa: la fuente y la cita de «La carta en conjunto» iban apretadas.
- Mapa de relaciones: la cabecera repetía «La red» sobre el título «La red».

## [0.8.0] - 2026-12-28

### Añadido
- **Reconocimiento por imagen**, sin conexión, en el teléfono. Es el modelo de
  Codex: un promedio de los pesos de cuatro afinados de SigLIP 2, con una cabeza
  para los menores que puntúa rango y palo, y pesos en 8 bits (96 MB). Mira la
  carta que está dentro del marco de la cámara, o la foto entera si viene de la
  galería, en las dos orientaciones.
  - Rótulo e imagen trabajan juntos. Si se lee el rótulo, manda él, y la imagen
    lo confirma o propone alternativas. Si no se lee, porque el mazo no tiene
    nombre impreso, está en otra lengua o hay mala luz, la carta sale de la
    imagen.
  - Cada lectura dice de dónde sale (rótulo, imagen, ambos o elegida a mano).
    Debajo aparecen las otras dos hipótesis del modelo («¿O es…?») para
    corregir de un toque.
  - El bicúbico de Pillow está replicado byte por byte en Kotlin (`PilBicubic`),
    con prueba. Sin él se perdían 2,6 puntos en las 78 cartas.
  - En las fotos de prueba conocidas: mayores 91,1 / 95,6, las 78 71,6 / 89,0
    (primera opción / entre tres). En las fotos nuevas de Roboflow (RWS alemán,
    modelo anterior): mayores 81,3 / 94,0, las 78 71,0 / 89,6. **Falta una
    prueba independiente con un mazo de artista nuevo.**
- Créditos del modelo al pie de la portada (SigLIP 2, ONNX Runtime y los tres
  mazos con licencia CC del entrenamiento).

### Cambiado
- Un APK por arquitectura. El del teléfono (arm64) pesa 196 MB.

## [0.7.1] - 2026-12-28

### Cambiado
- **Cultura popular completa**: ya no depende de JoJo. Cada arcano mayor
  tiene al menos tres obras de al menos dos artes distintas (una prueba lo
  exige). Nuevas: *The Binding of Isaac* (las 22 cartas, con su frase y su
  efecto), *Persona 5* (los confidentes de cada arcano), la película *Tarot*
  (2024), el tarot de Dalí, *El surrealista* de Victor Brauner, *Mad Men* (la
  carta del Mundo), Steve Hackett (*Voyage of the Acolyte*), Dark Moor
  (*Tarot*), Marilyn Manson (*Holy Wood*), Tenacious D y *The House of the
  Dead 4*. 30 obras en total, todas con fuente.

## [0.7.0] - 2026-12-28

### Añadido
- **Literatura y filosofía con escena**: «Ecos literarios y filosóficos» ya no
  dice solo que un autor publicó un libro. Cada obra trae la escena resumida,
  qué hace la obra con esa carta y la fuente: Boecio, Dante, Petrarca, Eliot
  (*La tierra baldía*), Calvino (tres historias de *El castillo de los destinos
  cruzados*, carta por carta), Charles Williams, Meyrink (*El Golem*), Breton
  (*Arcano 17*) y Stephen King. Las menciones breves de antes quedan debajo,
  como «También se ha dicho».
- **Cultura popular**: capítulo nuevo con *JoJo's Bizarre Adventure: Stardust
  Crusaders* (los 22 Stands de los arcanos mayores), Persona, *Vive y deja
  morir*, *Cleo de 5 a 7*, el Jardín del Tarot de Niki de Saint Phalle, Led
  Zeppelin IV, Balatro y el corazón atravesado del Tres de Espadas.
  Fuentes en `corpus_pipeline/literatura/obras.md`; `construir.py` genera
  `assets/literatura.json` y una prueba exige que esté al día. Solo hechos
  verificados: cinco mayores (Sacerdotisa, Justicia, Fuerza, Templanza, Sol)
  aún no tienen obra literaria comprobada y no se rellenan.
- Símbolos: tesauro (99 símbolos, Iconclass verificado) y fichas
  iconográficas de las 22 mayores en las tradiciones Rider-Waite y Marsella.

### Visión (fuera de la app todavía)
- Medición sobre fotos reales de dos mazos de artista (nunca usadas para
  entrenar) y afinado de SigLIP2 (`corpus_pipeline/vision/afinar.py`):
  mayores 86,7 % / 95,6 % (cumple el criterio 85/95); 78 cartas 59,4 % /
  85,8 %, y 60,6 % / 89,0 % sumando el conteo de objetos del palo
  (`contar.py`, `fusionar_conteo.py`); falta la primera opción (criterio 65).
  No se integra hasta cumplir ambos. Traspaso en `docs/TRASPASO_VISION_2.md`.

## [0.6.0] - 2026-12-27

### Añadido
- **Portada**: la app ya no abre en la cámara. Abre en una portada con la
  estampa del día (una carta histórica distinta cada día), el botón
  «Escanear una carta» y cinco entradas: Las 78 cartas, Los mazos, La red,
  Jung y el tarot y Notas de clase.
- **Las 78 cartas**: cuadrícula con la estampa de cada carta, por grupos.
- **Los mazos**: la línea de tiempo como lista de mazos; cada mazo abre su
  ficha (lugar, taller, tradición, colección) y todas sus cartas.
- **Jung y el tarot**: pantalla propia con qué dijo Jung y qué no, el viaje
  del Loco en las tres hileras de Nichols con las estampas de cada etapa,
  alquimia, I Ching y sincronicidad, funciones y palos, lo que discuten los
  historiadores (Dummett, Decker, Depaulis), glosario de 26 conceptos y
  bibliografía comentada.
- **Lectura junguiana ampliada** (de ~1.500 a ~15.000 palabras): cada mayor
  tiene un ensayo en cinco apartados (la imagen, el arquetipo, en la obra de
  Jung, en el viaje del Loco, lo que se discute); cada una de las 56 menores
  tiene su lectura, y las figuras de la corte su tipo psicológico. Las
  fuentes viven en `corpus_pipeline/jung/*.md`; `construir.py` genera
  `assets/jung.json` (esquema 2) y una prueba exige que esté al día.

### Cambiado
- **Beta privada con el Rider-Waite original**: por decisión del usuario,
  mientras un ilustrador hace las cartas propias, el mazo se muestra con los
  dibujos de Pamela Colman Smith (dominio público en Estados Unidos; podrían
  estar protegidos en Colombia hasta 2032). Interruptor `RWS_CON_IMAGEN` en
  `linea_tiempo.py`: hay que apagarlo antes de publicar para todo el público.
- El escáner tiene botón de volver; La red y Notas de clase se abren desde
  la portada.

### Corregido
- Preprocesado de visión 480 veces más rápido (37 s → 0,08 s por imagen):
  un `einsum` de tres operandos sin optimizar. Mismo resultado: la
  referencia compartida con Kotlin no cambia.

## [0.5.1] - 2026-12-27

### Cambiado
- `compileSdk` y `targetSdk` 36 (Android 16): Google Play lo exige a las apps
  nuevas desde el 31 de agosto de 2026. La app ya dibujaba de borde a borde;
  se comprobaron barras, márgenes y el gesto de atrás en Android 17.

## [0.5.0] - 2026-12-27

### Añadido
- **Lectura junguiana**: capítulo nuevo en cada ficha. Los 22 mayores traen la
  lectura arquetípica posjunguiana (Nichols, Pollack) y sus arquetipos como
  fichas que abren la definición del concepto con su obra de Jung (17
  conceptos: sombra, persona, ánima y ánimus, sí-mismo, Gran Madre, viejo
  sabio, embaucador, individuación…). Los menores traen la función psicológica
  de su palo (Tipos psicológicos). «Jung y el tarot» explica que es una
  relectura del siglo XX, no la intención de los creadores del tarot
  (`assets/jung.json`, `ui/jung/JungSection.kt`).
- Firma de lanzamiento para Google Play: la clave vive fuera del repositorio
  (`~/.arcanapp/firma.properties`); sin ella, la versión de lanzamiento sale
  sin firmar y la compilación no se rompe.

### Cambiado
- Identificador permanente de la app: `app.arcanapp` (antes
  `com.tarotcultural`). Se instala como app nueva: hay que desinstalar una vez
  la anterior.

## [0.4.1] - 2026-12-27

### Añadido
- Láminas esquemáticas de los 56 arcanos menores del Rider-Waite, con siete
  pictogramas nuevos (mano, barca, arcoíris, lecho, corazón, pez, mariposa).
  Los numerales llevan su número romano arriba, como en el mazo de 1909.

## [0.4.0] - 2026-12-26

### Añadido
- Motor visual, fase 0: `corpus_pipeline/vision/` (`embeber.py`, `evaluar.py`,
  `exportar_onnx.py`) tomados de `docs/TRASPASO_MOTOR_VISUAL.md`. Datos, pesos y
  vectores viven fuera del repositorio, en `C:\dev\arcanapp_vision`. Siete
  mazos de Wikimedia Commons descargados (`mazos_nuevos.py`) y revisados en hojas
  de contactos (`hojas.py`): Dodal, Conver, Ben-Dov, Cary-Yale, Solesio, Minchiate
  y Rider-Waite 1910 (este último solo para medir, nunca se muestra).
- **Línea de tiempo iconográfica** («compara mazos»): cada carta en 12 mazos,
  del Visconti del siglo XV al Wirth; 847 versiones, 769 con imagen libre
  (dominio público o CC con atribución). `linea_tiempo.py` genera
  `assets/iconografia/indice.json` (versionado) y las miniaturas (no versionadas).
- **Láminas esquemáticas del Rider-Waite** (los 22 mayores): como los dibujos de
  Pamela Colman Smith podrían seguir protegidos en Colombia hasta 2032, la app
  muestra en su lugar una clave propia: qué elementos trae cada escena de 1909 y
  en qué zona, con pictogramas y trazo de ArcanApp
  (`assets/iconografia/esquemas_rws.json`, `ui/iconography/SchematicPlate.kt`).
  Respeta la numeración del mazo (la Fuerza es VIII; la Justicia, XI).
- Rediseño «gabinete de estampas»: tema claro de papel y tinta con acentos del
  estarcido marsellés (contraste AA verificado), escáner en cuarto oscuro con
  iconos claros en la barra de estado. Fuentes nuevas Source Serif 4 e IBM Plex
  Mono (OFL, licencias en `docs/licencias/`).
- Ficha: la carta real en grande con cartela de museo (mazo, lugar, fecha,
  colección) y la regla «El paso de los siglos»; deslizar o tocar una parada
  cambia de época. Índice de capítulos que abre y lleva a cada sección.
- Resultados y lectura muestran la estampa de cada carta en vez del emblema
  cuando hay imagen (`CardPlate`).
- La red: búsqueda y tipos fijos arriba; los demás filtros, plegados.

### Cambiado
- La pantalla de material de clase (ícono del libro) se llama «Notas de clase».
- La regla «El paso de los siglos» se desliza cuando las paradas no caben.

### Corregido
- Los números romanos largos (XVIII) ya no tocan el marco del emblema.
- La caché de miniaturas crece con el heap (antes 8 MB, pensada para 220 px).
- Un número romano solo («VIII», «X») ya no identifica una carta sin aviso:
  puntúa 0,5, bajo el umbral de revisión, porque la numeración cambia según el
  mazo. Se quitó el alias «XIII» de la Muerte por la misma razón (en el Grand
  Etteilla la Muerte es la 17).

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
