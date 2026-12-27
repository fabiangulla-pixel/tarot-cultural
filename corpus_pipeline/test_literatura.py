"""La capa de literatura y cultura popular: fichas completas y JSON de la app al día."""

import importlib.util
import json
import unittest
from pathlib import Path

_spec = importlib.util.spec_from_file_location(
    "construir_literatura", Path(__file__).parent / "literatura" / "construir.py"
)
construir = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(construir)


# Mayores sin obra literaria verificada todavía (solo JoJo): no se rellenan a ciegas.
PENDIENTES = {"the_high_priestess", "justice", "strength", "temperance", "the_sun"}


class CapaLiteraturaTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.datos = construir.construir()

    def test_sin_problemas(self):
        self.assertEqual([], construir.problemas(construir.obras()))

    def test_detecta_carta_inventada_y_campo_faltante(self):
        malo = "## x\ntitulo: T\nambito: popular\ncarta the_joker: no existe\n"
        errores = construir.problemas(construir.obras(malo))
        self.assertTrue(any("the_joker" in e for e in errores))
        self.assertTrue(any("falta «escena»" in e for e in errores))

    def test_escenas_y_papeles_con_cuerpo(self):
        for oid, w in self.datos["works"].items():
            self.assertGreater(len(w["scene"]), 200, oid)
        for cid, apariciones in self.datos["cards"].items():
            for a in apariciones:
                self.assertIn(a["work"], self.datos["works"], cid)
                self.assertGreater(len(a["role"]), 5, f"{cid} en {a['work']}")

    def test_jojo_cubre_las_22_mayores(self):
        con_jojo = {
            c for c, ap in self.datos["cards"].items() for a in ap if a["work"] == "jojo_stardust"
        }
        self.assertEqual(set(construir.MAYORES), con_jojo)

    def test_cultura_popular_variada_en_cada_mayor(self):
        # Pedido del usuario: no solo JoJo; varias artes (cine, series, juegos, música…).
        for cid in construir.MAYORES:
            pop = [
                self.datos["works"][a["work"]]
                for a in self.datos["cards"][cid]
                if self.datos["works"][a["work"]]["scope"] == "popular"
            ]
            self.assertGreaterEqual(len(pop), 3, cid)
            self.assertGreaterEqual(len({w["kind"] for w in pop}), 2, cid)

    def test_cada_mayor_tiene_alguna_obra_que_no_es_jojo(self):
        for cid in construir.MAYORES:
            otras = [a for a in self.datos["cards"][cid] if a["work"] != "jojo_stardust"]
            if cid in PENDIENTES:
                continue
            self.assertTrue(otras, cid)

    def test_el_json_de_la_app_esta_al_dia(self):
        actual = json.loads(construir.SALIDA.read_text(encoding="utf-8"))
        self.assertEqual(
            self.datos,
            actual,
            "literatura.json desactualizado: python corpus_pipeline/literatura/construir.py",
        )


if __name__ == "__main__":
    unittest.main()
