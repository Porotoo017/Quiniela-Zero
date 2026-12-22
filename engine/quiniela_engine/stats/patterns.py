"""Análisis descriptivo de atrasos, pares/tríos, terminaciones, paridad y suma de dígitos."""

from __future__ import annotations

from dataclasses import dataclass
import math

import numpy as np
import pandas as pd
from scipy import stats

from ..data.loader import detectar_cifras, etiquetas_posiciones, extraer_digitos_cabeza


@dataclass(frozen=True)
class AtrasoDigito:
    """Atraso actual y máximo observado para un dígito en una posición real."""

    digito: int
    atraso_actual: int
    atraso_maximo: int
    apariciones: int


@dataclass(frozen=True)
class ParTripleteFrecuente:
    """Frecuencia de una terminación (par 00..99 o trío 000..999)."""

    valor: str
    conteo: int
    frecuencia: float


@dataclass(frozen=True)
class ResumenParidad:
    """Balance de cabezas pares e impares."""

    pares: int
    impares: int
    proporcion_pares: float
    chi2_estadistico: float
    p_valor: float


@dataclass(frozen=True)
class ResumenSuma:
    """Estadística de la suma de dígitos reales de la cabeza."""

    media_observada: float
    media_esperada: float
    desv_observada: float
    desv_esperada: float
    minimo: int
    maximo: int


@dataclass(frozen=True)
class PatternReport:
    """Reporte completo de patrones descriptivos de una lotería."""

    loteria: str
    total_sorteos: int
    cifras_reales: int
    atrasos_por_posicion: dict[str, tuple[AtrasoDigito, ...]]
    terminaciones_top: tuple[ParTripleteFrecuente, ...]
    terminaciones_menos: tuple[ParTripleteFrecuente, ...]
    trios_top: tuple[ParTripleteFrecuente, ...]
    paridad: ResumenParidad
    suma_digitos: ResumenSuma


def _calcular_atrasos(digitos: np.ndarray) -> tuple[AtrasoDigito, ...]:
    n = len(digitos)
    salida: list[AtrasoDigito] = []
    for d in range(10):
        idx = np.flatnonzero(digitos == d)
        if len(idx) == 0:
            salida.append(AtrasoDigito(d, n, n, 0))
            continue
        actual = int((n - 1) - idx[-1])
        gaps = [int(idx[0])]
        if len(idx) > 1:
            gaps.extend(int(g - 1) for g in np.diff(idx))
        gaps.append(actual)
        salida.append(AtrasoDigito(d, actual, max(gaps), int(len(idx))))
    return tuple(salida)


def _top_bottom_combinaciones(
    valores: np.ndarray,
    total_categorias: int,
    ancho: int,
    top_n: int = 10,
) -> tuple[tuple[ParTripleteFrecuente, ...], tuple[ParTripleteFrecuente, ...]]:
    n = float(len(valores))
    conteos = np.bincount(valores, minlength=total_categorias)
    orden_desc = np.argsort(-conteos, kind="mergesort")
    orden_asc = np.argsort(conteos, kind="mergesort")
    top = tuple(
        ParTripleteFrecuente(
            valor=str(int(k)).zfill(ancho),
            conteo=int(conteos[k]),
            frecuencia=float(conteos[k] / n),
        )
        for k in orden_desc[:top_n]
    )
    bottom = tuple(
        ParTripleteFrecuente(
            valor=str(int(k)).zfill(ancho),
            conteo=int(conteos[k]),
            frecuencia=float(conteos[k] / n),
        )
        for k in orden_asc[:top_n]
    )
    return top, bottom


def pattern_analysis(df: pd.DataFrame, lottery: str | None = None, top_n: int = 10) -> PatternReport:
    """Analiza atrasos, terminaciones, tríos, paridad y suma de dígitos reales."""
    sub = df
    if lottery is not None and "loteria" in df.columns:
        sub = df[df["loteria"].str.upper() == lottery.strip().upper()]
    if sub.empty:
        raise ValueError(f"Sin datos disponibles para análisis de patrones: {lottery}")

    cifras = detectar_cifras(sub)
    matriz = extraer_digitos_cabeza(sub, cifras=cifras)
    etiquetas = etiquetas_posiciones(cifras)
    nombre_lot = (lottery or str(sub.attrs.get("loteria", "")) or str(sub["loteria"].iloc[0])).upper()

    atrasos = {etiquetas[i]: _calcular_atrasos(matriz[:, i]) for i in range(cifras)}

    pares_vals = matriz[:, -2] * 10 + matriz[:, -1] if cifras >= 2 else matriz[:, -1]
    cat_pares = 100 if cifras >= 2 else 10
    ancho_pares = 2 if cifras >= 2 else 1
    term_top, term_min = _top_bottom_combinaciones(pares_vals, cat_pares, ancho_pares, top_n=top_n)

    if cifras >= 3:
        trios_vals = matriz[:, -3] * 100 + matriz[:, -2] * 10 + matriz[:, -1]
        trios_top, _ = _top_bottom_combinaciones(trios_vals, 1000, 3, top_n=top_n)
    else:
        trios_top = ()

    ult_dig = matriz[:, -1]
    pares_cnt = int(np.sum(ult_dig % 2 == 0))
    impares_cnt = int(len(ult_dig) - pares_cnt)
    chi_par = stats.chisquare([pares_cnt, impares_cnt])
    paridad = ResumenParidad(
        pares=pares_cnt,
        impares=impares_cnt,
        proporcion_pares=float(pares_cnt / len(ult_dig)),
        chi2_estadistico=float(chi_par.statistic),
        p_valor=float(chi_par.pvalue),
    )

    sumas = matriz.sum(axis=1)
    media_esp = 4.5 * cifras
    desv_esp = math.sqrt(8.25 * cifras)
    resumen_suma = ResumenSuma(
        media_observada=float(np.mean(sumas)),
        media_esperada=float(media_esp),
        desv_observada=float(np.std(sumas, ddof=1)) if len(sumas) > 1 else 0.0,
        desv_esperada=float(desv_esp),
        minimo=int(np.min(sumas)),
        maximo=int(np.max(sumas)),
    )

    return PatternReport(
        loteria=nombre_lot,
        total_sorteos=int(len(matriz)),
        cifras_reales=cifras,
        atrasos_por_posicion=atrasos,
        terminaciones_top=term_top,
        terminaciones_menos=term_min,
        trios_top=trios_top,
        paridad=paridad,
        suma_digitos=resumen_suma,
    )
