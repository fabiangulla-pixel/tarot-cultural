# ArcanApp: traspaso del motor de visión (segunda etapa)

Para quien continúe el reconocimiento de cartas (persona o agente). Sigue a
`docs/TRASPASO_MOTOR_VISUAL.md`, que explica el origen, la base de cartas y las
reglas; aquí está lo que se hizo después, con cifras reproducibles, y lo que falta.
El proceso completo, con errores, callejones sin salida y debilidades del método,
está en `docs/BITACORA_VISION.md`; los logs, en Drive («ArcanApp - app Android/
Logs vision (para Codex)/»).

**Estado en una línea:** el modelo afinado reconoce los arcanos **mayores** de
mazos nunca vistos por encima del criterio (86,7 % / 95,6 %); en las **78 cartas**,
con el conteo de objetos del palo, cumple «entre tres» (89,0 %) pero no «a la
primera» (60,6 % frente a 65 %). El
problema que queda es el **número de los menores**: el palo sale bien el 82 % de
las veces, el número solo el 51 %. Nada de esto está integrado en la app.

---

## 1. Reglas que no se negocian

- **Fotos del usuario y mazos de terceros = solo medir.** Las fotos de dos mazos
  de artista (gatos blancos; mazo negro en español) y el conjunto de validación
  de Hugging Face tienen derechos de autor: nunca entran al entrenamiento, al
  repositorio ni a la app.
- **No subir al repositorio** imágenes de cartas, modelos, vectores ni material
  del curso. Todo eso vive en `C:\dev\arcanapp_vision\` (fuera del repo).
- **Elegir siempre en validación, medir al final en las fotos.** Ningún
  hiperparámetro, umbral, peso de fusión o época se elige mirando las fotos del
  usuario. Si se prueban varias variantes, gana la mejor en validación aunque
  otra saque más en las fotos.
- **No integrar un modelo en la app hasta cumplir los criterios** (sección 2).
- **No hacer push sin aprobación del usuario.** Nunca `--no-verify`.
- Las fichas son histórico-culturales, no adivinatorias.

## 2. Criterios de integración

Sobre mazos nunca vistos, primera opción / entre las tres primeras:

| | Criterio | Mejor actual (fotos) |
|---|---|---|
| Mayores | ≥ 85 % / ≥ 95 % | **86,7 / 95,6** ✅ |
| Las 78 | ≥ 65 % / ≥ 85 % | 60,6 / **89,0** con conteo (falta la primera) |
| Tamaño y tiempo | < 100 MB, < 2 s en el teléfono | sin medir (SigLIP2 B/16 ≈ 370 MB en float32: hay que cuantizar) |

Ojo con la muestra: hay 45 mayores en las fotos, así que **cada carta mueve la
cifra 2,2 puntos**. Antes de declarar que algo cumple, conviene ampliar la prueba
(más fotos, más mazos).

## 3. Entorno y datos

- Venv: `C:\venvs\arcanapp_vision` (torch cu128, RTX 5080, open_clip, timm,
  transformers 5.x, opencv-headless). Con los modelos ya en caché:
  `HF_HUB_OFFLINE=1`.
- En transformers 5, `get_text_features` devuelve un objeto: usar
  `getattr(q, "pooler_output", q)`.
- Vectores de referencia: `C:\dev\arcanapp_vision\vec_{siglip2,dino_b,b16}.npz`
  (claves X, mazo, carta, copia, textos (78×768), nombres).
- Protocolo (`corpus_pipeline/vision/comparar.py`): `RESERVADOS` =
  {minchiate-florence, solesio}; `SOLO_PRUEBA` = {rws-1910}; `es_menor` decide
  por el palo (wheel_of_fortune es un mayor; antes se contaba mal).
- **Entrenamiento:** la base sin RESERVADOS ni SOLO_PRUEBA: 776 cartas de 12 mazos
  históricos de dominio público.
- **Validación** (elige todo): `C:\dev\arcanapp_vision\validacion_hf\` +
  `etiquetas_validacion.csv`. Mazos: hello-kitty (78), art-nouveau (78, numeración
  de Marsella: 08 = justicia, 11 = fuerza), marsella-hf (22), golden-dawn (22),
  golden-dawn-iniciatico (78; sus figuras de corte se excluyen porque no equivalen).
  Orden verificado a ojo en hojas de contacto.
- **Prueba** (solo se mide): `C:\dev\arcanapp_vision\fotos_reales\` (20 fotos),
  `recortes/` (156 cartas recortadas por `recortar.py`) y `etiquetas.csv`,
  leídas de los rótulos impresos. Gatos: 1-78 (el Carro dos veces, falta el Rey de
  Bastos). Negro: 79-156 (135 duplicado parcial sin etiqueta; falta la Sota de
  Bastos). Al revés: 57-72 y 145.

## 4. Lo que se hizo y lo que dio

Todas las cifras: primera opción / entre tres.

### 4.1 Línea base sin entrenar (fotos)

| Modelo (fusión vecino + clasificador + texto) | Mayores | 78 |
|---|---|---|
| SigLIP2 B/16 | 82,2 / 95,6 | 51,0 / 68,4 |
| DINOv2 B | 73,3 / 88,9 | 32,3 / 49,0 |
| CLIP B/16 | 68,9 / 84,4 | 35,5 / 56,1 |

Orientación: elegir automáticamente entre 0° y 180° cuesta poco
(mayores 82,2, frente a 86,7 si se conociera la orientación verdadera).

### 4.2 Capa simbólica («RAG en imagen»), `corpus_pipeline/simbolos/`

- `tesauro.csv`: 99 símbolos; códigos Iconclass solo los verificados por su API.
- `mayores.md`: ficha iconográfica de las 22 mayores en las tradiciones RWS y
  Marsella; `!` marca el símbolo esencial. Fuente: Waite, *Pictorial Key* (1910),
  y observación del Dodal. `fichas.py` las lee y `test_simbolos.py` las valida.
- `anotar.py`: OWLv2 propone el mejor recuadro de cada símbolo en los mayores del
  Rider-Waite y del Dodal → índice de 205 recuadros (muchos todavía toman la carta
  entera: hay que revisarlos a mano).
- `medir_simbolos.py`: puntúa cada mayor por sus símbolos (vectores de clase de
  OWLv2 + texto). Solo símbolos: 64,4 / 91,1 en fotos. **Combinada con SigLIP2
  sin afinar: 86,7 / 93,3** (λ elegido en un dev de la base). No se ha combinado
  todavía con el modelo afinado.

### 4.3 Afinado de SigLIP2, `corpus_pipeline/vision/afinar.py`

Ideas tomadas de proyectos de visión que deben generalizar a dominios nuevos:

- **Aumento de estilo aleatorio** (generalización de dominio, en la línea de
  StyleAugment/AdaIN): cada carta se repinta al azar de 9 maneras (posterizado,
  cuantizado, dibujo de líneas, caricatura, giro de tono, permutación de canales,
  grabado teñido, ecualizado, nada), con p = 0,7; luego el aumento de foto
  (perspectiva, luz) con p = 0,6 y un giro de 180° con p = 0,5 con la misma
  etiqueta.
- **Clasificador coseno iniciado con los vectores de texto** de las 78 cartas.
- **Cabezas jerárquicas** de palo (5) y rango (15), como la taxonomía de iNaturalist.
- Se entrenan los 4 últimos bloques del ViT + norm + attn_pool; AdamW, OneCycle,
  lr 2e-5 (cabeza 1e-3), 8 épocas × 12 vueltas, lote 48, bf16.
- **WiSE-FT**: interpolación de pesos con el modelo original; α y β (peso de las
  cabezas) se eligen en validación.

```
cd corpus_pipeline/vision
HF_HUB_OFFLINE=1 C:/venvs/arcanapp_vision/Scripts/python.exe afinar.py --salida C:/dev/arcanapp_vision/afinado
```

Resultado (α = 0,7, β = 0; modelo en `C:\dev\arcanapp_vision\afinado\afinado.pt`):

| | Validación mayores | Validación 78 | Fotos mayores | Fotos 78 |
|---|---|---|---|---|
| Antes (cabeza = textos) | 55,5 / 82,7 | 28,2 / 40,5 | 62,2 / 77,8 | 30,3 / 51,0 |
| **Afinado** | 75,5 / 89,1 | 47,3 / 62,6 | **86,7 / 95,6** | **59,4 / 85,8** |

Variantes probadas, elegidas por validación (mayores + 78 a la primera):

| Variante | Validación | Fotos 78 | Veredicto |
|---|---|---|---|
| 4 bloques (la de arriba) | 75,5 + 47,3 | 59,4 / 85,8 | **se queda** |
| `--bloques 8` | 75,5 + 46,2 | 59,4 / 78,7 | no |
| `--aux 1.0 --epocas 5` | 74,5 + 46,9 | 58,7 / 85,2 | no |

La validación toca techo hacia la época 4: más épocas o más capacidad no ayudan.

### 4.4 Fusión con el vecino más cercano, `fusionar.py`

Puntaje = clasificador afinado + w · vecino (similitud máxima con las 854
referencias, en el espacio afinado). La validación elige **w = 0**: una vez
afinado, el vecino no aporta. El script tiene un control: con w = 0 reproduce
exactamente las cifras de `afinar.py` (si no, algo está mal).

### 4.5 Diagnóstico de los menores (fotos, modelo afinado)

110 menores: 48,2 % exactos; 15 confundidos con mayores; **palo bien 81,8 %,
número bien 50,9 %**. En las 80 numeradas, 35 aciertos; los errores son de
conteo (nueve→ocho, cinco→ocho, siete→nueve, tres→cuatro). Para llegar a 65 % en
las 78 hacen falta unas 9 cartas más; hay unas 31 con el palo bien y el número mal.

### 4.6 Conteo por ejemplar, `contar.py` + `fusionar_conteo.py`

Idea del usuario: «si una carta tiene cinco monedas, es el cinco de oros». Se
implementó como conteo por ejemplar (Ranjan et al., 2021, *Learning to Count
Everything*): OWLv2 elige el recuadro que mejor responde al texto del palo y se
cuentan los recuadros de la misma carta con vector de clase parecido y tamaño
similar (NMS 0,3). Los cuatro conteos (uno por palo) entran como verosimilitud
bayesiana ingenua estimada en las referencias; umbral y λ se eligen en validación.

Conteo exacto (y a ±1) de los números, con el palo verdadero:

| Umbral de similitud | Referencias | Validación | Fotos |
|---|---|---|---|
| 0,7 | 22,8 / 32,9 | 36,7 / 50,8 | 28,7 / 48,8 |
| **0,8** | 41,1 / 57,8 | 53,3 / 65,8 | 52,5 / 61,3 |
| 0,9 | 46,8 / 60,3 | 44,2 / 58,3 | 47,5 / 60,0 |

La validación eligió umbral 0,8 y λ = 0,5 (control con λ = 0 = cifras de 4.3):

| | Validación 78 | Fotos mayores | Fotos 78 |
|---|---|---|---|
| Sin conteo | 47,3 / 62,6 | 86,7 / 95,6 | 59,4 / 85,8 |
| **Con conteo** | 50,8 / 64,5 | 86,7 / 95,6 | **60,6 / 89,0** |

Ayuda, sobre todo «entre tres», pero no alcanza el 65 % a la primera. El cuello
de botella es el contador mismo (52 % exacto): OWLv2 sin entrenar no ve bien
todos los pips (en el mazo de los gatos no detecta las monedas) y a veces toma
como ejemplar una figura que no es del palo.

## 5. Qué haría ahora (en orden)

1. **Contar mejor.** Opciones, de menos a más trabajo:
   - Pseudoetiquetas: en la base, el número verdadero es conocido; quedarse con
     los N recuadros de OWLv2 más parecidos al ejemplar, revisar una muestra y
     entrenar un detector pequeño de «objeto del palo» (YOLO/RT-DETR) o una
     cabeza de densidad. Es lo que hacen los contadores de baches y de fauna.
   - Cabeza de conteo a mayor resolución (los pips pequeños se pierden a 224 px):
     recorte a 384-448 px solo para los números.
   - Combinar el conteo con la cabeza de rango del afinado (hoy β = 0).
2. **Combinar la capa simbólica con el modelo afinado** en los mayores (en el
   modelo sin afinar subía 82,2 → 86,7). Elegir λ en validación (hay que calcular
   los puntajes simbólicos sobre `validacion_hf`, hoy solo existen para un dev de
   la base y las fotos).
3. **Cabeza de orientación** (derecho/invertido) en el próximo afinado: hoy el
   modelo es invariante al giro y la app quiere decir en qué sentido está la carta
   (para la capa «Al revés», histórica y no adivinatoria).
4. **Ampliar la prueba**: más fotos de mazos de artista; con 45 mayores, una carta
   son 2,2 puntos.
5. **Llevarlo a Android** solo cuando cumpla: cuantizar (int8), medir tamaño y
   tiempo, igualar recorte y normalización con Kotlin (`referencia_preprocesado.py`
   tiene el vector de referencia), integrar en `AppContainer`.

## 6. Archivos

| Archivo | Qué hace |
|---|---|
| `corpus_pipeline/vision/comparar.py` | protocolo, catálogo, `es_menor`, puntajes de la línea base |
| `corpus_pipeline/vision/recortar.py` | separa las cartas de una foto (fondo, marcos, cuadrícula) |
| `corpus_pipeline/vision/medir_fotos.py` | mide modelos sin entrenar sobre los recortes, a 0° y 180° |
| `corpus_pipeline/vision/afinar.py` | afinado de SigLIP2 (sección 4.3) |
| `corpus_pipeline/vision/fusionar.py` | fusión con el vecino; guarda puntajes de validación y fotos |
| `corpus_pipeline/vision/contar.py` | conteo por ejemplar con OWLv2 |
| `corpus_pipeline/vision/fusionar_conteo.py` | verosimilitud del conteo + elección en validación |
| `corpus_pipeline/simbolos/*` | tesauro, fichas de mayores, índice y medición simbólica |
| `C:\dev\arcanapp_vision\afinado\` | modelo afinado, conteos y puntajes (fuera del repo) |

## 7. La app hoy (0.7.1)

Reconoce las cartas por el **rótulo impreso** (OCR, 7 lenguas) y muestra la ficha
histórico-cultural, la narrativa, el grafo «La red», la línea de tiempo
iconográfica de 13 mazos, la lectura junguiana, las notas de clase (privadas, no
van al repositorio) y desde 0.7.0-0.7.1 las obras literarias y de cultura popular (30) con su
escena. El motor visual entra cuando cumpla la sección 2; el punto de integración
está descrito en `docs/TRASPASO_MOTOR_VISUAL.md` §3.
