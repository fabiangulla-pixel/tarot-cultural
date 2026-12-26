"""Tests de la capa de mitología, tradición esotérica y lecturas (78 fichas)."""

import json
import re
import unittest

from arcanos import IDS_MENORES
from fuentes import capa_esoterica as capa
from fuentes.enriquecer_mayores import DESTINO as SEMILLA_MAYORES
from fuentes.enriquecer_mayores import enriquecer, serializar
from fuentes.generar_menores import generar
from test_menores import ADIVINACION, VOSEO

CAMPOS_CAPA = ("mythologicalContexts", "esotericContexts", "furtherReading")
URL = re.compile(r"<(https://[^>\s]+)>$")
LETRAS = {
    "Álef", "Bet", "Guímel", "Dálet", "He", "Vav", "Zayin", "Jet", "Tet", "Yod", "Kaf",
    "Lámed", "Mem", "Nun", "Sámej", "Ayin", "Pe", "Tsadi", "Qof", "Resh", "Shin", "Tav",
}  # fmt: skip


class TestTablas(unittest.TestCase):
    def test_cada_sistema_usa_las_22_letras_una_vez(self):
        self.assertEqual(sorted(capa.LEVI.values()), sorted(LETRAS))
        self.assertEqual(sorted(v[0] for v in capa.GOLDEN_DAWN.values()), sorted(LETRAS))

    def test_senderos_11_a_32_entre_sefirot_validas(self):
        senderos = sorted(v[2] for v in capa.GOLDEN_DAWN.values())
        self.assertEqual(senderos, list(range(11, 33)))
        pares = set()
        for _, _, _, s1, s2 in capa.GOLDEN_DAWN.values():
            self.assertIn(s1, capa.SEFIROT)
            self.assertIn(s2, capa.SEFIROT)
            self.assertNotIn((s1, s2), pares)
            pares.add((s1, s2))

    def test_correspondencias_conocidas(self):
        self.assertEqual(capa.GOLDEN_DAWN["the_fool"][:3], ("Álef", "el elemento aire", 11))
        self.assertEqual(capa.GOLDEN_DAWN["the_world"][0], "Tav")
        self.assertEqual(capa.LEVI["the_magician"], "Álef")
        self.assertEqual(capa.LEVI["the_fool"], "Shin")

    def test_decanos_cubren_las_36_numeradas(self):
        numeradas = [
            c for c in IDS_MENORES if c.split("_of_")[0] in capa.RANGO_SEFIRA and "ace" not in c
        ]
        self.assertEqual(sorted(capa.DECANOS), sorted(numeradas))
        self.assertEqual(len(numeradas), 36)


class TestCapaEnLasFichas(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        mayores = json.loads(SEMILLA_MAYORES.read_text(encoding="utf-8"))
        cls.mayores = enriquecer(mayores)
        cls.fichas = cls.mayores + generar()
        cls.urls_validas = {u for _, u in capa.REFERENCIAS.values() if u}

    def test_78_fichas_con_la_capa_completa(self):
        self.assertEqual(len(self.fichas), 78)
        for f in self.fichas:
            for campo in CAMPOS_CAPA:
                self.assertTrue(f[campo], f"{f['cardId']}: {campo} vacío")
                self.assertTrue(all(isinstance(x, str) and x.strip() for x in f[campo]))
                self.assertEqual(len(f[campo]), len(set(f[campo])), f"{f['cardId']}: {campo}")

    def test_lecturas_externas_salen_del_catalogo(self):
        for f in self.fichas:
            self.assertGreaterEqual(len(f["furtherReading"]), 4, f["cardId"])
            for ref in f["furtherReading"]:
                m = URL.search(ref)
                if "<" in ref:
                    self.assertIsNotNone(m, ref)
                    self.assertIn(m.group(1), self.urls_validas, ref)

    def test_cada_mayor_nombra_su_letra_en_los_dos_sistemas(self):
        for f in self.mayores:
            cid = f["cardId"]
            texto = " ".join(f["esotericContexts"])
            self.assertIn(f"letra {capa.GOLDEN_DAWN[cid][0]}", texto, cid)
            self.assertIn(f"sendero {capa.GOLDEN_DAWN[cid][2]}", texto, cid)
            self.assertIn(capa.LEVI[cid], texto, cid)

    def test_sin_voseo_ni_adivinacion(self):
        for f in self.fichas:
            texto = json.dumps({c: f[c] for c in CAMPOS_CAPA}, ensure_ascii=False)
            self.assertIsNone(VOSEO.search(texto), f["cardId"])
            self.assertIsNone(ADIVINACION.search(texto), f["cardId"])

    def test_concordancia_de_genero(self):
        mal = re.compile(
            r"\b(los (copas|espadas)|las (bastos|oros)|del tierra|de el|a el)\b|"
            r"(sistema|asignó)[^.]*, (La|El|Los) [A-ZÁÉ]",
        )
        for f in self.fichas:
            for texto in f["mythologicalContexts"] + f["esotericContexts"]:
                self.assertIsNone(mal.search(texto), f"{f['cardId']}: {texto}")

    def test_semilla_de_mayores_esta_al_dia(self):
        self.assertEqual(
            SEMILLA_MAYORES.read_text(encoding="utf-8"),
            serializar(self.mayores),
            "seed_knowledge.json desactualizado: python -m fuentes.enriquecer_mayores",
        )


if __name__ == "__main__":
    unittest.main()
