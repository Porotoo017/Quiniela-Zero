"""Módulo estadístico puro de Valor Esperado (EV) para la sección Stats.

Reglas estrictas:
- Fórmula exacta: EV = (probabilidad * premio) - costo.
- `premio` y `costo` son parámetros de entrada OBLIGATORIOS (no hardcodeados).
- Este módulo NO se importa ni se usa en el Oracle Engine, ensemble ni sugerencias.
"""

from __future__ import annotations

from dataclasses import dataclass

from ..data.loader import QUINIELA_PLUS

CIFRAS_REALES_LOTERIA: dict[str, int] = {
    "CIUDAD": 4,
    "PROVINCIA": 4,
    "CORDOBA": 4,
    "SANTA FE": 4,
    "MONTEVIDEO": 3,
    QUINIELA_PLUS: 2,
}

# Tipos de jugada estándar: (cifras_requeridas, alcance_premios)
TIPOS_JUGADA: dict[str, tuple[int, int]] = {
    "1_cifra_cabeza": (1, 1),
    "1_cifra_5": (1, 5),
    "1_cifra_10": (1, 10),
    "1_cifra_20": (1, 20),
    "2_cifras_cabeza": (2, 1),
    "2_cifras_5": (2, 5),
    "2_cifras_10": (2, 10),
    "2_cifras_20": (2, 20),
    "3_cifras_cabeza": (3, 1),
    "3_cifras_5": (3, 5),
    "3_cifras_10": (3, 10),
    "3_cifras_20": (3, 20),
    "4_cifras_cabeza": (4, 1),
    "4_cifras_5": (4, 5),
    "4_cifras_10": (4, 10),
    "4_cifras_20": (4, 20),
}


@dataclass(frozen=True)
class FilaEV:
    """Cálculo matemático exacto de valor esperado para un escenario."""

    alcance_premios: int
    cifras_jugadas: int
    probabilidad_exacta: float
    premio_entrada: float
    costo_entrada: float
    valor_esperado: float
    valor_esperado_relativo: float
    premio_equilibrio: float


@dataclass(frozen=True)
class EVReport:
    """Reporte estadístico de Valor Esperado sin valores monetarios hardcodeados."""

    loteria: str
    cifras_reales_loteria: int
    tipo_jugada: str
    principal: FilaEV
    comparativa_alcances: tuple[FilaEV, ...]
    formula: str = "EV = (probabilidad × premio) − costo"


def _probabilidad_al_menos_uno(cifras_jugadas: int, alcance_premios: int) -> float:
    """Probabilidad bajo extracciones independientes uniformes de acertar al menos 1 vez."""
    espacio = float(10 ** cifras_jugadas)
    p_unica = 1.0 / espacio
    return 1.0 - (1.0 - p_unica) ** alcance_premios


def _construir_fila(cifras: int, alcance: int, premio: float, costo: float) -> FilaEV:
    p = _probabilidad_al_menos_uno(cifras, alcance)
    ev = (p * premio) - costo
    ev_rel = ev / costo
    equilibrio = costo / p
    return FilaEV(
        alcance_premios=alcance,
        cifras_jugadas=cifras,
        probabilidad_exacta=float(p),
        premio_entrada=float(premio),
        costo_entrada=float(costo),
        valor_esperado=float(ev),
        valor_esperado_relativo=float(ev_rel),
        premio_equilibrio=float(equilibrio),
    )


def expected_value_table(
    lottery: str,
    bet_type: str,
    premio: float,
    costo: float,
) -> EVReport:
    """Calcula la tabla de Valor Esperado para una lotería y tipo de jugada.

    Parámetros obligatorios:
        lottery: nombre de la lotería (ej. 'PROVINCIA', 'MONTEVIDEO', 'QUINIELA PLUS').
        bet_type: clave en `TIPOS_JUGADA` (ej. '2_cifras_cabeza', '3_cifras_5').
        premio: valor numérico del pago parametrizado por el usuario.
        costo: valor numérico del costo unitario parametrizado por el usuario (> 0).
    """
    lot_norm = lottery.strip().upper()
    if lot_norm not in CIFRAS_REALES_LOTERIA:
        raise ValueError(f"Lotería no reconocida: {lottery}. Opciones: {sorted(CIFRAS_REALES_LOTERIA)}")
    cifras_max = CIFRAS_REALES_LOTERIA[lot_norm]

    if bet_type not in TIPOS_JUGADA:
        raise ValueError(f"Tipo de jugada inválido: {bet_type}. Opciones: {sorted(TIPOS_JUGADA)}")
    cifras_jug, alcance = TIPOS_JUGADA[bet_type]

    if cifras_jug > cifras_max:
        raise ValueError(
            f"{lot_norm} solo admite hasta {cifras_max} cifras reales (se pidió '{bet_type}')."
        )
    if costo <= 0:
        raise ValueError("El parámetro 'costo' debe ser estrictamente positivo (> 0).")
    if premio < 0:
        raise ValueError("El parámetro 'premio' no puede ser negativo (< 0).")

    principal = _construir_fila(cifras_jug, alcance, premio, costo)
    comparativa = tuple(
        _construir_fila(cifras_jug, alc, premio, costo)
        for alc in (1, 5, 10, 20)
    )

    return EVReport(
        loteria=lot_norm,
        cifras_reales_loteria=cifras_max,
        tipo_jugada=bet_type,
        principal=principal,
        comparativa_alcances=comparativa,
    )
