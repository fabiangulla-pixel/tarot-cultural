"""El archivo de la app debe salir del generador, y los textos no deben prometer nada."""

import json
import re
import unittest

from tiradas.construir import SALIDA, construir


class TiradasTest(unittest.TestCase):
    def test_el_archivo_de_la_app_esta_al_dia(self):
        self.assertEqual(json.loads(SALIDA.read_text(encoding="utf-8")), construir())

    def test_no_interpreta_la_suerte_de_quien_lee(self):
        texto = json.dumps(construir(), ensure_ascii=False)
        self.assertIsNone(
            re.search(r"\b(tu (suerte|futuro|destino)|te espera|baraja las)\b", texto)
        )


if __name__ == "__main__":
    unittest.main()
