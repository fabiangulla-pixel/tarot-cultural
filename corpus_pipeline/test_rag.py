"""Tests de la lógica pura del RAG (sin modelos ni red)."""

import unittest

from indexar_rag import (
    clase_de,
    diapositiva_en_pantalla,
    fragmentar,
    mmss,
    texto_diapositiva,
)


def seg(t0, t1, texto="x"):
    return {"text": texto, "start_ms": t0 * 1000, "end_ms": t1 * 1000}


class TestFragmentar(unittest.TestCase):
    def test_ventanas_con_solape_de_un_segmento(self):
        segs = [seg(0, 20, "a"), seg(20, 46, "b"), seg(46, 60, "c"), seg(60, 95, "d")]
        frags = fragmentar(segs, ventana_ms=45_000)
        self.assertEqual(frags[0]["texto"], "a b")
        # el último segmento de una ventana abre la siguiente
        self.assertTrue(frags[1]["texto"].startswith("b"))
        self.assertEqual(frags[-1]["fin_ms"], 95_000)

    def test_cola_corta_no_se_pierde(self):
        frags = fragmentar([seg(0, 10, "a"), seg(10, 12, "b")], ventana_ms=45_000)
        self.assertEqual(len(frags), 1)
        self.assertEqual(frags[0]["texto"], "a b")

    def test_ignora_vacios(self):
        self.assertEqual(fragmentar([seg(0, 5, "  ")]), [])


class TestDiapositivaEnPantalla(unittest.TestCase):
    def test_elige_mayor_solape(self):
        diapos = [
            {"archivo": "a", "inicio_ms": 0, "fin_ms": 30_000},
            {"archivo": "b", "inicio_ms": 30_000, "fin_ms": 120_000},
        ]
        self.assertEqual(diapositiva_en_pantalla(20_000, 70_000, diapos)["archivo"], "b")

    def test_sin_solape(self):
        diapos = [{"archivo": "a", "inicio_ms": 0, "fin_ms": 1_000}]
        self.assertIsNone(diapositiva_en_pantalla(5_000, 9_000, diapos))


class TestTextoDiapositiva(unittest.TestCase):
    def test_limpia_ruido_de_zoom_y_reloj(self):
        d = {
            "titulo": "Tarot de Marsella",
            "texto_visible": (
                "Le Soleil 2026-03-02 16:47:38 app.zoom.us está compartiendo tu pantalla"
            ),
            "obras": [{"rotulo": "Le Soleil", "baraja_o_autor": "Conver", "epoca": "1760"}],
            "descripcion_visual": "Dos niños bajo el sol.",
        }
        t = texto_diapositiva(d)
        self.assertNotIn("2026-03-02", t)
        self.assertNotIn("zoom", t.lower())
        self.assertIn("Conver", t)
        self.assertIn("Tarot de Marsella", t)


class TestUtilidades(unittest.TestCase):
    def test_clase_de(self):
        self.assertEqual(clase_de("Tarot_s10.transcripcion"), "s10")

    def test_mmss(self):
        self.assertEqual(mmss(65_000), "1:05")
        self.assertEqual(mmss(3_725_000), "1:02:05")
        self.assertEqual(mmss(None), "?")


class TestCitas(unittest.TestCase):
    def test_detecta_cita_mal_copiada(self):
        from consultar import citas_invalidas

        evidencia = [
            {"clase": "s2", "inicio_ms": 4_908_000},
            {"clase": "s5", "inicio_ms": 1_982_000},
        ]
        respuesta = "Boecio [s2 1:21:48] y la diosa [s5 33:02], luego [s2 21:48]."
        self.assertEqual(citas_invalidas(respuesta, evidencia), ["[s2 21:48]"])


if __name__ == "__main__":
    unittest.main()
