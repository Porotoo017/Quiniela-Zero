"""Tests para recommender.py verificando dimensiones exactas por lotería."""

from __future__ import annotations

import pytest

from quiniela_engine.oracle.recommender import ConfiguracionOraculo, generate_recommendations


def test_recommender_4d_3d_2d(todas_loterias_reales):
    # 4 cifras AR
    rec_prov = generate_recommendations(
        todas_loterias_reales["PROVINCIA"],
        "PROVINCIA",
        ConfiguracionOraculo(top_n=5),
    )
    assert rec_prov.cifras_reales == 4
    assert len(rec_prov.resultados_por_posicion) == 4
    assert len(rec_prov.combinaciones) == 5
    assert all(len(c.numero) == 4 for c in rec_prov.combinaciones)
    assert all(0.0 <= c.score_100 <= 100.0 for c in rec_prov.combinaciones)
    assert all(c.confianza in ("Alta", "Media", "Baja") for c in rec_prov.combinaciones)
    assert len(rec_prov.pares_sugeridos) == 5
    assert len(rec_prov.trios_sugeridos) == 5

    # 3 cifras Montevideo (nunca 4 cifras!)
    rec_mv = generate_recommendations(
        todas_loterias_reales["MONTEVIDEO"],
        "MONTEVIDEO",
        ConfiguracionOraculo(top_n=5),
    )
    assert rec_mv.cifras_reales == 3
    assert len(rec_mv.resultados_por_posicion) == 3
    assert all(len(c.numero) == 3 for c in rec_mv.combinaciones)
    assert all(len(t.numero) == 3 for t in rec_mv.trios_sugeridos)

    # 2 cifras Quiniela Plus (sin tríos!)
    rec_plus = generate_recommendations(
        todas_loterias_reales["QUINIELA PLUS"],
        "QUINIELA PLUS",
        ConfiguracionOraculo(top_n=5),
    )
    assert rec_plus.cifras_reales == 2
    assert len(rec_plus.resultados_por_posicion) == 2
    assert all(len(c.numero) == 2 for c in rec_plus.combinaciones)
    assert rec_plus.trios_sugeridos == ()


def test_recommender_sin_datos(df_sintetico_4d):
    with pytest.raises(ValueError):
        generate_recommendations(df_sintetico_4d, "CORDOBA")
