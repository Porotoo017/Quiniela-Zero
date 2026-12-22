"""Fixtures compartidos para los tests del paquete quiniela_engine."""

from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
import pandas as pd
import pytest

RAIZ_REPO = Path(__file__).resolve().parents[1]
ENGINE_DIR = RAIZ_REPO / "engine"
if str(ENGINE_DIR) not in sys.path:
    sys.path.insert(0, str(ENGINE_DIR))

from quiniela_engine.data.loader import cargar_todas_loterias, etiquetas_posiciones


@pytest.fixture(scope="session")
def raiz_repo() -> Path:
    return RAIZ_REPO


@pytest.fixture(scope="session")
def todas_loterias_reales() -> dict[str, pd.DataFrame]:
    return cargar_todas_loterias(RAIZ_REPO, incluir_plus=True)


@pytest.fixture
def df_sintetico_4d() -> pd.DataFrame:
    rng = np.random.default_rng(123)
    n = 600
    fechas = pd.date_range("2025-01-06", periods=n, freq="B").strftime("%Y-%m-%d").tolist()
    nums = rng.integers(0, 10000, size=(n, 20))
    datos = {"fecha": fechas, "loteria": ["PROVINCIA"] * n, "turno": ["NOCTURNA"] * n}
    for i in range(20):
        datos[f"n{i + 1}"] = [f"{int(v):04d}" for v in nums[:, i]]
    df = pd.DataFrame(datos)
    df["cabeza"] = df["n1"]
    df.attrs["loteria"] = "PROVINCIA"
    df.attrs["cifras_reales"] = 4
    df.attrs["posiciones"] = etiquetas_posiciones(4)
    return df


@pytest.fixture
def df_sintetico_mv_3d() -> pd.DataFrame:
    rng = np.random.default_rng(456)
    n = 400
    fechas = pd.date_range("2025-01-06", periods=n, freq="B").strftime("%Y-%m-%d").tolist()
    nums = rng.integers(0, 1000, size=(n, 20))
    datos = {"fecha": fechas, "loteria": ["MONTEVIDEO"] * n, "turno": ["NOCTURNA"] * n}
    for i in range(20):
        # Simula formato CSV 0XXX de Montevideo
        datos[f"n{i + 1}"] = [f"0{int(v):03d}" for v in nums[:, i]]
    df = pd.DataFrame(datos)
    df["cabeza"] = df["n1"]
    df.attrs["loteria"] = "MONTEVIDEO"
    df.attrs["cifras_reales"] = 3
    df.attrs["posiciones"] = etiquetas_posiciones(3)
    return df
