"""Tesauro y fichas simbólicas: completas, coherentes y capaces de distinguir cartas."""

import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "simbolos"))

import fichas  # noqa: E402


class FichasSimbolicasTest(unittest.TestCase):
    def test_sin_problemas(self):
        self.assertEqual([], fichas.validar())

    def test_ids_del_tesauro_unicos_y_con_frase_para_el_detector(self):
        t = fichas.tesauro()
        for sid, x in t.items():
            self.assertRegex(sid, r"^[a-z_]+$")
            self.assertTrue(x["en"] and x["es"], sid)

    def test_iconclass_solo_con_su_descripcion(self):
        for sid, x in fichas.tesauro().items():
            self.assertEqual(bool(x["iconclass"]), bool(x["iconclass_en"]), sid)

    def test_los_esenciales_distinguen_cada_carta(self):
        f = fichas.fichas()
        for trad in fichas.TRADICIONES:
            vistos = {}
            for c in fichas.MAYORES:
                clave = frozenset(s for s, e in f[c][trad] if e)
                self.assertNotIn(
                    clave, vistos, f"{trad}: {c} y {vistos.get(clave)} comparten esenciales"
                )
                vistos[clave] = c


if __name__ == "__main__":
    unittest.main()
