"""Carga, detección automática de cifras y validación de datos históricos."""

from .loader import (
    ARCHIVOS_LOTERIA,
    QUINIELA_PLUS,
    TODAS_LOTERIAS,
    cargar_csv_loteria,
    cargar_todas_loterias,
    derivar_quiniela_plus,
    detectar_cifras,
    etiquetas_posiciones,
    extraer_digitos_cabeza,
    formatear_fecha_ar,
    normalizar_extracto_montevideo,
)
from .validator import (
    TURNOS_OFICIALES_HABILES,
    TURNOS_OFICIALES_SABADO,
    ResultadoValidacion,
    validar_dataframe,
    validar_todas,
)

__all__ = [
    "ARCHIVOS_LOTERIA",
    "QUINIELA_PLUS",
    "TODAS_LOTERIAS",
    "TURNOS_OFICIALES_HABILES",
    "TURNOS_OFICIALES_SABADO",
    "ResultadoValidacion",
    "cargar_csv_loteria",
    "cargar_todas_loterias",
    "derivar_quiniela_plus",
    "detectar_cifras",
    "etiquetas_posiciones",
    "extraer_digitos_cabeza",
    "formatear_fecha_ar",
    "normalizar_extracto_montevideo",
    "validar_dataframe",
    "validar_todas",
]
