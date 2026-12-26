"""Tests de las fichas de los 56 arcanos menores (fuentes/ -> seed_minors.json)."""

import json
import re
import unittest

from arcanos import IDS_MENORES
from fuentes.generar_menores import CAMPOS, DESTINO, generar, serializar
from narrador import temas_de_ficha

# Solo formas inequívocas de voseo: "mira" (él mira) es neutro; "mirá" no.
VOSEO = re.compile(r"\b(vos|tenés|sabés|podés|querés|mirá|fijate|fijá|che)\b", re.I)
ADIVINACION = re.compile(
    r"al derecho|invertida|en el amor|presagia|augura|significado adivinatorio|tirada",
    re.I,
)
LISTAS = [c for c in CAMPOS if c not in ("cardId", "canonicalName", "longDescription",
                                          "academicSummary")]  # fmt: skip


class TestFichasMenores(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.fichas = generar()

    def test_56_ids_exactos_y_unicos(self):
        self.assertEqual([f["cardId"] for f in self.fichas], IDS_MENORES)

    def test_esquema_exacto(self):
        for f in self.fichas:
            self.assertEqual(list(f), CAMPOS, f["cardId"])
            for campo in LISTAS:
                self.assertIsInstance(f[campo], list)
                self.assertTrue(f[campo], f"{f['cardId']}: {campo} vacío")
                self.assertTrue(all(isinstance(x, str) and x.strip() for x in f[campo]))
            self.assertGreater(len(f["longDescription"].split()), 40, f["cardId"])
            self.assertTrue(f["academicSummary"].strip())

    def test_nombres_canonicos(self):
        por_id = {f["cardId"]: f for f in self.fichas}
        self.assertEqual(por_id["page_of_pentacles"]["canonicalName"], "Sota de Oros")
        self.assertEqual(por_id["knight_of_wands"]["canonicalName"], "Caballo de Bastos")
        self.assertIn("Deux d'Épée", por_id["two_of_swords"]["alternativeNames"])
        self.assertIn("Ten of Cups", por_id["ten_of_cups"]["alternativeNames"])

    def test_sin_voseo_ni_adivinacion(self):
        for f in self.fichas:
            texto = json.dumps(f, ensure_ascii=False)
            self.assertIsNone(VOSEO.search(texto), f["cardId"])
            self.assertIsNone(ADIVINACION.search(texto), f["cardId"])

    def test_cada_ficha_alimenta_el_motor_narrativo(self):
        # el motor detecta temas por palabras del léxico: cada ficha debe dar al menos dos
        for f in self.fichas:
            temas = temas_de_ficha(f)
            self.assertGreaterEqual(len(temas), 2, f"{f['cardId']}: {temas}")

    def test_asset_de_la_app_esta_al_dia(self):
        self.assertTrue(DESTINO.exists(), "correr: python -m fuentes.generar_menores")
        self.assertEqual(
            DESTINO.read_text(encoding="utf-8"),
            serializar(self.fichas),
            "seed_minors.json desactualizado: python -m fuentes.generar_menores",
        )


if __name__ == "__main__":
    unittest.main()
