"""Tests para expected_value.py (módulo estadístico puro sin hardcodeo monetario)."""

from __future__ import annotations

import math

import pytest

from quiniela_engine.stats.expected_value import expected_value_table


def test_ev_formula_parametrizada():
    rep = expected_value_table("PROVINCIA", "2_cifras_cabeza", premio=70.0, costo=1.0)
    assert rep.loteria == "PROVINCIA"
    assert rep.cifras_reales_loteria == 4
    assert math.isclose(rep.principal.probabilidad_exacta, 0.01, rel_tol=1e-9)
    assert math.isclose(rep.principal.valor_esperado, -0.30, rel_tol=1e-9)
    assert math.isclose(rep.principal.premio_equilibrio, 100.0, rel_tol=1e-9)
    assert len(rep.comparativa_alcances) == 4


def test_ev_escala_linealmente_con_parametros():
    r1 = expected_value_table("CIUDAD", "1_cifra_cabeza", premio=7.0, costo=1.0)
    r2 = expected_value_table("CIUDAD", "1_cifra_cabeza", premio=70.0, costo=10.0)
    assert math.isclose(r2.principal.valor_esperado, r1.principal.valor_esperado * 10.0)
    assert math.isclose(r2.principal.valor_esperado_relativo, r1.principal.valor_esperado_relativo)


def test_ev_respeta_cifras_reales_por_loteria():
    with pytest.raises(ValueError):
        expected_value_table("MONTEVIDEO", "4_cifras_cabeza", premio=3500.0, costo=1.0)
    with pytest.raises(ValueError):
        expected_value_table("QUINIELA PLUS", "3_cifras_cabeza", premio=600.0, costo=1.0)
    rep_mv = expected_value_table("MONTEVIDEO", "3_cifras_cabeza", premio=600.0, costo=1.0)
    assert math.isclose(rep_mv.principal.probabilidad_exacta, 0.001, rel_tol=1e-9)


def test_ev_validaciones_entrada():
    with pytest.raises(ValueError):
        expected_value_table("INEXISTENTE", "1_cifra_cabeza", premio=7.0, costo=1.0)
    with pytest.raises(ValueError):
        expected_value_table("PROVINCIA", "jugada_rara", premio=7.0, costo=1.0)
    with pytest.raises(ValueError):
        expected_value_table("PROVINCIA", "1_cifra_cabeza", premio=7.0, costo=0.0)
    with pytest.raises(ValueError):
        expected_value_table("PROVINCIA", "1_cifra_cabeza", premio=-5.0, costo=1.0)
