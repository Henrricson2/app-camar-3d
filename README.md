# Escáner 3D (app-camar-3d)

App Android para fotografiar objetos y espacios, reconstruirlos en 3D por fotogrametría y medirlos con referencias de escala conocidas (tablero de calibración, regla o medida manual), indicando siempre el error estimado.

- Investigación y decisiones técnicas: [documento](https://claude.ai/artifact/4nsVnm35J4niGckwDuZEhW)
- Prototipo de las 10 pantallas: [canvas](https://claude.ai/artifact/R44X8hLwS1muJrm62gQhkK)
- Arquitectura y estado por módulo: [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md)

## Estado

| Fase | Módulo | Estado |
| --- | --- | --- |
| 0 | Base: módulos, tema Material 3, navegación, CI con APK | Hecho |
| 1 | Detección del dispositivo (cámaras, ARCore, Depth API, RAM, CPU) | Hecho |
| — | Núcleo de medidas: unidades, escala, incertidumbre (14 pruebas) | Hecho |
| 2 | Captura guiada: CameraX, nitidez, luz, duplicados, cobertura por ángulos y alturas, importar de galería | Hecho (umbrales por calibrar en teléfonos reales) |
| 3 | Calibración ChArUco / regla / manual | Pendiente |
| 4 | Servidor de reconstrucción (COLMAP 4 + OpenMVS) | Pendiente |
| 5–9 | Reconstrucción en la app, visor, medición, biblioteca, exportación, modo local | Pendiente |

Las pantallas de módulos pendientes dicen "En desarrollo" y la fase: no hay botones que simulen funciones terminadas.

## Compilar

Requisitos: Android Studio reciente (JDK 17) o la línea de comandos con el SDK de Android (API 35).

```bash
./gradlew :core:model:test      # pruebas de medidas e incertidumbre
./gradlew :app:assembleDebug    # APK en app/build/outputs/apk/debug/
```

Cada push a GitHub compila el APK en GitHub Actions; se descarga desde la pestaña **Actions**, en el artefacto `escaner3d-debug-apk`.

## Estructura

```
app/                 Actividad, navegación, bienvenida
core/model/          Modelo puro Kotlin: unidades, escala, medidas, capacidades (con pruebas)
core/designsystem/   Tema Material 3 claro/oscuro y componentes comunes
feature/home/        Pantalla de inicio
feature/device/      Detección real de capacidades del teléfono
feature/capture/     Cámara guiada y control de calidad de fotos
```
