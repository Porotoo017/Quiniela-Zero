"""Tests para frequencies.py (Wilson 95% IC y significancia)."""

from __future__ import annotations

import pytest

from quiniela_engine.stats.frequencies import frequency_table


def test_frequency_table_4d_y_3d(df_sintetico_4d, df_sintetico_mv_3d):
    rep4 = frequency_table(df_sintetico_4d, position=3, lottery="PROVINCIA")
    assert rep4.cifras_reales == 4
    assert len(rep4.filas) == 10
    assert sum(f.observado for f in rep4.filas) == len(df_sintetico_4d)
    assert 0.0 <= rep4.cobertura_ic95 <= 1.0
    for f in rep4.filas:
        assert 0.0 <= f.ic_inferior <= f.proporcion <= f.ic_superior <= 1.0
        assert f.significativo_05 == (f.p_valor < 0.05)

    rep_mv = frequency_table(df_sintetico_mv_3d, position=0, lottery="MONTEVIDEO")
    assert rep_mv.cifras_reales == 3
    assert rep_mv.etiqueta_posicion == "Cabeza"


def test_frequency_table_posicion_fuera_de_rango(df_sintetico_mv_3d):
    with pytest.raises(ValueError):
        frequency_table(df_sintetico_mv_3d, position=3, lottery="MONTEVIDEO")


def test_frequency_table_sin_datos(df_sintetico_4d):
    with pytest.raises(ValueError):
        frequency_table(df_sintetico_4d, position=0, lottery="CORDOBA")


def test_frequency_table_reales_montevideo_sin_millar(todas_loterias_reales):
    mv = todas_loterias_reales["MONTEVIDEO"]
    rep = frequency_table(mv, position=0)
    assert rep.cifras_reales == 3
    assert rep.cobertura_ic95 >= 0.7
