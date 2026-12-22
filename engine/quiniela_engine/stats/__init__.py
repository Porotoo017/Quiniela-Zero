"""Módulos estadísticos rigurosos para Quiniela-Zero (Fase 1)."""

from .compare import ComparisonReport, compare_lotteries
from .expected_value import EVReport, expected_value_table
from .frequencies import FrequencyReport, frequency_table
from .monte_carlo import MonteCarloReport, simulate_and_compare
from .patterns import PatternReport, pattern_analysis
from .randomness import RandomnessReport, run_all_randomness_tests

__all__ = [
    "ComparisonReport",
    "EVReport",
    "FrequencyReport",
    "MonteCarloReport",
    "PatternReport",
    "RandomnessReport",
    "compare_lotteries",
    "expected_value_table",
    "frequency_table",
    "pattern_analysis",
    "run_all_randomness_tests",
    "simulate_and_compare",
]
