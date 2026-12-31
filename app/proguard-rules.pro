# R8 quita de la versión de lanzamiento el código que la app no usa. Los nombres se
# conservan: el código es público y así los informes de fallos se leen.
-dontobfuscate

# ONNX Runtime no trae reglas propias, y su biblioteca nativa busca estas clases y
# métodos por nombre: sin esto, el reconocimiento por imagen falla solo en lanzamiento.
-keep class ai.onnxruntime.** { *; }
