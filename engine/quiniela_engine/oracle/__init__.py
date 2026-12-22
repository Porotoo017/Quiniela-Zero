"""Motor Oracle de scoring estadístico, ensemble configurable y evaluación honesta."""

from .ensemble import EnsembleResult, MetodoScore, ensemble_score
from .history import (
    EvaluacionMetodo,
    OracleHistoryReport,
    RegistroEvaluacion,
    evaluar_walk_forward,
    track_and_evaluate,
)
from .methods import METODOS_POR_DEFECTO
from .recommender import (
    CombinacionSugerida,
    ConfiguracionOraculo,
    NumeroSugerido,
    OracleRecommendation,
    ParTrioSugerido,
    generate_recommendations,
)
from .scorer import BaseScorer, normalizar_min_max

__all__ = [
    "BaseScorer",
    "CombinacionSugerida",
    "ConfiguracionOraculo",
    "EnsembleResult",
    "EvaluacionMetodo",
    "METODOS_POR_DEFECTO",
    "MetodoScore",
    "NumeroSugerido",
    "OracleHistoryReport",
    "OracleRecommendation",
    "ParTrioSugerido",
    "RegistroEvaluacion",
    "ensemble_score",
    "evaluar_walk_forward",
    "generate_recommendations",
    "normalizar_min_max",
    "track_and_evaluate",
]
