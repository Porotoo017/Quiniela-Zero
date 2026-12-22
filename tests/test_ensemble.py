"""Tests para ensemble.py (pesos configurables y confianza por agreement)."""

from __future__ import annotations

import math

import pytest

from quiniela_engine.oracle.ensemble import ensemble_score, etiqueta_confianza
from quiniela_engine.oracle.methods import FrequencyScorer, RecencyScorer


def test_etiqueta_confianza():
    assert etiqueta_confianza(0.625) == "Alta"
    assert etiqueta_confianza(0.50) == "Alta"
    assert etiqueta_confianza(0.375) == "Media"
    assert etiqueta_confianza(0.25) == "Media"
    assert etiqueta_confianza(0.125) == "Baja"


def test_ensemble_pesos_iguales_y_agreement(df_sintetico_4d):
    res = ensemble_score(df_sintetico_4d, "PROVINCIA", 0)
    assert res.cifras_reales == 4
    assert len(res.detalle_metodos) == 8
    assert math.isclose(sum(res.pesos_utilizados.values()), 1.0, rel_tol=1e-9)
    assert len(res.ranking) == 10
    assert set(res.ranking) == set(range(10))
    assert all(0.0 <= v <= 1.0 for v in res.scores_finales.values())
    assert all(0.0 <= v <= 1.0 for v in res.agreement_top3.values())
    assert all(c in ("Alta", "Media", "Baja") for c in res.confianza_por_digito.values())


def test_ensemble_pesos_personalizados(df_sintetico_4d):
    freq_only = FrequencyScorer().score(df_sintetico_4d, "PROVINCIA", 1)
    pesos = {"Frecuencia": 10.0, "Atraso": 0.0}
    res = ensemble_score(df_sintetico_4d, "PROVINCIA", 1, weights=pesos)
    assert math.isclose(res.pesos_utilizados["Frecuencia"], 1.0, rel_tol=1e-9)
    for d in range(10):
        assert math.isclose(res.scores_finales[d], freq_only[d], abs_tol=1e-6)


def test_ensemble_errores(df_sintetico_4d):
    with pytest.raises(ValueError):
        ensemble_score(df_sintetico_4d, "PROVINCIA", 0, weights={"Frecuencia": 0.0})
    with pytest.raises(ValueError):
        ensemble_score(df_sintetico_4d, "PROVINCIA", 0, methods=[])
    with pytest.raises(ValueError):
        ensemble_score(df_sintetico_4d, "OTRA", 0)
