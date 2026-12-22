"""Tablas de frecuencia observada vs. esperada con IC 95% de Wilson."""

from __future__ import annotations

from dataclasses import dataclass
import math

import numpy as np
import pandas as pd
from scipy import stats
from statsmodels.stats.proportion import proportion_confint

from ..data.loader import detectar_cifras, etiquetas_posiciones, extraer_digitos_cabeza


@dataclass(frozen=True)
class FilaFrecuencia:
    """Estadística de un dígito (0..9) en una posición real determinada."""

    digito: int
    observado: int
    esperado: float
    proporcion: float
    ic_inferior: float
    ic_superior: float
    z_score: float
    p_valor: float
    significativo_05: bool
    incluye_esperada_ic95: bool


@dataclass(frozen=True)
class FrequencyReport:
    """Reporte completo de frecuencias e IC 95% (Wilson) para una posición."""

    loteria: str
    posicion: int
    etiqueta_posicion: str
    cifras_reales: int
    total_sorteos: int
    probabilidad_esperada: float
    filas: tuple[FilaFrecuencia, ...]
    chi2_estadistico: float
    chi2_p_valor: float
    cobertura_ic95: float


def frequency_table(
    df: pd.DataFrame,
    position: int = 0,
    lottery: str | None = None,
) -> FrequencyReport:
    """Calcula frecuencia observada vs. esperada e IC 95% de Wilson por dígito.

    Parámetros:
        df: DataFrame histórico de la lotería (o combinado si se indica `lottery`).
        position: índice 0-based de la posición real (0..cifras_reales - 1).
        lottery: nombre opcional de la lotería para filtrar `df`.
    """
    sub = df
    if lottery is not None and "loteria" in df.columns:
        sub = df[df["loteria"].str.upper() == lottery.strip().upper()]
    if sub.empty:
        raise ValueError(f"Sin datos disponibles para la lotería solicitada: {lottery}")

    cifras = detectar_cifras(sub)
    if not (0 <= position < cifras):
        raise ValueError(
            f"Posición {position} fuera de rango para {cifras} cifras reales (válidas: 0..{cifras - 1})."
        )

    matriz = extraer_digitos_cabeza(sub, cifras=cifras)
    digitos = matriz[:, position]
    total = int(len(digitos))
    conteos = np.bincount(digitos, minlength=10)
    p_esp = 0.10
    esperado = total * p_esp
    desv_esp = math.sqrt(total * p_esp * (1.0 - p_esp))

    filas: list[FilaFrecuencia] = []
    for d in range(10):
        obs = int(conteos[d])
        low, high = proportion_confint(obs, total, alpha=0.05, method="wilson")
        z = (obs - esperado) / desv_esp if desv_esp > 0 else 0.0
        p_val = float(stats.binomtest(obs, total, p=p_esp, alternative="two-sided").pvalue)
        filas.append(
            FilaFrecuencia(
                digito=d,
                observado=obs,
                esperado=float(esperado),
                proporcion=obs / total,
                ic_inferior=float(low),
                ic_superior=float(high),
                z_score=float(z),
                p_valor=p_val,
                significativo_05=p_val < 0.05,
                incluye_esperada_ic95=bool(low <= p_esp <= high),
            )
        )

    chi_res = stats.chisquare(conteos)
    cobertura = float(np.mean([1.0 if f.incluye_esperada_ic95 else 0.0 for f in filas]))
    nombre_lot = (lottery or str(sub.attrs.get("loteria", "")) or str(sub["loteria"].iloc[0])).upper()
    etiquetas = etiquetas_posiciones(cifras)

    return FrequencyReport(
        loteria=nombre_lot,
        posicion=position,
        etiqueta_posicion=etiquetas[position],
        cifras_reales=cifras,
        total_sorteos=total,
        probabilidad_esperada=p_esp,
        filas=tuple(filas),
        chi2_estadistico=float(chi_res.statistic),
        chi2_p_valor=float(chi_res.pvalue),
        cobertura_ic95=cobertura,
    )
