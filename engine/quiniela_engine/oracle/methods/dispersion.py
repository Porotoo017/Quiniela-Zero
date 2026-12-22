"""Método DispersionScorer: z-score tipo Gauss de desviación respecto a la uniforme."""

from __future__ import annotations

import math

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class DispersionScorer(BaseScorer):
    """Evalúa la desviación estandarizada (z-score) entre lo observado y lo esperado (10%)."""

    name = "Dispersión"
    descripcion = "Desviación tipo Gauss (z-score) respecto a la frecuencia teórica uniforme del 10%."

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        if n == 0:
            return {d: 0.5 for d in range(10)}
        conteos = np.bincount(digitos, minlength=10).astype(np.float64)
        esperado = n * 0.10
        desv = math.sqrt(n * 0.10 * 0.90)
        z = (conteos - esperado) / desv if desv > 0 else np.zeros(10)
        return normalizar_min_max(z)
