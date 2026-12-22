"""Simulación Monte Carlo vectorizada (100.000 sorteos sintéticos) y comparación."""

from __future__ import annotations

from dataclasses import dataclass

import numpy as np
import pandas as pd
from scipy import stats

from ..data.loader import detectar_cifras, etiquetas_posiciones, extraer_digitos_cabeza


@dataclass(frozen=True)
class ComparacionPosicionMC:
    """Comparación entre la distribución real y la simulada para una posición."""

    posicion: int
    etiqueta: str
    frecuencias_reales: tuple[float, ...]
    frecuencias_simuladas: tuple[float, ...]
    banda_p2_5: tuple[float, ...]
    banda_p97_5: tuple[float, ...]
    distancia_variacion_total: float
    divergencia_kl: float
    ks_estadistico: float
    ks_p_valor: float
    digitos_dentro_banda_95: int


@dataclass(frozen=True)
class MonteCarloReport:
    """Reporte completo de comparación real vs. Monte Carlo uniforme."""

    loteria: str
    cifras_reales: int
    n_sorteos_reales: int
    n_simulaciones: int
    semilla: int
    posiciones: tuple[ComparacionPosicionMC, ...]
    distancia_vt_media: float
    ks_p_valor_minimo: float
    consistente_con_azar_95: bool


def simulate_and_compare(
    df: pd.DataFrame,
    n_sim: int = 100_000,
    seed: int = 42,
    n_replicas_banda: int = 200,
) -> MonteCarloReport:
    """Simula `n_sim` sorteos sintéticos uniformes y los compara con el historial real.

    Para estimar bandas de confianza del 95% ajustadas al tamaño muestral real,
    genera además `n_replicas_banda` lotes del tamaño exacto `n_sorteos_reales`.
    """
    if df.empty:
        raise ValueError("El DataFrame está vacío; no se puede ejecutar Monte Carlo.")
    if n_sim < 1000:
        raise ValueError("n_sim debe ser al menos 1.000 para estabilidad estadística.")

    cifras = detectar_cifras(df)
    matriz_real = extraer_digitos_cabeza(df, cifras=cifras)
    n_real = int(len(matriz_real))
    etiquetas = etiquetas_posiciones(cifras)
    loteria = str(df.attrs.get("loteria") or (df["loteria"].iloc[0] if "loteria" in df.columns else "DESCONOCIDA"))

    rng = np.random.default_rng(seed)
    sinteticos = rng.integers(0, 10, size=(n_sim, cifras), dtype=np.int8)

    resultados: list[ComparacionPosicionMC] = []
    eps = 1e-12

    for pos in range(cifras):
        real_col = matriz_real[:, pos]
        sim_col = sinteticos[:, pos]

        p_real = np.bincount(real_col, minlength=10) / float(n_real)
        p_sim = np.bincount(sim_col, minlength=10) / float(n_sim)

        # Total Variation Distance = 0.5 * sum(|p_real - p_sim|)
        tvd = float(0.5 * np.sum(np.abs(p_real - p_sim)))
        # KL(real || sim) suavizada para evitar log(0)
        p_r_s = np.clip(p_real, eps, 1.0)
        p_s_s = np.clip(p_sim, eps, 1.0)
        p_r_s /= p_r_s.sum()
        p_s_s /= p_s_s.sum()
        kl = float(np.sum(p_r_s * np.log(p_r_s / p_s_s)))

        ks_res = stats.ks_2samp(real_col, sim_col)

        # Banda 95% ajustada al tamaño muestral real usando multinomial exacta
        muestras_mult = rng.multinomial(n_real, np.full(10, 0.10), size=n_replicas_banda) / float(n_real)
        p2_5 = np.percentile(muestras_mult, 2.5, axis=0)
        p97_5 = np.percentile(muestras_mult, 97.5, axis=0)
        dentro = int(np.sum((p_real >= p2_5) & (p_real <= p97_5)))

        resultados.append(
            ComparacionPosicionMC(
                posicion=pos,
                etiqueta=etiquetas[pos],
                frecuencias_reales=tuple(float(x) for x in p_real),
                frecuencias_simuladas=tuple(float(x) for x in p_sim),
                banda_p2_5=tuple(float(x) for x in p2_5),
                banda_p97_5=tuple(float(x) for x in p97_5),
                distancia_variacion_total=tvd,
                divergencia_kl=kl,
                ks_estadistico=float(ks_res.statistic),
                ks_p_valor=float(ks_res.pvalue),
                digitos_dentro_banda_95=dentro,
            )
        )

    tvd_media = float(np.mean([r.distancia_variacion_total for r in resultados]))
    ks_min = float(min(r.ks_p_valor for r in resultados))
    consistente = all(r.ks_p_valor >= 0.05 for r in resultados)

    return MonteCarloReport(
        loteria=loteria,
        cifras_reales=cifras,
        n_sorteos_reales=n_real,
        n_simulaciones=int(n_sim),
        semilla=int(seed),
        posiciones=tuple(resultados),
        distancia_vt_media=tvd_media,
        ks_p_valor_minimo=ks_min,
        consistente_con_azar_95=consistente,
    )
