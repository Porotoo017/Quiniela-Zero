"""Validador de integridad, duplicados, domingos y turnos oficiales por lotería."""

from __future__ import annotations

from dataclasses import dataclass
from datetime import date

import pandas as pd

from .loader import COLUMNAS_PREMIOS, QUINIELA_PLUS, detectar_cifras, formatear_fecha_ar

TURNOS_AR: tuple[str, ...] = ("LA PREVIA", "PRIMERA", "MATUTINA", "VESPERTINA", "NOCTURNA")

TURNOS_OFICIALES_HABILES: dict[str, frozenset[str]] = {
    "CIUDAD": frozenset(TURNOS_AR),
    "PROVINCIA": frozenset(TURNOS_AR),
    "CORDOBA": frozenset(TURNOS_AR),
    "SANTA FE": frozenset(TURNOS_AR),
    "MONTEVIDEO": frozenset(("VESPERTINA", "NOCTURNA")),
    QUINIELA_PLUS: frozenset(("NOCTURNA",)),
}

TURNOS_OFICIALES_SABADO: dict[str, frozenset[str]] = {
    "CIUDAD": frozenset(TURNOS_AR),
    "PROVINCIA": frozenset(TURNOS_AR),
    "CORDOBA": frozenset(TURNOS_AR),
    "SANTA FE": frozenset(TURNOS_AR),
    "MONTEVIDEO": frozenset(("NOCTURNA",)),
    QUINIELA_PLUS: frozenset(("NOCTURNA",)),
}


@dataclass(frozen=True)
class ResultadoValidacion:
    """Resumen verificable de calidad de un conjunto histórico."""

    loteria: str
    total_filas: int
    cifras_reales: int
    duplicados: int
    domingos: int
    turnos_invalidos: int
    numeros_invalidos: int
    fecha_inicio_iso: str
    fecha_fin_iso: str
    fecha_inicio_ar: str
    fecha_fin_ar: str
    es_valido: bool
    detalle: str


def validar_dataframe(df: pd.DataFrame, loteria: str | None = None) -> ResultadoValidacion:
    """Valida integridad estructural y reglas de calendario oficial."""
    nombre = (loteria or str(df.attrs.get("loteria", ""))).strip().upper()
    if not nombre and "loteria" in df.columns and not df.empty:
        nombre = str(df["loteria"].iloc[0]).strip().upper()

    if df.empty:
        return ResultadoValidacion(
            loteria=nombre or "DESCONOCIDA",
            total_filas=0,
            cifras_reales=int(df.attrs.get("cifras_reales", 0)),
            duplicados=0,
            domingos=0,
            turnos_invalidos=0,
            numeros_invalidos=0,
            fecha_inicio_iso="",
            fecha_fin_iso="",
            fecha_inicio_ar="",
            fecha_fin_ar="",
            es_valido=False,
            detalle="Dataset vacío.",
        )

    cifras = detectar_cifras(df)
    duplicados = int(df.duplicated(subset=["loteria", "fecha", "turno"]).sum()) if "loteria" in df.columns else int(
        df.duplicated(subset=["fecha", "turno"]).sum()
    )

    habiles_ok = TURNOS_OFICIALES_HABILES.get(nombre)
    sabado_ok = TURNOS_OFICIALES_SABADO.get(nombre)
    domingos = 0
    turnos_invalidos = 0

    for fecha_txt, turno_txt in zip(df["fecha"].astype(str), df["turno"].astype(str)):
        try:
            d = date.fromisoformat(fecha_txt[:10])
        except ValueError:
            turnos_invalidos += 1
            continue
        dow = d.weekday()  # 0=Lun .. 5=Sáb, 6=Dom
        if dow == 6:
            domingos += 1
            continue
        turno = turno_txt.strip().upper()
        permitidos = sabado_ok if dow == 5 else habiles_ok
        if permitidos is not None and turno not in permitidos:
            turnos_invalidos += 1

    cols_num = [c for c in COLUMNAS_PREMIOS if c in df.columns]
    patron = rf"^\d{{{cifras}}}$"
    numeros_invalidos = 0
    for c in cols_num:
        malos = ~df[c].astype(str).str.fullmatch(patron)
        numeros_invalidos += int(malos.sum())
    if len(cols_num) >= 10:
        cero_str = "0" * cifras
        for vals in df[cols_num].astype(str).itertuples(index=False, name=None):
            if sum(1 for x in vals if x == cero_str) >= 10 or len(set(vals)) < 6:
                numeros_invalidos += 1

    fechas_ord = sorted(df["fecha"].astype(str).tolist())
    f_ini = fechas_ord[0]
    f_fin = fechas_ord[-1]
    es_valido = (duplicados == 0 and domingos == 0 and turnos_invalidos == 0 and numeros_invalidos == 0)
    detalle = (
        "OK: sin duplicados, sin domingos, turnos y cifras verificadas."
        if es_valido
        else (
            f"Incidencias: duplicados={duplicados}, domingos={domingos}, "
            f"turnos_invalidos={turnos_invalidos}, numeros_invalidos={numeros_invalidos}"
        )
    )
    return ResultadoValidacion(
        loteria=nombre,
        total_filas=len(df),
        cifras_reales=cifras,
        duplicados=duplicados,
        domingos=domingos,
        turnos_invalidos=turnos_invalidos,
        numeros_invalidos=numeros_invalidos,
        fecha_inicio_iso=f_ini,
        fecha_fin_iso=f_fin,
        fecha_inicio_ar=formatear_fecha_ar(f_ini),
        fecha_fin_ar=formatear_fecha_ar(f_fin),
        es_valido=es_valido,
        detalle=detalle,
    )


def validar_todas(dfs: dict[str, pd.DataFrame]) -> dict[str, ResultadoValidacion]:
    """Ejecuta la validación sobre un diccionario {loteria: DataFrame}."""
    return {nombre: validar_dataframe(df, loteria=nombre) for nombre, df in dfs.items()}
