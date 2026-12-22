"""Registro de los 8 métodos de scoring estadístico del Oracle Engine."""

from .dispersion import DispersionScorer
from .entropy import EntropyScorer
from .frequency import FrequencyScorer
from .markov import MarkovScorer
from .monte_carlo import MonteCarloScorer
from .momentum import MomentumScorer
from .pattern import PatternScorer
from .recency import RecencyScorer


def crear_metodos_por_defecto() -> list:
    """Instancia los 8 métodos oficiales con configuración estándar."""
    return [
        FrequencyScorer(),
        RecencyScorer(),
        MarkovScorer(),
        PatternScorer(),
        MonteCarloScorer(),
        DispersionScorer(),
        MomentumScorer(),
        EntropyScorer(),
    ]


METODOS_POR_DEFECTO = tuple(crear_metodos_por_defecto())

__all__ = [
    "DispersionScorer",
    "EntropyScorer",
    "FrequencyScorer",
    "METODOS_POR_DEFECTO",
    "MarkovScorer",
    "MonteCarloScorer",
    "MomentumScorer",
    "PatternScorer",
    "RecencyScorer",
    "crear_metodos_por_defecto",
]
