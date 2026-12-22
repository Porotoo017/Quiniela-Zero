"""Evaluación histórica estrictamente causal (walk-forward) frente al azar esperado."""

from __future__ import annotations

from dataclasses import dataclass

import numpy as np
import pandas as pd

from ..data.loader import detectar_cifras, etiquetas_posiciones, extraer_digitos_cabeza
from .ensemble import ensemble_array
from .methods import (
    DispersionScorer,
    EntropyScorer,
    FrequencyScorer,
    MarkovScorer,
    MomentumScorer,
    MonteCarloScorer,
    PatternScorer,
    RecencyScorer,
)


@dataclass(frozen=True)
class RegistroEvaluacion:
    """Registro puntual de una sugerencia comparada con el resultado real observado."""

    fecha_iso: str
    sugerido: str
    real: str
    coincidencias_posicion: tuple[bool, ...]
    acierto_exacto: bool


@dataclass(frozen=True)
class EvaluacionMetodo:
    """Rendimiento causal por método individual (comparado contra azar 10/30/50%)."""

    metodo: str
    aciertos_top1: int
    aciertos_top3: int
    aciertos_top5: int
    evaluaciones_digito: int
    pct_top1: float
    pct_top3: float
    pct_top5: float
    diff_vs_azar_top1: float
    diff_vs_azar_top5: float


@dataclass(frozen=True)
class OracleHistoryReport:
    """Métricas honestas de rendimiento real comparado con el azar matemático."""

    loteria: str
    cifras_reales: int
    total_sugerencias: int
    aciertos_exactos: int
    pct_exacto: float
    pct_exacto_azar: float
    pct_por_posicion: dict[str, float]
    pct_esperado_azar_posicion: float
    diferencia_por_posicion: dict[str, float]
    pct_top3_digito: float
    pct_top5_digito: float
    registros_recientes: tuple[RegistroEvaluacion, ...]
    evaluacion_metodos: tuple[EvaluacionMetodo, ...] = ()


def track_and_evaluate(
    suggestions: list[dict | str],
    actual_results: list[str],
    loteria: str = "GENERAL",
) -> OracleHistoryReport:
    """Compara una lista de sugerencias emitidas contra sus resultados reales."""
    if len(suggestions) != len(actual_results):
        raise ValueError("La cantidad de sugerencias y resultados reales debe coincidir.")
    if not suggestions:
        raise ValueError("Se requiere al menos una sugerencia para evaluar.")

    norm_sug: list[tuple[str, str]] = []
    for item in suggestions:
        if isinstance(item, dict):
            norm_sug.append((str(item.get("fecha", "")), str(item["numero"]).strip()))
        else:
            norm_sug.append(("", str(item).strip()))

    norm_real = [str(r).strip() for r in actual_results]
    cifras = max(len(norm_real[0]), len(norm_sug[0][1]))
    etiquetas = etiquetas_posiciones(cifras)

    hits_pos = np.zeros(cifras, dtype=np.int64)
    exactos = 0
    registros: list[RegistroEvaluacion] = []

    for (fecha, sug), real in zip(norm_sug, norm_real):
        s_pad = sug.zfill(cifras)[-cifras:]
        r_pad = real.zfill(cifras)[-cifras:]
        flags = tuple(s_pad[i] == r_pad[i] for i in range(cifras))
        for i, ok in enumerate(flags):
            if ok:
                hits_pos[i] += 1
        ex = (s_pad == r_pad)
        if ex:
            exactos += 1
        registros.append(RegistroEvaluacion(fecha, s_pad, r_pad, flags, ex))

    n = float(len(registros))
    pct_pos = {etiquetas[i]: float(hits_pos[i] * 100.0 / n) for i in range(cifras)}
    azar_pos = 10.0
    diff_pos = {etq: float(val - azar_pos) for etq, val in pct_pos.items()}
    azar_exacto = 100.0 / (10 ** cifras)

    return OracleHistoryReport(
        loteria=loteria.upper(),
        cifras_reales=cifras,
        total_sugerencias=len(registros),
        aciertos_exactos=exactos,
        pct_exacto=float(exactos * 100.0 / n),
        pct_exacto_azar=float(azar_exacto),
        pct_por_posicion=pct_pos,
        pct_esperado_azar_posicion=azar_pos,
        diferencia_por_posicion=diff_pos,
        pct_top3_digito=0.0,
        pct_top5_digito=0.0,
        registros_recientes=tuple(registros[-30:]),
    )


def evaluar_walk_forward(
    df: pd.DataFrame,
    lottery: str | None = None,
    n_evaluaciones: int = 200,
    weights: dict[str, float] | None = None,
) -> OracleHistoryReport:
    """Evalúa de forma estrictamente causal (sin datos futuros) los últimos `n_evaluaciones` sorteos.

    Para cada sorteo t usa únicamente los sorteos [0..t-1] para calcular:
    - Coincidencia Top-1 por dígito vs azar 10,0%
    - Coincidencia Top-3 por dígito vs azar 30,0%
    - Coincidencia Top-5 por dígito vs azar 50,0%
    - Coincidencia exacta completa vs azar 1/10^cifras
    """
    sub = df
    if lottery is not None and "loteria" in df.columns:
        sub = df[df["loteria"].str.upper() == lottery.strip().upper()]
    if len(sub) < 60:
        raise ValueError("Se necesitan al menos 60 sorteos para evaluación walk-forward.")

    cifras = detectar_cifras(sub)
    matriz = extraer_digitos_cabeza(sub, cifras=cifras)
    fechas = sub["fecha"].astype(str).tolist()
    nombre_lot = (lottery or str(sub.attrs.get("loteria", "")) or str(sub["loteria"].iloc[0])).upper()
    etiquetas = etiquetas_posiciones(cifras)

    # MonteCarlo rápido en walk-forward (10k sims/paso) para equilibrio rigor/velocidad
    metodos = [
        FrequencyScorer(),
        RecencyScorer(),
        MarkovScorer(),
        PatternScorer(),
        MonteCarloScorer(n_sim=10_000, seed=2026),
        DispersionScorer(),
        MomentumScorer(),
        EntropyScorer(),
    ]

    inicio = max(50, len(matriz) - int(n_evaluaciones))
    total_eval = len(matriz) - inicio
    total_digs = total_eval * cifras

    ens_top1_pos = np.zeros(cifras, dtype=np.int64)
    ens_top3 = 0
    ens_top5 = 0
    ens_exactos = 0
    registros: list[RegistroEvaluacion] = []

    m_top1 = {m.name: 0 for m in metodos}
    m_top3 = {m.name: 0 for m in metodos}
    m_top5 = {m.name: 0 for m in metodos}

    for t in range(inicio, len(matriz)):
        real_row = matriz[t]
        sug_digs = []
        flags = []
        for pos in range(cifras):
            hist_col = matriz[:t, pos]
            ens = ensemble_array(
                digitos=hist_col,
                loteria=nombre_lot,
                posicion=pos,
                cifras_reales=cifras,
                weights=weights,
                methods=metodos,
            )
            real_d = int(real_row[pos])
            sug_d = ens.ranking[0]
            sug_digs.append(str(sug_d))
            ok = (sug_d == real_d)
            flags.append(ok)
            if ok:
                ens_top1_pos[pos] += 1
            if real_d in ens.ranking[:3]:
                ens_top3 += 1
            if real_d in ens.ranking[:5]:
                ens_top5 += 1
            for det in ens.detalle_metodos:
                if real_d == det.ranking[0]:
                    m_top1[det.nombre] += 1
                if real_d in det.ranking[:3]:
                    m_top3[det.nombre] += 1
                if real_d in det.ranking[:5]:
                    m_top5[det.nombre] += 1

        ex = all(flags)
        if ex:
            ens_exactos += 1
        registros.append(
            RegistroEvaluacion(
                fecha_iso=fechas[t],
                sugerido="".join(sug_digs),
                real="".join(str(int(x)) for x in real_row),
                coincidencias_posicion=tuple(flags),
                acierto_exacto=ex,
            )
        )

    pct_pos = {etiquetas[i]: float(ens_top1_pos[i] * 100.0 / total_eval) for i in range(cifras)}
    diff_pos = {etq: float(v - 10.0) for etq, v in pct_pos.items()}
    eval_metodos = tuple(
        EvaluacionMetodo(
            metodo=m.name,
            aciertos_top1=m_top1[m.name],
            aciertos_top3=m_top3[m.name],
            aciertos_top5=m_top5[m.name],
            evaluaciones_digito=total_digs,
            pct_top1=float(m_top1[m.name] * 100.0 / total_digs),
            pct_top3=float(m_top3[m.name] * 100.0 / total_digs),
            pct_top5=float(m_top5[m.name] * 100.0 / total_digs),
            diff_vs_azar_top1=float(m_top1[m.name] * 100.0 / total_digs - 10.0),
            diff_vs_azar_top5=float(m_top5[m.name] * 100.0 / total_digs - 50.0),
        )
        for m in metodos
    )

    return OracleHistoryReport(
        loteria=nombre_lot,
        cifras_reales=cifras,
        total_sugerencias=total_eval,
        aciertos_exactos=ens_exactos,
        pct_exacto=float(ens_exactos * 100.0 / total_eval),
        pct_exacto_azar=float(100.0 / (10 ** cifras)),
        pct_por_posicion=pct_pos,
        pct_esperado_azar_posicion=10.0,
        diferencia_por_posicion=diff_pos,
        pct_top3_digito=float(ens_top3 * 100.0 / total_digs),
        pct_top5_digito=float(ens_top5 * 100.0 / total_digs),
        registros_recientes=tuple(registros[-30:]),
        evaluacion_metodos=eval_metodos,
    )
