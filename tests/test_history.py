"""Tests para history.py (métricas honestas frente al azar)."""

from __future__ import annotations

import math

import pytest

from quiniela_engine.oracle.history import evaluar_walk_forward, track_and_evaluate


def test_track_and_evaluate_exacto_y_azar():
    sugerencias = [
        {"fecha": "2026-12-19", "numero": "1234"},
        {"fecha": "2026-12-20", "numero": "5678"},
        {"fecha": "2026-12-21", "numero": "1999"},
        {"fecha": "2026-12-22", "numero": "0000"},
    ]
    reales = ["1234", "5999", "2998", "1111"]
    rep = track_and_evaluate(sugerencias, reales, loteria="PROVINCIA")
    assert rep.total_sugerencias == 4
    assert rep.aciertos_exactos == 1
    assert math.isclose(rep.pct_exacto, 25.0)
    assert math.isclose(rep.pct_exacto_azar, 0.01)
    assert math.isclose(rep.pct_esperado_azar_posicion, 10.0)
    assert math.isclose(rep.pct_por_posicion["Cabeza"], 50.0)
    assert math.isclose(rep.diferencia_por_posicion["Cabeza"], 40.0)

    # Formato string plano
    rep_str = track_and_evaluate(["123", "456"], ["123", "000"], loteria="MONTEVIDEO")
    assert rep_str.cifras_reales == 3
    assert rep_str.aciertos_exactos == 1


def test_track_and_evaluate_errores():
    with pytest.raises(ValueError):
        track_and_evaluate(["123"], ["123", "456"])
    with pytest.raises(ValueError):
        track_and_evaluate([], [])


def test_evaluar_walk_forward_causal(df_sintetico_mv_3d):
    rep = evaluar_walk_forward(df_sintetico_mv_3d, lottery="MONTEVIDEO", n_evaluaciones=25)
    assert rep.cifras_reales == 3
    assert rep.total_sugerencias == 25
    assert len(rep.evaluacion_metodos) == 8
    assert 0.0 <= rep.pct_top3_digito <= 100.0
    assert 0.0 <= rep.pct_top5_digito <= 100.0
    assert len(rep.registros_recientes) == 25


def test_evaluar_walk_forward_minimo_sorteos(df_sintetico_mv_3d):
    with pytest.raises(ValueError):
        evaluar_walk_forward(df_sintetico_mv_3d.head(10), lottery="MONTEVIDEO")
