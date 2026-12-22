"""Ejecutor de consola para imprimir el reporte estadístico real sobre los CSVs."""

from __future__ import annotations

import time
from pathlib import Path

from ..data.loader import cargar_todas_loterias
from ..data.validator import validar_todas
from .compare import compare_lotteries
from .frequencies import frequency_table
from .monte_carlo import simulate_and_compare
from .patterns import pattern_analysis
from .randomness import run_all_randomness_tests


def main() -> None:
    raiz = Path(__file__).resolve().parents[3]
    t0 = time.perf_counter()
    dfs = cargar_todas_loterias(raiz, incluir_plus=True)
    validaciones = validar_todas(dfs)

    print("=== VALIDACIÓN DE DATOS REALES (6 LOTERÍAS) ===")
    for nombre, val in validaciones.items():
        print(
            f"- {nombre}: filas={val.total_filas} cifras={val.cifras_reales} "
            f"rango={val.fecha_inicio_ar}..{val.fecha_fin_ar} "
            f"dup={val.duplicados} dom={val.domingos} turn_inv={val.turnos_invalidos} "
            f"num_inv={val.numeros_invalidos} ok={val.es_valido}"
        )

    print("\n=== ALEATORIEDAD POR LOTERÍA ===")
    for nombre, df in dfs.items():
        rep = run_all_randomness_tests(df)
        print(
            f"- {nombre} ({rep.cifras_reales} cifras, n={rep.total_sorteos}): "
            f"chi2_global={rep.chi2_global_estadistico:.2f} p={rep.chi2_global_p_valor:.4f} "
            f"entropia_media={rep.entropia_media_bits:.4f} bits "
            f"pares_p={rep.pares_trios.pares_p_valor:.4f} "
            f"trios_p={f'{rep.pares_trios.trios_p_valor:.4f}' if rep.pares_trios.trios_p_valor is not None else 'N/A'}"
        )

    print("\n=== FRECUENCIAS IC 95% WILSON (ÚLTIMA CIFRA) ===")
    for nombre, df in dfs.items():
        cifras = int(df.attrs["cifras_reales"])
        freq = frequency_table(df, position=cifras - 1, lottery=nombre)
        sig = [f.digito for f in freq.filas if f.significativo_05]
        print(
            f"- {nombre} ({freq.etiqueta_posicion}): "
            f"cobertura_IC95={freq.cobertura_ic95 * 100:.1f}% sig_05={sig} p_chi2={freq.chi2_p_valor:.4f}"
        )

    print("\n=== MONTE CARLO (100.000 SIMULACIONES) ===")
    for nombre, df in dfs.items():
        mc = simulate_and_compare(df, n_sim=100_000, seed=42)
        print(
            f"- {nombre}: tvd_media={mc.distancia_vt_media:.5f} "
            f"ks_p_min={mc.ks_p_valor_minimo:.4f} consistente_95={mc.consistente_con_azar_95}"
        )

    print("\n=== PATRONES (PARIDAD Y SUMA DE DÍGITOS) ===")
    for nombre, df in dfs.items():
        pat = pattern_analysis(df, lottery=nombre)
        print(
            f"- {nombre}: pares={pat.paridad.proporcion_pares * 100:.2f}% (p={pat.paridad.p_valor:.4f}) "
            f"suma_media={pat.suma_digitos.media_observada:.3f} (esp={pat.suma_digitos.media_esperada:.1f})"
        )

    print("\n=== HOMOGENEIDAD CHI² ENTRE LAS 6 LOTERÍAS ===")
    comp = compare_lotteries(dfs)
    for pos in comp.homogeneidad_por_posicion:
        print(
            f"- {pos.etiqueta} ({len(pos.loterias_incluidas)} loterías): "
            f"chi2={pos.chi2_estadistico:.2f} gl={pos.grados_libertad} p={pos.p_valor:.4f} "
            f"homogeneas={pos.homogeneas_05}"
        )

    print(f"\nTiempo total análisis Fase 1: {time.perf_counter() - t0:.2f}s")


if __name__ == "__main__":
    main()
