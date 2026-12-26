"""Tests del pipeline de corpus (unittest, sin dependencias externas)."""

import unittest

from arcanos import (
    ALIAS_POR_ARCANO,
    IDS_MAYORES,
    IDS_MENORES,
    cartas_mencionadas,
    palo_de,
    plegar,
)
from segmentar import asignar_cartas, fusionar_bloques, procesar


class TestArcanos(unittest.TestCase):
    def test_plegado(self):
        self.assertEqual(plegar("  L'ÉTOILE  "), "l etoile")
        self.assertEqual(plegar("El Ermitaño"), "el ermitano")

    def test_menciones_multilingues(self):
        texto = "Comparamos Le Mat con La Torre y The Star."
        cartas = cartas_mencionadas(texto)
        self.assertIn("the_fool", cartas)
        self.assertIn("the_tower", cartas)
        self.assertIn("the_star", cartas)

    def test_sin_menciones(self):
        self.assertEqual(cartas_mencionadas("Una frase sin naipes."), [])

    def test_catalogo_completo_78(self):
        self.assertEqual(len(IDS_MAYORES), 22)
        self.assertEqual(len(IDS_MENORES), 56)
        self.assertEqual(len(ALIAS_POR_ARCANO), 78)

    def test_menores_multilingues(self):
        texto = "El As de Copas, el Ten of Swords, la Sota de Oros y el Deux d'Épée."
        cartas = cartas_mencionadas(texto)
        for esperado in ("ace_of_cups", "ten_of_swords", "page_of_pentacles", "two_of_swords"):
            self.assertIn(esperado, cartas)
        self.assertEqual(palo_de("page_of_pentacles"), "pentacles")
        self.assertIsNone(palo_de("the_sun"))
        self.assertIsNone(palo_de("wheel_of_fortune"))

    def test_ambiguos_en_habla(self):
        frase = "porque el mundo es mutable y la luna cambia"
        self.assertEqual(cartas_mencionadas(frase, aceptar_ambiguos=False), [])
        # si el fragmento habla de cartas, sí cuentan
        con_contexto = "en la carta de El Mundo aparece una mandorla"
        self.assertEqual(cartas_mencionadas(con_contexto, aceptar_ambiguos=False), ["the_world"])
        # contracción "del": la carta del mundo
        self.assertEqual(
            cartas_mencionadas("la carta del mundo habla de culminación", aceptar_ambiguos=False),
            ["the_world"],
        )
        # "el mundo antiguo" en un fragmento que menciona el tarot lejos: no cuenta
        lejos = "el tarot nace en Italia, pero sus raíces vienen de lejos, desde el mundo antiguo"
        self.assertEqual(cartas_mencionadas(lejos, aceptar_ambiguos=False), [])
        # nombres no ambiguos siempre cuentan
        self.assertEqual(
            cartas_mencionadas("El Colgado", aceptar_ambiguos=False), ["the_hanged_man"]
        )

    def test_menor_no_dispara_mayor(self):
        # "Reina de Bastos" no debe confundirse con ningún arcano mayor
        self.assertEqual(cartas_mencionadas("la Reina de Bastos"), ["queen_of_wands"])


class TestSegmentar(unittest.TestCase):
    def test_fusion_por_ventana(self):
        bloques = [
            {"text": "a", "start_ms": 0, "end_ms": 1000},
            {"text": "b", "start_ms": 5000, "end_ms": 6000},
            {"text": "c", "start_ms": 90000, "end_ms": 91000},
        ]
        fusionados = fusionar_bloques(bloques, ventana_ms=40000)
        self.assertEqual(len(fusionados), 2)
        self.assertEqual(fusionados[0]["text"], "a b")
        self.assertEqual(fusionados[0]["end_ms"], 6000)

    def test_arrastre(self):
        bloques = [
            {"text": "Hablemos de La Muerte y la danza macabra", "start_ms": None, "end_ms": None},
            {"text": "ese cortejo iguala a papa y campesino", "start_ms": None, "end_ms": None},
            {"text": "y ahora pasemos a El Sol", "start_ms": None, "end_ms": None},
        ]
        asignados = asignar_cartas(bloques)
        self.assertEqual(asignados[0]["cards"], ["death"])
        self.assertEqual(asignados[1]["cards"], ["death"])  # heredada
        self.assertEqual(asignados[2]["cards"], ["the_sun"])

    def test_arrastre_expira(self):
        bloques = [{"text": "La Estrella de Breton", "start_ms": None, "end_ms": None}]
        bloques += [
            {"text": f"relleno sin mencion {i}", "start_ms": None, "end_ms": None} for i in range(5)
        ]
        asignados = asignar_cartas(bloques, ventana_arrastre=2)
        self.assertEqual(asignados[2]["cards"], ["the_star"])
        self.assertEqual(asignados[3]["cards"], [])

    def test_procesar_txt(self):
        texto = "Primera clase sobre El Colgado.\n\nLa pintura infamante lo explica."
        segmentos = procesar(texto, "clase.txt")
        self.assertEqual(len(segmentos), 2)
        self.assertEqual(segmentos[0]["cards"], ["the_hanged_man"])
        self.assertEqual(segmentos[1]["cards"], ["the_hanged_man"])

    def test_procesar_srt(self):
        srt = (
            "1\n00:00:01,000 --> 00:00:03,000\nLa Rueda de la Fortuna\n\n"
            "2\n00:00:04,000 --> 00:00:06,000\nviene de Boecio\n"
        )
        segmentos = procesar(srt, "clase.srt")
        self.assertEqual(len(segmentos), 1)
        self.assertEqual(segmentos[0]["start_ms"], 1000)
        self.assertIn("wheel_of_fortune", segmentos[0]["cards"])

    def test_procesar_json(self):
        crudo = '[{"text": "El Mago y su mesa de feria", "start_ms": 0, "end_ms": 9000}]'
        segmentos = procesar(crudo, "clase.transcripcion.json")
        self.assertEqual(segmentos[0]["cards"], ["the_magician"])


if __name__ == "__main__":
    unittest.main()
