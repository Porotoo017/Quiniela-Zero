"""Tests unitarios para sync_other_lotteries.py (Córdoba, Santa Fe y Montevideo)."""

from __future__ import annotations

import datetime as dt
from pathlib import Path

from sync_other_lotteries import (
    cargar_csv_existente,
    guardar_csv_ordenado,
    normalizar_montevideo,
    parse_montevideo_html,
    parse_soytimbero_html,
)


def _tabla_soytimbero(titulo: str, offset: int = 1000) -> str:
    rows = []
    for i in range(1, 11):
        n1 = f"{offset + i:04d}"
        n2 = f"{offset + i + 10:04d}"
        rows.append(f"<tr><td>{i:02d}</td><td>{n1}</td><td>{i + 10:02d}</td><td>{n2}</td></tr>")
    return f"<table><thead><tr><th>{titulo}</th></tr></thead><tbody>{''.join(rows)}</tbody></table>"


def test_parse_soytimbero_excluye_turista_y_ordena():
    html = (
        _tabla_soytimbero("NOCTURNA lunes 28/12/2026", 1000)
        + _tabla_soytimbero("TURISTA lunes 28/12/2026", 2000)
        + _tabla_soytimbero("LA PREVIA lunes 28/12/2026", 3000)
    )
    res = parse_soytimbero_html(html, "CORDOBA", dt.date(2026, 12, 28))
    assert len(res) == 2
    assert {r[2] for r in res} == {"NOCTURNA", "LA PREVIA"}
    assert all(len(r[3]) == 20 for r in res)


def test_parse_montevideo_regla_sabado_y_normalizacion():
    def card(titulo: str, base: int) -> str:
        rows = []
        for i in range(1, 21):
            rows.append(f"<tr><th class=\"result-position\">{i}</th><td class=\"result-number\">{base + i:03d}</td></tr>")
        return f"<article class=\"result-card\"><h3>{titulo}</h3><table class=\"result-table\"><tbody>{''.join(rows)}</tbody></table></article>"

    html = card("Sorteo VESPERTINO", 100) + card("Sorteo NOCTURNO", 200)
    # Sábado: solo NOCTURNA permitida
    sab = parse_montevideo_html(html, dt.date(2026, 12, 26))
    assert len(sab) == 1
    assert sab[0][2] == "NOCTURNA"
    assert sab[0][3][0] == "0201"
    # Lunes: VESPERTINA y NOCTURNA
    lun = parse_montevideo_html(html, dt.date(2026, 12, 28))
    assert {r[2] for r in lun} == {"VESPERTINA", "NOCTURNA"}
    # Normaliza millar constante > 0
    assert normalizar_montevideo([f"2{i:03d}" for i in range(20)])[0] == "0000"


def test_guardar_y_cargar_csv_orden_cronologico(tmp_path: Path):
    ruta = tmp_path / "cordoba_test.csv"
    filas = {
        ("2026-12-28", "CORDOBA", "NOCTURNA"): [f"{i:04d}" for i in range(20)],
        ("2026-12-28", "CORDOBA", "PRIMERA"): [f"{i + 100:04d}" for i in range(20)],
        ("2026-12-28", "CORDOBA", "LA PREVIA"): [f"{i + 200:04d}" for i in range(20)],
    }
    guardar_csv_ordenado(ruta, filas)
    lineas = ruta.read_text(encoding="utf-8").strip().splitlines()
    assert [l.split(",")[2] for l in lineas[1:]] == ["LA PREVIA", "PRIMERA", "NOCTURNA"]
    recargado = cargar_csv_existente(ruta)
    assert set(recargado.keys()) == set(filas.keys())
