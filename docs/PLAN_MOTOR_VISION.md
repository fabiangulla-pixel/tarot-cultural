# Plan: motor de reconocimiento visual por embeddings

> **Superado por [PLAN_RECONOCIMIENTO_78.md](PLAN_RECONOCIMIENTO_78.md)**
> (25-dic-2026): la meta ahora es cualquier mazo y las 78 cartas.

Estado actual (MVP): `TarotRecognitionEngine` (interfaz en
`domain/recognition/TarotRecognitionEngine.kt`) lo implementa OCR con ML Kit
sobre el rótulo impreso de la carta. Funciona bien para mazos con nombre
impreso legible (validado en PC con Tesseract sobre foto real del mazo
Rider-Waite-Smith, ver `corpus_pipeline/probar_ocr.py`), pero es frágil ante:

- Mazos sin rótulo textual (muchos mazos de autor solo llevan ilustración).
- Caligrafías/tipografías decorativas o mazos en idiomas no cubiertos por
  `ArcanaNameNormalizer`.
- Ángulo/iluminación de cámara que corta o distorsiona la banda del rótulo.

## Alternativa: clasificador visual (sin leer texto)

Comparar la carta completa contra 22 imágenes de referencia por similitud de
embeddings, en vez de depender de reconocer un nombre impreso. Precedente en
este mismo entorno: `project_yugioh_deck_vision` (clasificador de cartas por
imagen, red triplete, ~99% de precisión sobre miles de clases — aquí el
problema es mucho más chico, solo 22 clases).

**Enfoque recomendado (ligero, on-device):**
1. Extractor de embeddings pre-entrenado y congelado (p. ej. MobileNetV3 o un
   backbone similar vía TFLite), no hace falta entrenar una red desde cero.
2. Por cada uno de los 22 arcanos mayores, precalcular 1 (o varios, si hay
   variantes de mazo) embedding de referencia y empaquetarlos como asset.
3. En runtime: embedding de la foto capturada → distancia coseno contra las
   22 referencias → arcano más cercano + score de confianza.
4. Igual que con OCR, exponer un umbral de confianza bajo el cual la app pide
   confirmación manual (ya existe ese patrón en `RecognizedTarotCard` /
   pantalla de baja confianza, ver `LowConfidenceFallbackTest.kt`).

## Por qué no ahora

Cambiar el motor implica: nuevo modelo TFLite empaquetado, generar/curar las
22 referencias visuales (fotos limpias de cada arcano, del mazo o mazos que
se quieran soportar), y una nueva implementación de
`TarotRecognitionEngine`. La interfaz ya está desacoplada del resto de la
app (UI y dominio no cambian), así que este motor puede convivir con el de
OCR o reemplazarlo sin tocar nada más — es un cambio contenido cuando se
decida abordarlo.

## Disparador para retomar esto

Cuando se tengan fotos reales de más cartas del mazo del usuario (no solo
El Mago) y se quiera probar qué tan bien generaliza el OCR fuera del caso
ya validado, o si el mazo real resulta no tener rótulo impreso legible.
