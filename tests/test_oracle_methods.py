"""Tests para los 8 métodos de scoring del Oracle Engine."""

from __future__ import annotations

import numpy as np
import pytest

from quiniela_engine.oracle.methods import crear_metodos_por_defecto
from quiniela_engine.oracle.scorer import normalizar_min_max


def test_normalizar_min_max_constante():
    assert normalizar_min_max({d: 3.0 for d in range(10)}) == {d: 0.5 for d in range(10)}


def test_todos_los_8_metodos_en_rango_0_1(df_sintetico_4d, df_sintetico_mv_3d):
    metodos = crear_metodos_por_defecto()
    assert len(metodos) == 8
    nombres = {m.name for m in metodos}
    assert len(nombres) == 8

    for m in metodos:
        sc4 = m.score(df_sintetico_4d, "PROVINCIA", 0)
        assert len(sc4) == 10
        assert set(sc4.keys()) == set(range(10))
        assert all(0.0 <= v <= 1.0 for v in sc4.values()), f"{m.name} fuera de [0,1]"

        sc_mv = m.score(df_sintetico_mv_3d, "MONTEVIDEO", 2)
        assert len(sc_mv) == 10
        assert all(0.0 <= v <= 1.0 for v in sc_mv.values())


def test_metodos_rechazan_posicion_invalida_montevideo(df_sintetico_mv_3d):
    m = crear_metodos_por_defecto()[0]
    with pytest.raises(ValueError):
        m.score(df_sintetico_mv_3d, "MONTEVIDEO", 3)


def test_metodos_manejan_arrays_cortos():
    corto = np.array([1], dtype=np.int64)
    vacio = np.array([], dtype=np.int64)
    for m in crear_metodos_por_defecto():
        r = m.score_array(corto)
        assert len(r) == 10 and all(0.0 <= v <= 1.0 for v in r.values())
    # Monte Carlo y Dispersion también con vacío
    for m in crear_metodos_por_defecto():
        if m.name in ("Monte Carlo", "Dispersión"):
            r = m.score_array(vacio)
            assert r == {d: 0.5 for d in range(10)}


def test_dispersion_no_es_duplicado_de_frecuencia():
    from quiniela_engine.oracle.methods.dispersion import DispersionScorer
    from quiniela_engine.oracle.methods.frequency import FrequencyScorer

    # Dígito 1 aparece en racha agrupada (alta dispersión), dígito 2 espaciado regular (baja dispersión)
    serie = np.array([1, 1, 2, 0, 3, 2, 4, 5, 2, 6, 7, 2, 8, 9, 2, 1, 0, 1, 3, 4], dtype=np.int64)
    sc_freq = FrequencyScorer().score_array(serie)
    sc_disp = DispersionScorer().score_array(serie)
    assert sc_freq != sc_disp
    assert sc_disp[2] > sc_disp[1]
