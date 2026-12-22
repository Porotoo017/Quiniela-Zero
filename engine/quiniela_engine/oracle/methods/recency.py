"""Método RecencyScorer: atraso (cantidad de sorteos desde la última aparición)."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class RecencyScorer(BaseScorer):
    """Asigna mayor score a los dígitos con mayor tiempo transcurrido sin aparecer."""

    name = "Atraso"
    descripcion = "Mide cuántos sorteos transcurrieron desde la última aparición del dígito."

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        atrasos = np.full(10, float(n), dtype=np.float64)
        for d in range(10):
            idx = np.flatnonzero(digitos == d)
            if len(idx) > 0:
                atrasos[d] = float((n - 1) - idx[-1])
        return normalizar_min_max(atrasos)
