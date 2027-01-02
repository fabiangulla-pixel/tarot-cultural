# Cobros con Google Play

ArcanApp se descarga gratis y puede ofrecer **«ArcanApp completa»**: un solo pago, sin
suscripción, con Google Play Billing 9.2.1. Las compras vienen **apagadas**: sin encenderlas
al compilar, todo está abierto.

## Qué abre la compra

| Gratis | Con la compra |
|---|---|
| Reconocer cartas, las 78 fichas, los mazos, el taller y los capítulos | La línea de tiempo entera de cada carta |
| Línea de tiempo entera de La Luna; en las demás, la época más antigua, la que abre la ficha y la más reciente | La red |
| La ficha de cada carta de una foto con varias | La lectura de varias cartas |

Las reglas están en `domain/store/` y se prueban en `StoreTest`. «Los mazos» sigue gratis, así
que allí se pueden ver sueltas las cartas de cada mazo.

## Cómo compilar

| Opción | Para qué |
|---|---|
| (ninguna) | Sin compras, todo abierto |
| `-Pventas=si` | Compras reales con Google Play |
| `-Pventas=prueba` | Solo debug: tienda simulada, no cobra. Se instala aparte, como `app.arcanapp.prueba` |

```powershell
.\gradlew.bat bundleRelease -Pventas=si
```

## Pasos en la consola de Google Play

1. Crear la app. Hace falta que Google apruebe antes la identidad.
2. Configurar el perfil de pagos para vender.
3. Compilar con `-Pventas=si` y un `versionCode` mayor, y subir el AAB a **pruebas internas**.
4. Crear un **producto único** (no una suscripción):
   - ID: `arcanapp_completa`. Debe ser idéntico y no se puede cambiar ni reutilizar.
   - Nombre: «ArcanApp completa».
   - Precio: US$9,99; en Colombia, COP 19.900.
   - Activarlo.
5. Añadir los correos de prueba en **Pruebas de licencia**: compran sin que se les cobre.
6. Instalar desde el enlace de Play y probar la lista de abajo.
7. Declarar las compras en la ficha y revisar «Seguridad de los datos».

No hay que encender las ventas en una versión que llegue a otras personas antes del paso 4:
verían funciones cerradas sin poder comprarlas.

## Qué probar con la cuenta de prueba

- Comprar: se abre al momento.
- Cerrar la app, quitar internet y abrirla: sigue abierta.
- Desinstalar, instalar y abrir: se recupera sola, o con «Ya la compré».
- Pago pendiente (tarjeta de prueba lenta): no abre hasta confirmarse.
- Reembolsar y revocar desde la consola: se cierra al volver a abrirla con internet.

## Límites

- La compra se comprueba en el teléfono, sin servidor. Un teléfono manipulado podría saltársela.
- No hay mazos sueltos a la venta: falta el contenido de sus monografías.
- «Registrar mi mazo» no existe. No debe anunciarse como parte de la compra.
