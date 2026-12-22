"""Método MomentumScorer: cambio relativo entre últimas 100 extracciones y 100 previas."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class MomentumScorer(BaseScorer):
    """Compara la frecuencia reciente (últimas 100) contra la ventana inmediata anterior (100)."""

    name = "Momentum"
    descripcion = "Tendencia relativa comparando las últimas 100 extracciones contra las 100 anteriores."

    def __init__(self, ventana: int = 100) -> None:
        self.ventana = max(10, int(ventana))

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        if n < 20:
            return {d: 0.5 for d in range(10)}
        w = min(self.ventana, n // 2)
        reciente = digitos[-w:]
        previa = digitos[-2 * w : -w]
        f_rec = (np.bincount(reciente, minlength=10).astype(np.float64) + 1.0) / (w + 10.0)
        f_prev = (np.bincount(previa, minlength=10).astype(np.float64) + 1.0) / (w + 10.0)
        cambio_rel = (f_rec - f_prev) / f_prev
        return normalizar_min_max(cambio_rel)
