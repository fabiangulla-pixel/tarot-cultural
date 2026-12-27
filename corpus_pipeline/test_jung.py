"""La capa junguiana: textos completos, referencias válidas y JSON de la app al día."""

import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "jung"))

import construir  # noqa: E402


class CapaJungTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.datos = construir.construir()

    def test_las_78_cartas(self):
        self.assertEqual(78, len(self.datos["cards"]))

    def test_cada_mayor_tiene_cinco_apartados_largos(self):
        for cid in construir.MAYORES:
            secciones = self.datos["cards"][cid]["sections"]
            self.assertEqual(5, len(secciones), cid)
            self.assertIn("Lo que se discute", [s["title"] for s in secciones], cid)
            for s in secciones:
                self.assertGreater(len(s["text"]), 200, f"{cid}: {s['title']}")

    def test_la_corte_tiene_tipo_y_los_numeros_no(self):
        for cid in construir.MENORES:
            corte = cid.split("_of_")[0] in {"page", "knight", "queen", "king"}
            self.assertEqual(corte, "type" in self.datos["cards"][cid], cid)
            self.assertGreater(len(self.datos["cards"][cid]["text"]), 150, cid)

    def test_las_fuentes_son_de_jung(self):
        for a in self.datos["archetypes"].values():
            self.assertTrue(a["source"].startswith("C. G. Jung, "), a)
            self.assertIn("Obra completa, vol.", a["source"])

    def test_ensayos_viaje_y_critica(self):
        ids = [e["id"] for e in self.datos["essays"]]
        for esperado in ["jung", "viaje", "alquimia", "tipos", "critica"]:
            self.assertIn(esperado, ids)
        viaje = next(e for e in self.datos["essays"] if e["id"] == "viaje")
        cartas = [c for s in viaje["sections"] for c in s.get("cards", [])]
        self.assertEqual(sorted(construir.MAYORES), sorted(cartas))
        self.assertGreaterEqual(len(self.datos["bibliography"]), 8)

    def test_el_json_de_la_app_esta_al_dia(self):
        actual = json.loads(construir.SALIDA.read_text(encoding="utf-8"))
        self.assertEqual(
            self.datos, actual, "jung.json desactualizado: python corpus_pipeline/jung/construir.py"
        )


if __name__ == "__main__":
    unittest.main()
