from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"

# El icono oficial de ContaMovil se almacena como imagen de alta resolución.
# El AdaptiveIcon de Android usa esta imagen como fondo y conserva el foreground transparente.
required = [
    RES / "drawable" / "ic_launcher_foreground.xml",
    RES / "drawable-nodpi" / "ic_launcher_quantum.jpg",
    RES / "mipmap-anydpi-v26" / "ic_launcher.xml",
    RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
]
missing = [str(path.relative_to(ROOT)) for path in required if not path.is_file()]
if missing:
    raise SystemExit("Faltan recursos del icono oficial: " + ", ".join(missing))

image = RES / "drawable-nodpi" / "ic_launcher_quantum.jpg"
if image.stat().st_size < 5000:
    raise SystemExit("El recurso del icono oficial parece incompleto o demasiado pequeño.")

print("Icono oficial ContaMovil verificado (imagen raster + AdaptiveIcon Android).")
