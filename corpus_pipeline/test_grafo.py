"""Grafo de conocimiento: integridad, idempotencia, desacuerdos, curaduría y privacidad."""

import copy
import json
import tempfile
import unittest
from pathlib import Path

from grafo.construir import DESTINO, cartas_validas, generar, serializar
from grafo.modelo import validar
from grafo.proponer import marca, proponer

CARTAS = cartas_validas()


class TestGrafoPublicado(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.g = generar()

    def test_es_valido(self):
        self.assertEqual(validar(self.g, CARTAS), [])

    def test_generar_dos_veces_da_lo_mismo_y_el_asset_esta_al_dia(self):
        self.assertEqual(serializar(generar()), serializar(self.g))
        self.assertEqual(DESTINO.read_text(encoding="utf-8"), serializar(self.g))

    def test_sin_nodos_de_carta_en_el_archivo(self):
        self.assertFalse([n for n in self.g["nodes"] if n["type"] == "card"])

    def test_todas_las_cartas_tienen_alguna_relacion(self):
        con_relacion = {
            a[k].split(":", 1)[1]
            for a in self.g["assertions"]
            for k in ("from", "to")
            if a[k].startswith("card:")
        }
        self.assertEqual(con_relacion, CARTAS)

    def test_desacuerdo_entre_tradiciones_se_conserva_sin_fusionar(self):
        loco = {
            (a["tradition"], a["to"])
            for a in self.g["assertions"]
            if a["from"] == "card:the_fool" and a["type"] == "letra_hebrea"
        }
        self.assertEqual(
            loco,
            {
                ("golden_dawn", "letter:alef"),
                ("levi", "letter:shin"),
                ("mellet", "letter:tav"),
            },
        )

    def test_toda_afirmacion_de_fuente_cita_una_obra_publica(self):
        obras = {n["id"]: n for n in self.g["nodes"] if n["type"] == "work"}
        for a in self.g["assertions"]:
            if a["origin"] == "fuente":
                self.assertTrue(a["evidence"], a["id"])
                for ev in a["evidence"]:
                    self.assertNotEqual(obras[ev["work"]]["rights"], "privado")

    def test_las_letras_de_levi_dicen_la_pagina(self):
        levi = [
            a
            for a in self.g["assertions"]
            if a["tradition"] == "levi" and a["type"] == "letra_hebrea"
        ]
        self.assertEqual(22, len(levi))
        for a in levi:
            self.assertRegex(a["evidence"][0]["locator"], r"p\. \d+", a["id"])

    def test_el_arquetipo_nunca_pasa_por_documentado(self):
        """Jung no escribió sobre cada carta: la lectura es posterior y va sin cita."""
        arquetipos = [a for a in self.g["assertions"] if a["type"] == "arquetipo"]
        self.assertTrue(arquetipos)
        for a in arquetipos:
            self.assertEqual(([], "curaduria"), (a["evidence"], a["origin"]), a["id"])

    def test_cada_corte_tiene_su_familia(self):
        hijos = [a for a in self.g["assertions"] if a["type"] == "hijo_de"]
        tronos = [a for a in self.g["assertions"] if a["type"] == "trono_de"]
        self.assertEqual(4, len(tronos))
        self.assertTrue(hijos)
        for a in hijos + tronos:
            palos = {a[lado].rsplit("_", 1)[1] for lado in ("from", "to")}
            self.assertEqual(1, len(palos), a["id"])

    def test_obras_generales_no_crean_relaciones(self):
        destinos = {a["to"] for a in self.g["assertions"] if a["type"] == "estudiada_en"}
        self.assertNotIn("work:w_mayores", destinos)
        self.assertNotIn("work:dummett", destinos)


class TestValidador(unittest.TestCase):
    def setUp(self):
        self.g = copy.deepcopy(generar())

    def test_detecta_extremo_inexistente(self):
        self.g["assertions"][0]["to"] = "letter:no_existe"
        self.assertTrue(validar(self.g, CARTAS))

    def test_detecta_id_repetido(self):
        self.g["assertions"].append(copy.deepcopy(self.g["assertions"][0]))
        self.assertTrue(any("repetida" in e for e in validar(self.g, CARTAS)))

    def test_detecta_fuente_sin_evidencia(self):
        a = next(a for a in self.g["assertions"] if a["origin"] == "fuente")
        a["evidence"] = []
        self.assertTrue(any("sin evidencia" in e for e in validar(self.g, CARTAS)))

    def test_rechaza_material_privado(self):
        self.g["nodes"].append(
            {"id": "fragment:x", "type": "fragment", "label": "Clase", "rights": "privado"}
        )
        self.g["assertions"][0]["evidence"] = [{"work": "fragment:x", "locator": "1:00"}]
        self.assertTrue(any("privado" in e for e in validar(self.g, CARTAS)))

    def test_detecta_tipo_de_extremo_equivocado(self):
        a = next(a for a in self.g["assertions"] if a["type"] == "letra_hebrea")
        a["to"] = "sefira:keter"
        self.assertTrue(validar(self.g, CARTAS))


class TestCuraduria(unittest.TestCase):
    def _archivo(self, d, estado):
        ruta = Path(d, "c.json")
        ruta.write_text(
            json.dumps(
                {
                    "nodes": [],
                    "assertions": [
                        {
                            "id": "curaduria:tiene_simbolo:x",
                            "type": "estudiada_en",
                            "from": "card:the_moon",
                            "to": "work:ripa",
                            "directed": True,
                            "tradition": None,
                            "deck": None,
                            "evidence": [{"work": "work:ripa", "locator": None}],
                            "status": estado,
                            "origin": "curaduria",
                            "version": 1,
                        }
                    ],
                }
            ),
            encoding="utf-8",
        )
        return ruta

    def test_solo_entra_lo_revisado(self):
        with tempfile.TemporaryDirectory() as d:
            for estado, entra in (("propuesta", False), ("rechazada", False), ("revisada", True)):
                g = generar(self._archivo(d, estado))
                ids = {a["id"] for a in g["assertions"]}
                self.assertEqual("curaduria:tiene_simbolo:x" in ids, entra, estado)


class TestPropuestas(unittest.TestCase):
    FILAS = [
        ("Tarot_s7#h1", "s7", 754000, ["the_moon", "the_sun"]),
        ("Tarot_s7#h2", "s7", 3_700_000, ["the_sun", "the_moon", "judgement"]),
        ("Tarot_s1#d29", "s1", 0, [f"c{i}" for i in range(22)]),
        ("Tarot_s2#h3", "s2", None, ["the_world"]),
    ]

    def test_propone_pares_con_su_evidencia_y_sin_publicar(self):
        g = proponer(self.FILAS)
        par = next(a for a in g["assertions"] if a["id"].endswith("card:the_moon->card:the_sun"))
        self.assertEqual(par["status"], "propuesta")
        self.assertEqual(par["origin"], "inferencia")
        self.assertEqual([e["locator"] for e in par["evidence"]], ["12:34", "1:01:40"])
        self.assertTrue(all(n["rights"] == "privado" for n in g["nodes"]))

    def test_ignora_diapositivas_con_demasiadas_cartas_y_fragmentos_de_una(self):
        g = proponer(self.FILAS)
        self.assertEqual(len(g["assertions"]), 3)

    def test_las_propuestas_no_pasan_el_validador_de_publicacion(self):
        g = proponer(self.FILAS[:2])
        self.assertTrue(any("privado" in e for e in validar(g, CARTAS)))

    def test_marca_de_tiempo(self):
        self.assertIsNone(marca(None))
        self.assertEqual(marca(61_000), "1:01")


if __name__ == "__main__":
    unittest.main()
