"""Interfaz base y utilidades comunes para todos los métodos de scoring."""

from __future__ import annotations

from abc import ABC, abstractmethod

import numpy as np
import pandas as pd

from ..data.loader import detectar_cifras, extraer_digitos_cabeza


def normalizar_min_max(valores: dict[int, float] | np.ndarray) -> dict[int, float]:
    """Normaliza scores para dígitos 0..9 al intervalo cerrado [0.0, 1.0]."""
    if isinstance(valores, np.ndarray):
        arr = np.asarray(valores, dtype=np.float64)
    else:
        arr = np.array([float(valores.get(d, 0.0)) for d in range(10)], dtype=np.float64)
    arr = np.nan_to_num(arr, nan=0.0, posinf=0.0, neginf=0.0)
    minimo = float(arr.min())
    maximo = float(arr.max())
    rango = maximo - minimo
    if rango <= 1e-12:
        return {d: 0.5 for d in range(10)}
    return {d: float(np.clip((arr[d] - minimo) / rango, 0.0, 1.0)) for d in range(10)}


def preparar_serie_posicion(
    df: pd.DataFrame,
    lottery: str | None,
    position: int,
) -> tuple[np.ndarray, int]:
    """Filtra por lotería si corresponde y valida la posición sobre las cifras reales."""
    sub = df
    if lottery is not None and "loteria" in df.columns:
        sub = df[df["loteria"].str.upper() == lottery.strip().upper()]
    if sub.empty:
        raise ValueError(f"Sin datos para la lotería '{lottery}'.")
    cifras = detectar_cifras(sub)
    if not (0 <= position < cifras):
        raise ValueError(
            f"Posición {position} fuera de rango para {cifras} cifras reales (0..{cifras - 1})."
        )
    matriz = extraer_digitos_cabeza(sub, cifras=cifras)
    return matriz[:, position], cifras


class BaseScorer(ABC):
    """Interfaz estándar para los 8 métodos de scoring del Oracle Engine."""

    name: str
    descripcion: str = ""

    def score(self, df: pd.DataFrame, lottery: str | None, position: int) -> dict[int, float]:
        """Devuelve un dict {digito: score} normalizado en [0, 1] para 0..9."""
        digitos, _ = preparar_serie_posicion(df, lottery, position)
        return self.score_array(digitos)

    @abstractmethod
    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        """Calcula scores normalizados en [0, 1] directamente desde el array de dígitos."""
        raise NotImplementedError
