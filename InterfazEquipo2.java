// Equipo 2 - Módulo: Equipo (4DSM2 - Sprint 2) Iris
// Interfaz Gráfica Swing con las mismas opciones del menú de MainEquipo2
import java.awt.*;
import java.awt.Desktop;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.json.JSONArray;
import org.json.JSONObject;

public class InterfazEquipo2 extends JFrame {

    @java.io.Serial
    private static final long serialVersionUID = 1L;
    private static final Color COLOR_PRIMARIO = new Color(30, 58, 138);
    private static final Color COLOR_ACENTO = new Color(37, 99, 235);
    private static final Color COLOR_EXITO = new Color(22, 163, 74);
    private static final Color COLOR_ALERTA = new Color(217, 119, 6);
    private static final Color COLOR_FONDO = new Color(241, 245, 249);
    private static final Color COLOR_TARJETA = Color.WHITE;
    private static final Color COLOR_BORDE = new Color(203, 213, 225);
    private static final Color COLOR_TEXTO = new Color(15, 23, 42);

    private transient final Map<String, Alumno> diccionarioInscritos = new LinkedHashMap<>();
    private transient final Map<String, Equipo> equipos = new HashMap<>();
    private transient final Map<String, ColaEspera<Alumno>> colasPorEquipo = new HashMap<>();
    private transient final ArbolEquipos arbolEquipos = new ArbolEquipos();
    private transient final GestorReservaciones gestorReservaciones = new GestorReservaciones();

    // Servicios externos
    private JLabel lblEstadoServidor;

    // Navegación por secciones (CardLayout)
    private JPanel panelCards;
    private CardLayout layoutCards;
    private final Map<String, JButton> botonesSeccion = new HashMap<>();

    // Opción 1: Consultar estado de equipos
    private JTextField txtIdConsulta;
    private JTextArea areaConsultaEstado;

    // Opciones 2, 3 y 4: Solicitar, Formarse en cola y Liberar equipo
    private JTextField txtMatriculaOp, txtNombreOp, txtIdEquipoOp;
    private JComboBox<String> comboEquiposOp;
    private JTextArea areaBitacoraOp;

    // Opción 5: Árbol de laboratorios y equipos (HU-D06)
    private JTree treeLaboratorios;
    private JComboBox<String> comboSubOpcionArbol;
    private JTextField txtFiltroArbol;
    private JTextArea areaSalidaArbol;

    // Agenda / Reservaciones ordenadas (HU-D05 + RN-D04)
    private JComboBox<String> comboEquiposRes;
    private JTextField txtMatriculaRes, txtFechaRes, txtHoraRes, txtHoraFinRes;
    private DefaultTableModel modeloTablaRes;

    private static void configurarFuenteGlobal() {
        Font base = new Font("Arial", Font.PLAIN, 16);
        UIManager.put("defaultFont", base);
        String[] claves = {
            "Label.font", "Button.font", "CheckBox.font", "RadioButton.font", "ComboBox.font",
            "TextField.font", "PasswordField.font", "TextArea.font", "TitledBorder.font",
            "OptionPane.font", "OptionPane.messageFont", "ToolTip.font", "TabbedPane.font",
            "Table.font", "TableHeader.font", "Tree.font", "List.font", "ScrollPane.font", "Viewport.font"
        };
        for (String clave : claves) {
            UIManager.put(clave, base);
        }
    }

    @SuppressWarnings("this-escape")
    public InterfazEquipo2() {
        configurarFuenteGlobal();
        cargarDatosDelMain();

        setTitle("Sistema de Gestión de Laboratorios · Equipo 2 (4DSM2)");
        setSize(1180, 800);
        setMinimumSize(new Dimension(1020, 700));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(COLOR_FONDO);
        setLayout(new BorderLayout());

        panelCards = new JPanel(new CardLayout());
        layoutCards = (CardLayout) panelCards.getLayout();
        panelCards.setBackground(COLOR_FONDO);
        panelCards.add(crearPanelConsultaEstado(), "consulta");
        panelCards.add(crearPanelOperacionesEquipo(), "operaciones");
        panelCards.add(crearPanelArbol(), "arbol");
        panelCards.add(crearPanelReservaciones(), "reservaciones");
        panelCards.add(crearPanelEndpoints(), "servicios");
        layoutCards.show(panelCards, "consulta");

        JPanel lateral = crearMenuLateral();

        JPanel centro = new JPanel(new BorderLayout());
        centro.setBackground(COLOR_FONDO);
        centro.setBorder(new EmptyBorder(12, 16, 14, 16));
        centro.add(panelCards, BorderLayout.CENTER);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(lateral, BorderLayout.WEST);
        contenido.add(centro, BorderLayout.CENTER);

        add(crearEncabezado(), BorderLayout.NORTH);
        add(contenido, BorderLayout.CENTER);

        refrescarCombosEquipos();
        consultarEstadoEquipos("");
        actualizarVistaArbol();
        refrescarTablaReservaciones();

        // Iniciar verificación de servicios externos
        verificarServiciosExternos();
    }

    private JPanel crearEncabezado() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_PRIMARIO);
        header.setBorder(new EmptyBorder(16, 22, 16, 22));

        JLabel titulo = new JLabel("EQUIPOS DE LABORATORIO");
        titulo.setForeground(Color.WHITE);
        titulo.setFont(new Font("Arial", Font.BOLD, 22));

        JLabel subtitulo = new JLabel("Solicita un equipo para usarlo " + diccionarioInscritos.size());
        subtitulo.setForeground(new Color(191, 219, 254));
        subtitulo.setFont(new Font("Arial", Font.PLAIN, 17));

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(subtitulo);

        JButton btnSalir = new JButton("Salir");
        btnSalir.setFont(new Font("Arial", Font.BOLD, 16));
        btnSalir.setBackground(new Color(185, 28, 28));
        btnSalir.setForeground(Color.WHITE);
        btnSalir.setFocusPainted(false);
        btnSalir.setBorder(new EmptyBorder(8, 14, 8, 14));
        btnSalir.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnSalir.addActionListener(e -> {
            JOptionPane.showMessageDialog(this, "Saliendo del programa", "Salida", JOptionPane.INFORMATION_MESSAGE);
            dispose();
            System.exit(0);
        });

        JButton btnServicios = crearBoton("Servicios externos", COLOR_ACENTO);
        btnServicios.addActionListener(e -> mostrarSeccion("servicios"));

        JPanel botonesHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botonesHeader.setOpaque(false);
        botonesHeader.add(btnServicios);
        botonesHeader.add(btnSalir);

        header.add(textos, BorderLayout.WEST);
        header.add(botonesHeader, BorderLayout.EAST);
        return header;
    }

    // Sin datos inventados: los inscritos y las reservaciones salen del servicio del profesor
    private void cargarDatosDelMain() {
        recargarDesdeServicio();
    }

    // Lee en segundo plano los inscritos y las reservaciones REALES del servicio y actualiza las vistas
    private void recargarDesdeServicio() {
        new Thread(() -> {
            JSONObject inscritos = null;
            JSONArray reservaciones = null;
            String error = null;
            try {
                inscritos = ConectorServicios.consultarInscritosPracticas();
            } catch (Exception e) {
                error = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
            try {
                reservaciones = ConectorServicios.consultarReservaciones();
            } catch (Exception e) {
                if (error == null) error = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
            final JSONObject inscritosFinal = inscritos;
            final JSONArray reservacionesFinal = reservaciones;
            final String errorFinal = error;
            SwingUtilities.invokeLater(() -> {
                try {
                    if (inscritosFinal != null) procesarInscritos(inscritosFinal, diccionarioInscritos);
                    if (reservacionesFinal != null) cargarReservacionesDelServicio(reservacionesFinal);
                } catch (Exception ex) {
                    logOperacionSegura("No se pudieron procesar los datos del servicio: " + ex.getMessage());
                }
                refrescarCombosEquipos();
                consultarEstadoEquipos(txtIdConsulta != null ? txtIdConsulta.getText().trim() : "");
                actualizarVistaArbol();
                refrescarTablaReservaciones();
                if (lblEstadoServidor != null) {
                    if (errorFinal == null) {
                        lblEstadoServidor.setText("Servicios externos conectados · inscritos cargados: " + diccionarioInscritos.size());
                        lblEstadoServidor.setForeground(COLOR_EXITO);
                    } else {
                        lblEstadoServidor.setText("Servicio no disponible (" + errorFinal + "). Sin inscritos no se puede validar RN-D01; pulse el botón para reintentar.");
                        lblEstadoServidor.setForeground(COLOR_ALERTA);
                    }
                }
            });
        }, "carga-servicios-externos").start();
    }

    // Trae las reservaciones YA publicadas para validar RN-D04 contra datos reales y registra los equipos que mencionan
    private void cargarReservacionesDelServicio(JSONArray datos) {
        for (int i = 0; i < datos.length(); i++) {
            JSONObject item = datos.getJSONObject(i);
            String folio = item.optString("folio_reservacion");
            if (gestorReservaciones.buscarReservacionPorId(folio) != null) continue;
            Reservacion r = new Reservacion(folio, item.optString("clave_equipo"), item.optString("matricula"),
                    item.optString("fecha"), item.optString("hora_inicio"), item.optString("hora_fin"));
            r.setLaboratorio(item.optString("laboratorio"));
            if (gestorReservaciones.registrarReservacion(r)) {
                ConectorServicios.marcarComoEnviada(folio); // ya está en el servicio: no se vuelve a enviar
                if (!equipos.containsKey(r.getIdEquipo()) && r.getLaboratorio() != null && !r.getLaboratorio().trim().isEmpty()
                        && !r.getIdEquipo().trim().isEmpty()) {
                    registrarEquipoEnSistema(new Equipo(r.getIdEquipo(), "Equipo " + r.getIdEquipo(), r.getLaboratorio()));
                }
            }
        }
    }

    private void logOperacionSegura(String texto) {
        if (areaBitacoraOp != null) logOperacion(texto);
    }

    private void registrarEquipoEnSistema(Equipo eq) {
        equipos.put(eq.getIdEquipo(), eq);
        // Misma cola que usa el propio Equipo (una sola fila por equipo)
        colasPorEquipo.put(eq.getIdEquipo(), eq.getColaEspera());
        arbolEquipos.agregarEquipo(eq);
    }

    private boolean validarAlumnoInscrito(String matricula) {
        if (matricula == null || matricula.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "[Error]: Debe ingresar una matrícula.", "Validación", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (diccionarioInscritos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "[Error]: No hay inscritos cargados del servicio del profesor, así que no se puede validar la matrícula.\n"
                    + "Revise la conexión y pulse el botón de la pestaña \"Servicios externos\".", "Sin inscritos", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (!diccionarioInscritos.containsKey(matricula.trim())) {
            JOptionPane.showMessageDialog(this, "[Error]: La matrícula '" + matricula.trim() + "' no está inscrita en el sistema.", "Alumno no encontrado", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return true;
    }

    // ==================== OPCIÓN 1: CONSULTAR ESTADO DE EQUIPOS ====================
    private JPanel crearPanelConsultaEstado() {
        JPanel contenedor = new JPanel(new BorderLayout(14, 14));
        contenedor.setBackground(COLOR_FONDO);
        contenedor.setBorder(new EmptyBorder(12, 8, 8, 8));

        JPanel cardFiltro = crearTarjeta("Consultar estado de equipos",
                "Escribe el ID de un equipo (ej. EQ-01) o déjalo vacío para ver el estado general.");
        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setOpaque(false);

        txtIdConsulta = crearInput();
        txtIdConsulta.setToolTipText("Ej. EQ-01, o déjalo vacío para ver todos");
        JButton btnConsultar = crearBoton("Consultar Estado", COLOR_ACENTO);
        JButton btnVerTodos = crearBoton("Ver Todos", COLOR_PRIMARIO);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnConsultar);
        botones.add(btnVerTodos);

        fila.add(crearEtiqueta("ID Equipo (vacío = todos): "), BorderLayout.WEST);
        fila.add(txtIdConsulta, BorderLayout.CENTER);
        fila.add(botones, BorderLayout.EAST);
        cardFiltro.add(fila, BorderLayout.CENTER);

        JPanel cardResultado = crearTarjeta("Detalle de Equipos y Fila de Espera");
        areaConsultaEstado = new JTextArea();
        areaConsultaEstado.setEditable(false);
        areaConsultaEstado.setFont(new Font("Arial", Font.PLAIN, 17));
        areaConsultaEstado.setBackground(new Color(248, 250, 252));
        areaConsultaEstado.setBorder(new EmptyBorder(10, 10, 10, 10));
        cardResultado.add(new JScrollPane(areaConsultaEstado), BorderLayout.CENTER);

        btnConsultar.addActionListener(e -> consultarEstadoEquipos(txtIdConsulta.getText().trim()));
        btnVerTodos.addActionListener(e -> {
            txtIdConsulta.setText("");
            consultarEstadoEquipos("");
        });

        contenedor.add(cardFiltro, BorderLayout.NORTH);
        contenedor.add(cardResultado, BorderLayout.CENTER);
        return contenedor;
    }

    private void consultarEstadoEquipos(String idConsulta) {
        StringBuilder sb = new StringBuilder();
        if (idConsulta.isEmpty()) {
            sb.append("--- ESTADO GENERAL DE EQUIPOS ---\n\n");
            List<String> ids = new ArrayList<>(equipos.keySet());
            ids.sort(String::compareTo);
            for (String id : ids) {
                Equipo eq = equipos.get(id);
                ColaEspera<Alumno> cola = colasPorEquipo.get(id);
                int espera = (cola != null) ? cola.getTamano() : 0;
                if (eq != null && eq.isOcupado()) {
                    String nom = eq.getAlumnoActual() != null ? eq.getAlumnoActual().getNombre() : "Desconocido";
                    sb.append("[").append(id).append("] OCUPADO | Usuario: ").append(nom)
                      .append(" | En cola de espera: ").append(espera).append("\n");
                } else {
                    sb.append("[").append(id).append("] LIBRE | En cola de espera: ").append(espera).append("\n");
                }
            }
        } else {
            Equipo eq = equipos.get(idConsulta);
            ColaEspera<Alumno> cola = colasPorEquipo.get(idConsulta);
            if (eq == null) {
                sb.append("[Estado] El equipo ").append(idConsulta).append(" no se encuentra registrado.\n");
            } else {
                boolean ocupado = eq.isOcupado();
                sb.append("[Estado] El equipo ").append(idConsulta).append(" se encuentra actualmente ")
                  .append(ocupado ? "OCUPADO." : "LIBRE.").append("\n");
                if (ocupado && eq.getAlumnoActual() != null) {
                    sb.append("[Alumno Actual] ").append(eq.getAlumnoActual().getNombre())
                      .append(" (Matrícula: ").append(eq.getAlumnoActual().getMatricula()).append(")\n");
                }
                int espera = (cola != null) ? cola.getTamano() : 0;
                sb.append("[Cola de espera] Alumnos en espera: ").append(espera).append("\n");
                if (cola != null && !cola.estaVacia()) {
                    sb.append("[Fila] ").append(cola.mostrarCola()).append("\n");
                }
            }
        }
        areaConsultaEstado.setText(sb.toString());
    }

    // ==================== OPCIONES 2, 3 Y 4: SOLICITAR / COLA / LIBERAR ====================
    private JPanel crearPanelOperacionesEquipo() {
        JPanel contenedor = new JPanel(new BorderLayout(14, 14));
        contenedor.setBackground(COLOR_FONDO);
        contenedor.setBorder(new EmptyBorder(12, 8, 8, 8));

        JPanel cardForm = crearTarjeta("Solicitar, formar en cola y liberar equipo",
                "Elige la matrícula del alumno y el equipo, luego ejecuta la acción deseada.");
        cardForm.setPreferredSize(new Dimension(500, 0));

        JPanel campos = new JPanel(new GridBagLayout());
        campos.setOpaque(false);

        txtMatriculaOp = crearInput();
        txtNombreOp = crearInput();
        txtNombreOp.setEditable(false);
        txtNombreOp.setBackground(new Color(248, 250, 252));

        comboEquiposOp = new JComboBox<>();
        estilizarCampo(comboEquiposOp);

        txtIdEquipoOp = crearInput();

        txtMatriculaOp.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                Alumno al = diccionarioInscritos.get(txtMatriculaOp.getText().trim());
                txtNombreOp.setText(al != null ? al.getNombre() + " (" + al.getGrupo() + ")" : "");
            }
        });

        comboEquiposOp.addActionListener(e -> {
            String sel = (String) comboEquiposOp.getSelectedItem();
            if (sel != null && sel.contains(" - ")) {
                txtIdEquipoOp.setText(sel.split(" - ")[0].trim());
            }
        });

        JButton btnOp2Solicitar = crearBoton("Solicitar / Reservar Equipo", COLOR_ACENTO);
        JButton btnOp3FormarCola = crearBoton("Formarse en Cola de Espera", COLOR_ALERTA);
        JButton btnOp4Liberar = crearBoton("Liberar Equipo (Siguiente en Cola)", COLOR_EXITO);

        GridBagConstraints gbcCampos = new GridBagConstraints();
        gbcCampos.insets = new Insets(4, 8, 4, 8);
        gbcCampos.fill = GridBagConstraints.HORIZONTAL;
        gbcCampos.weightx = 0.5;
        gbcCampos.anchor = GridBagConstraints.NORTH;

        gbcCampos.gridx = 0; gbcCampos.gridy = 0;
        campos.add(campoConEtiqueta("Matrícula del alumno (inscrito):", txtMatriculaOp), gbcCampos);
        gbcCampos.gridx = 1;
        campos.add(campoConEtiqueta("Alumno encontrado:", txtNombreOp), gbcCampos);
        gbcCampos.gridy = 1; gbcCampos.gridx = 0;
        campos.add(campoConEtiqueta("Equipo registrado:", comboEquiposOp), gbcCampos);
        gbcCampos.gridx = 1;
        campos.add(campoConEtiqueta("ID del equipo (ej. EQ-01):", txtIdEquipoOp), gbcCampos);

        JPanel panelBotones = new JPanel(new GridLayout(3, 1, 0, 7));
        panelBotones.setOpaque(false);
        panelBotones.setBorder(new EmptyBorder(10, 0, 0, 0));
        panelBotones.add(btnOp2Solicitar);
        panelBotones.add(btnOp3FormarCola);
        panelBotones.add(btnOp4Liberar);

        cardForm.add(campos, BorderLayout.CENTER);
        cardForm.add(panelBotones, BorderLayout.SOUTH);

        JPanel cardBitacora = crearTarjeta("Registro de Ejecución");
        areaBitacoraOp = new JTextArea();
        areaBitacoraOp.setEditable(false);
        areaBitacoraOp.setFont(new Font("Arial", Font.PLAIN, 17));
        areaBitacoraOp.setBackground(new Color(248, 250, 252));
        areaBitacoraOp.setBorder(new EmptyBorder(10, 10, 10, 10));
        areaBitacoraOp.setText("Listo para solicitar equipos, formar colas de espera y liberar equipos.\n"
                + "Ejemplo de matrícula inscrita: 20261078, 20261001, 20261002, 20261003, 2526160001.\n");
        cardBitacora.add(new JScrollPane(areaBitacoraOp), BorderLayout.CENTER);

        // Opción 2: Solicitar / Reservar equipo
        btnOp2Solicitar.addActionListener(e -> {
            String mat = txtMatriculaOp.getText().trim();
            if (!validarAlumnoInscrito(mat)) return;
            Alumno alumSol = diccionarioInscritos.get(mat);

            String idSol = txtIdEquipoOp.getText().trim();
            if (idSol.isEmpty()) {
                JOptionPane.showMessageDialog(this, "[Error]: Debe ingresar un ID de equipo.");
                return;
            }

            Equipo eqSol = equipos.get(idSol);
            if (eqSol == null) {
                eqSol = new Equipo(idSol, "Equipo " + idSol, alumSol.getLaboratorio());
                registrarEquipoEnSistema(eqSol);
                refrescarCombosEquipos();
            }

            if (eqSol.isOcupado()) {
                String msg = "[Estado] El equipo " + idSol + " se encuentra actualmente OCUPADO.\n"
                        + "[Aviso] No es posible la asignación directa.\n"
                        + "Use el botón \"Formarse en Cola de Espera\".";
                logOperacion(msg);
                JOptionPane.showMessageDialog(this, msg, "Equipo Ocupado", JOptionPane.WARNING_MESSAGE);
            } else {
                eqSol.setOcupado(true);
                eqSol.setAlumnoActual(alumSol);
                String msg = "[Estado] El equipo " + idSol + " se encuentra actualmente LIBRE.\n"
                        + "¡Éxito! El equipo " + idSol + " ha sido asignado directamente al alumno "
                        + alumSol.getNombre() + " (Matrícula: " + alumSol.getMatricula() + ").";
                logOperacion(msg);
                JOptionPane.showMessageDialog(this, msg);
            }
            sincronizarVistas();
        });

        // Opción 3: Formarse en cola de espera
        btnOp3FormarCola.addActionListener(e -> {
            String mat = txtMatriculaOp.getText().trim();
            if (!validarAlumnoInscrito(mat)) return;
            Alumno alumCola = diccionarioInscritos.get(mat);

            String idCola = txtIdEquipoOp.getText().trim();
            if (idCola.isEmpty()) {
                JOptionPane.showMessageDialog(this, "[Error]: Debe ingresar un ID de equipo.");
                return;
            }

            Equipo eqCola = equipos.get(idCola);
            if (eqCola == null) {
                eqCola = new Equipo(idCola, "Equipo " + idCola, alumCola.getLaboratorio(), true, null);
                registrarEquipoEnSistema(eqCola);
                refrescarCombosEquipos();
            }

            ColaEspera<Alumno> cola = colasPorEquipo.computeIfAbsent(idCola, k -> new ColaEspera<>());

            if (eqCola.isOcupado()) {
                if (cola.contiene(alumCola)) {
                    String msg = "[Estado] El equipo " + idCola + " se encuentra actualmente OCUPADO.\n"
                            + "[Aviso] El alumno " + alumCola.getNombre() + " ya se encuentra formado en la cola de espera para el equipo " + idCola + ".";
                    logOperacion(msg);
                    JOptionPane.showMessageDialog(this, msg, "Ya en cola", JOptionPane.WARNING_MESSAGE);
                } else {
                    cola.encolar(alumCola);
                    String msg = "[Estado] El equipo " + idCola + " se encuentra actualmente OCUPADO.\n"
                            + "[Cola de espera] Alumno " + alumCola.getNombre() + " (Matrícula: " + alumCola.getMatricula()
                            + ") agregado exitosamente a la cola de espera para el equipo " + idCola + ".\n"
                            + "[Posición en fila] Su turno en la fila es: " + cola.getTamano();
                    logOperacion(msg);
                    JOptionPane.showMessageDialog(this, msg);
                }
            } else {
                String msg = "[Estado] El equipo " + idCola + " se encuentra actualmente LIBRE.\n"
                        + "[Aviso] No es necesario formarse en la cola. Puede solicitarlo directamente con el botón \"Solicitar / Reservar Equipo\".";
                logOperacion(msg);
                JOptionPane.showMessageDialog(this, msg);
            }
            sincronizarVistas();
        });

        // Opción 4: Liberar equipo
        btnOp4Liberar.addActionListener(e -> {
            String idLib = txtIdEquipoOp.getText().trim();
            Equipo eqLib = equipos.get(idLib);
            if (eqLib == null || !eqLib.isOcupado()) {
                String msg = "[Estado] El equipo " + idLib + " ya está LIBRE o no está registrado.";
                logOperacion(msg);
                JOptionPane.showMessageDialog(this, msg);
                return;
            }

            ColaEspera<Alumno> colaLib = colasPorEquipo.get(idLib);
            StringBuilder sb = new StringBuilder();
            sb.append("[Liberación] Liberando equipo ").append(idLib).append("...\n");
            if (colaLib == null || colaLib.estaVacia()) {
                eqLib.setOcupado(false);
                eqLib.setAlumnoActual(null);
                sb.append("[Estado] El equipo ").append(idLib).append(" ahora está LIBRE. Ningún alumno estaba en la cola de espera.");
            } else {
                Alumno siguienteAlumno = colaLib.desencolar();
                eqLib.setAlumnoActual(siguienteAlumno);
                eqLib.setOcupado(true);
                sb.append("[Asignación Automática] ¡Equipo ").append(idLib).append(" asignado automáticamente a: ")
                  .append(siguienteAlumno.getNombre()).append("!\n");
                sb.append("[Cola de espera] Alumnos restantes en espera: ").append(colaLib.getTamano());
            }
            String msg = sb.toString();
            logOperacion(msg);
            JOptionPane.showMessageDialog(this, msg);
            sincronizarVistas();
        });

        contenedor.add(cardForm, BorderLayout.WEST);
        contenedor.add(cardBitacora, BorderLayout.CENTER);
        return contenedor;
    }

    // ==================== OPCIÓN 5: ÁRBOL DE LABORATORIOS Y EQUIPOS (HU-D06) ====================
    private JPanel crearPanelArbol() {
        JPanel contenedor = new JPanel(new BorderLayout(14, 14));
        contenedor.setBackground(COLOR_FONDO);
        contenedor.setBorder(new EmptyBorder(12, 8, 8, 8));

        JPanel cardArbol = crearTarjeta("Jerarquía: Raíz → Laboratorios → Equipos",
                "Explora la estructura de laboratorios y los equipos que contiene cada uno.");
        treeLaboratorios = new JTree();
        treeLaboratorios.setFont(new Font("Arial", Font.PLAIN, 18));
        treeLaboratorios.setRowHeight(26);
        DefaultTreeCellRenderer renderer = (DefaultTreeCellRenderer) treeLaboratorios.getCellRenderer();
        renderer.setFont(new Font("Arial", Font.PLAIN, 17));
        cardArbol.add(new JScrollPane(treeLaboratorios), BorderLayout.CENTER);

        // Al hacer clic en un equipo del árbol se muestra quién lo está usando
        treeLaboratorios.addTreeSelectionListener(e -> {
            TreePath ruta = e.getNewLeadSelectionPath();
            if (ruta == null) return;
            Object contenido = ((DefaultMutableTreeNode) ruta.getLastPathComponent()).getUserObject();
            if (!(contenido instanceof String)) return;
            String texto = ((String) contenido).trim();
            if (!texto.startsWith("[") || !texto.contains("]")) return;
            String idEquipo = texto.substring(1, texto.indexOf(']')).trim();
            if (equipos.containsKey(idEquipo)) {
                mostrarInfoEquipoEnArbol(idEquipo);
            }
        });

        JPanel panelDerecho = new JPanel(new BorderLayout(0, 12));
        panelDerecho.setOpaque(false);
        panelDerecho.setPreferredSize(new Dimension(380, 0));

        JPanel cardSub = crearTarjeta("Consulta del árbol");
        JPanel formSub = new JPanel(new GridLayout(4, 1, 6, 6));
        formSub.setOpaque(false);

        comboSubOpcionArbol = new JComboBox<>(new String[]{
            "1. Ver árbol completo (Raíz -> Laboratorios -> Equipos)",
            "2. Listar equipos de un laboratorio",
            "3. Buscar en qué laboratorio está un equipo"
        });
        estilizarCampo(comboSubOpcionArbol);

        txtFiltroArbol = crearInput();
        txtFiltroArbol.setToolTipText("Ej. LAB-PROG, LAB-QUIM, LAB-ELEC, EQ-03, EQ-Q01");

        JButton btnEjecutarArbol = crearBoton("Ejecutar Consulta del Árbol", COLOR_PRIMARIO);

        formSub.add(crearEtiqueta("Subopción:"));
        formSub.add(comboSubOpcionArbol);
        formSub.add(crearEtiqueta("Laboratorio o ID / Nombre de Equipo:"));
        formSub.add(txtFiltroArbol);

        JPanel wrapBtn = new JPanel(new BorderLayout());
        wrapBtn.setOpaque(false);
        wrapBtn.setBorder(new EmptyBorder(8, 0, 0, 0));
        wrapBtn.add(btnEjecutarArbol, BorderLayout.CENTER);

        cardSub.add(formSub, BorderLayout.CENTER);
        cardSub.add(wrapBtn, BorderLayout.SOUTH);

        JPanel cardSalida = crearTarjeta("Resultado de Consulta (HU-D06)");
        areaSalidaArbol = new JTextArea();
        areaSalidaArbol.setEditable(false);
        areaSalidaArbol.setFont(new Font("Arial", Font.PLAIN, 16));
        areaSalidaArbol.setBackground(new Color(248, 250, 252));
        areaSalidaArbol.setBorder(new EmptyBorder(8, 8, 8, 8));
        cardSalida.add(new JScrollPane(areaSalidaArbol), BorderLayout.CENTER);

        btnEjecutarArbol.addActionListener(e -> ejecutarSubOpcionArbol());

        panelDerecho.add(cardSub, BorderLayout.NORTH);
        panelDerecho.add(cardSalida, BorderLayout.CENTER);

        contenedor.add(cardArbol, BorderLayout.CENTER);
        contenedor.add(panelDerecho, BorderLayout.EAST);
        return contenedor;
    }

    private void ejecutarSubOpcionArbol() {
        int idx = comboSubOpcionArbol.getSelectedIndex();
        String valor = txtFiltroArbol.getText().trim();
        StringBuilder sb = new StringBuilder();

        if (idx == 0) {
            sb.append("=== JERARQUÍA DE LABORATORIOS Y EQUIPOS (ÁRBOL) ===\n");
            NodoArbol raiz = arbolEquipos.getRaiz();
            sb.append("[RAÍZ] ").append(raiz.getNombreClave()).append("\n");
            NodoArbol labActual = raiz.getPrimerHijo();
            if (labActual == null) {
                sb.append("  (Árbol vacío)\n");
            } else {
                while (labActual != null) {
                    sb.append("  └── [LAB] ").append(labActual.getNombreClave()).append("\n");
                    NodoArbol eqActual = labActual.getPrimerHijo();
                    while (eqActual != null) {
                        Equipo eq = eqActual.getEquipo();
                        String estado = eq.isOcupado() ? "OCUPADO" : "LIBRE";
                        sb.append("        ├── [").append(eq.getIdEquipo()).append("] ")
                          .append(eq.getNombre()).append(" (").append(estado).append(")\n");
                        eqActual = eqActual.getSiguienteHermano();
                    }
                    labActual = labActual.getSiguienteHermano();
                }
            }
        } else if (idx == 1) {
            if (valor.isEmpty()) {
                sb.append("[Error] Ingresa el nombre del laboratorio (ej. LAB-PROG, LAB-QUIM, LAB-ELEC).\n");
            } else {
                NodoArbol nodoLab = buscarNodoLaboratorioDesdeRaiz(valor);
                if (nodoLab == null) {
                    sb.append("[Árbol] El laboratorio '").append(valor).append("' no está registrado.\n");
                } else {
                    sb.append("--- EQUIPOS EN ").append(nodoLab.getNombreClave()).append(" ---\n");
                    NodoArbol eqActual = nodoLab.getPrimerHijo();
                    int contador = 0;
                    while (eqActual != null) {
                        Equipo eq = eqActual.getEquipo();
                        String estado = eq.isOcupado() ? "OCUPADO" : "LIBRE";
                        sb.append("  ├── [").append(eq.getIdEquipo()).append("] ")
                          .append(eq.getNombre()).append(" | Estado: ").append(estado).append("\n");
                        eqActual = eqActual.getSiguienteHermano();
                        contador++;
                    }
                    sb.append("Total de equipos en ").append(nodoLab.getNombreClave()).append(": ").append(contador).append("\n");
                }
            }
        } else {
            if (valor.isEmpty()) {
                sb.append("[Error] Ingresa el ID o nombre del equipo (ej. EQ-03, EQ-Q01).\n");
            } else {
                String labUbicado = arbolEquipos.buscarUbicacionEquipo(valor);
                if (labUbicado != null) {
                    sb.append("[Árbol] El equipo '").append(valor).append("' se encuentra en el laboratorio: ").append(labUbicado).append("\n");
                } else {
                    sb.append("[Árbol] No se encontró ningún equipo con ID/nombre '").append(valor).append("'.\n");
                }
            }
        }

        areaSalidaArbol.setText(sb.toString());
    }

    // Muestra en el panel de resultados quién está usando el equipo seleccionado en el árbol
    private void mostrarInfoEquipoEnArbol(String idEquipo) {
        Equipo eq = equipos.get(idEquipo);
        if (eq == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append("=== EQUIPO ").append(idEquipo).append(" ===\n");
        sb.append("Nombre: ").append(eq.getNombre()).append("\n");
        sb.append("Laboratorio: ").append(eq.getLaboratorio()).append("\n");
        sb.append("Estado: ").append(eq.isOcupado() ? "OCUPADO" : "LIBRE").append("\n");
        if (eq.isOcupado() && eq.getAlumnoActual() != null) {
            Alumno al = eq.getAlumnoActual();
            sb.append("\nAlumno que lo está utilizando:\n");
            sb.append("  Nombre: ").append(al.getNombre()).append("\n");
            sb.append("  Matrícula: ").append(al.getMatricula()).append("\n");
            sb.append("  Grupo: ").append(al.getGrupo()).append("\n");
        } else if (!eq.isOcupado()) {
            sb.append("\nEl equipo está libre, nadie lo está utilizando.");
        }
        ColaEspera<Alumno> cola = colasPorEquipo.get(idEquipo);
        int enEspera = (cola != null) ? cola.getTamano() : 0;
        sb.append("\n\nAlumnos en cola de espera: ").append(enEspera).append("\n");
        if (cola != null && !cola.estaVacia()) {
            sb.append("Fila: ").append(cola.mostrarCola());
        }
        areaSalidaArbol.setText(sb.toString());
    }

    private NodoArbol buscarNodoLaboratorioDesdeRaiz(String nombreLab) {
        if (nombreLab == null) return null;
        NodoArbol labActual = arbolEquipos.getRaiz().getPrimerHijo();
        while (labActual != null) {
            if (labActual.getNombreClave().equalsIgnoreCase(nombreLab.trim())) {
                return labActual;
            }
            labActual = labActual.getSiguienteHermano();
        }
        return null;
    }

    private void actualizarVistaArbol() {
        DefaultMutableTreeNode rootVisual = new DefaultMutableTreeNode(arbolEquipos.getRaiz().getNombreClave());
        NodoArbol lab = arbolEquipos.getRaiz().getPrimerHijo();
        while (lab != null) {
            DefaultMutableTreeNode nodoLabVisual = new DefaultMutableTreeNode("[LAB] " + lab.getNombreClave());
            NodoArbol eq = lab.getPrimerHijo();
            while (eq != null) {
                Equipo datos = eq.getEquipo();
                String estado = datos.isOcupado() ? "OCUPADO" : "LIBRE";
                String texto = "[" + datos.getIdEquipo() + "] " + datos.getNombre() + " (" + estado + ")";
                nodoLabVisual.add(new DefaultMutableTreeNode(texto));
                eq = eq.getSiguienteHermano();
            }
            rootVisual.add(nodoLabVisual);
            lab = lab.getSiguienteHermano();
        }
        treeLaboratorios.setModel(new DefaultTreeModel(rootVisual));
        for (int i = 0; i < treeLaboratorios.getRowCount(); i++) {
            treeLaboratorios.expandRow(i);
        }
        ejecutarSubOpcionArbol();
    }

    // ==================== RESERVACIONES (HU-D05 + RN-D04) ====================
    private JPanel crearPanelReservaciones() {
        JPanel contenedor = new JPanel(new BorderLayout(14, 14));
        contenedor.setBackground(COLOR_FONDO);
        contenedor.setBorder(new EmptyBorder(12, 8, 8, 8));

        JPanel cardForm = crearTarjeta("Reservaciones ordenadas por fecha y hora (RN-D04)",
                "Agenda una reservación para un equipo; el sistema valida que no haya empalmes de horario.");
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        comboEquiposRes = new JComboBox<>();
        estilizarCampo(comboEquiposRes);
        comboEquiposRes.setEditable(true); // el servicio no tiene catálogo de equipos: se puede escribir el ID
        comboEquiposRes.setToolTipText("Escribe el ID del equipo o elige uno de la lista");
        txtMatriculaRes = crearInput();
        txtFechaRes = crearInput();
        txtFechaRes.setText("2026-11-25");
        txtHoraRes = crearInput();
        txtHoraRes.setText("10:00");
        txtHoraFinRes = crearInput();
        txtHoraFinRes.setText("11:00");
        JButton btnReservar = crearBoton("Registrar reservación", COLOR_EXITO);

        GridBagConstraints gbcRes = new GridBagConstraints();
        gbcRes.insets = new Insets(4, 8, 4, 8);
        gbcRes.fill = GridBagConstraints.HORIZONTAL;
        gbcRes.weightx = 1.0 / 3.0;
        gbcRes.gridy = 0;

        gbcRes.gridx = 0;
        form.add(campoConEtiqueta("Equipo:", comboEquiposRes), gbcRes);
        gbcRes.gridx = 1;
        form.add(campoConEtiqueta("Matrícula del alumno:", txtMatriculaRes), gbcRes);
        gbcRes.gridx = 2;
        form.add(campoConEtiqueta("Fecha (AAAA-MM-DD):", txtFechaRes), gbcRes);

        gbcRes.gridy = 1;
        gbcRes.gridx = 0;
        form.add(campoConEtiqueta("Hora inicio (HH:MM):", txtHoraRes), gbcRes);
        gbcRes.gridx = 1;
        form.add(campoConEtiqueta("Hora fin (HH:MM):", txtHoraFinRes), gbcRes);
        gbcRes.gridx = 2;
        gbcRes.weightx = 0;
        gbcRes.anchor = GridBagConstraints.WEST;
        form.add(btnReservar, gbcRes);

        cardForm.add(form, BorderLayout.CENTER);

        JPanel cardTabla = crearTarjeta("Reservaciones Ordenadas");
        String[] columnas = {"ID", "Equipo", "Matrícula", "Alumno", "Fecha", "Hora Inicio", "Hora Fin"};
        modeloTablaRes = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable tabla = new JTable(modeloTablaRes);
        tabla.setRowHeight(28);
        tabla.setFont(new Font("Arial", Font.PLAIN, 17));
        tabla.setGridColor(COLOR_BORDE);

        JTableHeader headerTabla = tabla.getTableHeader();
        headerTabla.setBackground(COLOR_PRIMARIO);
        headerTabla.setForeground(Color.WHITE);
        headerTabla.setFont(new Font("Arial", Font.BOLD, 17));

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for (int i = 0; i < tabla.getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        btnReservar.addActionListener(e -> {
            String mat = txtMatriculaRes.getText().trim();
            if (!validarAlumnoInscrito(mat)) return;

            String selEq = (String) comboEquiposRes.getSelectedItem();
            if (selEq == null || selEq.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Escriba o elija el ID del equipo a reservar.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String idEq = selEq.split(" - ")[0].trim();
            if (!equipos.containsKey(idEq)) {
                Alumno alumRes = diccionarioInscritos.get(mat);
                if (alumRes == null || alumRes.getLaboratorio() == null || alumRes.getLaboratorio().trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "El equipo '" + idEq + "' no está registrado y el alumno no tiene laboratorio asignado.",
                            "Equipo no registrado", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                registrarEquipoEnSistema(new Equipo(idEq, "Equipo " + idEq, alumRes.getLaboratorio()));
                refrescarCombosEquipos();
            }

            String fecha = txtFechaRes.getText().trim();
            String horaInicio = txtHoraRes.getText().trim();
            String horaFin = txtHoraFinRes.getText().trim();
            if (fecha.isEmpty() || horaInicio.isEmpty() || horaFin.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Completa fecha, hora de inicio y hora de fin.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (GestorReservaciones.esHoraValida(horaInicio) && GestorReservaciones.esHoraValida(horaFin)
                    && horaInicio.compareTo(horaFin) >= 0) {
                JOptionPane.showMessageDialog(this,
                        "[Error]: La hora de inicio (" + horaInicio + ") debe ser anterior a la hora de fin (" + horaFin + ").",
                        "Horario inválido", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!GestorReservaciones.esFechaValida(fecha) || !GestorReservaciones.esHoraValida(horaInicio)
                    || !GestorReservaciones.esHoraValida(horaFin)) {
                JOptionPane.showMessageDialog(this,
                        "Formato inválido. Use fecha AAAA-MM-DD (ej. 2026-11-25) y horas HH:MM de 24 h (ej. 08:00).",
                        "Formato de fecha/hora", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int numRes = gestorReservaciones.getReservacionesOrdenadas().size() + 1;
            while (gestorReservaciones.buscarReservacionPorId(String.format("ED2-RES-%02d", numRes)) != null) {
                numRes++;
            }
            String idRes = String.format("ED2-RES-%02d", numRes);
            Reservacion nueva = new Reservacion(idRes, idEq, mat, fecha, horaInicio, horaFin);
            Equipo eqDeRes = equipos.get(idEq);
            if (eqDeRes != null) nueva.setLaboratorio(eqDeRes.getLaboratorio());

            // Aplica validación RN-D04 real (detecta empalme de rangos de horario)
            boolean registrada = gestorReservaciones.registrarReservacion(nueva);
            if (registrada) {
                refrescarTablaReservaciones();
                txtMatriculaRes.setText("");
                enviarReservacionRemota(nueva);
                JOptionPane.showMessageDialog(this, "✅ ¡Éxito! Reservación " + idRes + " guardada y agenda ordenada cronológicamente.");
            } else {
                JOptionPane.showMessageDialog(this,
                        "❌ Conflicto [RN-D04]: El equipo " + idEq + " ya tiene una reservación que se empalma\n"
                        + "con el horario " + horaInicio + " - " + horaFin + " el " + fecha + ".",
                        "Empalme RN-D04", JOptionPane.ERROR_MESSAGE);
            }
        });

        cardTabla.add(new JScrollPane(tabla), BorderLayout.CENTER);

        contenedor.add(cardForm, BorderLayout.NORTH);
        contenedor.add(cardTabla, BorderLayout.CENTER);
        return contenedor;
    }



    private void enviarReservacionRemota(Reservacion r) {
        // Campos EXACTOS del servicio: folio_reservacion, laboratorio, clave_equipo, fecha, hora_inicio, hora_fin, matricula
        JSONObject datos = ConectorServicios.reservacionAJson(r);

        ConectorServicios.publicarReservacion(datos).whenComplete((exito, error) ->
            SwingUtilities.invokeLater(() -> {
                if (Boolean.TRUE.equals(exito)) {
                    logOperacion(ConectorServicios.getUltimoMensaje());
                } else {
                    JOptionPane.showMessageDialog(this,
                            ConectorServicios.getUltimoMensaje() + "\nLa reservación se guardó localmente.",
                            "Servicio externo", JOptionPane.WARNING_MESSAGE);
                }
                actualizarEstadoPendientes();
            }));
    }

    private void refrescarTablaReservaciones() {
        modeloTablaRes.setRowCount(0);
        for (Reservacion r : gestorReservaciones.getReservacionesOrdenadas()) {
            Alumno al = diccionarioInscritos.get(r.getMatriculaAlumno());
            String nombre = al != null ? al.getNombre() : r.getMatriculaAlumno();
            modeloTablaRes.addRow(new Object[]{
                r.getIdReservacion(),
                r.getIdEquipo(),
                r.getMatriculaAlumno(),
                nombre,
                r.getFecha(),
                r.getHoraInicio(),
                r.getHoraFin()
            });
        }
    }

    // ==================== HELPERS Y CARGA DE DATOS ====================
    private void sincronizarVistas() {
        consultarEstadoEquipos(txtIdConsulta != null ? txtIdConsulta.getText().trim() : "");
        actualizarVistaArbol();
    }

    private void logOperacion(String texto) {
        areaBitacoraOp.append("--------------------------------------------------\n" + texto + "\n");
        areaBitacoraOp.setCaretPosition(areaBitacoraOp.getDocument().getLength());
    }

    private void refrescarCombosEquipos() {
        String actualOp = (String) comboEquiposOp.getSelectedItem();
        String actualRes = (String) comboEquiposRes.getSelectedItem();

        comboEquiposOp.removeAllItems();
        comboEquiposRes.removeAllItems();

        List<String> ids = new ArrayList<>(equipos.keySet());
        ids.sort(String::compareTo);

        for (String id : ids) {
            Equipo eq = equipos.get(id);
            String item = eq.getIdEquipo() + " - " + eq.getNombre() + " (" + eq.getLaboratorio() + ")";
            comboEquiposOp.addItem(item);
            comboEquiposRes.addItem(item);
        }

        if (actualOp != null) comboEquiposOp.setSelectedItem(actualOp);
        if (actualRes != null) comboEquiposRes.setSelectedItem(actualRes);
        if (comboEquiposOp.getItemCount() > 0 && txtIdEquipoOp.getText().trim().isEmpty()) {
            String primero = comboEquiposOp.getItemAt(0);
            txtIdEquipoOp.setText(primero.split(" - ")[0].trim());
        }
    }

    private static void procesarInscritos(JSONObject jsonRespuesta, Map<String, Alumno> map) {
        JSONArray datos = jsonRespuesta.getJSONArray("datos");
        for (int i = 0; i < datos.length(); i++) {
            JSONObject item = datos.getJSONObject(i);
            String mat = item.getString("matricula");
            map.put(mat, new Alumno(
                    mat,
                    item.optString("nombre"),
                    item.optString("grupo"),
                    item.has("practica_id") ? item.getString("practica_id") : item.optString("practicaId"),
                    item.optString("laboratorio"),
                    item.optString("fecha")
            ));
        }
    }

    private JPanel crearTarjeta(String titulo) {
        return crearTarjeta(titulo, null);
    }

    private JPanel crearTarjeta(String titulo, String descripcion) {
        JPanel card = new JPanel(new BorderLayout(8, 10));
        card.setBackground(COLOR_TARJETA);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(COLOR_BORDE, 1, true),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JPanel encabezado = new JPanel();
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.setOpaque(false);

        JLabel lblTitulo = new JLabel(titulo);
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitulo.setForeground(COLOR_PRIMARIO);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTitulo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDE),
                new EmptyBorder(0, 0, 8, 0)
        ));
        encabezado.add(lblTitulo);

        if (descripcion != null && !descripcion.isEmpty()) {
            JLabel lblDesc = new JLabel(descripcion);
            lblDesc.setFont(new Font("Arial", Font.PLAIN, 15));
            lblDesc.setForeground(new Color(100, 116, 139));
            lblDesc.setAlignmentX(Component.LEFT_ALIGNMENT);
            lblDesc.setBorder(new EmptyBorder(6, 0, 0, 0));
            encabezado.add(lblDesc);
        }

        card.add(encabezado, BorderLayout.NORTH);
        return card;
    }

    private JLabel crearEtiqueta(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("Arial", Font.BOLD, 16));
        lbl.setForeground(COLOR_TEXTO);
        return lbl;
    }

    // Campo con su etiqueta pequeña encima: más legible que etiqueta y campo en filas separadas
    private JPanel campoConEtiqueta(String texto, JComponent campo) {
        JPanel contenedor = new JPanel();
        contenedor.setLayout(new BoxLayout(contenedor, BoxLayout.Y_AXIS));
        contenedor.setOpaque(false);

        JLabel lbl = new JLabel(texto);
        lbl.setFont(new Font("Arial", Font.PLAIN, 15));
        lbl.setForeground(new Color(71, 85, 105));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        campo.setAlignmentX(Component.LEFT_ALIGNMENT);

        contenedor.add(lbl);
        contenedor.add(Box.createVerticalStrut(4));
        contenedor.add(campo);
        return contenedor;
    }

    private JTextField crearInput() {
        JTextField txt = new JTextField();
        txt.setFont(new Font("Arial", Font.PLAIN, 17));
        txt.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(COLOR_BORDE, 1, true),
                new EmptyBorder(5, 8, 5, 8)
        ));
        return txt;
    }

    private void estilizarCampo(JComboBox<String> combo) {
        combo.setFont(new Font("Arial", Font.PLAIN, 17));
        combo.setBackground(Color.WHITE);
    }

    private JButton crearBoton(String texto, Color fondo) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(fondo);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(oscurecer(fondo, 0.82f));
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(fondo);
            }
        });
        return btn;
    }

    private static Color oscurecer(Color c, float factor) {
        return new Color(
                Math.max(0, Math.min(255, (int) (c.getRed() * factor))),
                Math.max(0, Math.min(255, (int) (c.getGreen() * factor))),
                Math.max(0, Math.min(255, (int) (c.getBlue() * factor))));
    }


    // Menú lateral: cada botón muestra solo su sección en el área de contenido
    private JPanel crearMenuLateral() {
        JPanel lateral = new JPanel();
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setBackground(COLOR_PRIMARIO);
        lateral.setBorder(new EmptyBorder(20, 14, 20, 14));
        lateral.setPreferredSize(new Dimension(215, 0));

        JLabel lblMenu = new JLabel("SECCIONES");
        lblMenu.setFont(new Font("Arial", Font.BOLD, 15));
        lblMenu.setForeground(new Color(191, 219, 254));
        lblMenu.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblMenu.setBorder(new EmptyBorder(0, 6, 12, 0));
        lateral.add(lblMenu);

        String[][] opciones = {
            {"Consultar estado", "consulta"},
            {"Solicitar / Cola / Liberar", "operaciones"},
            {"Árbol de laboratorios", "arbol"},
            {"Reservaciones", "reservaciones"},
            {"Servicios externos", "servicios"}
        };

        for (String[] op : opciones) {
            JButton btn = crearBotonMenu(op[0]);
            botonesSeccion.put(op[1], btn);

            btn.addActionListener(e -> mostrarSeccion(op[1]));

            lateral.add(btn);
            lateral.add(Box.createVerticalStrut(8));
        }

        mostrarSeccion("consulta");

        return lateral;
    }

    // Cambia la sección visible y resalta el botón correspondiente del menú
    private void mostrarSeccion(String clave) {
        if (layoutCards == null || panelCards == null) return;
        layoutCards.show(panelCards, clave);
        for (Map.Entry<String, JButton> entrada : botonesSeccion.entrySet()) {
            entrada.getValue().setBackground(
                    entrada.getKey().equals(clave) ? COLOR_ACENTO : COLOR_PRIMARIO);
        }
    }

    private JButton crearBotonMenu(String texto) {
        JButton btn = new JButton(texto);
        btn.setBackground(COLOR_PRIMARIO);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(51, 78, 160), 1, true),
                new EmptyBorder(8, 14, 8, 14)));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ==================== SERVICIOS EXTERNOS ====================
    private void verificarServiciosExternos() {
        new Thread(() -> {
            try {
                ConectorServicios.consultarInscritosPracticas();
                ConectorServicios.consultarResultadosPracticas();
                ConectorServicios.consultarReportes();
                SwingUtilities.invokeLater(() -> {
                    if (lblEstadoServidor != null) {
                        lblEstadoServidor.setText("Servicios externos conectados");
                        lblEstadoServidor.setForeground(COLOR_EXITO);
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    if (lblEstadoServidor != null) {
                        lblEstadoServidor.setText("Servicios externos no disponibles; la aplicación continúa");
                        lblEstadoServidor.setForeground(COLOR_ALERTA);
                    }
                });
            }
        }, "verificador-servicios-externos").start();
    }

    // Muestra cuántas reservaciones siguen pendientes de enviar
    private void actualizarEstadoPendientes() {
        if (lblEstadoServidor != null && ConectorServicios.totalReservasPendientes() > 0) {
            lblEstadoServidor.setText("Reservaciones pendientes de enviar: " + ConectorServicios.totalReservasPendientes());
            lblEstadoServidor.setForeground(COLOR_ALERTA);
        }
    }

    private JPanel crearPanelEndpoints() {
        JPanel contenedor = new JPanel(new BorderLayout(14, 14));
        contenedor.setBackground(COLOR_FONDO);
        contenedor.setBorder(new EmptyBorder(12, 8, 8, 8));

        JPanel cardEstado = crearTarjeta("Servicios externos");
        JPanel filaEstado = new JPanel(new BorderLayout(12, 0));
        filaEstado.setOpaque(false);

        lblEstadoServidor = new JLabel("⏳ Verificando servicios...");
        lblEstadoServidor.setFont(new Font("Arial", Font.BOLD, 17));
        lblEstadoServidor.setForeground(COLOR_ALERTA);

        JButton btnVerificar = crearBoton("Verificar", COLOR_PRIMARIO);
        btnVerificar.addActionListener(e -> verificarServiciosExternos());

        // Envío desde la ventana: publica las reservaciones nuevas y reintenta las pendientes
        JButton btnEnviar = crearBoton("Enviar reservaciones / reintentar pendientes", COLOR_EXITO);
        btnEnviar.addActionListener(e -> new Thread(() -> {
            recargarDesdeServicio(); // primero trae los datos reales más recientes
            List<String> mensajes = ConectorServicios.sincronizarReservaciones(gestorReservaciones.getReservacionesOrdenadas());
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, String.join("\n", mensajes),
                        "Envío al servicio del profesor", JOptionPane.INFORMATION_MESSAGE);
                actualizarEstadoPendientes();
            });
        }, "envio-reservaciones").start());

        JPanel botonesEstado = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botonesEstado.setOpaque(false);
        botonesEstado.add(btnEnviar);
        botonesEstado.add(btnVerificar);

        filaEstado.add(lblEstadoServidor, BorderLayout.CENTER);
        filaEstado.add(botonesEstado, BorderLayout.EAST);
        cardEstado.add(filaEstado, BorderLayout.CENTER);

        JPanel cardRutas = crearTarjeta("Rutas disponibles en la API remota");
        JPanel listaRutas = new JPanel();
        listaRutas.setLayout(new BoxLayout(listaRutas, BoxLayout.Y_AXIS));
        listaRutas.setOpaque(false);

        String[][] rutas = {
            {"Inscritos a prácticas",   ConectorServicios.URL_INSCRITOS},
            {"Resultados de prácticas", ConectorServicios.URL_RESULTADOS},
            {"Reportes de accidentes",  ConectorServicios.URL_REPORTES},
            {"Reservaciones",           ConectorServicios.URL_RESERVACIONES},
        };

        for (String[] ruta : rutas) {
            String etiqueta = ruta[0];
            String url = ruta[1];

            JPanel fila = new JPanel(new BorderLayout(10, 0));
            fila.setOpaque(false);
            fila.setBorder(new EmptyBorder(4, 0, 4, 0));
            fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            JLabel lblEtiqueta = new JLabel("• " + etiqueta + ":");
            lblEtiqueta.setFont(new Font("Arial", Font.BOLD, 16));
            lblEtiqueta.setForeground(COLOR_TEXTO);
            lblEtiqueta.setPreferredSize(new Dimension(220, 24));

            JLabel lblUrl = new JLabel(url);
            lblUrl.setFont(new Font("Arial", Font.PLAIN, 16));
            lblUrl.setForeground(COLOR_ACENTO);

            JButton btnAbrir = crearBoton("Abrir", COLOR_PRIMARIO);
            btnAbrir.setPreferredSize(new Dimension(80, 28));
            btnAbrir.addActionListener(e -> {
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().browse(new URI(url));
                    } else {
                        JOptionPane.showMessageDialog(this,
                            "Copia y pega en tu navegador:\n" + url,
                            "Abrir URL", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "No se pudo abrir: " + ex.getMessage());
                }
            });

            fila.add(lblEtiqueta, BorderLayout.WEST);
            fila.add(lblUrl, BorderLayout.CENTER);
            fila.add(btnAbrir, BorderLayout.EAST);
            listaRutas.add(fila);
        }

        cardRutas.add(new JScrollPane(listaRutas), BorderLayout.CENTER);

        JPanel cardNota = crearTarjeta("Formato de respuesta JSON");
        JTextArea areaNota = new JTextArea(
            "Listado:  { \"recurso\": \"...\", \"generado\": \"...\", \"total\": ..., \"datos\": [...] }\n"
          + "Por ID:   { \"recurso\": \"...\", \"generado\": \"...\", \"datos\": { ... } }   → código 200\n"
          + "No existe:{ \"error\": \"El registro no existe.\", \"codigo\": 404 }             → código 404"
        );
        areaNota.setEditable(false);
        areaNota.setFont(new Font("Arial", Font.PLAIN, 16));
        areaNota.setBackground(new Color(248, 250, 252));
        areaNota.setBorder(new EmptyBorder(8, 10, 8, 10));
        cardNota.add(areaNota, BorderLayout.CENTER);

        contenedor.add(cardEstado, BorderLayout.NORTH);
        contenedor.add(cardRutas, BorderLayout.CENTER);
        contenedor.add(cardNota, BorderLayout.SOUTH);
        return contenedor;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new InterfazEquipo2().setVisible(true));
    }
}
