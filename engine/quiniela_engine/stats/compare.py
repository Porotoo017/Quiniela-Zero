"""Comparación estadística y test de homogeneidad chi-cuadrado entre las 6 loterías."""

from __future__ import annotations

from dataclasses import dataclass

import numpy as np
import pandas as pd
from scipy import stats

from ..data.loader import detectar_cifras, extraer_digitos_cabeza

# Offset contando desde la derecha: 0=Unidad, 1=Decena, 2=Centena, 3=Millar
_NOMBRE_OFFSET_DERECHA: dict[int, str] = {
    0: "Unidad (última cifra)",
    1: "Decena (anteúltima cifra)",
    2: "Centena (antepenúltima cifra)",
    3: "Millar (primera cifra 4D)",
}


@dataclass(frozen=True)
class ComparacionPosicion:
    """Test de homogeneidad chi-cuadrado entre todas las loterías con esa posición real."""

    offset_derecha: int
    etiqueta: str
    loterias_incluidas: tuple[str, ...]
    chi2_estadistico: float
    grados_libertad: int
    p_valor: float
    homogeneas_05: bool


@dataclass(frozen=True)
class ComparacionPar:
    """Homogeneidad chi-cuadrado por pares de loterías (corregida por Bonferroni)."""

    loteria_a: str
    loteria_b: str
    offset_derecha: int
    chi2_estadistico: float
    p_valor: float
    p_valor_bonferroni: float
    homogeneas_05: bool


@dataclass(frozen=True)
class ComparisonReport:
    """Reporte comparativo integral entre las loterías provistas."""

    loterias: tuple[str, ...]
    cifras_por_loteria: dict[str, int]
    sorteos_por_loteria: dict[str, int]
    homogeneidad_por_posicion: tuple[ComparacionPosicion, ...]
    comparaciones_pares: tuple[ComparacionPar, ...]
    todas_homogeneas_05: bool


def compare_lotteries(dfs: dict[str, pd.DataFrame]) -> ComparisonReport:
    """Ejecuta pruebas de homogeneidad chi-cuadrado entre las loterías del diccionario.

    Alinea posiciones reales desde la derecha para respetar las dimensiones nativas:
    - Unidad y Decena: comparan hasta las 6 loterías (incluye Quiniela Plus y Montevideo).
    - Centena: compara las 5 loterías tradicionales (excluye Quiniela Plus).
    - Millar: compara únicamente las 4 loterías de 4 cifras (excluye Montevideo y Plus).
    """
    if len(dfs) < 2:
        raise ValueError("Se necesitan al menos 2 loterías para comparar homogeneidad.")

    nombres = tuple(dfs.keys())
    cifras_map: dict[str, int] = {}
    sorteos_map: dict[str, int] = {}
    matrices: dict[str, np.ndarray] = {}

    for nombre, df in dfs.items():
        if df.empty:
            raise ValueError(f"El DataFrame de {nombre} está vacío.")
        c = detectar_cifras(df)
        cifras_map[nombre] = c
        matrices[nombre] = extraer_digitos_cabeza(df, cifras=c)
        sorteos_map[nombre] = len(matrices[nombre])

    max_cifras = max(cifras_map.values())
    resultados_pos: list[ComparacionPosicion] = []
    comparaciones_pares_raw: list[tuple[str, str, int, float, float]] = []

    for offset in range(max_cifras):
        elegibles = [n for n in nombres if cifras_map[n] > offset]
        if len(elegibles) < 2:
            continue

        tabla = np.vstack([
            np.bincount(matrices[n][:, cifras_map[n] - 1 - offset], minlength=10)
            for n in elegibles
        ])
        chi2, p_val, gl, _ = stats.chi2_contingency(tabla)
        resultados_pos.append(
            ComparacionPosicion(
                offset_derecha=offset,
                etiqueta=_NOMBRE_OFFSET_DERECHA.get(offset, f"Offset derecha {offset}"),
                loterias_incluidas=tuple(elegibles),
                chi2_estadistico=float(chi2),
                grados_libertad=int(gl),
                p_valor=float(p_val),
                homogeneas_05=float(p_val) >= 0.05,
            )
        )

        for i in range(len(elegibles)):
            for j in range(i + 1, len(elegibles)):
                a, b = elegibles[i], elegibles[j]
                sub_tabla = np.vstack([tabla[i], tabla[j]])
                chi_p, p_p, _, _ = stats.chi2_contingency(sub_tabla)
                comparaciones_pares_raw.append((a, b, offset, float(chi_p), float(p_p)))

    m = max(len(comparaciones_pares_raw), 1)
    comparaciones_pares = tuple(
        ComparacionPar(
            loteria_a=a,
            loteria_b=b,
            offset_derecha=off,
            chi2_estadistico=chi_p,
            p_valor=p_p,
            p_valor_bonferroni=min(1.0, p_p * m),
            homogeneas_05=min(1.0, p_p * m) >= 0.05,
        )
        for a, b, off, chi_p, p_p in comparaciones_pares_raw
    )

    todas_ok = all(r.homogeneas_05 for r in resultados_pos)
    return ComparisonReport(
        loterias=nombres,
        cifras_por_loteria=cifras_map,
        sorteos_por_loteria=sorteos_map,
        homogeneidad_por_posicion=tuple(resultados_pos),
        comparaciones_pares=comparaciones_pares,
        todas_homogeneas_05=todas_ok,
    )
