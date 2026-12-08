# Arquitectura

## Principios

1. **Medidas honestas.** Toda distancia lleva su método de escala, su incertidumbre al 95 % y un estado: `VISUAL` (sin escala), `DECLARED` (escala dada por el usuario), `VALIDATED` o `LOW_CONFIDENCE`. Ver `core/model/.../Measurement.kt`.
2. **Módulos independientes.** Cada función es un módulo Gradle que depende solo del núcleo.
3. **Motor de reconstrucción intercambiable.** Una interfaz `ReconstructionEngine` (fase 4) con tres implementaciones: servidor con GPU (COLMAP 4 + OpenMVS), local en el teléfono (NDK) y vista previa ARCore.
4. **Compatibilidad amplia.** La cámara es obligatoria; ARCore y Depth API son opcionales (`com.google.ar.core` = `optional`).

## Incertidumbre de una distancia

σd = √((d·σs/s)² + 2·σp²), U95 = 2·σd

- d: distancia en mm; σs/s: desviación relativa de la escala (de los pares de esquinas del tablero o de la regla)
- σp: incertidumbre de posición de cada punto en mm (densidad de la malla y error de reproyección)
- Una medida es `VALIDATED` si la escala es verificable y U95/d ≤ 2 %.

## Alcance

- Objetos (piezas, equipos, herramientas): flujo principal por fotogrametría.
- Espacios y lugares: módulo posterior apoyado en ARCore (poses y profundidad) además de fotogrametría.
- Uso principal: diseño y modelado 3D; exportación prioritaria GLB y OBJ con texturas.

## Versiones

AGP 8.9, Kotlin 2.1, Compose BOM 2025.03, compileSdk/targetSdk 35, minSdk 26, ARCore 1.48. Se actualizarán a las más recientes una vez el CI esté estable.
