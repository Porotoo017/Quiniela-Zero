"""Generador de sugerencias rankeadas respetando las cifras reales de cada lotería."""

from __future__ import annotations

from dataclasses import dataclass
from itertools import product

import numpy as np
import pandas as pd

from ..data.loader import detectar_cifras, extraer_digitos_cabeza
from .ensemble import EnsembleResult, ensemble_array, etiqueta_confianza
from .methods import crear_metodos_por_defecto


@dataclass(frozen=True)
class ConfiguracionOraculo:
    """Parámetros configurables para generar el ranking de sugerencias."""

    top_n: int = 5
    pesos: dict[str, float] | None = None


@dataclass(frozen=True)
class NumeroSugerido:
    """Un dígito rankeado dentro de una posición real."""

    digito: int
    score_100: float
    agreement: float
    confianza: str
    metodos_respaldo: tuple[str, ...]


@dataclass(frozen=True)
class CombinacionSugerida:
    """Combinación completa del ancho real de la lotería (4 AR, 3 MV, 2 Plus)."""

    numero: str
    score_100: float
    agreement_medio: float
    confianza: str
    metodos_respaldo: tuple[str, ...]


@dataclass(frozen=True)
class ParTrioSugerido:
    """Par (2 cifras) o trío (3 cifras) derivado de los rankings por posición."""

    numero: str
    score_100: float
    confianza: str
    metodos_respaldo: tuple[str, ...]


@dataclass(frozen=True)
class OracleRecommendation:
    """Salida completa de sugerencias rankeadas para una lotería."""

    loteria: str
    cifras_reales: int
    total_sorteos: int
    fecha_ultimo_sorteo: str
    resultados_por_posicion: tuple[EnsembleResult, ...]
    top_por_posicion: dict[str, tuple[NumeroSugerido, ...]]
    combinaciones: tuple[CombinacionSugerida, ...]
    pares_sugeridos: tuple[ParTrioSugerido, ...]
    trios_sugeridos: tuple[ParTrioSugerido, ...]


def generate_recommendations(
    df: pd.DataFrame,
    lottery: str | None = None,
    config: ConfiguracionOraculo | None = None,
) -> OracleRecommendation:
    """Genera sugerencias rankeadas del tamaño exacto de cifras reales de la lotería.

    - Ciudad, Provincia, Córdoba, Santa Fe: combinaciones de 4 cifras + pares + tríos.
    - Montevideo: combinaciones de 3 cifras + pares + tríos (nunca 4 cifras).
    - Quiniela Plus: combinaciones de 2 cifras + pares (sin tríos).
    """
    cfg = config or ConfiguracionOraculo()
    top_n = max(1, min(10, int(cfg.top_n)))

    sub = df
    if lottery is not None and "loteria" in df.columns:
        sub = df[df["loteria"].str.upper() == lottery.strip().upper()]
    if sub.empty:
        raise ValueError(f"Sin datos disponibles para generar sugerencias de '{lottery}'.")

    cifras = detectar_cifras(sub)
    matriz = extraer_digitos_cabeza(sub, cifras=cifras)
    nombre_lot = (lottery or str(sub.attrs.get("loteria", "")) or str(sub["loteria"].iloc[0])).upper()
    fecha_ult = str(sub["fecha"].iloc[-1]) if "fecha" in sub.columns else ""

    metodos = crear_metodos_por_defecto()
    resultados: list[EnsembleResult] = []
    top_por_pos: dict[str, tuple[NumeroSugerido, ...]] = {}

    for pos in range(cifras):
        ens = ensemble_array(
            digitos=matriz[:, pos],
            loteria=nombre_lot,
            posicion=pos,
            cifras_reales=cifras,
            weights=cfg.pesos,
            methods=metodos,
        )
        resultados.append(ens)
        top_por_pos[ens.etiqueta_posicion] = tuple(
            NumeroSugerido(
                digito=d,
                score_100=round(ens.scores_finales[d] * 100.0, 1),
                agreement=round(ens.agreement_top3[d], 3),
                confianza=ens.confianza_por_digito[d],
                metodos_respaldo=ens.metodos_respaldo_top3[d],
            )
            for d in ens.ranking[:top_n]
        )

    def _construir_combos(indices_pos: list[int], ancho_take: int = 3) -> list[tuple[str, float, float, tuple[str, ...]]]:
        listas = [resultados[i].ranking[:ancho_take] for i in indices_pos]
        combos_raw = []
        for tupla in product(*listas):
            txt = "".join(str(d) for d in tupla)
            score = float(np.mean([resultados[pos_i].scores_finales[d] for pos_i, d in zip(indices_pos, tupla)])) * 100.0
            agr = float(np.mean([resultados[pos_i].agreement_top3[d] for pos_i, d in zip(indices_pos, tupla)]))
            met_union = sorted({m for pos_i, d in zip(indices_pos, tupla) for m in resultados[pos_i].metodos_respaldo_top3[d]})
            combos_raw.append((txt, score, agr, tuple(met_union)))
        combos_raw.sort(key=lambda x: (-x[1], -x[2], x[0]))
        return combos_raw[:top_n]

    raw_comb = _construir_combos(list(range(cifras)), ancho_take=3)
    combinaciones = tuple(
        CombinacionSugerida(
            numero=txt,
            score_100=round(sc, 1),
            agreement_medio=round(agr, 3),
            confianza=etiqueta_confianza(agr),
            metodos_respaldo=mets,
        )
        for txt, sc, agr, mets in raw_comb
    )

    pares = ()
    if cifras >= 2:
        raw_pares = _construir_combos([cifras - 2, cifras - 1], ancho_take=3)
        pares = tuple(
            ParTrioSugerido(txt, round(sc, 1), etiqueta_confianza(agr), mets)
            for txt, sc, agr, mets in raw_pares
        )

    trios = ()
    if cifras >= 3:
        raw_trios = _construir_combos([cifras - 3, cifras - 2, cifras - 1], ancho_take=3)
        trios = tuple(
            ParTrioSugerido(txt, round(sc, 1), etiqueta_confianza(agr), mets)
            for txt, sc, agr, mets in raw_trios
        )

    return OracleRecommendation(
        loteria=nombre_lot,
        cifras_reales=cifras,
        total_sorteos=int(len(matriz)),
        fecha_ultimo_sorteo=fecha_ult,
        resultados_por_posicion=tuple(resultados),
        top_por_posicion=top_por_pos,
        combinaciones=combinaciones,
        pares_sugeridos=pares,
        trios_sugeridos=trios,
    )
