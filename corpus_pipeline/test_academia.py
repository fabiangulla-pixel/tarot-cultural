"""Validador de las notas «Según la academia» (con notas sintéticas, sin el material privado)."""

import json
import tempfile
import unittest
from pathlib import Path

from fuentes.cargar_academia import cargar, ids_validos, validar

VALIDOS = {"the_moon", "the_sun"}


class TestValidar(unittest.TestCase):
    def test_nota_correcta(self):
        self.assertEqual(validar({"cardId": "the_moon", "classNotes": ["La Luna."]}, VALIDOS), [])

    def test_rechaza_cardid_desconocido(self):
        self.assertTrue(validar({"cardId": "la_luna", "classNotes": ["x"]}, VALIDOS))

    def test_rechaza_lista_vacia_o_parrafo_vacio(self):
        self.assertTrue(validar({"cardId": "the_moon", "classNotes": []}, VALIDOS))
        self.assertTrue(validar({"cardId": "the_moon", "classNotes": ["  "]}, VALIDOS))

    def test_rechaza_datos_personales_y_citas_de_clase(self):
        for texto in (
            "Llamen al 300 123 4567.",
            "Escriban a alguien@correo.com.",
            "Como se dijo en el minuto 12.",
            "En la clase 3 vimos.",
            "Mirá la carta, vos sabés.",
        ):
            with self.subTest(texto=texto):
                self.assertTrue(validar({"cardId": "the_moon", "classNotes": [texto]}, VALIDOS))

    def test_cargar_exige_nombre_de_archivo_igual_al_cardid(self):
        with tempfile.TemporaryDirectory() as d:
            Path(d, "the_sun.json").write_text(
                json.dumps({"cardId": "the_moon", "classNotes": ["x"]}), encoding="utf-8"
            )
            with self.assertRaises(ValueError):
                cargar(Path(d), VALIDOS)

    def test_ids_validos_son_las_78_cartas(self):
        self.assertEqual(len(ids_validos()), 78)


if __name__ == "__main__":
    unittest.main()
