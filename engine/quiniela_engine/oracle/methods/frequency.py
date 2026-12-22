"""Método FrequencyScorer: frecuencia histórica acumulada normalizada min-max."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class FrequencyScorer(BaseScorer):
    """Asigna score proporcional a la frecuencia histórica del dígito en esa posición."""

    name = "Frecuencia"
    descripcion = "Proporcional a la frecuencia histórica observada del dígito en la posición."

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        conteos = np.bincount(digitos, minlength=10).astype(np.float64)
        return normalizar_min_max(conteos)
