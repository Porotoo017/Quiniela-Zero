"""Método EntropyScorer: 1 - entropía condicional normalizada dado el contexto."""

from __future__ import annotations

import math

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class EntropyScorer(BaseScorer):
    """Mide la concentración de transiciones condicionales (1 - H normalizada)."""

    name = "Entropía"
    descripcion = "Evalúa la entropía condicional (1 - H normalizada) de cada dígito en el historial."

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        if len(digitos) < 10:
            return {d: 0.5 for d in range(10)}
        prev = digitos[:-1]
        sig = digitos[1:]
        max_h = math.log2(10.0)
        valores = np.zeros(10, dtype=np.float64)
        for d in range(10):
            # Distribución de contextos (dígito anterior) que antecedieron a `d`
            antecedentes = prev[sig == d]
            if len(antecedentes) == 0:
                valores[d] = 0.0
                continue
            cnt = np.bincount(antecedentes, minlength=10).astype(np.float64)
            p = cnt / cnt.sum()
            p_pos = p[p > 0]
            h = float(-np.sum(p_pos * np.log2(p_pos)))
            valores[d] = 1.0 - (h / max_h)
        return normalizar_min_max(valores)
