# Quiniela-Zero v13.0.0

Aplicación Android nativa (Kotlin + Jetpack Compose) y motor estadístico en Python (`quiniela_engine`) para el análisis histórico transparente de **5 loterías oficiales más Quiniela Plus**:

| Lotería | Cifras reales | Posiciones analizadas | Sorteos reales | Rango verificado |
| --- | :---: | --- | :---: | --- |
| **Ciudad (LOTBA)** | 4 | Cabeza, 1ª, 2ª, 3ª | 9.027 | 10/09/2020 – 21/12/2026 |
| **Provincia (IPLyC)** | 4 | Cabeza, 1ª, 2ª, 3ª | 9.022 | 10/09/2020 – 21/12/2026 |
| **Córdoba** | 4 | Cabeza, 1ª, 2ª, 3ª | 9.014 | 10/09/2020 – 21/12/2026 |
| **Santa Fe** | 4 | Cabeza, 1ª, 2ª, 3ª | 8.673 | 10/09/2020 – 21/12/2026 |
| **Montevideo** | 3 | Cabeza, 1ª, 2ª (sin millar fijo en 0) | 3.713 | 02/01/2020 – 21/12/2026 |
| **Quiniela Plus** | 2 | Decena, Unidad (desde Nocturna Provincia) | 1.897 | 10/09/2020 – 21/12/2026 |

**Total base histórica real:** `39.449` sorteos (`0` duplicados, `0` domingos, `0` turnos inválidos, `0` números inválidos).

> **Nota sobre años 2017–2019:** Las fuentes oficiales y APIs públicas consultadas (LOTBA, `quinielamontevideo.com`, `soytimbero.com`) no publican extractos anteriores a 2020. No se inventan ni interpolan sorteos históricos.

## Filosofía del producto

Quiniela-Zero ofrece **sugerencias rankeadas**, **scores normalizados**, **acuerdo entre métodos** y un **historial causal honesto** comparado contra el azar esperado. No realiza predicciones ni promesas de resultados.

- **Valor Esperado (EV):** vive únicamente como módulo estadístico puro dentro de la sección *Estadísticas* (`EV = p × valor − costo`, con parámetros ingresados por el usuario). No existe ningún cálculo monetario en el motor ni en las pantallas del oráculo.
- **Confianza:** se deriva exclusivamente del acuerdo relativo entre los 8 métodos en su Top-3 por dígito (`Alta` ≥ 50%, `Media` ≥ 25%, `Baja` < 25%).

## Los 8 métodos de scoring y el ensemble configurable

1. **Frecuencia (`frequency`)** — desvíos históricos observados vs. uniforme.
2. **Atraso (`recency`)** — distancia actual desde la última aparición por dígito y posición.
3. **Markov (`markov`)** — matriz de transición empírica de orden 1 con suavizado de Laplace.
4. **Secuencias (`pattern`)** — repetición de pares/secuencias recientes sobre la posición.
5. **Monte Carlo (`monte_carlo`)** — comparación contra simulación sintética uniforme (100.000 corridas).
6. **Dispersión (`dispersion`)** — varianza local respecto al promedio esperado por ventana.
7. **Momentum (`momentum`)** — contraste entre ventana corta y ventana larga.
8. **Entropía (`entropy`)** — aporte de cada dígito a la entropía de Shannon de la posición.

En la app (**Oráculo → Ensemble**), todo está unificado en una sola pestaña junto a **Cruces 5Q**, **Sugerencias**, **Historial**, **Estadísticas**, **Seguimiento**, **Notas**, **Metodología** y **Métricas**. El reporte estadístico (`oracle_v12_report.json`) se regenera automáticamente en GitHub Actions tras cada actualización diaria del bot y la app lo descarga en vivo sin reinstalar el APK.

## Métricas reales de calidad (verificadas en CI sobre 39.449 sorteos)

- **Suite Python (`python_engine_tests.yml`):** `41/41` tests aprobados, **`98,11%` cobertura total** (`recommender=100%`, `exporter=100%`, `expected_value=100%`, `frequencies=100%`, `monte_carlo=100%`).
- **Validación estructural:** `0` duplicados, `0` domingos, `0` turnos inválidos, `0` números inválidos.
- **Tiempo de generación del reporte completo v12 (`oracle_v12_report.json`):** `14,08 s`.

### Pruebas estadísticas por lotería

| Lotería | Cifras | χ² global (p-valor) | Entropía media (bits) | Cobertura IC 95% Wilson | Monte Carlo 100k (KS p mín / VT) | Pares % | Suma media (esp.) |
| --- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| CIUDAD | 4D | 34,24 (0,5523) | 3,3213 | 39/40 | 0,1945 / 0,0125 | 50,15% | 17,858 (18,0) |
| PROVINCIA | 4D | 41,36 (0,2481) | 3,3211 | 38/40 | 0,8697 / 0,0152 | 50,69% | 17,967 (18,0) |
| CORDOBA | 4D | 33,77 (0,5749) | 3,3213 | 38/40 | 0,0747 / 0,0143 | 50,37% | 17,906 (18,0) |
| SANTA FE | 4D | 40,46 (0,2798) | 3,3211 | 37/40 | 0,6610 / 0,0143 | 49,53% | 18,042 (18,0) |
| MONTEVIDEO | 3D | 30,15 (0,3073) | 3,3200 | 29/30 | 0,6446 / 0,0229 | 49,77% | 13,475 (13,5) |
| QUINIELA PLUS | 2D | 9,57 (0,9449) | 3,3201 | 20/20 | 0,9701 / 0,0204 | 51,29% | 8,967 (9,0) |

### Homogeneidad χ² entre loterías

| Posición | Loterías | χ² | gl | p-valor | Homogéneas (α=0,05) |
| --- | :---: | :---: | :---: | :---: | :---: |
| Unidad (última cifra) | 6 | 24,29 | 45 | 0,9951 | Sí |
| Decena (anteúltima) | 6 | 47,70 | 45 | 0,3635 | Sí |
| Centena (antepenúltima) | 5 | 53,87 | 36 | 0,0282 | No |
| Millar (primera 4D) | 4 | 25,63 | 27 | 0,5392 | Sí |

### Historial causal walk-forward (500 sorteos reales por lotería · 10.500 evaluaciones de dígito)

| Lotería | Top-1 (azar 10,0%) | Top-3 (azar 30,0%) | Top-5 (azar 50,0%) | Exacto (azar) | Tiempo ensemble |
| --- | :---: | :---: | :---: | :---: | :---: |
| CIUDAD (4D) | 10,75% | 30,10% | 49,40% | 0,20% (0,01%) | 92,2 ms |
| PROVINCIA (4D) | 8,60% | 28,30% | 48,85% | 0,00% (0,01%) | 89,6 ms |
| CORDOBA (4D) | 9,80% | 29,20% | 48,35% | 0,00% (0,01%) | 93,8 ms |
| SANTA FE (4D) | 9,90% | 29,35% | 50,95% | 0,00% (0,01%) | 100,2 ms |
| MONTEVIDEO (3D) | 10,27% | 29,60% | 51,47% | 0,00% (0,10%) | 39,7 ms |
| QUINIELA PLUS (2D) | 10,60% | 29,30% | 48,80% | 1,40% (1,00%) | 21,2 ms |
| **Global ponderado (10.500 evals)** | **9,91%** | **29,30%** | **49,63%** | — | — |

> **Por qué Top-5 ronda el 50%:** elegir 5 dígitos sobre 10 posibles cubre exactamente la mitad del espacio uniforme (`5/10 = 50%`). Elegir 1 dígito (Top-1) rinde ~10% y elegir 3 (Top-3) rinde ~30%, en línea con el azar estadístico esperado en un proceso uniforme.

## Estructura del proyecto

```text
Quiniela-Zero/
├── engine/quiniela_engine/
│   ├── data/          # loader.py, validator.py (detección automática 4D/3D/2D)
│   ├── stats/         # randomness, frequencies, monte_carlo, expected_value, patterns, compare
│   ├── oracle/        # scorer, ensemble, recommender, history + 8 métodos en methods/
│   └── reports/       # exporter.py (genera oracle_v12_report.json)
├── tests/             # suite pytest (41 tests, 98,11% cobertura)
├── android/app/src/main/java/com/quinielazero/app/
│   ├── core/          # modelos, calendario oficial, red y analítica previa
│   ├── ui/            # pantallas principales y navegación
│   └── v12/           # Suite Estadística v12 (modelos, repositorio, componentes, pantallas)
└── .github/workflows/ # CI Python + CI compilación APK Release firmado + bot diario
```

## Ejecución local y pruebas

```bash
# Motor Python
pip install -r requirements.txt
pytest -q --cov=engine/quiniela_engine --cov-report=term-missing

# Regenerar el JSON embebido en Android
python -m engine.quiniela_engine.reports.exporter --out android/app/src/main/assets/oracle_v12_report.json

# Tests JVM Android y compilación Release
cd android
gradle testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon
gradle assembleRelease --no-daemon
```
