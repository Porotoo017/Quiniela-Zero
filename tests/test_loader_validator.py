"""Tests de carga, detección automática de cifras reales y validación."""

from __future__ import annotations

from pathlib import Path

import pandas as pd
import pytest

from quiniela_engine.data.loader import (
    QUINIELA_PLUS,
    TODAS_LOTERIAS,
    cargar_csv_loteria,
    derivar_quiniela_plus,
    detectar_cifras,
    etiquetas_posiciones,
    extraer_digitos_cabeza,
    formatear_fecha_ar,
    normalizar_extracto_montevideo,
)
from quiniela_engine.data.validator import validar_dataframe, validar_todas


def test_formatear_fecha_ar():
    assert formatear_fecha_ar("2026-12-21") == "21/12/2026"
    assert formatear_fecha_ar("2026-12-21T15:00:00") == "21/12/2026"
    assert formatear_fecha_ar("--") == "--"


def test_normalizar_extracto_montevideo_millar_constante():
    crudo = ["2856", "2129", "2407", "2169", "2659", "2826", "2725", "2125", "2768", "2289",
             "2596", "2960", "2719", "2710", "2019", "2176", "2350", "2535", "2653", "2886"]
    norm = normalizar_extracto_montevideo(crudo)
    assert norm[0] == "0856"
    assert all(x.startswith("0") for x in norm)

    ya_limpio = ["0856"] * 20
    assert normalizar_extracto_montevideo(ya_limpio) == ya_limpio
    assert normalizar_extracto_montevideo(["123"]) == ["0123"]


def test_etiquetas_posiciones():
    assert etiquetas_posiciones(4) == ("Cabeza", "1ª", "2ª", "3ª")
    assert etiquetas_posiciones(3) == ("Cabeza", "1ª", "2ª")
    assert etiquetas_posiciones(2) == ("Decena", "Unidad")
    assert etiquetas_posiciones(5) == ("Pos 1", "Pos 2", "Pos 3", "Pos 4", "Pos 5")


def test_carga_real_y_cifras_automaticas(todas_loterias_reales):
    assert set(todas_loterias_reales.keys()) == set(TODAS_LOTERIAS)
    for jur in ("CIUDAD", "PROVINCIA", "CORDOBA", "SANTA FE"):
        df = todas_loterias_reales[jur]
        assert detectar_cifras(df) == 4
        assert df.attrs["cifras_reales"] == 4
        assert len(df) > 8000
    mv = todas_loterias_reales["MONTEVIDEO"]
    assert detectar_cifras(mv) == 3
    assert mv.attrs["cifras_reales"] == 3
    assert all(len(x) == 3 for x in mv["cabeza"].head(20))
    assert set(mv["turno"].unique()) == {"VESPERTINA", "NOCTURNA"}

    plus = todas_loterias_reales[QUINIELA_PLUS]
    assert detectar_cifras(plus) == 2
    assert plus.attrs["cifras_reales"] == 2
    assert set(plus["turno"].unique()) == {"NOCTURNA"}


def test_validacion_integral_6_loterias(todas_loterias_reales):
    reportes = validar_todas(todas_loterias_reales)
    for nombre, rep in reportes.items():
        assert rep.es_valido, f"Fallo en validación de {nombre}: {rep.detalle}"
        assert rep.duplicados == 0
        assert rep.domingos == 0
        assert rep.turnos_invalidos == 0
        assert rep.numeros_invalidos == 0
        assert "/" in rep.fecha_inicio_ar and "/" in rep.fecha_fin_ar


def test_errores_y_casos_borde(tmp_path: Path):
    with pytest.raises(FileNotFoundError):
        cargar_csv_loteria(tmp_path / "no_existe.csv")

    vacio = pd.DataFrame(columns=["fecha", "loteria", "turno", "n1"])
    rep = validar_dataframe(vacio, "PROVINCIA")
    assert not rep.es_valido
    with pytest.raises(ValueError):
        detectar_cifras(vacio)

    mal_df = pd.DataFrame({"fecha": ["2026-12-20"], "loteria": ["MONTEVIDEO"], "turno": ["LA PREVIA"], "n1": ["123"]})
    rep_mal = validar_dataframe(mal_df, "MONTEVIDEO")
    assert not rep_mal.es_valido
    assert rep_mal.domingos == 1

    # Sin columnas numéricas
    with pytest.raises(ValueError):
        detectar_cifras(pd.DataFrame({"fecha": ["2026-12-21"]}))

    # Extraer cabeza de vacío
    assert extraer_digitos_cabeza(vacio, cifras=3).shape == (0, 3)

    # Derivar plus sin nocturna
    with pytest.raises(ValueError):
        derivar_quiniela_plus(pd.DataFrame({"fecha": ["2026-12-21"], "turno": ["PRIMERA"], "n1": ["1234"]}))

    # CSV sin columna requerida
    csv_mal = tmp_path / "mal.csv"
    csv_mal.write_text("col_a,col_b\n1,2\n", encoding="utf-8")
    with pytest.raises(ValueError):
        cargar_csv_loteria(csv_mal)

    # Detectar fecha inválida y turno inválido en sábado Montevideo
    sab_mv = pd.DataFrame({
        "fecha": ["2026-12-19", "fecha-mala"],
        "loteria": ["MONTEVIDEO", "MONTEVIDEO"],
        "turno": ["VESPERTINA", "NOCTURNA"],
        "n1": ["123", "456"],
    })
    rep_sab = validar_dataframe(sab_mv, "MONTEVIDEO")
    assert rep_sab.turnos_invalidos == 2


def test_validator_rechaza_pizarra_vacia_ceros():
    import pandas as pd
    from quiniela_engine.data.loader import COLUMNAS_PREMIOS
    from quiniela_engine.data.validator import validar_dataframe

    fila = {"loteria": "PROVINCIA", "fecha": "2026-12-22", "turno": "MATUTINA"}
    for c in COLUMNAS_PREMIOS:
        fila[c] = "0000"
    df = pd.DataFrame([fila])
    df.attrs["loteria"] = "PROVINCIA"
    df.attrs["cifras_reales"] = 4
    res = validar_dataframe(df)
    assert not res.es_valido
    assert res.numeros_invalidos >= 1


def test_orden_cronologico_turnos(tmp_path: Path):
    csv = tmp_path / "desordenado.csv"
    csv.write_text(
        "fecha,loteria,turno,n1\n"
        "2026-12-28,PROVINCIA,NOCTURNA,0004\n"
        "2026-12-28,PROVINCIA,MATUTINA,0002\n"
        "2026-12-28,PROVINCIA,VESPERTINA,0003\n"
        "2026-12-28,PROVINCIA,PRIMERA,0001\n"
        "2026-12-28,PROVINCIA,PREVIA,0000\n",
        encoding="utf-8",
    )
    df = cargar_csv_loteria(csv, loteria="PROVINCIA")
    assert list(df["turno"]) == ["PREVIA", "PRIMERA", "MATUTINA", "VESPERTINA", "NOCTURNA"]
    assert "_turno_orden" not in df.columns
