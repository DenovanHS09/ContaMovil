from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"
manifest = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"
icon = RES / "mipmap-nodpi" / "ic_launcher.png"

if not icon.is_file():
    raise SystemExit("Falta el icono PNG oficial en mipmap-nodpi.")
data = icon.read_bytes()
if len(data) < 5000 or data[:8] != bytes((137, 80, 78, 71, 13, 10, 26, 10)):
    raise SystemExit("El icono fijo no es un PNG válido o está incompleto.")
width, height = struct.unpack(">II", data[16:24])
if width != height or width < 192:
    raise SystemExit("El icono debe ser cuadrado y tener al menos 192 px.")
text = manifest.read_text(encoding="utf-8")
if 'android:icon="@mipmap/ic_launcher"' not in text:
    raise SystemExit("El manifiesto principal no apunta al icono fijo.")
if 'android:roundIcon="@mipmap/ic_launcher"' not in text:
    raise SystemExit("El manifiesto roundIcon no apunta al icono fijo.")
adaptive = list((RES / "mipmap-anydpi-v26").glob("ic_launcher*.xml"))
if adaptive:
    raise SystemExit("Quedan recursos AdaptiveIcon que pueden sustituir el icono fijo: " +
                     ", ".join(p.name for p in adaptive))
print(f"Icono fijo verificado: {width}x{height}px, PNG válido, sin AdaptiveIcon.")
