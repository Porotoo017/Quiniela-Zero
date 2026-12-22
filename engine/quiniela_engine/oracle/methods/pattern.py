"""Método PatternScorer: búsqueda de secuencias similares a los últimos N sorteos."""

from __future__ import annotations

import numpy as np

from ..scorer import BaseScorer, normalizar_min_max


class PatternScorer(BaseScorer):
    """Evalúa qué dígitos siguieron históricamente a secuencias iguales al contexto reciente."""

    name = "Secuencias"
    descripcion = "Frecuencia de continuación tras repetir la secuencia reciente de los últimos sorteos."

    def __init__(self, ventana: int = 2) -> None:
        self.ventana = max(1, int(ventana))

    def score_array(self, digitos: np.ndarray) -> dict[int, float]:
        n = len(digitos)
        for w in (self.ventana, 1):
            if n <= w:
                continue
            patron = digitos[-w:]
            # Comparación vectorizada sin copiar listas
            coincidencias = np.ones(n - w, dtype=bool)
            for k in range(w):
                coincidencias &= (digitos[k : n - w + k] == patron[k])
            if np.any(coincidencias):
                continuaciones = digitos[w:][coincidencias]
                conteos = np.bincount(continuaciones, minlength=10).astype(np.float64)
                return normalizar_min_max(conteos + 0.5)
        return {d: 0.5 for d in range(10)}
