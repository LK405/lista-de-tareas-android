# Lista de tareas para Android

Aplicación nativa en Java para registrar tareas de trabajo, casa y negocios. Guarda las tareas en SQLite dentro del dispositivo y funciona sin internet.

## Ejecutar desde Android Studio

1. Abre esta carpeta en Android Studio, donde está `settings.gradle`.
2. Sincroniza Gradle. El proyecto usa Java 17 y el SDK de Android 36 para compilar.
3. Selecciona un emulador o un teléfono con Android 8.0 o posterior y pulsa **Run**.

También puedes usar `./gradlew :app:assembleDebug` en macOS o Linux, o `gradlew.bat :app:assembleDebug` en Windows. El APK de prueba se genera en `app/build/outputs/apk/debug/`.

## Probar el flujo

1. En **Inicio**, consulta los contadores y toca **Agregar tarea**.
2. Escribe «Comprar víveres», agrega una descripción, selecciona **Casa** y guarda.
3. En **Pendientes**, toca el título y comprueba la descripción, el tipo y el estado en **Detalle**.
4. Vuelve al listado y toca **Completar**. Abre **Completadas** y comprueba el nuevo estado.
5. Vuelve a **Inicio**. Cierra y vuelve a abrir la app para confirmar que el contador y la tarea siguen guardados.
6. En **Completadas**, toca **Eliminar**. Prueba primero **Cancelar** y luego confirma la eliminación.

El APK de entrega es una compilación de prueba firmada. Mantén instalado el APK durante la comprobación para conservar los datos guardados.
