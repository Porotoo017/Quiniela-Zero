"""Pruebas formales de aleatoriedad por posición real y lotería.

Incluye:
- Chi-cuadrado de uniformidad (0..9) por posición real.
- Test de rachas de Wald-Wolfowitz (respecto de la mediana 4.5).
- Entropía de Shannon por dígito (bits; máximo teórico = log2(10) ≈ 3.3219).
- Test Kolmogorov-Smirnov contra distribución uniforme discreta/continua.
- Test de uniformidad de pares (00..99) y tríos (000..999 cuando cifras >= 3).
"""

from __future__ import annotations

from dataclasses import dataclass
import math

import numpy as np
import pandas as pd
from scipy import stats

from ..data.loader import detectar_cifras, etiquetas_posiciones, extraer_digitos_cabeza

ENTROPIA_MAX_DIGITO = math.log2(10.0)


@dataclass(frozen=True)
class PruebaChiCuadrado:
    """Resultado de bondad de ajuste chi-cuadrado de uniformidad."""

    estadistico: float
    p_valor: float
    grados_libertad: int
    rechaza_uniforme_05: bool


@dataclass(frozen=True)
class PruebaRachas:
    """Resultado del test de rachas (Wald-Wolfowitz) sobre secuencia binaria (> mediana)."""

    rachas_observadas: int
    rachas_esperadas: float
    z_score: float
    p_valor: float
    rechaza_independencia_05: bool


@dataclass(frozen=True)
class ResultadoEntropia:
    """Entropía de Shannon en bits para un dígito (0..9)."""

    entropia_bits: float
    entropia_max_bits: float
    ratio_normalizado: float


@dataclass(frozen=True)
class PruebaKS:
    """Resultado del test Kolmogorov-Smirnov frente a uniforme [0, 1]."""

    estadistico: float
    p_valor: float
    rechaza_uniforme_05: bool


@dataclass(frozen=True)
class PruebaParesTrios:
    """Uniformidad chi-cuadrado de terminaciones de 2 cifras (pares) y 3 cifras (tríos)."""

    pares_chi2: float
    pares_p_valor: float
    pares_categorias: int
    trios_chi2: float | None
    trios_p_valor: float | None
    trios_categorias: int | None


@dataclass(frozen=True)
class ReportePosicion:
    """Resumen completo de pruebas de aleatoriedad para una posición de dígito."""

    posicion: int
    etiqueta: str
    n_observaciones: int
    chi_cuadrado: PruebaChiCuadrado
    rachas: PruebaRachas
    entropia: ResultadoEntropia
    ks: PruebaKS


@dataclass(frozen=True)
class RandomnessReport:
    """Reporte integral de aleatoriedad para una lotería."""

    loteria: str
    total_sorteos: int
    cifras_reales: int
    posiciones: tuple[ReportePosicion, ...]
    pares_trios: PruebaParesTrios
    chi2_global_estadistico: float
    chi2_global_p_valor: float
    entropia_media_bits: float
    todas_uniformes_05: bool


def _test_rachas(digitos: np.ndarray) -> PruebaRachas:
    """Test de rachas respecto de la mediana 4.5 (bajos 0..4 vs altos 5..9)."""
    secuencia = (digitos >= 5).astype(np.int8)
    n1 = int(secuencia.sum())
    n0 = int(len(secuencia) - n1)
    if n0 == 0 or n1 == 0:
        return PruebaRachas(
            rachas_observadas=1 if len(secuencia) > 0 else 0,
            rachas_esperadas=0.0,
            z_score=0.0,
            p_valor=1.0,
            rechaza_independencia_05=False,
        )
    rachas = int(1 + np.sum(secuencia[1:] != secuencia[:-1]))
    total = n0 + n1
    esperadas = 1.0 + (2.0 * n0 * n1) / total
    varianza = (2.0 * n0 * n1 * (2.0 * n0 * n1 - total)) / (total * total * (total - 1))
    if varianza <= 0:
        return PruebaRachas(rachas, float(esperadas), 0.0, 1.0, False)
    z = (rachas - esperadas) / math.sqrt(varianza)
    p = float(2.0 * (1.0 - stats.norm.cdf(abs(z))))
    return PruebaRachas(
        rachas_observadas=rachas,
        rachas_esperadas=float(esperadas),
        z_score=float(z),
        p_valor=p,
        rechaza_independencia_05=p < 0.05,
    )


def _calcular_entropia(conteos: np.ndarray) -> ResultadoEntropia:
    """Entropía de Shannon H = -sum(p * log2(p))."""
    total = float(conteos.sum())
    if total <= 0:
        return ResultadoEntropia(0.0, ENTROPIA_MAX_DIGITO, 0.0)
    probs = conteos / total
    probs_pos = probs[probs > 0]
    h = float(-np.sum(probs_pos * np.log2(probs_pos)))
    return ResultadoEntropia(
        entropia_bits=h,
        entropia_max_bits=ENTROPIA_MAX_DIGITO,
        ratio_normalizado=h / ENTROPIA_MAX_DIGITO,
    )


def _test_ks_uniforme_digitos(digitos: np.ndarray) -> PruebaKS:
    """Test KS mapeando dígitos 0..9 al centro de sus deciles en (0, 1)."""
    if len(digitos) == 0:
        return PruebaKS(0.0, 1.0, False)
    # CDF teórica discreta escalonada evaluada mediante jitter determinístico equidistante
    muestra = (digitos.astype(np.float64) + 0.5) / 10.0
    res = stats.kstest(muestra, "uniform")
    stat = float(res.statistic)
    p_val = float(res.pvalue)
    return PruebaKS(estadistico=stat, p_valor=p_val, rechaza_uniforme_05=p_val < 0.05)


def _test_pares_y_trios(matriz: np.ndarray, cifras: int) -> PruebaParesTrios:
    """Evalúa uniformidad de los últimos 2 dígitos (00..99) y 3 dígitos (000..999)."""
    if len(matriz) == 0 or cifras < 2:
        return PruebaParesTrios(0.0, 1.0, 100, None, None, None)

    valores_pares = matriz[:, -2] * 10 + matriz[:, -1]
    conteos_pares = np.bincount(valores_pares, minlength=100)
    res_pares = stats.chisquare(conteos_pares)

    if cifras >= 3:
        valores_trios = matriz[:, -3] * 100 + matriz[:, -2] * 10 + matriz[:, -1]
        conteos_trios = np.bincount(valores_trios, minlength=1000)
        res_trios = stats.chisquare(conteos_trios)
        trios_chi2 = float(res_trios.statistic)
        trios_p = float(res_trios.pvalue)
        trios_cat = 1000
    else:
        trios_chi2 = None
        trios_p = None
        trios_cat = None

    return PruebaParesTrios(
        pares_chi2=float(res_pares.statistic),
        pares_p_valor=float(res_pares.pvalue),
        pares_categorias=100,
        trios_chi2=trios_chi2,
        trios_p_valor=trios_p,
        trios_categorias=trios_cat,
    )


def run_all_randomness_tests(df: pd.DataFrame) -> RandomnessReport:
    """Ejecuta la batería completa de pruebas de aleatoriedad sobre las cifras reales."""
    if df.empty:
        raise ValueError("El DataFrame está vacío; no se pueden ejecutar pruebas de aleatoriedad.")

    cifras = detectar_cifras(df)
    matriz = extraer_digitos_cabeza(df, cifras=cifras)
    etiquetas = etiquetas_posiciones(cifras)
    loteria = str(df.attrs.get("loteria") or (df["loteria"].iloc[0] if "loteria" in df.columns else "DESCONOCIDA"))

    reportes_pos: list[ReportePosicion] = []
    chi2_global_stat = 0.0
    chi2_global_gl = 0

    for pos in range(cifras):
        digs = matriz[:, pos]
        conteos = np.bincount(digs, minlength=10)
        chi_res = stats.chisquare(conteos)
        stat_chi = float(chi_res.statistic)
        p_chi = float(chi_res.pvalue)
        chi2_global_stat += stat_chi
        chi2_global_gl += 9

        reportes_pos.append(
            ReportePosicion(
                posicion=pos,
                etiqueta=etiquetas[pos],
                n_observaciones=int(len(digs)),
                chi_cuadrado=PruebaChiCuadrado(
                    estadistico=stat_chi,
                    p_valor=p_chi,
                    grados_libertad=9,
                    rechaza_uniforme_05=p_chi < 0.05,
                ),
                rachas=_test_rachas(digs),
                entropia=_calcular_entropia(conteos),
                ks=_test_ks_uniforme_digitos(digs),
            )
        )

    pares_trios = _test_pares_y_trios(matriz, cifras)
    p_global = float(1.0 - stats.chi2.cdf(chi2_global_stat, df=chi2_global_gl))
    entropia_media = float(np.mean([r.entropia.entropia_bits for r in reportes_pos]))
    todas_ok = all(not r.chi_cuadrado.rechaza_uniforme_05 for r in reportes_pos)

    return RandomnessReport(
        loteria=loteria,
        total_sorteos=int(len(matriz)),
        cifras_reales=cifras,
        posiciones=tuple(reportes_pos),
        pares_trios=pares_trios,
        chi2_global_estadistico=float(chi2_global_stat),
        chi2_global_p_valor=p_global,
        entropia_media_bits=entropia_media,
        todas_uniformes_05=todas_ok,
    )
