# Identidad visual Quantum Prism Fusion — ContaMovil

- Símbolo de marca: monograma CM geométrico extruido, con gradiente cian–índigo–magenta, núcleo luminoso y órbita de energía.
- Elementos: cubos isométricos y octaedro flotantes; fondo espacial violeta/azul con nebulosas y estrellas.
- Paleta funcional de interfaz: Cyan `#24C6D9` y Violet `#7867F5`.
- Wordmark geométrico propio: CONTA en cian y MOVIL en violeta.
- Los iconos funcionales deben compartir lenguaje isométrico/facetado; recolorear Material Icons no constituye una renovación.

## Recursos maestros
- `branding/contamovil-symbol.svg`
- `branding/contamovil-logo.svg`
- `app/src/main/res/drawable-nodpi/ic_launcher_quantum.jpg`

## Icono adaptativo Android
- El arte adjunto Quantum Fusion se conserva como una única composición en la capa de fondo, evitando recortes internos o separación artificial de sus brillos y órbita.
- La capa de primer plano es transparente; Android aplica la máscara adaptativa del launcher al arte completo.
- Recursos `ic_launcher.xml` e `ic_launcher_round.xml` apuntan al mismo diseño, para máscaras circulares, squircle y otras formas del fabricante.
- El archivo maestro se optimiza a 256 × 256 para el tamaño de presentación del launcher; revisar visualmente en dispositivos reales y máscaras OEM.
- Mantener el monograma y los elementos clave dentro de la zona segura central. No alterar lógica contable, persistencia ni respaldos.
