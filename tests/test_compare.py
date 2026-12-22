"""Tests para compare.py (homogeneidad chi-cuadrado entre las 6 loterías)."""

from __future__ import annotations

import pandas as pd
import pytest

from quiniela_engine.stats.compare import compare_lotteries


def test_compare_6_loterias_reales(todas_loterias_reales):
    rep = compare_lotteries(todas_loterias_reales)
    assert len(rep.loterias) == 6
    assert rep.cifras_por_loteria["MONTEVIDEO"] == 3
    assert rep.cifras_por_loteria["QUINIELA PLUS"] == 2
    assert rep.cifras_por_loteria["PROVINCIA"] == 4

    por_offset = {p.offset_derecha: p for p in rep.homogeneidad_por_posicion}
    # Unidad (0) y Decena (1): comparan las 6 loterías
    assert len(por_offset[0].loterias_incluidas) == 6
    assert len(por_offset[1].loterias_incluidas) == 6
    # Centena (2): 5 loterías (excluye Quiniela Plus)
    assert len(por_offset[2].loterias_incluidas) == 5
    assert "QUINIELA PLUS" not in por_offset[2].loterias_incluidas
    # Millar (3): 4 loterías AR (excluye Montevideo y Plus)
    assert len(por_offset[3].loterias_incluidas) == 4
    assert "MONTEVIDEO" not in por_offset[3].loterias_incluidas
    assert "QUINIELA PLUS" not in por_offset[3].loterias_incluidas

    assert len(rep.comparaciones_pares) > 0
    for par in rep.comparaciones_pares:
        assert 0.0 <= par.p_valor <= par.p_valor_bonferroni <= 1.0


def test_compare_errores(df_sintetico_4d):
    with pytest.raises(ValueError):
        compare_lotteries({"SOLO_UNA": df_sintetico_4d})
    with pytest.raises(ValueError):
        compare_lotteries({"A": df_sintetico_4d, "B": pd.DataFrame()})
