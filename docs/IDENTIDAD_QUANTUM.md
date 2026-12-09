# Identidad visual Quantum Precision — ContaMovil

## Dirección aprobada

- Concepto: **Quantum Precision**.
- Símbolo: módulos geométricos conectados, con esquinas redondeadas.
- Color primario: Cyan `#24C6D9`.
- Color secundario: Violet `#7867F5`.
- Tipografía de marca: Manrope, con alternativas sans-serif cuando no esté disponible.
- Personalidad: profesional, precisa, tecnológica y legible en tamaños pequeños.

## Archivos maestros

- `branding/contamovil-symbol.svg`: símbolo independiente, vectorial y con fondo transparente.
- `branding/contamovil-logo.svg`: composición horizontal del símbolo y el nombre ContaMovil.
- `app/src/main/res/drawable/ic_launcher_foreground.xml`: versión vectorial nativa para el icono adaptativo Android.

## Icono de instalación Android

El icono adaptativo mantiene el símbolo dentro de una zona segura central para soportar máscaras circulares, cuadradas y formas de launcher. El fondo se mantiene separado del primer plano para que Android aplique correctamente la máscara del fabricante. Los recursos adaptativos apuntan al vector Quantum; no deben ser sustituidos por PNG de densidad no cualificados.

El proyecto tiene `minSdk 26`, por lo que los recursos adaptativos de `mipmap-anydpi-v26` cubren todos los dispositivos admitidos.

## Reglas de uso

1. No deformar ni recolorear arbitrariamente el símbolo.
2. Mantener Cyan y Violet como acentos; no convertir toda la interfaz en una superficie saturada.
3. Usar el símbolo solo cuando el espacio no permita el logotipo horizontal.
4. Mantener espacio libre alrededor del símbolo equivalente al ancho de uno de sus módulos.
5. No añadir sombras, biseles ni degradados al arte maestro.
6. Verificar la máscara adaptativa en launcher circular, cuadrado y squircle antes de cerrar la validación física.

## Alcance de esta entrega

Esta actualización incorpora los maestros vectoriales y conecta el icono adaptativo Android con el nuevo símbolo. No modifica reglas contables, datos, Room, SQLCipher, respaldos CMBK ni flujos de negocio.
