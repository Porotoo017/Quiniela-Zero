# Guía de Contribución — Quiniela-Zero

Gracias por contribuir a Quiniela-Zero. Este proyecto prioriza el rigor estadístico, la transparencia y la calidad técnica.

## Regla obligatoria de lenguaje

**No se aceptan PRs que introduzcan lenguaje predictivo o promesas de efectividad.**

En código, recursos (`strings.xml`), documentación y mensajes de interfaz:
- Usar siempre: *sugerencia*, *ranking*, *score*, *confianza (acuerdo entre métodos)*, *ensemble ponderado*, *coincidencia histórica*.
- Evitar siempre: *predicción*, *va a salir*, *efectividad garantizada*, *alta probabilidad*, *fórmula infalible*.
- No mezclar dinero, pesos, ganancia, retorno ni inversión dentro de `oracle/`, el ensemble, el recomendador, el historial ni las pantallas del oráculo. El valor esperado (EV) pertenece exclusivamente al módulo estadístico `stats/expected_value.py` y su pantalla `Stats → Valor Esperado` con parámetros de entrada del usuario.

## Reglas técnicas

1. **Cifras reales por lotería:** nunca hardcodear 4 cifras. Ciudad, Provincia, Córdoba y Santa Fe usan **4**, Montevideo usa **3** (sin el millar fijo en `0`) y Quiniela Plus usa **2**.
2. **Datos 100% reales:** prohibido inventar, simular o rellenar sorteos faltantes. Los formatos visibles de fecha en la UI deben respetar `DD/MM/AAAA`.
3. **Pruebas obligatorias antes de abrir PR:**
   - Python: `pytest -q --cov=engine/quiniela_engine --cov-report=term-missing` (cobertura esperada ≥ 90%).
   - Android: `cd android && gradle testDebugUnitTest assembleRelease --no-daemon`.
4. **Honestidad en el historial:** cualquier cambio al ensemble o a un método debe medirse con evaluación causal *walk-forward* (solo pasado → siguiente sorteo), sin *data leakage*.
