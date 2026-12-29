"""Método DispersionScorer: regularidad de intervalos entre apariciones (CV invertido).

Nota de rigor: la versión anterior calculaba z-score lineal sobre conteos y luego
aplicaba normalización min-max, lo que resultaba matemáticamente idéntico a
FrequencyScorer (doble conteo silencioso en el ensemble). Este scorer mide la
dispersión real de los intervalos (gaps) entre apariciones de cada dígito.
"""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class DispersionScorer(BaseScorer):
    """Evalúa la regularidad de intervalos entre apariciones (menor CV = más regular)."""

    name = "Dispersión"
    descripcion = "Regularidad de intervalos entre apariciones (coeficiente de variación invertido)."

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        if n == 0:
            return {d: 0.5 for d in range(10)}
        valores = np.full(10, 0.5, dtype=np.float64)
        for d in range(10):
            idx = np.flatnonzero(digitos == d)
            if idx.size < 3:
                continue
            gaps = np.diff(idx).astype(np.float64)
            media = float(np.mean(gaps))
            if media <= 0.0:
                continue
            cv = float(np.std(gaps)) / media
            valores[d] = 1.0 / (1.0 + cv)
        return normalizar_min_max(valores)
