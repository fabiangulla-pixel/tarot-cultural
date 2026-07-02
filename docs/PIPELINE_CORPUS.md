# Pipeline del corpus: de los videos de clase a la base de conocimiento

El activo diferencial del proyecto son las **clases virtuales grabadas** donde
se explicaron las dimensiones literarias, pictóricas, históricas y sociales del
tarot. Este pipeline las convierte en una base semántica **por segmentos**,
trazable y consultable por la app.

## ¿Cómo se extrae la información de los videos?

Todo local, costo de IA **$0**, nada sale del PC:

```
video/audio de la clase (.mp4, .mp3, .wav…)
        │  transcribir.py  (faster-whisper = Whisper local; decodifica el
        │                   audio del video directamente, no necesita ffmpeg)
        ▼
clase1.transcripcion.json   [{text, start_ms, end_ms}, …]
        │  segmentar.py     (fusión en ventanas ~40 s + alias multilingües
        │                    + ventana de arrastre de 3 bloques)
        ▼
clase1.corpus.json          [{text, start_ms, end_ms, cards:[the_fool]}, …]
        │  App Android → pantalla Corpus → "Importar transcripción"
        ▼
Room: transcript_segments  +  fusión en card_knowledge por secciones
```

### Paso 1 — Transcripción (PC)

```bash
pip install -r corpus_pipeline/requirements.txt
python corpus_pipeline/transcribir.py "D:/clases/*.mp4" -o salida/ --modelo small
```

- Modelos: `tiny/base/small/medium/large-v3`. `small` es buen balance en CPU
  (~30-50 min de proceso por hora de clase); `medium` mejora nombres propios
  si la máquina aguanta.
- `--idioma es` por defecto. VAD activado (filtra silencios).

### Paso 2 — Segmentación y asignación (PC)

```bash
python corpus_pipeline/segmentar.py salida/*.transcripcion.json -o salida/
```

Reglas (idénticas a `TranscriptSegmenter.kt` en la app):

1. **Fusión**: los segmentos breves de Whisper se agrupan en ventanas de ~40 s
   para que cada bloque tenga densidad temática analizable.
2. **Mención**: se detectan arcanos por alias multilingüe plegado
   ("Le Mat", "El Loco", "LA PAPESSE" → id canónico).
3. **Arrastre**: un bloque sin mención hereda la última carta mencionada
   (hasta 3 bloques): una clase habla de la misma carta durante minutos sin
   repetir su nombre.

### Paso 3 — Ingesta en la app

Pantalla **Corpus → Importar transcripción** (acepta también `.srt` y `.txt`
directos si ya existe transcripción de otra fuente). La app:

- persiste los segmentos en Room (`transcript_segments`);
- detecta **temas** (léxico controlado de ~44 ejes: caída, umbral, ley, deseo…)
  y **entidades** (Court de Gébelin, Calvino, Carmina Burana…);
- clasifica cada segmento en la sección de la ficha a la que aporta
  (literaria / pictórica / histórica / social) por marcas léxicas;
- añade el texto a la ficha del arcano y registra el `segmentId` en
  `sourceSegments`: **cada afirmación queda trazada a su fuente**.

### Regla de no invención

La narrativa relacional solo usa temas y `narrativeHooks` presentes en la base.
La semilla curada (`assets/seed_knowledge.json`) está marcada con
`sourceSegments: ["semilla:redaccion_curada"]`; a medida que el corpus real
entre, las fichas citarán `clase1#12`, `clase3#4`, etc.

## Costo y eficiencia

- Whisper local: $0 por hora de clase (estándar del usuario: sin API de pago
  no hay nada que estimar/confirmar).
- Si algún día se quisiera transcripción por API (Deepgram/OpenAI), el paso 1
  es reemplazable sin tocar el resto — y ahí sí aplicaría el estándar de
  estimar volumen → tokens → USD y confirmar antes.
