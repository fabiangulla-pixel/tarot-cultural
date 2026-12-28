# Reconocimiento multimazo (decisión del usuario, 27-dic-2026)

> «Nuestra app igual debe identificar los otros mazos, como el Osho, el Thoth,
> etc. El Rider-Waite, por ser el más popular, tendrá más contenido, pero los
> demás también deben servir. Esos son nuestros DLC (además de la expansión de
> reimaginaciones del Rider).»

## Qué cambia

Hasta ahora el objetivo era uno solo: reconocer la carta del Rider-Waite en
cualquier reimaginación (el «cover»). Ahora hay **dos productos de
reconocimiento**, y piden métodos distintos:

| | Modo A · mazo conocido (DLC) | Modo B · reimaginación desconocida |
|---|---|---|
| Ejemplos | Thoth, Osho Zen, Marsella, Visconti, cada DLC | mazos de artistas que siguen las escenas del RWS |
| Qué hay en la foto | **la misma ilustración** que tenemos de referencia | otra versión de la misma composición |
| Método | tipo Shazam: identificar el mazo y luego buscar por parecido entre **sus** 78 referencias | el modelo afinado actual (SigLIP2), que aprendió la composición |
| Iconografía propia (Osho, Thoth) | no importa: se compara contra el propio mazo | no sirve: no son reimaginaciones del RWS |
| Precisión esperable | muy alta, porque es la misma imagen | la que estamos midiendo (64/88 en las 78) |

**Consecuencia práctica:** el modo A no necesita entrenar un modelo por mazo.
Basta con el codificador (el afinado o el base) más una galería de vectores por
DLC. Añadir un mazo = calcular 78 vectores y una tabla de correspondencias. Por
eso escala como modelo de negocio.

## Flujo propuesto en la app

1. Foto → vector.
2. ¿A qué mazo instalado se parece? Se busca el vecino más cercano entre todas
   las galerías de los DLC instalados, con un umbral de confianza.
3. Si supera el umbral: modo A, carta = la del vecino dentro de ese mazo.
4. Si no lo supera: modo B, el clasificador RWS da la carta canónica, más el
   rótulo por OCR, que ya existe.
5. El usuario puede fijar el mazo a mano («estoy usando el Thoth») y saltarse el
   paso 2.

## Tabla de correspondencias por mazo

Cada DLC necesita un archivo que relacione sus cartas con el `card_id` canónico
y diga qué contenido propio tiene. Hay que **verificar cada mazo con fuente; no
inventar**:

- **Thoth:** cambia nombres (Lust por Strength, Adjustment por Justice, Art por
  Temperance, Aeon por Judgement) y numeración (VIII y XI intercambiados respecto
  al RWS), y su corte es Knight/Queen/Prince/Princess.
- **Osho Zen:** renombra todos los mayores y los palos (Fuego, Agua, Nubes,
  Arcoíris), y tiene una carta extra («The Master») sin equivalente en el RWS.
  Hace falta permitir cartas sin `card_id` canónico.
- **Marsella:** menores no ilustrados (pips). Aquí el modo A es justo lo que
  sirve, porque el modelo B no los distingue bien.

La ficha de una carta de DLC = capa canónica (historia común) + capa del mazo
(nombre, autor, simbolismo propio, con fuente).

## Derechos (sin cambios en la regla)

- Thoth (pinturas de Frieda Harris, muerta en 1962) y Osho Zen tienen derechos
  vigentes. **Para venderlos como DLC hace falta licencia del editor**, y eso
  incluye la galería de referencia, aunque solo se guarden vectores. Encaja con
  el «mazo patrocinado» de `C:\dev\arcanapp_negocio`.
- Mientras no haya licencia, sus imágenes sirven **solo para medir** en el PC,
  nunca en el repo ni en la app.
- Marsella, Visconti, Sola Busca, Etteilla y Oswald Wirth son de dominio público:
  pueden ser los primeros DLC (o gratuitos).

## Cómo medirlo

- **Modo A:** galería = escaneo de referencia de un mazo; consulta = **fotos** de
  ese mismo mazo físico. Primer caso disponible: el RWS alemán de Roboflow
  (`C:\dev\arcanapp_vision\prueba_sellada\roboflow_de`) contra los escaneos RWS
  de Commons. Es la edición alemana, recoloreada, así que es una prueba algo más
  dura que la real. Es la prueba sellada: se mide una vez y el protocolo se
  decide antes.
- **Identificación del mazo:** con varias galerías cargadas, medir cuántas veces
  se elige el mazo correcto y cuántas veces una carta de una reimaginación
  desconocida cae por error en un DLC (falsos positivos del modo A). Ahí se fija
  el umbral.
- Osho Zen y Voodoo (en `validacion_hf`) sirven para la identificación del mazo
  y como galería de prueba, no como reimaginaciones del RWS.
- Criterio propuesto para el modo A (decisión del usuario pendiente): ≥95 % de
  acierto en primera opción en fotos de un mazo conocido.
