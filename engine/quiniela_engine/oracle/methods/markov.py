"""Método MarkovScorer: transición de primer orden con suavizado de Laplace."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class MarkovScorer(BaseScorer):
    """Estima la probabilidad de transición desde el último dígito observado."""

    name = "Markov"
    descripcion = "Matriz de transición de primer orden con suavizado de Laplace desde el último sorteo."

    def __init__(self, alpha_laplace: float = 1.0) -> None:
        self.alpha_laplace = float(alpha_laplace)

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        if len(digitos) < 2:
            return {d: 0.5 for d in range(10)}
        ultimo = int(digitos[-1])
        prev = digitos[:-1]
        sig = digitos[1:]
        mask = prev == ultimo
        conteos = np.bincount(sig[mask], minlength=10).astype(np.float64)
        probs = (conteos + self.alpha_laplace) / (conteos.sum() + 10.0 * self.alpha_laplace)
        return normalizar_min_max(probs)
