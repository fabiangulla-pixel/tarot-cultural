"""Lupa de símbolos: Libro T, tipos de fuente, motivos y comparación."""

import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "simbolos"))

import construir_lupa  # noqa: E402
import extraer_libro_t  # noqa: E402


class LibroTTest(unittest.TestCase):
    def test_decanatos_conocidos(self):
        d = extraer_libro_t.decanatos()
        self.assertEqual(36, len(d))
        # Comprobados contra el Libro T: el ciclo empieza en Leo y Marte se repite en Aries.
        self.assertEqual(("Saturno", "Leo"), d["five_of_wands"])
        self.assertEqual(("Marte", "Piscis"), d["ten_of_cups"])
        self.assertEqual(("Marte", "Aries"), d["two_of_wands"])
        self.assertEqual(("el Sol", "Géminis"), d["ten_of_swords"])
        self.assertEqual(("la Luna", "Cáncer"), d["four_of_cups"])

    def test_lee_titulos_con_errores_de_ocr(self):
        texto = (
            "XL\nTHE LORD OF SWIFTNESS \nExght of Wands or Torches\n\n"
            "THE LORD OF LOVE\nTwo of Chalices\n"
        )
        d = extraer_libro_t.extraer(texto)
        self.assertEqual("The Lord of Swiftness", d["eight_of_wands"]["titulo_en"])
        self.assertEqual("Señor del Amor", d["two_of_cups"]["titulo_es"])
        self.assertEqual("Loss in Pleasure", extraer_libro_t._titulo("LOSS IN PLEASURE"))

    def test_libro_t_completo(self):
        datos = json.loads((construir_lupa.AQUI / "libro_t.json").read_text(encoding="utf-8"))
        self.assertEqual(set(extraer_libro_t.decanatos()), set(datos))


class LupaTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        waite, cls.lotes = construir_lupa.cargar()
        cls.errores = construir_lupa.validar(waite, cls.lotes)
        cls.libro_t = json.loads((construir_lupa.AQUI / "libro_t.json").read_text(encoding="utf-8"))
        cls.datos = construir_lupa.construir(cls.lotes, cls.libro_t)

    def test_valida(self):
        self.assertEqual([], self.errores)
        self.assertEqual([], construir_lupa.validar_extras(self.lotes, self.libro_t))

    def test_ninguna_carta_con_menos_de_cuatro_simbolos(self):
        for cid, c in self.datos["cards"].items():
            self.assertGreaterEqual(len(c["spots"]), 4, cid)

    def test_tipo_y_fuente_de_cada_simbolo(self):
        for cid, c in self.datos["cards"].items():
            for s in c["spots"]:
                if s["kind"] == "waite":
                    self.assertTrue(s["quote"], cid)
                    self.assertIn("Waite", s["source"], cid)
                else:
                    self.assertEqual("", s["quote"], cid)
                if s["kind"] == "comparacion":
                    self.assertTrue(s["source"].startswith(construir_lupa.COMPARACION), cid)

    def test_motivos_conocidos(self):
        nombres = self.datos["motifs"]
        for c in self.datos["cards"].values():
            for s in c["spots"]:
                if s["motif"]:
                    self.assertIn(s["motif"], nombres)

    def test_motivo_por_titulo(self):
        self.assertEqual("sol", construir_lupa.motivo("El sol"))
        self.assertEqual("leon", construir_lupa.motivo("Los leones del trono"))
        self.assertEqual("agua", construir_lupa.motivo("El trono sobre el mar"))
        self.assertIsNone(construir_lupa.motivo("El hombre"))
        # «solo», «consola»: el sol no se cuela por subcadena.
        self.assertIsNone(construir_lupa.motivo("El consolador"))

    def test_golden_dawn_solo_en_numeradas(self):
        for cid, c in self.datos["cards"].items():
            numerada = cid.split("_of_")[0] in extraer_libro_t.NUMEROS
            self.assertEqual(
                numerada and cid != "wheel_of_fortune", c["goldenDawn"] is not None, cid
            )
        gd = self.datos["cards"]["ten_of_swords"]["goldenDawn"]
        self.assertIn("decanato del Sol en Géminis", gd["text"])

    def test_comparacion_por_carta(self):
        self.assertEqual("conver-1760", self.datos["cards"]["the_fool"]["compare"]["deckId"])
        self.assertEqual("sola-busca", self.datos["cards"]["ace_of_cups"]["compare"]["deckId"])
        self.assertIn(
            "casi literalmente", self.datos["cards"]["three_of_swords"]["compare"]["note"]
        )


if __name__ == "__main__":
    unittest.main()
