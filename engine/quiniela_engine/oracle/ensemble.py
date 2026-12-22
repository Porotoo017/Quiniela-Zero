"""Ensemble ponderado configurable y cálculo de confianza por acuerdo entre métodos."""

from __future__ import annotations

from dataclasses import dataclass

import numpy as np
import pandas as pd

from ..data.loader import etiquetas_posiciones
from .methods import crear_metodos_por_defecto
from .scorer import BaseScorer, normalizar_min_max, preparar_serie_posicion


@dataclass(frozen=True)
class MetodoScore:
    """Scores normalizados en [0, 1] y ranking de un método individual."""

    nombre: str
    descripcion: str
    peso_normalizado: float
    scores: dict[int, float]
    ranking: tuple[int, ...]


@dataclass(frozen=True)
class EnsembleResult:
    """Resultado combinado del ensemble para una lotería y posición real."""

    loteria: str
    posicion: int
    etiqueta_posicion: str
    cifras_reales: int
    scores_finales: dict[int, float]
    ranking: tuple[int, ...]
    agreement_top3: dict[int, float]
    confianza_por_digito: dict[int, str]
    metodos_respaldo_top3: dict[int, tuple[str, ...]]
    pesos_utilizados: dict[str, float]
    detalle_metodos: tuple[MetodoScore, ...]


def etiqueta_confianza(agreement: float) -> str:
    """Convierte el acuerdo entre métodos (0..1) a etiqueta relativa Alta/Media/Baja."""
    if agreement >= 0.50:
        return "Alta"
    if agreement >= 0.25:
        return "Media"
    return "Baja"


def _normalizar_pesos(metodos: list[BaseScorer], weights: dict[str, float] | None) -> dict[str, float]:
    if not metodos:
        raise ValueError("El ensemble requiere al menos un método.")
    if weights is None:
        w = 1.0 / len(metodos)
        return {m.name: w for m in metodos}
    brutos = {m.name: max(0.0, float(weights.get(m.name, 0.0))) for m in metodos}
    suma = sum(brutos.values())
    if suma <= 1e-12:
        raise ValueError("La suma de los pesos del ensemble debe ser mayor a 0.")
    return {k: v / suma for k, v in brutos.items()}


def ensemble_array(
    digitos: np.ndarray,
    loteria: str,
    posicion: int,
    cifras_reales: int,
    weights: dict[str, float] | None = None,
    methods: list[BaseScorer] | None = None,
) -> EnsembleResult:
    """Ejecuta el ensemble directamente sobre el array de dígitos de una posición."""
    metodos = methods if methods is not None else crear_metodos_por_defecto()
    pesos = _normalizar_pesos(metodos, weights)

    detalles: list[MetodoScore] = []
    combinado = np.zeros(10, dtype=np.float64)
    conteo_top3 = np.zeros(10, dtype=np.int64)
    respaldo: dict[int, list[str]] = {d: [] for d in range(10)}

    for m in metodos:
        sc = m.score_array(digitos)
        rank = tuple(sorted(range(10), key=lambda d: (-sc[d], d)))
        top3 = rank[:3]
        for d in top3:
            conteo_top3[d] += 1
            respaldo[d].append(m.name)
        w = pesos[m.name]
        for d in range(10):
            combinado[d] += w * sc[d]
        detalles.append(
            MetodoScore(
                nombre=m.name,
                descripcion=m.descripcion,
                peso_normalizado=float(w),
                scores={int(k): float(v) for k, v in sc.items()},
                ranking=rank,
            )
        )

    scores_finales = normalizar_min_max(combinado)
    ranking_final = tuple(sorted(range(10), key=lambda d: (-scores_finales[d], d)))
    total_m = float(len(metodos))
    agreement = {d: float(conteo_top3[d] / total_m) for d in range(10)}
    confianza = {d: etiqueta_confianza(agreement[d]) for d in range(10)}
    respaldo_tuple = {d: tuple(respaldo[d]) for d in range(10)}
    etiqueta = etiquetas_posiciones(cifras_reales)[posicion]

    return EnsembleResult(
        loteria=loteria.upper(),
        posicion=posicion,
        etiqueta_posicion=etiqueta,
        cifras_reales=cifras_reales,
        scores_finales=scores_finales,
        ranking=ranking_final,
        agreement_top3=agreement,
        confianza_por_digito=confianza,
        metodos_respaldo_top3=respaldo_tuple,
        pesos_utilizados=pesos,
        detalle_metodos=tuple(detalles),
    )


def ensemble_score(
    df: pd.DataFrame,
    lottery: str | None,
    position: int,
    weights: dict[str, float] | None = None,
    methods: list[BaseScorer] | None = None,
) -> EnsembleResult:
    """Calcula el ranking del ensemble ponderado y el agreement para una lotería y posición."""
    digitos, cifras = preparar_serie_posicion(df, lottery, position)
    nombre_lot = (lottery or str(df.attrs.get("loteria", "")) or str(df["loteria"].iloc[0])).upper()
    return ensemble_array(
        digitos=digitos,
        loteria=nombre_lot,
        posicion=position,
        cifras_reales=cifras,
        weights=weights,
        methods=methods,
    )
