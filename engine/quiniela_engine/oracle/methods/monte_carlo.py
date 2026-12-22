"""Método MonteCarloScorer: 50.000 sorteos sintéticos desde la distribución empírica."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class MonteCarloScorer(BaseScorer):
    """Remuestrea 50.000 extracciones sintéticas con la distribución histórica observada."""

    name = "Monte Carlo"
    descripcion = "Frecuencia relativa en 50.000 extracciones sintéticas muestreadas de la distribución histórica."

    def __init__(self, n_sim: int = 50_000, seed: int = 2026) -> None:
        self.n_sim = max(1000, int(n_sim))
        self.seed = int(seed)

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        if n == 0:
            return {d: 0.5 for d in range(10)}
        conteos = np.bincount(digitos, minlength=10).astype(np.float64)
        # Suavizado ligero Dirichlet(1) para evitar probabilidades nulas en muestras pequeñas
        probs = (conteos + 1.0) / (n + 10.0)
        rng = np.random.default_rng(self.seed + n)
        simulados = rng.multinomial(self.n_sim, probs) / float(self.n_sim)
        return normalizar_min_max(simulados)
