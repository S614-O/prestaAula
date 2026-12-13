# PrestaAula

Aplicación móvil desarrollada para gestionar el préstamo de recursos tecnológicos del **Colegio Marcela Paz**.

## Descripción

PrestaAula permite administrar los equipos del CRA, gestionar reservas, registrar retiros y devoluciones, y consultar el inventario desde una aplicación Android.

## Tecnologías utilizadas

- Kotlin
- Android Studio
- Jetpack Compose
- Material 3
- Navigation Compose
- MVVM
- ViewModel y StateFlow
- Room / SQLite
- Retrofit y Moshi
- Kotlin Coroutines
- JUnit y MockK

## Funcionalidades principales

- Inicio de sesión y perfiles de usuario.
- Registro y administración de equipos.
- Inventario con búsqueda y filtros por categoría y estado.
- Administración de categorías.
- Reservas de equipos y validación de bloques horarios.
- Confirmación de retiros y registro de devoluciones.
- Consulta del catálogo mediante la API EduForal.
- Almacenamiento local con Room para consultar equipos sin Internet.
- Bloqueo de nuevas reservas cuando no existe conexión.
- Pruebas unitarias de las reglas de negocio y de la comunicación con la API.

## API utilizada

Se utiliza la API de práctica proporcionada por EduForal:

https://eduforal.com/api/practica/v2/equipos

Permite consultar los equipos del CRA y sus datos, como nombre, código, categoría, estado, ubicación, descripción e imagen.

## Almacenamiento

Room permite guardar información localmente para mantener disponible el inventario cuando no hay conexión a Internet.

Cuando existe conexión, la aplicación puede consultar la API y actualizar los datos del catálogo.

## Pruebas

El proyecto utiliza JUnit para comprobar las reglas de negocio, MockK para simular dependencias y MockWebServer para probar respuestas de la API.

Las pruebas se encuentran en:

`app/src/test/`

## Proyecto académico

**Asignatura:** Desarrollo de Aplicaciones Móviles  
**Proyecto:** PrestaAula

**Integrantes:**
- Amaro Lazo
- Sebastián Soto
