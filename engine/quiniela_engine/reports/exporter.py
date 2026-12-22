"""Exporta el reporte integral de Estadística + Oracle Engine a JSON para Android."""

from __future__ import annotations

from dataclasses import asdict
from datetime import datetime, timezone
import json
from pathlib import Path
import time

from ..data.loader import cargar_todas_loterias
from ..data.validator import validar_todas
from ..oracle.history import evaluar_walk_forward
from ..oracle.recommender import ConfiguracionOraculo, generate_recommendations
from ..stats.compare import compare_lotteries
from ..stats.frequencies import frequency_table
from ..stats.monte_carlo import simulate_and_compare
from ..stats.patterns import pattern_analysis
from ..stats.randomness import run_all_randomness_tests


def _serializar_dict_int(obj):
    if isinstance(obj, dict):
        return {str(k): _serializar_dict_int(v) for k, v in obj.items()}
    if isinstance(obj, (list, tuple)):
        return [_serializar_dict_int(x) for x in obj]
    return obj


def generar_reporte_json(
    directorio_raiz: str | Path,
    n_sim_mc: int = 100_000,
    n_eval_wf: int = 150,
) -> dict:
    """Genera un diccionario JSON completo (sin datos monetarios en el Oráculo)."""
    t0 = time.perf_counter()
    raiz = Path(directorio_raiz)
    dfs = cargar_todas_loterias(raiz, incluir_plus=True)
    validaciones = validar_todas(dfs)
    comparacion = compare_lotteries(dfs)

    loterias_payload: dict[str, dict] = {}
    for nombre, df in dfs.items():
        cifras = int(df.attrs["cifras_reales"])
        rand = run_all_randomness_tests(df)
        freqs = [frequency_table(df, position=p, lottery=nombre) for p in range(cifras)]
        mc = simulate_and_compare(df, n_sim=n_sim_mc, seed=42)
        pat = pattern_analysis(df, lottery=nombre, top_n=10)

        t_ens = time.perf_counter()
        rec = generate_recommendations(df, lottery=nombre, config=ConfiguracionOraculo(top_n=5))
        ens_ms = (time.perf_counter() - t_ens) * 1000.0

        wf = evaluar_walk_forward(df, lottery=nombre, n_evaluaciones=n_eval_wf)

        loterias_payload[nombre] = _serializar_dict_int({
            "validacion": asdict(validaciones[nombre]),
            "aleatoriedad": asdict(rand),
            "frecuencias": [asdict(f) for f in freqs],
            "monte_carlo": asdict(mc),
            "patrones": asdict(pat),
            "recomendacion": asdict(rec),
            "historial_causal": asdict(wf),
            "tiempo_ensemble_ms": round(ens_ms, 2),
        })

    duracion_s = time.perf_counter() - t0
    total_sorteos_5 = sum(len(df) for k, df in dfs.items() if k != "QUINIELA PLUS")

    return {
        "version_motor": "12.0.0",
        "generado_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "total_sorteos_reales": int(total_sorteos_5),
        "tiempo_total_seg": round(duracion_s, 2),
        "comparacion_global": _serializar_dict_int(asdict(comparacion)),
        "loterias": loterias_payload,
    }


def guardar_reporte_android(
    directorio_raiz: str | Path,
    ruta_salida: str | Path | None = None,
    n_sim_mc: int = 100_000,
    n_eval_wf: int = 150,
) -> Path:
    """Genera y escribe el JSON offline en `android/app/src/main/assets/oracle_v12_report.json`."""
    raiz = Path(directorio_raiz)
    salida = Path(ruta_salida) if ruta_salida else raiz / "android/app/src/main/assets/oracle_v12_report.json"
    salida.parent.mkdir(parents=True, exist_ok=True)
    payload = generar_reporte_json(raiz, n_sim_mc=n_sim_mc, n_eval_wf=n_eval_wf)
    salida.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    return salida


def main() -> None:
    raiz = Path(__file__).resolve().parents[3]
    out = guardar_reporte_android(raiz, n_sim_mc=100_000, n_eval_wf=150)
    datos = json.loads(out.read_text(encoding="utf-8"))
    print(f"EXPORTADO OK: {out} ({out.stat().st_size / 1024:.1f} KB)")
    print(f"Total sorteos reales: {datos['total_sorteos_reales']} | Tiempo total: {datos['tiempo_total_seg']}s")
    print("\n=== RESUMEN WALK-FORWARD CAUSAL REAL (150 sorteos c/u) ===")
    for nombre, p in datos["loterias"].items():
        wf = p["historial_causal"]
        pos_mean = sum(wf["pct_por_posicion"].values()) / len(wf["pct_por_posicion"])
        print(
            f"- {nombre} ({wf['cifras_reales']}D): "
            f"Top1={pos_mean:.2f}% (azar 10.0%) | "
            f"Top3={wf['pct_top3_digito']:.2f}% (azar 30.0%) | "
            f"Top5={wf['pct_top5_digito']:.2f}% (azar 50.0%) | "
            f"Exacto={wf['pct_exacto']:.2f}% (azar {wf['pct_exacto_azar']:.2f}%) | "
            f"ensemble={p['tiempo_ensemble_ms']:.1f}ms"
        )
        print("  Por método (Top1 / Top5):", ", ".join(
            f"{m['metodo']}: {m['pct_top1']:.1f}%/{m['pct_top5']:.1f}%"
            for m in wf["evaluacion_metodos"]
        ))


if __name__ == "__main__":
    main()
