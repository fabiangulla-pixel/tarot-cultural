"""Tests del prototipo narrativo (espejo de NarrativeEngineTest.kt)."""

import json
import unittest
from pathlib import Path

from narrador import construir_narrativa, contrastes, temas_compartidos, temas_de_ficha

SEMILLA = Path(__file__).resolve().parent.parent / "app/src/main/assets/seed_knowledge.json"
FICHAS = {f["cardId"]: f for f in json.loads(SEMILLA.read_text(encoding="utf-8"))}


class TestNarrador(unittest.TestCase):
    def test_semilla_completa(self):
        self.assertEqual(len(FICHAS), 22)

    def test_temas_comunes_torre_estrella(self):
        temas = {
            "the_tower": temas_de_ficha(FICHAS["the_tower"]),
            "the_star": temas_de_ficha(FICHAS["the_star"]),
        }
        self.assertTrue(temas_compartidos(temas))

    def test_contraste_orden_caida(self):
        temas = {
            "the_emperor": temas_de_ficha(FICHAS["the_emperor"]),
            "the_tower": temas_de_ficha(FICHAS["the_tower"]),
        }
        pares = contrastes(temas)
        self.assertTrue(
            ("orden", "caida") in pares or ("caida", "orden") in pares,
            f"pares: {pares}",
        )

    def test_narrativa_tres_cartas_ordenada(self):
        n = construir_narrativa([FICHAS["the_star"], FICHAS["the_fool"], FICHAS["the_tower"]])
        texto = n["narrativa"]
        self.assertLess(texto.index("El Loco"), texto.index("La Torre"))
        self.assertLess(texto.index("La Torre"), texto.index("La Estrella"))
        self.assertTrue(1 <= len(texto.split("\n\n")) <= 3)
        self.assertTrue(n["temas_conectivos"])

    def test_narrativa_anclada_en_hooks(self):
        n = construir_narrativa([FICHAS["the_fool"], FICHAS["the_tower"]])
        self.assertIn("camino de lo incierto", n["narrativa"])
        self.assertIn("cuánto costó la torre", n["narrativa"])

    def test_rechaza_una_carta(self):
        with self.assertRaises(ValueError):
            construir_narrativa([FICHAS["the_fool"]])

    def test_temas_conectivos_legibles(self):
        n = construir_narrativa([FICHAS["the_tower"], FICHAS["the_star"]])
        for tema in n["temas_conectivos"]:
            self.assertNotIn("_", tema)


if __name__ == "__main__":
    unittest.main()
