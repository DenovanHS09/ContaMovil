from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res"

# El launcher de ContaMovil utiliza ahora un foreground VectorDrawable nativo.
# No generar PNG en drawable-nodpi: ese recurso puede prevalecer sobre el
# vector y ocultar la identidad Quantum. minSdk 26 garantiza iconos adaptativos.
required = [
    RES / "drawable" / "ic_launcher_foreground.xml",
    RES / "mipmap-anydpi-v26" / "ic_launcher.xml",
    RES / "mipmap-anydpi-v26" / "ic_launcher_round.xml",
]
missing = [str(path.relative_to(ROOT)) for path in required if not path.is_file()]
if missing:
    raise SystemExit("Faltan recursos vectoriales del launcher: " + ", ".join(missing))

print("Icono adaptativo Quantum verificado (VectorDrawable, minSdk 26).")
