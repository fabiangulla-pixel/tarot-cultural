# Fuentes de las fichas de los arcanos menores

Las 56 fichas de los menores (`app/src/main/assets/seed_minors.json`) se generan
a partir de textos de dominio público y de redacción propia. No usan material
de cursos ni de repositorios sin licencia.

## Fuentes

| Fuente | Estado | Uso |
|---|---|---|
| A. E. Waite, *The Pictorial Key to the Tarot* (Londres, Rider, 1910-1911). Project Gutenberg n.º 43548: <https://www.gutenberg.org/ebooks/43548> | Dominio público. Waite murió en 1942: libre también en Colombia (vida + 80 años) desde 2023. | Solo la **descripción de la imagen** de cada carta, traducida y adaptada al español con redacción propia. Los significados adivinatorios ("Divinatory Meanings", "Reversed") se descartan al extraer. |
| Capa común por palo y por tipo de carta (`fuentes/capa_palos.py`) | Redacción propia | Hechos de historia de los naipes ampliamente establecidos: naipes mamelucos (mazo del palacio de Topkapi), noticias de naipes en Florencia y el alto Rin en 1377, trionfi en las cortes del norte de Italia hacia 1440, mazo Sola Busca (c. 1490), menores de Marsella sin escena. |

**Imágenes:** los dibujos de Pamela Colman Smith (1909) no se empaquetan en la
app. Smith murió en 1951; en Colombia sus imágenes quedan libres desde el
1-ene-2032 (en EE. UU. y la UE ya lo son).

## Criterio editorial

- Mediación cultural, nunca adivinación: se describe la imagen y su contexto,
  no lo que "anuncia" la carta.
- Se conservan los comentarios de Waite sobre el **dibujo** aunque estén en su
  sección adivinatoria (p. ej. que la tumba y el ataúd sugirieron el diseño del
  Cuatro de Espadas). Se descartan los que son significados para una lectura.
- Español neutro (sin voseo). Una prueba automática lo verifica.

## Regenerar

Desde `corpus_pipeline`, con el venv del proyecto:

```bash
python -m fuentes.descargar_fuentes   # baja Waite (curl) y extrae las 56 descripciones
python -m fuentes.generar_menores     # arma app/src/main/assets/seed_minors.json
python -m unittest test_menores       # esquema, ids, voseo, adivinación, motor narrativo
```

Para corregir una ficha, editar `fuentes/menores_es.py` (lo propio de la carta)
o `fuentes/capa_palos.py` (lo común del palo) y volver a generar; la prueba
`test_asset_de_la_app_esta_al_dia` falla si el JSON quedó desactualizado.
