#!/usr/bin/env python3
"""
Importa los assets de la app iOS (Assets.xcassets) a recursos de Android (M0.7).

    python3 scripts/importar_assets_ios.py [--solo-tablas] [ruta/a/Assets.xcassets]

Por omisión lee ../TiempoFuera-iOS/Ringo-iOS/Assets.xcassets (y, de
../TiempoFuera-iOS/Ringo-Widget/Assets.xcassets, los que la app no tiene). Se puede volver a correr
cuando cambien los assets en iOS: reescribe los archivos generados, la tabla
docs/ASSETS.md y `AssetsIos.kt` (nombre de iOS -> drawable, para las imágenes cuyo
nombre llega como dato, p. ej. `Luchador.imagen`). Con --solo-tablas no toca los
recursos (no hace falta Inkscape): solo regenera la tabla y `AssetsIos.kt`.

- PNG  -> res/drawable-nodpi/  (iOS los tiene en una sola escala "1x": no se reescalan)
- SVG  -> res/drawable-xxxhdpi/ rasterizados a 4x con Inkscape. 9 SVG traen imágenes
          incrustadas y otros usan máscaras, que VectorDrawable no soporta; así todos
          quedan igual que en iOS. 1 pt de iOS = 1 dp de Android. Los que a 4x ocupan más de
          100 MB en memoria van a drawable-nodpi/ con 2560 px de lado mayor: Android truena al
          dibujar algo más grande. Esos no traen su tamaño en dp: hay que darlo en Compose.
- WAV  -> res/raw/
- JPEG -> res/drawable-nodpi/ como .jpg, igual que los PNG (fotos de ejemplo de las demos).
- Nombre del recurso = nombre del imageset/dataset en snake_case (Android solo acepta
  [a-z0-9_]). Ej.: "FondoTitulos2" -> fondo_titulos2, "sticker-1" -> sticker_1.
"""
import json
import re
import shutil
import struct
import subprocess
import sys
import unicodedata
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
RES = RAIZ / "app/src/main/res"
XCASSETS_DEFAULT = RAIZ.parent / "TiempoFuera-iOS/Ringo-iOS/Assets.xcassets"
# Los widgets de iOS tienen su propio catálogo (la extensión no ve el de la app). De ahí solo
# se traen los que la app no tiene (p. ej. FondoEstrellaWidget), con la carpeta "Ringo-Widget".
XCASSETS_WIDGET = RAIZ.parent / "TiempoFuera-iOS/Ringo-Widget/Assets.xcassets"
ESCALA_SVG = 4  # xxxhdpi
# `RecordingCanvas.MAX_BITMAP_SIZE` de Android: un bitmap más grande cierra la app.
BYTES_MAXIMOS = 100 * 1024 * 1024
LADO_MAXIMO = 2560
# Lo que generó la última corrida, para borrarlo antes de la siguiente.
LISTA_GENERADOS = RAIZ / "scripts/assets_importados.txt"
MAPA_KOTLIN = RAIZ / "app/src/main/java/com/rudoestudio/tiempofuera/core/designsystem/AssetsIos.kt"


def sin_acentos(texto: str) -> str:
    return unicodedata.normalize("NFKD", texto).encode("ascii", "ignore").decode()


def snake(nombre: str) -> str:
    s = re.sub(r"[^0-9A-Za-z]+", "_", sin_acentos(nombre))  # "Doña" -> "dona"
    s = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", s)
    s = re.sub(r"_+", "_", s).strip("_").lower()
    if not s or s[0].isdigit():
        s = "img_" + s
    return s


def tamano_png(ruta: Path) -> tuple[int, int]:
    return struct.unpack(">II", ruta.read_bytes()[16:24])


def rasterizar(svg: Path, nombre: str) -> Path:
    """El SVG a 4x, o a [LADO_MAXIMO] en drawable-nodpi si a 4x no cabe en memoria."""
    destino = RES / "drawable-xxxhdpi" / f"{nombre}.png"
    exportar = ["inkscape", str(svg), "--export-type=png"]
    subprocess.run([*exportar, f"--export-dpi={96 * ESCALA_SVG}", f"--export-filename={destino}"], check=True, capture_output=True)
    ancho, alto = tamano_png(destino)
    if ancho * alto * 4 <= BYTES_MAXIMOS:
        return destino
    destino.unlink()
    destino = RES / "drawable-nodpi" / f"{nombre}.png"
    lado = "width" if ancho >= alto else "height"
    subprocess.run([*exportar, f"--export-{lado}={LADO_MAXIMO}", f"--export-filename={destino}"], check=True, capture_output=True)
    return destino


def archivo_de(set_dir: Path, extension: str) -> Path | None:
    contenido = json.loads((set_dir / "Contents.json").read_text())
    # Los archivos hechos en Mac guardan acentos en NFD y el JSON en NFC: comparar normalizado.
    en_disco = {unicodedata.normalize("NFC", p.name): p for p in set_dir.iterdir()}
    # imageset -> "images"; dataset (sonidos) -> "data"
    for item in contenido.get("images", []) + contenido.get("data", []):
        nombre = item.get("filename")
        if nombre and nombre.lower().endswith(extension):
            return en_disco.get(unicodedata.normalize("NFC", nombre))
    return None


def main() -> int:
    argumentos = sys.argv[1:]
    solo_tablas = "--solo-tablas" in argumentos
    argumentos = [a for a in argumentos if a != "--solo-tablas"]
    xcassets = Path(argumentos[0]) if argumentos else XCASSETS_DEFAULT
    if not xcassets.is_dir():
        print(f"No encuentro {xcassets}", file=sys.stderr)
        return 1

    destinos = {
        "png": RES / "drawable-nodpi",
        "jpg": RES / "drawable-nodpi",
        "svg": RES / "drawable-xxxhdpi",
        "wav": RES / "raw",
    }
    # Borrar lo importado antes para que un asset eliminado en iOS no se quede aquí.
    if LISTA_GENERADOS.exists() and not solo_tablas:
        for linea in LISTA_GENERADOS.read_text().splitlines():
            (RES / linea).unlink(missing_ok=True)
    for d in destinos.values():
        d.mkdir(parents=True, exist_ok=True)

    filas, generados = [], []
    def conjuntos(catalogo: Path) -> list[Path]:
        return sorted(p for p in catalogo.rglob("*") if p.is_dir() and p.suffix in (".imageset", ".dataset"))

    sets = conjuntos(xcassets)
    if not argumentos and XCASSETS_WIDGET.is_dir():
        propios = {s.stem for s in sets}
        sets += [s for s in conjuntos(XCASSETS_WIDGET) if s.stem not in propios]

    def carpeta_ios(s: Path) -> str:
        return str(s.relative_to(xcassets).parent) if s.is_relative_to(xcassets) else "Ringo-Widget"
    # iOS distingue "LaCalaverita" de "La Calaverita"; en snake_case chocan. A los que
    # chocan se les antepone su carpeta: ilustraciones_la_calaverita, luchadores_la_calaverita.
    conteo: dict[str, int] = {}
    for s in sets:
        conteo[snake(s.stem)] = conteo.get(snake(s.stem), 0) + 1
    vistos: dict[str, Path] = {}
    for s in sets:
        origen = (archivo_de(s, ".svg") or archivo_de(s, ".png") or archivo_de(s, ".wav")
                  or archivo_de(s, ".jpeg") or archivo_de(s, ".jpg"))
        if origen is None:
            continue
        tipo = origen.suffix.lower().lstrip(".").replace("jpeg", "jpg")
        nombre = snake(s.stem)
        if conteo[nombre] > 1:
            nombre = f"{snake(s.parent.name)}_{nombre}"
            print(f"Nombre repetido en iOS, se renombra: {carpeta_ios(s)}/{s.name} -> {nombre}")
        if nombre in vistos:
            print(f"Nombre repetido {nombre}: {vistos[nombre]} y {s}", file=sys.stderr)
            return 1
        vistos[nombre] = s
        carpeta = destinos[tipo]
        if solo_tablas:
            destino = carpeta / f"{nombre}.{tipo if tipo in ('wav', 'jpg') else 'png'}"
            if not destino.exists():  # un SVG que no cupo a 4x
                destino = RES / "drawable-nodpi" / destino.name
        elif tipo in ("png", "jpg"):
            destino = carpeta / f"{nombre}.{tipo}"
            shutil.copyfile(origen, destino)
        elif tipo == "svg":
            destino = rasterizar(origen, nombre)
        else:
            destino = carpeta / f"{nombre}.wav"
            shutil.copyfile(origen, destino)
        generados.append(str(destino.relative_to(RES)))
        ref = f"R.raw.{nombre}" if tipo == "wav" else f"R.drawable.{nombre}"
        filas.append((carpeta_ios(s), s.stem, tipo, ref))

    LISTA_GENERADOS.write_text("\n".join(generados) + "\n")
    docs = RAIZ / "docs"
    docs.mkdir(exist_ok=True)
    tabla = [
        "# Assets importados de iOS",
        "",
        "Generado por `scripts/importar_assets_ios.py`: no editar a mano. Para buscar el",
        "equivalente de `Image(\"Nombre\")` de iOS.",
        "",
        "| Carpeta en iOS | Nombre en iOS | Tipo | Android |",
        "|---|---|---|---|",
    ]
    tabla += [f"| {c or '—'} | `{n}` | {t} | `{r}` |" for c, n, t, r in filas]
    (docs / "ASSETS.md").write_text("\n".join(tabla) + "\n")
    escribir_mapa_kotlin([(unicodedata.normalize("NFC", n), r) for _, n, t, r in filas if t != "wav"])
    print(f"{len(filas)} assets importados")
    return 0


def escribir_mapa_kotlin(imagenes: list[tuple[str, str]]) -> None:
    def literal(texto: str) -> str:
        return texto.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")

    lineas = [
        "package com.rudoestudio.tiempofuera.core.designsystem",
        "",
        "import androidx.annotation.DrawableRes",
        "import com.rudoestudio.tiempofuera.R",
        "import java.text.Normalizer",
        "",
        "// Generado por scripts/importar_assets_ios.py: no editar a mano.",
        "",
        "/**",
        " * Imágenes por su nombre en el Asset Catalog de iOS, para cuando el nombre llega como dato",
        " * (p. ej. `Luchador.imagen`, que es `Image(luchador.imagen)` en iOS).",
        " */",
        "object AssetsIos {",
        "    private val imagenes: Map<String, Int> = mapOf(",
    ]
    lineas += [f'        "{literal(n)}" to {r},' for n, r in imagenes]
    lineas += [
        "    )",
        "",
        "    /** `null` si no existe (p. ej. una skin que esta versión no trae). */",
        "    @DrawableRes",
        "    fun imagen(nombre: String): Int? = imagenes[Normalizer.normalize(nombre, Normalizer.Form.NFC)]",
        "}",
    ]
    MAPA_KOTLIN.write_text("\n".join(lineas) + "\n")


if __name__ == "__main__":
    sys.exit(main())
