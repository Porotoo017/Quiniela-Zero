"""Cargador de CSVs históricos con detección automática de cifras reales por lotería.

Reglas estrictas de fidelidad:
- Ciudad, Provincia, Córdoba y Santa Fe: 4 cifras reales (Cabeza, 1ª, 2ª, 3ª).
- Montevideo (DNLQ Uruguay): 3 cifras reales (Cabeza, 1ª, 2ª). Se excluye la columna
  de millar fija en '0' de cualquier análisis estadístico.
- Quiniela Plus: derivada de Nocturna Provincia en formato real de 2 cifras (00..99).
"""

from __future__ import annotations

from datetime import date
from pathlib import Path
from typing import Iterable

import numpy as np
import pandas as pd

ARCHIVOS_LOTERIA: dict[str, str] = {
    "CIUDAD": "ciudad_completo.csv",
    "PROVINCIA": "provincia_completo.csv",
    "CORDOBA": "cordoba_completo.csv",
    "SANTA FE": "santafe_completo.csv",
    "MONTEVIDEO": "montevideo_completo.csv",
}

QUINIELA_PLUS = "QUINIELA PLUS"
TODAS_LOTERIAS: tuple[str, ...] = tuple(ARCHIVOS_LOTERIA.keys()) + (QUINIELA_PLUS,)
COLUMNAS_PREMIOS: tuple[str, ...] = tuple(f"n{i}" for i in range(1, 21))

ORDEN_TURNOS: dict[str, int] = {
    "LA PREVIA": 0,
    "PREVIA": 0,
    "PRIMERA": 1,
    "MATUTINA": 2,
    "VESPERTINA": 3,
    "NOCTURNA": 4,
}


_ETIQUETAS_POR_CIFRAS: dict[int, tuple[str, ...]] = {
    2: ("Decena", "Unidad"),
    3: ("Cabeza", "1ª", "2ª"),
    4: ("Cabeza", "1ª", "2ª", "3ª"),
}


def formatear_fecha_ar(fecha_iso: str) -> str:
    """Convierte una fecha ISO (yyyy-MM-dd) a formato argentino DD/MM/AAAA."""
    limpia = str(fecha_iso).strip().split("T")[0].split(" ")[0]
    try:
        d = date.fromisoformat(limpia)
        return d.strftime("%d/%m/%Y")
    except ValueError:
        return limpia


def normalizar_extracto_montevideo(numeros: Iterable[str]) -> list[str]:
    """Quita un dígito de millar constante distinto de 0 en extractos uruguayos.

    Algunas fuentes secundarias anteponen un único dígito constante (1..9) a los
    20 premios de Montevideo. Si todos los premios comparten ese prefijo, se
    normaliza al formato oficial de 3 cifras con cero inicial ('0XXX').
    """
    lista = [str(n).strip().zfill(4) for n in numeros]
    if len(lista) != 20 or not all(len(x) == 4 and x.isdigit() for x in lista):
        return lista
    prefijos = {x[0] for x in lista}
    if len(prefijos) == 1 and "0" not in prefijos:
        return ["0" + x[1:] for x in lista]
    return lista


def etiquetas_posiciones(cifras: int) -> tuple[str, ...]:
    """Devuelve etiquetas legibles para cada posición de dígito real."""
    if cifras in _ETIQUETAS_POR_CIFRAS:
        return _ETIQUETAS_POR_CIFRAS[cifras]
    return tuple(f"Pos {i + 1}" for i in range(cifras))


def _ancho_efectivo_valores(valores: pd.Series) -> int:
    """Determina cuántas cifras significativas no constantes tienen los números."""
    limpios = valores.dropna().astype(str).str.strip()
    limpios = limpios[limpios.str.fullmatch(r"\d+")]
    if limpios.empty:
        return 0
    ancho_max = int(limpios.str.len().max())
    if ancho_max <= 1:
        return ancho_max
    normalizados = limpios.str.zfill(ancho_max)
    inicio = 0
    # Excluye columnas de millar/prefijo fijadas siempre en '0' (caso Montevideo: 0XXX -> 3 cifras)
    while inicio < ancho_max - 1:
        if (normalizados.str[inicio] == "0").all():
            inicio += 1
        else:
            break
    return ancho_max - inicio


def detectar_cifras(df: pd.DataFrame) -> int:
    """Detecta automáticamente la cantidad real de cifras desde los datos del DataFrame.

    No asume 4 cifras ni depende del nombre de la lotería: inspecciona los valores
    reales de `n1..n20` (o `cabeza` si no están las 20 columnas).
    """
    if df.empty:
        attr = df.attrs.get("cifras_reales")
        if isinstance(attr, int) and attr > 0:
            return attr
        raise ValueError("No se pueden detectar cifras en un DataFrame vacío.")

    cols = [c for c in COLUMNAS_PREMIOS if c in df.columns]
    if not cols and "cabeza" in df.columns:
        cols = ["cabeza"]
    if not cols:
        raise ValueError("El DataFrame no contiene columnas numéricas ('n1..n20' o 'cabeza').")

    serie_apilada = pd.concat([df[c] for c in cols], ignore_index=True)
    cifras = _ancho_efectivo_valores(serie_apilada)
    if cifras <= 0:
        raise ValueError("No se encontraron valores numéricos válidos para detectar cifras.")
    return cifras


def extraer_digitos_cabeza(df: pd.DataFrame, cifras: int | None = None) -> np.ndarray:
    """Devuelve matriz entera (n_sorteos, cifras_reales) con los dígitos de la cabeza."""
    if df.empty:
        c = cifras if cifras is not None else int(df.attrs.get("cifras_reales", 0))
        return np.empty((0, c), dtype=np.int64)
    c = cifras if cifras is not None else detectar_cifras(df)
    col_cab = "n1" if "n1" in df.columns else "cabeza"
    if col_cab not in df.columns:
        raise ValueError("El DataFrame no posee columna 'n1' ni 'cabeza'.")
    textos = df[col_cab].astype(str).str.strip().str.zfill(c).str[-c:]
    matriz = np.fromiter(
        (ord(ch) - 48 for txt in textos for ch in txt),
        dtype=np.int64,
        count=len(textos) * c,
    ).reshape(len(textos), c)
    return matriz


def _limpiar_dataframe_sorteos(df: pd.DataFrame, loteria_forzada: str | None = None) -> pd.DataFrame:
    """Normaliza columnas, fechas, turnos y ancho real de cifras."""
    copia = df.copy()
    copia.columns = [c.strip().lower() for c in copia.columns]

    faltantes = {"fecha", "turno"} - set(copia.columns)
    if faltantes:
        raise ValueError(f"Faltan columnas requeridas en CSV: {sorted(faltantes)}")

    cols_num = [c for c in COLUMNAS_PREMIOS if c in copia.columns]
    if not cols_num:
        raise ValueError("El CSV no contiene columnas de premios n1..n20.")

    copia["fecha"] = copia["fecha"].astype(str).str.strip()
    copia["turno"] = copia["turno"].astype(str).str.strip().str.upper()

    if "loteria" in copia.columns:
        copia["loteria"] = copia["loteria"].astype(str).str.strip().str.upper()
    if loteria_forzada:
        copia["loteria"] = loteria_forzada.strip().upper()
    elif "loteria" not in copia.columns:
        raise ValueError("Debe especificarse la lotería o incluir columna 'loteria'.")

    nombre_lot = str(copia["loteria"].iloc[0]) if not copia.empty else (loteria_forzada or "")

    # Limpia valores a dígitos y zfill al ancho máximo presente
    ancho_bruto = 0
    for c in cols_num:
        copia[c] = copia[c].astype(str).str.strip()
        max_len = int(copia[c].str.len().max()) if not copia.empty else 0
        ancho_bruto = max(ancho_bruto, max_len)

    if ancho_bruto <= 0:
        ancho_bruto = 4

    for c in cols_num:
        copia[c] = copia[c].str.zfill(ancho_bruto)

    # Normaliza si es Montevideo y algún extracto trajo dígito constante de millar > 0
    if nombre_lot == "MONTEVIDEO" and len(cols_num) == 20 and ancho_bruto == 4:
        filas_norm = [
            normalizar_extracto_montevideo(fila)
            for fila in copia[cols_num].to_numpy(dtype=str)
        ]
        copia[cols_num] = pd.DataFrame(filas_norm, columns=cols_num, index=copia.index)

    cifras_reales = detectar_cifras(copia)
    for c in cols_num:
        copia[c] = copia[c].str[-cifras_reales:].str.zfill(cifras_reales)

    copia["cabeza"] = copia["n1"]
    copia["_turno_orden"] = copia["turno"].map(ORDEN_TURNOS).fillna(99).astype(int)
    copia = (
        copia.sort_values(["fecha", "_turno_orden", "turno"], kind="mergesort")
        .drop(columns=["_turno_orden"])
        .reset_index(drop=True)
    )
    copia.attrs["loteria"] = nombre_lot
    copia.attrs["cifras_reales"] = cifras_reales
    copia.attrs["posiciones"] = etiquetas_posiciones(cifras_reales)
    return copia


def cargar_csv_loteria(ruta_csv: str | Path, loteria: str | None = None) -> pd.DataFrame:
    """Carga un CSV oficial histórico manteniendo ceros iniciales y cifras reales."""
    ruta = Path(ruta_csv)
    if not ruta.exists():
        raise FileNotFoundError(f"No se encontró el archivo CSV: {ruta}")
    bruto = pd.read_csv(ruta, dtype=str, keep_default_na=False)
    return _limpiar_dataframe_sorteos(bruto, loteria_forzada=loteria)


def derivar_quiniela_plus(df_provincia: pd.DataFrame) -> pd.DataFrame:
    """Deriva el dataset real de Quiniela Plus (2 cifras) desde Nocturna Provincia."""
    cols_num = [c for c in COLUMNAS_PREMIOS if c in df_provincia.columns]
    if "turno" not in df_provincia.columns or not cols_num:
        raise ValueError("df_provincia debe incluir columna 'turno' y premios 'n1..n20'.")

    nocturna = df_provincia[df_provincia["turno"].str.upper() == "NOCTURNA"].copy()
    if nocturna.empty:
        raise ValueError("No hay sorteos NOCTURNA en Provincia para derivar Quiniela Plus.")

    nocturna["loteria"] = QUINIELA_PLUS
    for c in cols_num:
        nocturna[c] = nocturna[c].astype(str).str.strip().str.zfill(2).str[-2:]
    nocturna["cabeza"] = nocturna["n1"]
    nocturna = nocturna.sort_values(["fecha", "turno"], kind="mergesort").reset_index(drop=True)
    nocturna.attrs["loteria"] = QUINIELA_PLUS
    nocturna.attrs["cifras_reales"] = 2
    nocturna.attrs["posiciones"] = etiquetas_posiciones(2)
    return nocturna


def cargar_todas_loterias(
    directorio_raiz: str | Path,
    incluir_plus: bool = True,
) -> dict[str, pd.DataFrame]:
    """Carga las 5 loterías oficiales desde CSV y deriva Quiniela Plus."""
    raiz = Path(directorio_raiz)
    resultado: dict[str, pd.DataFrame] = {}
    for nombre, archivo in ARCHIVOS_LOTERIA.items():
        ruta = raiz / archivo
        resultado[nombre] = cargar_csv_loteria(ruta, loteria=nombre)
    if incluir_plus and "PROVINCIA" in resultado:
        resultado[QUINIELA_PLUS] = derivar_quiniela_plus(resultado["PROVINCIA"])
    return resultado
