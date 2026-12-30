"""El capítulo de Egipto y el mazo Thoth: completo, con fuentes y acorde con la red."""

import json
import unittest
from pathlib import Path

from egipto import construir as egipto
from test_menores import ADIVINACION, VOSEO

ASSETS = Path(__file__).parents[1] / "app/src/main/assets"


class EgiptoTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.d = egipto.construir()
        cls.grafo = json.loads((ASSETS / "graph_seed.json").read_text(encoding="utf-8"))
        cls.nodos = {n["id"] for n in cls.grafo["nodes"]}

    def test_los_22_mayores_tienen_su_carta_thoth(self):
        con_thoth = {c for c, x in self.d["cards"].items() if "thoth" in x}
        self.assertEqual(set(egipto.NOMBRE_MAYOR), con_thoth)

    def test_cada_dios_tiene_nodo_fuente_y_lamina(self):
        for g in self.d["gods"]:
            self.assertIn(f"deity:{g['id']}", self.nodos)
            self.assertTrue(g["source"], g["id"])
            self.assertTrue(g["recognize"], g["id"])
            if "piece" in g:
                self.assertTrue((ASSETS / "taller" / f"{g['piece']}.webp").exists(), g["id"])

    def test_las_piezas_del_taller_enlazan_dioses_que_existen(self):
        piezas = json.loads((ASSETS / "taller/piezas.json").read_text(encoding="utf-8"))["pieces"]
        dioses = {n for p in piezas for n in p["nodes"] if n.startswith("deity:")}
        self.assertLessEqual(dioses, self.nodos)

    def test_la_red_dice_lo_mismo_que_la_ficha(self):
        en_red = {
            (a["from"][5:], a["to"][6:])
            for a in self.grafo["assertions"]
            if a["type"] == "evoca_dios"
        }
        en_ficha = {(c, g["id"]) for g in self.d["gods"] for c in g["cards"]}
        self.assertEqual(en_ficha, en_red)

    def test_todo_dicho_lleva_su_lugar(self):
        for c, x in self.d["cards"].items():
            for v in x["voices"]:
                self.assertTrue(v["source"], c)
                self.assertTrue(v["text"], c)

    def test_no_se_presenta_el_origen_egipcio_como_cierto(self):
        self.assertIn("No es verdad", self.d["intro"][0])

    def test_sin_voseo_ni_adivinacion(self):
        texto = json.dumps(self.d, ensure_ascii=False)
        self.assertIsNone(VOSEO.search(texto), VOSEO.search(texto))
        self.assertIsNone(ADIVINACION.search(texto), ADIVINACION.search(texto))

    def test_el_json_de_la_app_esta_al_dia(self):
        self.assertEqual(
            egipto.SALIDA.read_text(encoding="utf-8"),
            egipto.serializar(self.d),
            "python corpus_pipeline/egipto/construir.py",
        )


if __name__ == "__main__":
    unittest.main()
