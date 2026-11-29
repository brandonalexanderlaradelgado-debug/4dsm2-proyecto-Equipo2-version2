/*
 * Autor: Lara Delgado Brandon Alexander (Equipo 2)
 * Proyecto: Proyecto D - Laboratorios y talleres (4DSM2 - Equipo 2)
 * Sprint 2 - Integración POO, Menú Principal y Servicios Externos
 *
 * Módulos integrados:
 * - HU-D04: Cola de espera (FIFO) por equipo ocupado
 * - HU-D05: Reservaciones, ordenamiento por inserción y regla RN-D04 sin empalmes
 * - HU-D06: Árbol general de laboratorios y equipos: Raíz -> Laboratorios -> Equipos 
 * - Servicios externos: API remota en https://servicios-proyecto-ed.vercel.app/api/v1/...
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainEquipo2 {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // Diccionario de alumnos inscritos por matrícula
        Map<String, Alumno> diccionarioInscritos = new HashMap<>();

        // ValidadorReglas.java y GestorReservaciones.java
        ValidadorReglas validador = new ValidadorReglas();
        GestorReservaciones gestorReservaciones = new GestorReservaciones();

        // 1. CARGA INICIAL Y CONEXIÓN CON EL SERVICIO WEB
        cargarInscritos(diccionarioInscritos);

        // 2. INICIALIZACIÓN DE MODELOS ColaEspera y ArbolEquipos)
        Map<String, Equipo> equipos = new HashMap<>();
        Map<String, ColaEspera<Alumno>> colasPorEquipo = new HashMap<>();
        ArbolEquipos arbolEquipos = new ArbolEquipos();

        // Sin datos inventados: las reservaciones (y los equipos que mencionan) vienen del servicio del profesor
        cargarReservacionesDelServicio(gestorReservaciones, equipos, colasPorEquipo, arbolEquipos);

        // 4. MENÚ PRINCIPAL INTERACTIVO DE CONSOLA (BRANDON)
        int opcion = 0;
        do {
            imprimirMenu();
            System.out.print("Seleccione una opción: ");

            if (scanner.hasNextInt()) {
                opcion = scanner.nextInt();
                scanner.nextLine(); // Limpiar buffer

                switch (opcion) {
                    case 1:
                        // Consulta estado del equipo y su cola FIFO 
                        consultarEstadoEquipos(scanner, equipos, colasPorEquipo);
                        break;

                    case 2:
                        // Asignación directa si está libre 
                        solicitarEquipo(scanner, validador, diccionarioInscritos, equipos, colasPorEquipo, arbolEquipos);
                        break;

                    case 3:
                        // [HU-D04]: Formarse en cola de espera FIFO si el equipo está ocupado
                        formarEnColaEspera(scanner, validador, diccionarioInscritos, equipos, colasPorEquipo, arbolEquipos);
                        break;

                    case 4:
                        // [HU-D04]: Liberar equipo y reasignar automáticamente al siguiente en cola
                        liberarEquipo(scanner, equipos, colasPorEquipo);
                        break;

                    case 5:
                        // [HU-D06]: Consultas en árbol Raíz -> Laboratorios -> Equipos
                        consultarArbol(scanner, arbolEquipos);
                        break;

                    case 6:
                        // [HU-D05]: Registro de reservación con validación RN-D04 sin empalmes
                        registrarReservacion(scanner, validador, diccionarioInscritos, equipos, colasPorEquipo, arbolEquipos, gestorReservaciones);
                        break;

                    case 7:
                        // [HU-D05]: Visualización de reservaciones ordenadas por algoritmo de inserción
                        gestorReservaciones.ordenarPorFechaHora();
                        gestorReservaciones.mostrarReservaciones();
                        break;

                    case 8:
                        // Reconecta con el servicio: recarga datos reales, envía las reservaciones nuevas y reintenta las pendientes
                        mostrarServiciosExternos(diccionarioInscritos, equipos, colasPorEquipo, arbolEquipos, gestorReservaciones);
                        break;

                    case 9:
                        System.out.println("\nSaliendo del programa... ¡Hasta luego!");
                        if (ConectorServicios.totalReservasPendientes() > 0) {
                            System.out.println("[Servicio] Aviso: quedaron " + ConectorServicios.totalReservasPendientes()
                                    + " reservación(es) pendiente(s) sin enviar.");
                        }
                        break;

                    default:
                        System.out.println("\n[Error]: Opción no válida. Elija un número del 1 al 9.");
                }
            } else {
                System.out.println("\n[Error]: Ingrese un número válido por favor.");
                scanner.next();
            }
        } while (opcion != 9);

        scanner.close();
    }

    private static void imprimirMenu() {
        System.out.println("\n======================================================");
        System.out.println("   MÓDULO DE EQUIPOS - SPRINT 2 (EQUIPO 2)");
        System.out.println("======================================================");
        System.out.println("1. Consultar estado de equipos");
        System.out.println("2. Solicitar / Reservar equipo");
        System.out.println("3. Formarse en cola de espera (Equipo Ocupado) [HU-D04]");
        System.out.println("4. Liberar equipo (Asignar al siguiente en cola) [HU-D04]");
        System.out.println("5. Consultar árbol de laboratorios y equipos [HU-D06]");
        System.out.println("6. Registrar reservación (valida regla RN-D04) [HU-D05]");
        System.out.println("7. Ver reservaciones ordenadas por fecha y hora [HU-D05]");
        System.out.println("8. Ver servicios externos / Enviar reservaciones (reintenta pendientes)");
        System.out.println("9. Salir");
        System.out.println("======================================================");
    }

    private static void consultarEstadoEquipos(
            Scanner scanner,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo) {

        System.out.print("\nIngrese el ID del equipo (ej. EQ-01, o ENTER para ver todos): ");
        String idConsulta = scanner.nextLine().trim();

        if (idConsulta.isEmpty()) {
            System.out.println("\n--- ESTADO GENERAL DE EQUIPOS ---");
            for (Map.Entry<String, Equipo> entry : equipos.entrySet()) {
                Equipo eq = entry.getValue();
                ColaEspera<Alumno> cola = colasPorEquipo.get(eq.getIdEquipo());
                int espera = (cola != null) ? cola.getTamano() : 0;
                if (eq.isOcupado()) {
                    String nom = eq.getAlumnoActual() != null ? eq.getAlumnoActual().getNombre() : "Desconocido";
                    System.out.println("[" + eq.getIdEquipo() + "] OCUPADO | Lab: " + eq.getLaboratorio()
                            + " | Usuario: " + nom + " | En cola: " + espera);
                } else {
                    System.out.println("[" + eq.getIdEquipo() + "] LIBRE | Lab: " + eq.getLaboratorio()
                            + " | En cola: " + espera);
                }
            }
        } else {
            Equipo eq = equipos.get(idConsulta);
            ColaEspera<Alumno> cola = colasPorEquipo.get(idConsulta);
            if (eq == null) {
                System.out.println("\n[Estado] El equipo " + idConsulta + " no se encuentra registrado.");
            } else {
                System.out.println("\n[Estado] El equipo " + eq.getIdEquipo() + " se encuentra actualmente "
                        + (eq.isOcupado() ? "OCUPADO." : "LIBRE."));
                if (eq.isOcupado() && eq.getAlumnoActual() != null) {
                    System.out.println("[Alumno Actual] " + eq.getAlumnoActual().getNombre()
                            + " (Matrícula: " + eq.getAlumnoActual().getMatricula() + ")");
                }
                int espera = (cola != null) ? cola.getTamano() : 0;
                System.out.println("[Cola de espera] Alumnos en espera: " + espera);
                if (cola != null && !cola.estaVacia()) {
                    System.out.println("[Fila] " + cola.mostrarCola());
                }
            }
        }
    }

    private static void solicitarEquipo(
            Scanner scanner,
            ValidadorReglas validador,
            Map<String, Alumno> diccionarioInscritos,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos) {

        System.out.print("\nIngrese su matrícula: ");
        String matSol = scanner.nextLine().trim();
        if (!validador.validarAlumnoInscrito(matSol, diccionarioInscritos)) {
            return;
        }
        Alumno alumSol = diccionarioInscritos.get(matSol);
        System.out.println("¡Alumno encontrado: " + alumSol.getNombre() + "!");

        System.out.print("Ingrese el ID del equipo (ej. EQ-01): ");
        String idSol = scanner.nextLine().trim();
        if (idSol.isEmpty()) {
            System.out.println("[Error]: Debe ingresar un ID de equipo.");
            return;
        }

        Equipo eqSol = equipos.get(idSol);
        if (eqSol == null) {
            eqSol = new Equipo(idSol, "Equipo " + idSol, alumSol.getLaboratorio());
            equipos.put(idSol, eqSol);
            colasPorEquipo.put(idSol, eqSol.getColaEspera());
            arbolEquipos.agregarEquipo(eqSol);
        }

        if (eqSol.isOcupado()) {
            System.out.println("\n[Estado] El equipo " + idSol + " se encuentra actualmente OCUPADO.");
            System.out.println("[Aviso] No es posible la asignación directa. Por favor use la opción 3 para formarse en la cola.");
        } else {
            eqSol.setOcupado(true);
            eqSol.setAlumnoActual(alumSol);
            System.out.println("\n[Estado] El equipo " + idSol + " se encuentra actualmente LIBRE.");
            System.out.println("¡Éxito! El equipo " + idSol + " ha sido asignado directamente al alumno "
                    + alumSol.getNombre() + " (Matrícula: " + alumSol.getMatricula() + ").");
        }
    }

    private static void formarEnColaEspera(
            Scanner scanner,
            ValidadorReglas validador,
            Map<String, Alumno> diccionarioInscritos,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos) {

        System.out.print("\nIngrese su matrícula: ");
        String matCola = scanner.nextLine().trim();
        if (!validador.validarAlumnoInscrito(matCola, diccionarioInscritos)) {
            return;
        }
        Alumno alumCola = diccionarioInscritos.get(matCola);

        System.out.print("Ingrese el ID del equipo (ej. EQ-01): ");
        String idCola = scanner.nextLine().trim();
        if (idCola.isEmpty()) {
            System.out.println("[Error]: Debe ingresar un ID de equipo.");
            return;
        }

        Equipo eqCola = equipos.get(idCola);
        if (eqCola == null) {
            eqCola = new Equipo(idCola, "Equipo " + idCola, alumCola.getLaboratorio(), true, null);
            equipos.put(idCola, eqCola);
            colasPorEquipo.put(idCola, eqCola.getColaEspera());
            arbolEquipos.agregarEquipo(eqCola);
        }

        // Se usa SIEMPRE la cola del propio Equipo para que el menú y Equipo.toString() muestren lo mismo
        ColaEspera<Alumno> cola = eqCola.getColaEspera();
        colasPorEquipo.put(idCola, cola);

        if (eqCola.isOcupado()) {
            System.out.println("\n[Estado] El equipo " + idCola + " se encuentra actualmente OCUPADO.");
            if (cola.contiene(alumCola)) {
                System.out.println("[Aviso] El alumno " + alumCola.getNombre() + " ya se encuentra formado en la cola de espera para el equipo " + idCola + ".");
            } else {
                cola.encolar(alumCola);
                System.out.println("[Cola de espera] Alumno " + alumCola.getNombre() + " (Matrícula: " + alumCola.getMatricula() + ") agregado exitosamente a la cola de espera para el equipo " + idCola + ".");
                System.out.println("[Posición en fila] Su turno en la fila es: " + cola.getTamano());
            }
        } else {
            System.out.println("\n[Estado] El equipo " + idCola + " se encuentra actualmente LIBRE.");
            System.out.println("[Aviso] No es necesario formarse en la cola. Puede solicitarlo directamente con la opción 2.");
        }
    }

    private static void liberarEquipo(
            Scanner scanner,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo) {

        System.out.print("\nIngrese el ID del equipo que desea liberar: ");
        String idLib = scanner.nextLine().trim();
        Equipo eqLib = equipos.get(idLib);

        if (eqLib == null || !eqLib.isOcupado()) {
            System.out.println("\n[Estado] El equipo " + idLib + " ya está LIBRE o no está registrado.");
            return;
        }

        ColaEspera<Alumno> colaLib = colasPorEquipo.get(idLib);
        System.out.println("\n[Liberación] Liberando equipo " + idLib + "...");

        if (colaLib == null || colaLib.estaVacia()) {
            eqLib.setOcupado(false);
            eqLib.setAlumnoActual(null);
            System.out.println("[Estado] El equipo " + idLib + " ahora está LIBRE. Ningún alumno estaba en la cola de espera.");
        } else {
            Alumno siguiente = colaLib.desencolar();
            eqLib.setAlumnoActual(siguiente);
            eqLib.setOcupado(true);
            System.out.println("[Asignación Automática] ¡Equipo " + idLib + " asignado automáticamente a: "
                    + siguiente.getNombre() + "!");
            System.out.println("[Cola de espera] Alumnos restantes en espera: " + colaLib.getTamano());
        }
    }

    private static void consultarArbol(Scanner scanner, ArbolEquipos arbolEquipos) {
        System.out.println("\n--- ÁRBOL DE LABORATORIOS Y EQUIPOS [HU-D06 - DONNOVAN] ---");
        System.out.println("1. Listar equipos de un laboratorio");
        System.out.println("2. Buscar en qué laboratorio está un equipo");
        System.out.println("3. Ver estructura jerárquica completa (Raíz -> Laboratorios -> Equipos)");
        System.out.print("Elija una subopción (1-3): ");
        String sub = scanner.nextLine().trim();

        if ("1".equals(sub)) {
            List<String> labs = arbolEquipos.obtenerLaboratorios();
            System.out.println("\nLaboratorios registrados:");
            for (int i = 0; i < labs.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + labs.get(i));
            }
            System.out.print("Ingrese número, clave o nombre del laboratorio (ej. 1, Lab 1, LAB-PROG): ");
            String labEntrada = scanner.nextLine().trim();
            arbolEquipos.listarPorLaboratorio(labEntrada);

        } else if ("2".equals(sub)) {
            System.out.print("\nIngrese la clave o ID del equipo a buscar (ej. EQ-03, EQ-Q01): ");
            String busq = scanner.nextLine().trim();
            String labUbicado = arbolEquipos.buscarUbicacionEquipo(busq);
            Equipo eq = arbolEquipos.buscarEquipoPorId(busq);

            if (labUbicado != null) {
                String estado = (eq != null && eq.isOcupado()) ? "OCUPADO" : "LIBRE";
                String nom = (eq != null) ? eq.getNombre() : busq;
                System.out.println("\n[Árbol] El equipo '" + busq + "' (" + nom + ") pertenece al laboratorio: " + labUbicado + " | Estado: " + estado);
            } else {
                System.out.println("\n[Árbol] No se encontró ningún equipo con la clave '" + busq + "' en los laboratorios.");
            }

        } else if ("3".equals(sub)) {
            arbolEquipos.mostrarArbolCompleto();
        } else {
            System.out.println("\n[Error]: Subopción no válida.");
        }
    }

    private static void registrarReservacion(
            Scanner scanner,
            ValidadorReglas validador,
            Map<String, Alumno> diccionarioInscritos,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos,
            GestorReservaciones gestorReservaciones) {

        System.out.println("\n--- REGISTRO DE RESERVACIÓN [HU-D05 / RN-D04] ---");
        System.out.print("Ingrese la matrícula del alumno: ");
        String matricula = scanner.nextLine().trim();
        if (!validador.validarAlumnoInscrito(matricula, diccionarioInscritos)) {
            return;
        }
        Alumno alum = diccionarioInscritos.get(matricula);
        System.out.println("¡Alumno validado: " + alum.getNombre() + "!");

        System.out.print("Ingrese el ID del equipo (ej. EQ-01, EQ-02): ");
        String idEquipo = scanner.nextLine().trim();
        if (idEquipo.isEmpty()) {
            System.out.println("[Error]: Debe ingresar un ID de equipo.");
            return;
        }
        if (!equipos.containsKey(idEquipo)) {
            // El servicio no tiene un catálogo de equipos: se registra en el laboratorio REAL del alumno inscrito
            registrarEquipoSiNoExiste(idEquipo, alum.getLaboratorio(), equipos, colasPorEquipo, arbolEquipos);
            if (!equipos.containsKey(idEquipo)) {
                System.out.println("[Error]: No se pudo registrar el equipo '" + idEquipo + "' porque el alumno no tiene laboratorio asignado.");
                return;
            }
            System.out.println("[Aviso] El equipo '" + idEquipo + "' no estaba registrado; se agregó al laboratorio " + alum.getLaboratorio() + ".");
        }

        System.out.print("Ingrese ID de reservación (ej. ED2-RES-04, ENTER = automático): ");
        String idRes = scanner.nextLine().trim();
        if (idRes.isEmpty()) {
            int n = gestorReservaciones.getReservacionesOrdenadas().size() + 1;
            while (gestorReservaciones.buscarReservacionPorId(String.format("ED2-RES-%02d", n)) != null) {
                n++;
            }
            idRes = String.format("ED2-RES-%02d", n);
        }

        System.out.print("Fecha de la práctica (AAAA-MM-DD, ej. 2026-11-25): ");
        String fecha = scanner.nextLine().trim();
        System.out.print("Hora de inicio (HH:MM, ej. 10:00): ");
        String horaInicio = scanner.nextLine().trim();
        System.out.print("Hora de fin (HH:MM, ej. 11:00): ");
        String horaFin = scanner.nextLine().trim();

        Reservacion nueva = new Reservacion(idRes, idEquipo, matricula, fecha, horaInicio, horaFin);
        nueva.setLaboratorio(equipos.get(idEquipo).getLaboratorio());

        // Intento de registro aplicando regla RN-D04 y ordenamiento cronológico por inserción
        boolean registrada = gestorReservaciones.registrarReservacion(nueva);
        if (registrada) {
            System.out.println("✅ ¡Éxito! Reservación " + idRes + " guardada y agenda ordenada cronológicamente.");
            // Se publica en el servicio del profesor (POST /reservaciones). Si no responde, queda pendiente y el programa sigue.
            ConectorServicios.publicarReservacion(ConectorServicios.reservacionAJson(nueva)).join();
            System.out.println(ConectorServicios.getUltimoMensaje());
        }
    }

    private static void mostrarServiciosExternos(
            Map<String, Alumno> diccionarioInscritos,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos,
            GestorReservaciones gestorReservaciones) {
        System.out.println("\n--- SERVICIOS EXTERNOS DE LABORATORIOS Y TALLERES ---");
        System.out.println("• Inscritos a prácticas:   " + ConectorServicios.URL_INSCRITOS);
        System.out.println("• Resultados de prácticas: " + ConectorServicios.URL_RESULTADOS);
        System.out.println("• Reportes de accidentes:  " + ConectorServicios.URL_REPORTES);
        System.out.println("• Reservaciones:           " + ConectorServicios.URL_RESERVACIONES);

        // Recarga los datos REALES del servicio (inscritos y reservaciones de todo el módulo)
        System.out.println("\n--- RECARGA DESDE EL SERVICIO ---");
        consultarInscritosDelServicio(diccionarioInscritos);
        cargarReservacionesDelServicio(gestorReservaciones, equipos, colasPorEquipo, arbolEquipos);

        // Envío desde el menú: publica las reservaciones que faltan y reintenta las pendientes
        System.out.println("\n--- ENVÍO AL SERVICIO DEL PROFESOR ---");
        for (String mensaje : ConectorServicios.sincronizarReservaciones(gestorReservaciones.getReservacionesOrdenadas())) {
            System.out.println(mensaje);
        }
        System.out.println("Compruebe abriendo en el navegador: " + ConectorServicios.URL_RESERVACIONES);
    }

    private static void cargarInscritos(Map<String, Alumno> diccionarioInscritos) {
        System.out.println("=== PROYECTO D: LABORATORIOS Y TALLERES (EQUIPO 2) ===");
        consultarInscritosDelServicio(diccionarioInscritos);
        System.out.println("------------------------------------------------------");
    }

    // Lee los inscritos REALES del servicio del profesor y los guarda en el diccionario por matrícula.
    // Ya no se inventan alumnos: solo entra quien aparece en inscritos_practicas (RN-D01).
    private static void consultarInscritosDelServicio(Map<String, Alumno> diccionarioInscritos) {
        try {
            JSONObject inscritos = ConectorServicios.consultarInscritosPracticas();
            procesarInscritos(inscritos, diccionarioInscritos);
            System.out.println("[Servicio Web] Inscritos leídos de " + ConectorServicios.URL_INSCRITOS);
        } catch (Exception e) {
            System.out.println("[Servicio Web] No se pudieron consultar los inscritos ("
                    + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()) + ").");
            System.out.println("[Aviso] Sin los inscritos no se puede validar quién entra (RN-D01). Use la opción 8 para reintentar.");
        }
        System.out.println("[Diccionario] Se cargaron " + diccionarioInscritos.size() + " registros de alumnos inscritos del servicio.");
    }

    // Trae las reservaciones YA publicadas en el servicio para validar RN-D04 contra datos reales
    // y registra los equipos que mencionan. Las que ya están en el servicio no se vuelven a enviar.
    private static void cargarReservacionesDelServicio(
            GestorReservaciones gestor,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos) {
        try {
            JSONArray datos = ConectorServicios.consultarReservaciones();
            int cargadas = 0;
            for (int i = 0; i < datos.length(); i++) {
                JSONObject item = datos.getJSONObject(i);
                String folio = item.optString("folio_reservacion");
                if (gestor.buscarReservacionPorId(folio) != null) {
                    continue; // ya la tenemos
                }
                Reservacion r = new Reservacion(folio, item.optString("clave_equipo"), item.optString("matricula"),
                        item.optString("fecha"), item.optString("hora_inicio"), item.optString("hora_fin"));
                r.setLaboratorio(item.optString("laboratorio"));
                if (gestor.registrarReservacion(r)) {
                    ConectorServicios.marcarComoEnviada(folio);
                    registrarEquipoSiNoExiste(r.getIdEquipo(), r.getLaboratorio(), equipos, colasPorEquipo, arbolEquipos);
                    cargadas++;
                }
            }
            System.out.println("[Servicio Web] Reservaciones nuevas leídas de " + ConectorServicios.URL_RESERVACIONES + ": " + cargadas);
        } catch (Exception e) {
            System.out.println("[Servicio Web] No se pudieron consultar las reservaciones ("
                    + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()) + "). El programa continúa.");
        }
    }

    // Registra un equipo (en el mapa, su cola y el árbol) solo si aún no existe y se conoce su laboratorio
    private static void registrarEquipoSiNoExiste(
            String idEquipo,
            String laboratorio,
            Map<String, Equipo> equipos,
            Map<String, ColaEspera<Alumno>> colasPorEquipo,
            ArbolEquipos arbolEquipos) {
        if (idEquipo == null || idEquipo.trim().isEmpty() || laboratorio == null || laboratorio.trim().isEmpty()
                || equipos.containsKey(idEquipo)) {
            return;
        }
        Equipo eq = new Equipo(idEquipo, "Equipo " + idEquipo, laboratorio);
        equipos.put(idEquipo, eq);
        colasPorEquipo.put(idEquipo, eq.getColaEspera());
        arbolEquipos.agregarEquipo(eq);
    }

    private static void procesarInscritos(JSONObject jsonRespuesta, Map<String, Alumno> diccionarioInscritos) {
        JSONArray datos = jsonRespuesta.getJSONArray("datos");
        for (int i = 0; i < datos.length(); i++) {
            JSONObject item = datos.getJSONObject(i);
            String mat = item.getString("matricula");
            String nom = item.optString("nombre");
            String gru = item.optString("grupo");
            String lab = item.optString("laboratorio");
            String prac = item.has("practica_id") ? item.getString("practica_id") : item.optString("practicaId");
            String fec = item.optString("fecha");
            Alumno alum = new Alumno(mat, nom, gru, prac, lab, fec);
            diccionarioInscritos.put(mat, alum);
        }
    }

}
