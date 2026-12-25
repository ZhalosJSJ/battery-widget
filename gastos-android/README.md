# Fotogasto

App Android para registrar gastos: foto, monto, tag y listo. Muestra en qué se va la plata cada mes.

- **Registrar**: la foto arriba y el monto debajo, en una sola pantalla. La imagen puede venir de la cámara,
  de la galería o del botón "Compartir" de otra app (por ejemplo, la captura de una compra en línea).
- **Resumen**: total del mes, comparación con el mes anterior y gasto por tag, de mayor a menor.
- **Planilla**: tabla con foto, fecha, monto, tag y nota. Se filtra por mes y tag.
- **Hojas**: además de la mensual, una por viaje u ocasión. Cada una lleva su propio total.
- **Excel**: se envía por WhatsApp, correo, etc. o se guarda en el teléfono; una hoja o todas, con las fotos.
- **Tags**: los crea cada persona. Cada gasto lleva uno solo, para que las partes sumen el total.
- **Idiomas**: español, inglés y portugués (`res/values*/strings.xml`). La moneda sigue al país del teléfono.

## Privacidad

- La app no pide el permiso `INTERNET`, así que Android le impide conectarse. Un test lo verifica.
- Las fotos se sacan con una cámara propia y se guardan en el almacenamiento privado, fuera de la galería.
- Al guardarlas se vuelven a codificar, lo que elimina los metadatos (GPS, modelo, hora).
- La copia de seguridad de Google está desactivada.
- El Excel solo sale del teléfono si la persona elige enviarlo.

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
