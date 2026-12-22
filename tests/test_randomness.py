"""Tests unitarios y sobre datos reales para randomness.py."""

from __future__ import annotations

import math

import pandas as pd
import pytest

from quiniela_engine.stats.randomness import (
    ENTROPIA_MAX_DIGITO,
    run_all_randomness_tests,
)


def test_randomness_4_cifras_sintetico(df_sintetico_4d):
    rep = run_all_randomness_tests(df_sintetico_4d)
    assert rep.cifras_reales == 4
    assert len(rep.posiciones) == 4
    assert rep.total_sorteos == len(df_sintetico_4d)
    assert 0.0 <= rep.chi2_global_p_valor <= 1.0
    assert 0.0 <= rep.entropia_media_bits <= ENTROPIA_MAX_DIGITO + 1e-9
    assert rep.pares_trios.trios_categorias == 1000
    assert rep.pares_trios.trios_p_valor is not None


def test_randomness_montevideo_excluye_millar(df_sintetico_mv_3d):
    rep = run_all_randomness_tests(df_sintetico_mv_3d)
    assert rep.cifras_reales == 3
    assert [p.etiqueta for p in rep.posiciones] == ["Cabeza", "1ª", "2ª"]
    for pos in rep.posiciones:
        assert pos.entropia.entropia_bits > 3.1
        assert pos.chi_cuadrado.grados_libertad == 9
        assert 0.0 <= pos.rachas.p_valor <= 1.0
        assert 0.0 <= pos.ks.p_valor <= 1.0


def test_randomness_plus_2_cifras_sin_trios(todas_loterias_reales):
    rep_plus = run_all_randomness_tests(todas_loterias_reales["QUINIELA PLUS"])
    assert rep_plus.cifras_reales == 2
    assert len(rep_plus.posiciones) == 2
    assert rep_plus.pares_trios.trios_chi2 is None
    assert rep_plus.pares_trios.trios_p_valor is None
    assert math.isclose(rep_plus.entropia_media_bits, ENTROPIA_MAX_DIGITO, abs_tol=0.1)


def test_randomness_dataframe_vacio():
    with pytest.raises(ValueError):
        run_all_randomness_tests(pd.DataFrame())


def test_randomness_caso_degenerado_un_solo_digito():
    df = pd.DataFrame({
        "fecha": ["2026-12-21", "2026-12-22"],
        "loteria": ["PROVINCIA", "PROVINCIA"],
        "turno": ["NOCTURNA", "NOCTURNA"],
        "n1": ["1111", "1111"],
    })
    rep = run_all_randomness_tests(df)
    assert rep.cifras_reales == 4
    assert rep.posiciones[0].rachas.p_valor == 1.0
