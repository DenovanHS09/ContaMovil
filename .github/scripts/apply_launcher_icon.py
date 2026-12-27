from pathlib import Path
import re
import struct

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"
manifest = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"

# Mantiene el PNG legado como fallback para Android anterior a 8.0.
legacy_icon = RES / "mipmap-nodpi" / "ic_launcher.png"
if not legacy_icon.is_file():
    raise SystemExit("Falta el PNG de compatibilidad del launcher.")
data = legacy_icon.read_bytes()
if len(data) < 5000 or data[:8] != bytes((137, 80, 78, 71, 13, 10, 26, 10)):
    raise SystemExit("El icono legado no es un PNG válido o está incompleto.")
width, height = struct.unpack(">II", data[16:24])
if width != height or width < 192:
    raise SystemExit("El icono legado debe ser cuadrado y tener al menos 192 px.")

adaptive = RES / "mipmap-anydpi-v26" / "ic_launcher.xml"
round_adaptive = RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml"
foreground = RES / "drawable" / "ic_launcher_foreground.xml"
monochrome = RES / "drawable" / "ic_launcher_monochrome.xml"
background = RES / "values" / "ic_launcher_background.xml"
for resource in (adaptive, round_adaptive, foreground, monochrome, background):
    if not resource.is_file():
        raise SystemExit(f"Falta recurso del icono adaptativo: {resource.relative_to(RES)}")

for resource in (adaptive, round_adaptive):
    content = resource.read_text(encoding="utf-8")
    if "<adaptive-icon" not in content or "@drawable/ic_launcher_foreground" not in content:
        raise SystemExit(f"Recurso adaptativo incompleto: {resource.name}")
    if "@color/ic_launcher_background" not in content:
        raise SystemExit(f"Falta el fondo Quantum en {resource.name}")
    if "@drawable/ic_launcher_monochrome" not in content:
        raise SystemExit(f"Falta la capa monocroma en {resource.name}")

vector = foreground.read_text(encoding="utf-8")
if "<vector" not in vector or "android:viewportWidth" not in vector or "android:pathData" not in vector:
    raise SystemExit("El primer plano debe ser un vector escalable con trazados.")
if not re.search(r'android:viewportWidth="108"', vector):
    raise SystemExit("El primer plano debe usar el lienzo adaptativo 108×108.")
if "<vector" not in monochrome.read_text(encoding="utf-8"):
    raise SystemExit("La capa monocroma debe ser un vector.")

text = manifest.read_text(encoding="utf-8")
if 'android:icon="@mipmap/ic_launcher"' not in text:
    raise SystemExit("El manifiesto principal no apunta al icono adaptativo.")
if 'android:roundIcon="@mipmap/ic_launcher_round"' not in text:
    raise SystemExit("El manifiesto no apunta al recurso redondo adaptativo.")

print(
    f"Icono validado: adaptive foreground vectorial, capa monocroma, "
    f"fondo Quantum y fallback PNG {width}x{height}px."
)
