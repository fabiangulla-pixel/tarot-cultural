"""La capa de cábala: completa, coherente con el grafo y con el JSON de la app al día."""

import importlib.util
import json
import unittest
from pathlib import Path

from test_menores import ADIVINACION, VOSEO

AQUI = Path(__file__).parent
# Varios paquetes tienen un «construir»: este se carga por su ruta.
_spec = importlib.util.spec_from_file_location("cabala_construir", AQUI / "cabala" / "construir.py")
cabala = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(cabala)


class CabalaTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.d = cabala.construir()
        grafo = AQUI.parent / "app/src/main/assets/graph_seed.json"
        cls.nodos = {n["id"] for n in json.loads(grafo.read_text(encoding="utf-8"))["nodes"]}

    def test_el_arbol_esta_completo(self):
        self.assertEqual(list(range(1, 11)), sorted(s["number"] for s in self.d["sefirot"]))
        self.assertEqual(list(range(11, 33)), sorted(p["number"] for p in self.d["paths"]))
        self.assertEqual(22, len({p["letter"] for p in self.d["paths"]}))
        self.assertEqual(22, len({p["card"] for p in self.d["paths"]}))
        sefirot = {s["id"] for s in self.d["sefirot"]}
        for p in self.d["paths"]:
            self.assertLessEqual({p["from"], p["to"]}, sefirot)

    def test_letras_tres_madres_siete_dobles_doce_simples(self):
        clases = [x["kind"] for x in self.d["letters"]]
        self.assertEqual([3, 7, 12], [clases.count(c) for c in ("madre", "doble", "simple")])

    def test_los_dos_sistemas_solo_coinciden_en_el_mundo(self):
        iguales = [x["id"] for x in self.d["letters"] if x["leviCard"] == x["goldenDawnCard"]]
        self.assertEqual(["tav"], iguales)

    def test_las_78_cartas_tienen_lectura_y_sus_nodos_existen(self):
        self.assertEqual(78, len(self.d["cards"]))
        for cid, c in self.d["cards"].items():
            self.assertIn(c["focus"], self.nodos, cid)
            self.assertTrue(c["sections"], cid)
            for f in c["facts"]:
                self.assertIn(f["node"], self.nodos, f"{cid}: {f['label']}")

    def test_sin_voseo_ni_adivinacion(self):
        texto = json.dumps(self.d, ensure_ascii=False)
        self.assertIsNone(VOSEO.search(texto), VOSEO.search(texto))
        self.assertIsNone(ADIVINACION.search(texto), ADIVINACION.search(texto))

    def test_waite_no_adopta_las_letras(self):
        """La app llegó a decir que Waite siguió el reparto de la Golden Dawn: es falso."""
        fuente = (AQUI / "fuentes" / "capa_esoterica.py").read_text(encoding="utf-8")
        self.assertNotIn("sistema que siguieron Waite", fuente)

    def test_el_json_de_la_app_esta_al_dia(self):
        actual = json.loads(cabala.SALIDA.read_text(encoding="utf-8"))
        self.assertEqual(self.d, actual, "python corpus_pipeline/cabala/construir.py")


if __name__ == "__main__":
    unittest.main()
