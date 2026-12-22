"""Tests para reports/exporter.py (exportación JSON offline para Android)."""

from __future__ import annotations

import json
from pathlib import Path

from quiniela_engine.reports.exporter import guardar_reporte_android


def test_guardar_reporte_android(raiz_repo: Path, tmp_path: Path):
    out = tmp_path / "oracle_test.json"
    ruta = guardar_reporte_android(raiz_repo, ruta_salida=out, n_sim_mc=1000, n_eval_wf=15)
    assert ruta.exists()
    data = json.loads(ruta.read_text(encoding="utf-8"))
    assert data["version_motor"] == "13.0.0"
    assert set(data["loterias"].keys()) == {
        "CIUDAD", "PROVINCIA", "CORDOBA", "SANTA FE", "MONTEVIDEO", "QUINIELA PLUS"
    }
    assert data["loterias"]["MONTEVIDEO"]["recomendacion"]["cifras_reales"] == 3
    assert data["loterias"]["QUINIELA PLUS"]["recomendacion"]["cifras_reales"] == 2
    assert data["loterias"]["PROVINCIA"]["recomendacion"]["cifras_reales"] == 4
