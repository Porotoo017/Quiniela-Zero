"""Tests para patterns.py."""

from __future__ import annotations

import math

import pytest

from quiniela_engine.stats.patterns import pattern_analysis


def test_patterns_4d_y_3d(df_sintetico_4d, df_sintetico_mv_3d):
    rep4 = pattern_analysis(df_sintetico_4d, lottery="PROVINCIA", top_n=5)
    assert rep4.cifras_reales == 4
    assert len(rep4.atrasos_por_posicion) == 4
    assert len(rep4.terminaciones_top) == 5
    assert len(rep4.terminaciones_menos) == 5
    assert len(rep4.trios_top) == 5
    assert math.isclose(rep4.suma_digitos.media_esperada, 18.0)
    assert rep4.paridad.pares + rep4.paridad.impares == len(df_sintetico_4d)

    rep_mv = pattern_analysis(df_sintetico_mv_3d, lottery="MONTEVIDEO", top_n=5)
    assert rep_mv.cifras_reales == 3
    assert set(rep_mv.atrasos_por_posicion.keys()) == {"Cabeza", "1ª", "2ª"}
    assert math.isclose(rep_mv.suma_digitos.media_esperada, 13.5)


def test_patterns_plus_sin_trios(todas_loterias_reales):
    rep_plus = pattern_analysis(todas_loterias_reales["QUINIELA PLUS"])
    assert rep_plus.cifras_reales == 2
    assert rep_plus.trios_top == ()
    assert math.isclose(rep_plus.suma_digitos.media_esperada, 9.0)


def test_patterns_sin_datos(df_sintetico_4d):
    with pytest.raises(ValueError):
        pattern_analysis(df_sintetico_4d, lottery="SANTA FE")
