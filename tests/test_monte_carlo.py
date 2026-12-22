"""Tests para monte_carlo.py."""

from __future__ import annotations

import pandas as pd
import pytest

from quiniela_engine.stats.monte_carlo import simulate_and_compare


def test_monte_carlo_4d_y_3d(df_sintetico_4d, df_sintetico_mv_3d):
    rep4 = simulate_and_compare(df_sintetico_4d, n_sim=10_000, seed=7, n_replicas_banda=50)
    assert rep4.cifras_reales == 4
    assert len(rep4.posiciones) == 4
    assert rep4.n_simulaciones == 10_000
    assert 0.0 <= rep4.distancia_vt_media < 0.1
    for p in rep4.posiciones:
        assert len(p.frecuencias_reales) == 10
        assert len(p.frecuencias_simuladas) == 10
        assert 0 <= p.digitos_dentro_banda_95 <= 10

    rep_mv = simulate_and_compare(df_sintetico_mv_3d, n_sim=10_000, seed=7, n_replicas_banda=50)
    assert rep_mv.cifras_reales == 3
    assert len(rep_mv.posiciones) == 3


def test_monte_carlo_validaciones():
    with pytest.raises(ValueError):
        simulate_and_compare(pd.DataFrame(), n_sim=10_000)

    df_min = pd.DataFrame({"fecha": ["2026-12-21"], "loteria": ["CIUDAD"], "turno": ["NOCTURNA"], "n1": ["1234"]})
    with pytest.raises(ValueError):
        simulate_and_compare(df_min, n_sim=100)
