# 4dsm2-proyecto-Equipo2

Proyecto D · Laboratorios y talleres · **Equipo 2 (Módulo Equipo)** · Sprints 1 y 2

| Historia | Estructura | Archivos |
|---|---|---|
| HU-D04 (sprint 1) Formarse en espera de un equipo ocupado | Cola FIFO propia | `ColaEspera.java`, `NodoCola.java` |
| HU-D05 (sprint 2) Reservaciones ordenadas por fecha y hora, sin empalmes (RN-D04) | Ordenamiento por inserción propio | `GestorReservaciones.java`, `Reservacion.java`, `ValidadorReglas.java` |
| HU-D06 (sprint 2) Equipo organizado por laboratorio | Árbol propio (Raíz → Laboratorios → Equipos) | `ArbolEquipos.java`, `NodoArbol.java` |

Modelos: `Alumno.java`, `Equipo.java`, `Reservacion.java`. Integración: `MainEquipo2.java` (menú de consola) e `InterfazEquipo2.java` (ventana).
El servicio se usa desde `ConectorServicios.java`.

## Datos reales (sin datos inventados)
- **Alumnos:** salen de `GET /inscritos_practicas`. Solo entra quien aparece ahí (RN-D01).
- **Reservaciones:** al iniciar (y en la opción 8) se leen las que ya están publicadas en `GET /reservaciones`,
  así RN-D04 se valida contra las reservaciones reales de todo el módulo.
- **Equipos:** el servicio no tiene catálogo de equipos. Se registran a partir de las reservaciones leídas, o al
  usarlos (en el laboratorio real del alumno inscrito).
- **Se necesita conexión** al servicio para validar alumnos. Sin ella el programa avisa y no se detiene;
  la opción 8 (o el botón de la pestaña "Servicios externos") reintenta.

## URL base del servicio
`https://servicios-proyecto-ed.vercel.app/api/v1` — está en **un solo lugar**: `ConectorServicios.URL_BASE`.
Si el profesor indica otra dirección o puerto, no se cambia el código: se ejecuta con
`-Dservicio.base=http://localhost:8080/api/v1` (ejemplo).

- **Publica** (POST, PUT, DELETE) el recurso de su tema (Servicios internos · D): `/reservaciones`
  y un registro en `/reservaciones/{folio_reservacion}`.
  Campos: `folio_reservacion`, `laboratorio`, `clave_equipo`, `fecha`, `hora_inicio`, `hora_fin`, `matricula`.
- Se envía **de una en una** (la lista completa reemplazaría lo que publiquen otros equipos).
- Los folios automáticos llevan el prefijo del equipo: `ED2-RES-01`, para no chocar con otros equipos.
- Si el servicio no responde, el envío queda en una **lista de pendientes** y se reintenta desde la opción 8.
  Si el servicio lo rechaza (4xx) se avisa el motivo y no se reintenta.
- Nuestro grupo no levanta servidor: el profesor publica los datos. Se comprueba abriendo `{BASE}/reservaciones`.

## Cómo compilar y correr
Requiere Java 17 o superior y `json-20260814.jar` en la misma carpeta.

```
javac -encoding UTF-8 -cp json-20260814.jar *.java
java -cp ".;json-20260814.jar" MainEquipo2        (Windows, menú de consola)
java -cp ".:json-20260814.jar" MainEquipo2        (Linux / Mac)
java -cp ".;json-20260814.jar" InterfazEquipo2    (ventana)

# Con otra dirección o puerto de servicio (si el profesor lo indica):
java -Dservicio.base=http://localhost:8080/api/v1 -cp ".;json-20260814.jar" MainEquipo2
```

## Integrantes
Brandon Alexander Lara Delgado · Ángel Donnovan Flores Alvirde · Josué Santiago Jiménez Castro ·
Dafne Iris Castillo Ruiz · Emmanuel Morales
