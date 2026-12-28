# Bitácora del motor de visión (Claude, 26 al 28 de diciembre de 2026)

Escrita para Codex y para quien siga. Complementa `TRASPASO_VISION_2.md`, que
tiene el estado limpio y los siguientes pasos. Aquí va el proceso tal como
ocurrió: también los errores, los callejones sin salida y las debilidades del
método. Los logs están en Drive, en «ArcanApp - app Android/Logs vision (para
Codex)/».

## Cronología

1. **Medición sin entrenar en fotos reales.** El usuario fotografió dos mazos de
   artista que reimaginan el Rider-Waite (gatos blancos; mazo negro en español).
   `recortar.py` separa las 156 cartas (155 etiquetadas). Etiquetas leídas a mano
   de los rótulos impresos. Log: `medir_fotos_reales.txt`.
2. **Error encontrado: `es_menor`.** Contaba `wheel_of_fortune` como menor
   (buscaba «_of_»), así que «mayores» eran 21 cartas. Corregido (decide por el
   palo) en `comparar.py`, `etiquetas_extra.py` y dos CSV del catálogo. Cifras
   estrictas casi iguales. Logs: `medir_estricto.txt` (antes) y
   `medir_estricto_rueda.txt` (después).
3. **Análisis de errores** (scripts `errores.py`, `hipotesis.py`): orientación,
   menores confundidos con mayores (32 de 76 errores) y conteo.
4. **Capa simbólica**, a pedido del usuario («un RAG en imagen»): tesauro, fichas
   de las 22 mayores, índice OWLv2 y medición. Log: `fusion_simbolos.log`
   (regenerado el 28-dic con `exploratorios/fusion.py`; mismas cifras). El índice
   de 205 recuadros **no se revisó a mano**: muchos recuadros toman la carta entera.
5. **Conteo por texto sin entrenar** (`exploratorios/contar.py`): OWLv2 con «a cup»,
   «a gold coin»… acertó el palo en 78 % y el conteo exacto solo en 22-28 %; no ve
   las monedas del mazo de los gatos. Se descartó como señal suelta.
6. **Conjunto de validación** de terceros (Hugging Face, HaawkeNeural/tarot).
   ⚠ Las etiquetas se armaron desde los **nombres de archivo** y el orden de cada
   mazo, y luego se **verificaron a ojo en hojas de contacto**. La regla del
   proyecto pide no deducir etiquetas del nombre: aquí se dedujeron y se
   comprobaron visualmente. Conviene una segunda revisión independiente.
7. **Afinado v1** (`afinar.py`). Log: `afinado_v1.log`. Mayores en fotos
   86,7 / 95,6.
8. **Error mío al pasar el lint.** Al reordenar `afinar.py` para ruff, inserté
   la función `cifras` entre `@torch.no_grad()` y `evaluar`; el decorador quedó
   sobre `cifras` y `evaluar` falló («Can't call numpy() on Tensor that requires
   grad»). Las dos variantes se cayeron antes de entrenar. Se corrigió (commit
   0986984) y se relanzaron. Los logs de las corridas caídas fueron
   sobrescritos por las buenas. v1 se entrenó antes de ese cambio; el otro cambio
   del lint (`lambda x, d=r.randrange(256)` → variable `giro`) es equivalente y
   consume el generador aleatorio en el mismo orden.
9. **Variantes** (`afinado_b8.log`, `afinado_aux1.log`): ninguna supera a v1 en
   validación.
10. **Fusión con el vecino** (`fusionar_vecino.log`): la validación elige w = 0.
11. **Conteo por ejemplar** (`contar.py`, `fusionar_conteo.log`): 78 cartas en
    fotos 59,4/85,8 → 60,6/89,0.

## Debilidades del método (hay que saberlas)

- **Las fotos del usuario se miraron muchas veces.** Ningún parámetro se eligió
  con ellas (todo se eligió en validación o en un dev de la base), pero a lo largo
  de los experimentos se vieron sus cifras y sus errores, y eso orientó qué probar
  después. Hay un sesgo leve de adaptación al conjunto de prueba. **Antes de
  declarar que se cumple un criterio, medir en fotos nuevas** que nadie haya visto.
- **Muestra chica:** 45 mayores (2,2 puntos por carta) y 110 menores.
- **La validación tiene un sesgo propio:** son escaneos limpios de mazos digitales,
  no fotos; Hello Kitty y Art Nouveau dominan las 78.
- **Selección por suma de primeras opciones** (mayores + 78): es una decisión
  mía; otra métrica podría elegir otra variante.
- **Fallo mío que encontró Codex (27-dic):** en `afinar.py`, los workers del
  DataLoader son persistentes y en Windows cada uno tiene su propia copia del
  dataset, así que nunca vieron `datos.semilla = ep + 1`: **la aumentación fue la
  misma en todas las épocas** en todas mis corridas. Codex lo corrigió con un
  tensor en memoria compartida solo en sus corridas nuevas (semillas 1/2/3); mis
  cifras de afinado de esta bitácora se obtuvieron con la aumentación congelada.
- **Otro fallo mío que encontró Codex (28-dic):** en el CSV de la prueba sellada
  de Roboflow marqué las 4 fotos de la Rueda de la Fortuna como menores, porque
  filtré por la subcadena `_of_`. Es **el mismo error** que ya había tenido
  `es_menor`. Codex lo corrigió antes de la única inferencia (150 mayores, no
  146). Regla: clasificar mayores contra la lista de los 22 ids, nunca por
  subcadena.
- **La capa simbólica** se calibró en un dev de la base, no en la validación de
  terceros: su ganancia con el modelo afinado no está medida.

## Archivos de la carpeta de logs

| Archivo | Qué es |
|---|---|
| `evaluar_b16.txt` | 26-dic: primera evaluación, CLIP B/16, mazos retirados de a uno |
| `medir_sin_entrenar.txt` | 27-dic: SigLIP2/DINOv2/CLIP por mazo de la base, protocolo no estricto (el mazo de prueba se retira, pero no su familia). Anterior a la corrección de la Rueda (n = 21 mayores) |
| `entrenar_estricto.txt`, `medir_estricto.txt` | protocolo estricto (se retira la familia entera del mazo), antes de la corrección de la Rueda |
| `medir_estricto_rueda.txt` | el mismo protocolo estricto tras corregir `es_menor` (22 mayores) |
| `medir_fotos_reales.txt` | modelos sin entrenar sobre las fotos (SigLIP2, DINOv2, CLIP) |
| `fusion_simbolos.log` | capa simbólica sola y combinada (mayores) |
| `afinado_v1.log`, `afinado_b8.log`, `afinado_aux1.log` | afinados, época por época, WiSE-FT y prueba final |
| `fusionar_vecino.log` | fusión con el vecino más cercano, con control |
| `fusionar_conteo.log` | precisión del contador y fusión del conteo |
| `commons_descarga.log` | descarga de mazos de Wikimedia Commons |
| `exploratorios/` | scripts sueltos de la exploración (no son del repo): `fusion.py` (símbolos), `contar.py` (conteo por texto), `errores.py`, `hipotesis.py`, `etiquetas.py`, `franjas.py` |
| `waite/` | texto de *The Pictorial Key to the Tarot* (Waite, 1910, dominio público) desde Wikisource; la Parte III trae el significado invertido de las 78 cartas, fuente para una futura capa «Al revés» |

Los modelos (`afinado*.pt`), vectores, conteos y fotos no están en Drive ni en el
repo: viven en `C:\dev\arcanapp_vision\` del PC del usuario. Las fotos y la
validación tienen derechos de autor: solo sirven para medir.
