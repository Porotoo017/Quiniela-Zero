"""Sincronizador automático de Córdoba, Santa Fe y Montevideo para Bot Quiniela Auto-Sync.

Usa exclusivamente fuentes HTML públicas verificadas (ya presentes en DataSourcesManager.kt):
- Córdoba y Santa Fe: https://soytimbero.com/quinielas/{slug}/sorteos-{d}-{m}-{yyyy}
- Montevideo:         https://quinielamontevideo.com/sorteos/{dd}-{mm}-{yyyy}

Respeta estrictamente las reglas de engine/quiniela_engine/data/validator.py:
- Sin domingos
- Sin turnos extra (p. ej. excluye TURISTA en Córdoba)
- Montevideo: Vespertina + Nocturna lun-vie, solo Nocturna los sábados
- Extracto completo de 20 números válidos (< 10 ceros, >= 6 valores distintos)
- Orden cronológico estricto: LA PREVIA < PRIMERA < MATUTINA < VESPERTINA < NOCTURNA
"""

from __future__ import annotations

import csv
import datetime as dt
import json
import logging
import re
import time
from pathlib import Path

import requests
from bs4 import BeautifulSoup

logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s")

ART_TZ = dt.timezone(dt.timedelta(hours=-3))
HEADERS = {
    "User-Agent": "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    "Accept-Language": "es-AR,es;q=0.9",
}
HEADER_COLS = ["fecha", "loteria", "turno"] + [f"n{i}" for i in range(1, 21)]
ORDEN_TURNOS = {
    "LA PREVIA": 0,
    "PREVIA": 0,
    "PRIMERA": 1,
    "MATUTINA": 2,
    "VESPERTINA": 3,
    "NOCTURNA": 4,
}
TURNOS_AR = frozenset(("LA PREVIA", "PRIMERA", "MATUTINA", "VESPERTINA", "NOCTURNA"))
TURNOS_HABILES = {
    "CORDOBA": TURNOS_AR,
    "SANTA FE": TURNOS_AR,
    "MONTEVIDEO": frozenset(("VESPERTINA", "NOCTURNA")),
}
TURNOS_SABADO = {
    "CORDOBA": TURNOS_AR,
    "SANTA FE": TURNOS_AR,
    "MONTEVIDEO": frozenset(("NOCTURNA",)),
}
MAX_DAYS_BACK = 14


def normalizar_turno(texto: str) -> str | None:
    up = texto.upper()
    if "TURISTA" in up:
        return None
    if "PREVIA" in up:
        return "LA PREVIA"
    if "PRIMERA" in up:
        return "PRIMERA"
    if "MATUTIN" in up:
        return "MATUTINA"
    if "VESPERTIN" in up:
        return "VESPERTINA"
    if "NOCTURN" in up:
        return "NOCTURNA"
    return None


def normalizar_numero(texto: str, max_len: int = 4) -> str | None:
    digs = re.sub(r"\D", "", texto.strip())
    if not digs or len(digs) > max_len:
        return None
    return digs.zfill(4)


def es_extracto_valido(nums: list[str]) -> bool:
    if len(nums) != 20:
        return False
    if any(not re.fullmatch(r"\d{4}", n) for n in nums):
        return False
    if sum(1 for n in nums if n == "0000") >= 10:
        return False
    return len(set(nums)) >= 6


def normalizar_montevideo(nums: list[str]) -> list[str]:
    padded = [n.zfill(4)[-4:] for n in nums]
    if len(padded) == 20 and len({n[0] for n in padded}) == 1 and padded[0][0] != "0":
        return ["0" + n[1:] for n in padded]
    return padded


def turno_permitido(loteria: str, fecha: dt.date, turno: str) -> bool:
    dow = fecha.weekday()
    if dow == 6:  # domingo
        return False
    permitidos = TURNOS_SABADO.get(loteria) if dow == 5 else TURNOS_HABILES.get(loteria)
    return bool(permitidos and turno in permitidos)


def parse_soytimbero_html(html: str, loteria: str, fecha: dt.date) -> list[tuple[str, str, str, list[str]]]:
    soup = BeautifulSoup(html, "html.parser")
    fecha_iso = fecha.isoformat()
    out: list[tuple[str, str, str, list[str]]] = []
    seen_turnos: set[str] = set()
    for tbl in soup.select("table"):
        thead = tbl.select_one("thead")
        if not thead:
            continue
        turno = normalizar_turno(thead.get_text(" ", strip=True))
        if not turno or turno in seen_turnos or not turno_permitido(loteria, fecha, turno):
            continue
        pares: dict[int, str] = {}
        for tr in tbl.select("tbody tr"):
            tds = tr.select("td")
            i = 0
            while i + 1 < len(tds):
                pos_txt = tds[i].get_text(strip=True)
                val_txt = tds[i + 1].get_text(strip=True)
                if pos_txt.isdigit():
                    pos = int(pos_txt)
                    num = normalizar_numero(val_txt)
                    if 1 <= pos <= 20 and num is not None:
                        pares[pos] = num
                i += 2
        if len(pares) == 20:
            nums = [pares[p] for p in range(1, 21)]
            if es_extracto_valido(nums):
                out.append((fecha_iso, loteria, turno, nums))
                seen_turnos.add(turno)
    return out


def parse_montevideo_html(html: str, fecha: dt.date) -> list[tuple[str, str, str, list[str]]]:
    soup = BeautifulSoup(html, "html.parser")
    fecha_iso = fecha.isoformat()
    out: list[tuple[str, str, str, list[str]]] = []
    seen_turnos: set[str] = set()
    for art in soup.select("article.result-card"):
        h3 = art.select_one("h3")
        if not h3:
            continue
        turno = normalizar_turno(h3.get_text(" ", strip=True))
        if not turno or turno in seen_turnos or not turno_permitido("MONTEVIDEO", fecha, turno):
            continue
        pares: dict[int, str] = {}
        for tr in art.select("table.result-table tbody tr"):
            ths = tr.select("th.result-position")
            tds = tr.select("td.result-number")
            for th, td in zip(ths, tds):
                pos_txt = th.get_text(strip=True)
                val_txt = td.get_text(strip=True)
                if pos_txt.isdigit():
                    pos = int(pos_txt)
                    num = normalizar_numero(val_txt)
                    if 1 <= pos <= 20 and num is not None:
                        pares[pos] = num
        if len(pares) == 20:
            nums = normalizar_montevideo([pares[p] for p in range(1, 21)])
            if es_extracto_valido(nums):
                out.append((fecha_iso, "MONTEVIDEO", turno, nums))
                seen_turnos.add(turno)
    return out


def fetch_html(session: requests.Session, url: str, retries: int = 2) -> str | None:
    for attempt in range(retries + 1):
        try:
            resp = session.get(url, headers=HEADERS, timeout=15)
            if resp.status_code == 200 and resp.text:
                return resp.text
            logging.warning("HTTP %s en %s", resp.status_code, url)
        except requests.RequestException as exc:
            logging.warning("Error red (%s/%s) en %s: %s", attempt + 1, retries + 1, url, exc)
        if attempt < retries:
            time.sleep(1.5)
    return None


def cargar_csv_existente(ruta: Path) -> dict[tuple[str, str, str], list[str]]:
    filas: dict[tuple[str, str, str], list[str]] = {}
    if not ruta.exists():
        return filas
    with ruta.open("r", encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        for row in reader:
            fecha = (row.get("fecha") or "").strip()
            loteria = (row.get("loteria") or "").strip().upper()
            turno = (row.get("turno") or "").strip().upper()
            nums = [(row.get(f"n{i}") or "").strip().zfill(4)[-4:] for i in range(1, 21)]
            if fecha and loteria and turno and len(nums) == 20:
                filas[(fecha, loteria, turno)] = nums
    return filas


def guardar_csv_ordenado(ruta: Path, filas: dict[tuple[str, str, str], list[str]]) -> None:
    claves_ord = sorted(filas.keys(), key=lambda k: (k[0], ORDEN_TURNOS.get(k[2], 99), k[2]))
    with ruta.open("w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(HEADER_COLS)
        for fecha, loteria, turno in claves_ord:
            writer.writerow([fecha, loteria, turno] + filas[(fecha, loteria, turno)])


def fechas_a_consultar(filas: dict[tuple[str, str, str], list[str]], hoy: dt.date, max_days: int = MAX_DAYS_BACK) -> list[dt.date]:
    limite_inf = hoy - dt.timedelta(days=max_days)
    if filas:
        ult_txt = max(k[0] for k in filas.keys())
        try:
            ult_fecha = dt.date.fromisoformat(ult_txt[:10])
            inicio = max(ult_fecha, limite_inf)
        except ValueError:
            inicio = limite_inf
    else:
        inicio = hoy - dt.timedelta(days=1)

    fechas: list[dt.date] = []
    cur = inicio
    while cur <= hoy:
        if cur.weekday() != 6:  # sin domingos
            fechas.append(cur)
        cur += dt.timedelta(days=1)
    return fechas


def sincronizar_loteria(
    session: requests.Session,
    loteria: str,
    ruta_csv: Path,
    url_builder,
    parser,
    hoy: dt.date,
) -> int:
    filas = cargar_csv_existente(ruta_csv)
    agregados = 0
    for fecha in fechas_a_consultar(filas, hoy):
        url = url_builder(fecha)
        html = fetch_html(session, url)
        if not html:
            continue
        for fecha_iso, lot, turno, nums in parser(html, fecha):
            clave = (fecha_iso, lot, turno)
            if clave not in filas:
                filas[clave] = nums
                agregados += 1
    if agregados > 0:
        guardar_csv_ordenado(ruta_csv, filas)
    ultima = max((k[0] for k in filas.keys()), default="-")
    logging.info("%s: +%d sorteos nuevos (ultima=%s, total=%d)", loteria, agregados, ultima, len(filas))
    return agregados


def main() -> None:
    hoy = dt.datetime.now(ART_TZ).date()
    session = requests.Session()
    total_nuevos = 0

    total_nuevos += sincronizar_loteria(
        session=session,
        loteria="CORDOBA",
        ruta_csv=Path("cordoba_completo.csv"),
        url_builder=lambda d: f"https://soytimbero.com/quinielas/cordoba/sorteos-{d.day}-{d.month}-{d.year}",
        parser=lambda html, d: parse_soytimbero_html(html, "CORDOBA", d),
        hoy=hoy,
    )
    total_nuevos += sincronizar_loteria(
        session=session,
        loteria="SANTA FE",
        ruta_csv=Path("santafe_completo.csv"),
        url_builder=lambda d: f"https://soytimbero.com/quinielas/santa-fe/sorteos-{d.day}-{d.month}-{d.year}",
        parser=lambda html, d: parse_soytimbero_html(html, "SANTA FE", d),
        hoy=hoy,
    )
    total_nuevos += sincronizar_loteria(
        session=session,
        loteria="MONTEVIDEO",
        ruta_csv=Path("montevideo_completo.csv"),
        url_builder=lambda d: f"https://quinielamontevideo.com/sorteos/{d.day:02d}-{d.month:02d}-{d.year}",
        parser=parse_montevideo_html,
        hoy=hoy,
    )

    actualizar_snapshot_5_loterias(hoy=hoy, out_path=Path("sync_snapshot.json"))
    print(f"OTRAS_CAMBIOS={1 if total_nuevos > 0 else 0}")


def actualizar_snapshot_5_loterias(hoy: dt.date, out_path: Path, dias_recientes: int = 180) -> None:
    """Actualiza sync_snapshot.json para incluir las 5 loterías (últimos 180 días) sin perder metadatos."""
    cutoff = (hoy - dt.timedelta(days=dias_recientes)).isoformat()
    payload = {}
    if out_path.exists():
        try:
            payload = json.loads(out_path.read_text(encoding="utf-8"))
        except Exception:
            payload = {}

    csvs = [
        ("PROVINCIA", Path("provincia_completo.csv")),
        ("CIUDAD", Path("ciudad_completo.csv")),
        ("CORDOBA", Path("cordoba_completo.csv")),
        ("SANTA FE", Path("santafe_completo.csv")),
        ("MONTEVIDEO", Path("montevideo_completo.csv")),
    ]
    totales = dict(payload.get("totales_historicos") or {})
    existing_by_key: dict[tuple[str, str, str], dict] = {}
    for item in payload.get("sorteos_recientes") or []:
        k = (str(item.get("loteria", "")).upper(), str(item.get("fecha", "")), str(item.get("turno", "")).upper())
        existing_by_key[k] = item

    recientes: list[dict] = []
    for lot_label, path in csvs:
        if not path.exists():
            continue
        filas = cargar_csv_existente(path)
        totales[lot_label] = len(filas)
        for (fecha_iso, lot, turno), nums in filas.items():
            if fecha_iso < cutoff:
                continue
            k = (lot.upper(), fecha_iso, turno.upper())
            prev = existing_by_key.get(k)
            if prev:
                recientes.append(prev)
            else:
                fuente = "quinielamontevideo.com" if lot.upper() == "MONTEVIDEO" else (
                    "soytimbero.com" if lot.upper() in ("CORDOBA", "SANTA FE") else "csv-historico"
                )
                recientes.append({
                    "loteria": lot,
                    "fecha": fecha_iso,
                    "turno": turno,
                    "numeros": nums,
                    "estado": "HISTORIAL",
                    "fuente_primaria": fuente,
                    "fuente_secundaria": "",
                    "nro_sorteo": "",
                })

    turno_ord = {"PREVIA": 0, "LA PREVIA": 0, "PRIMERA": 1, "MATUTINA": 2, "VESPERTINA": 3, "NOCTURNA": 4}
    recientes.sort(key=lambda x: (x["fecha"], turno_ord.get(str(x["turno"]).upper(), 9), x["loteria"]), reverse=True)
    payload["schema_version"] = payload.get("schema_version", 1)
    payload["generated_at_art"] = dt.datetime.now(ART_TZ).isoformat()
    payload["totales_historicos"] = totales
    payload["sorteos_recientes"] = recientes
    out_path.write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    logging.info("sync_snapshot.json actualizado con las 5 loterías (%d sorteos recientes)", len(recientes))


if __name__ == "__main__":
    main()
