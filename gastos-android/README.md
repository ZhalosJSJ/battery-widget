# Fotogasto

App Android para registrar gastos: foto, monto, tag y listo. Muestra en qué se va la plata cada mes.

- **Resumen**: total del mes, comparación con el mes anterior y gasto por tag, de mayor a menor.
- **Planilla**: tabla con foto, fecha, monto, tag y nota. Se filtra por mes y tag, y se exporta a `.xlsx` con las fotos.
- **Tags**: los crea cada persona. Cada gasto lleva uno solo, para que las partes sumen el total.

## Privacidad

- La app no pide el permiso `INTERNET`, así que Android le impide conectarse. Un test lo verifica.
- Las fotos se sacan con una cámara propia y se guardan en el almacenamiento privado, fuera de la galería.
- Al guardarlas se vuelven a codificar, lo que elimina los metadatos (GPS, modelo, hora).
- La copia de seguridad de Google está desactivada.

Consecuencia: al desinstalar la app o perder el teléfono, los gastos se pierden. La planilla exportada
sirve como respaldo para consultar, pero no se puede volver a importar.

## Compilar

Con Android Studio, abrir esta carpeta. Por consola (requiere JDK 17+ y el SDK de Android):

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest -Proborazzi.test.record=true
```

El segundo comando corre las pruebas y deja capturas de cada pantalla en `app/build/capturas`.
La cámara no se puede probar así: hay que revisarla en un teléfono.
