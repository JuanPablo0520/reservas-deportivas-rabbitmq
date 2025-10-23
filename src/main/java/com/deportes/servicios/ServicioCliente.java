package com.deportes.servicios;

import com.deportes.config.RabbitMQConfig;
import com.deportes.model.Reserva;
import com.rabbitmq.client.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.*;

public class ServicioCliente extends JFrame {
    private JComboBox<String> deporteCombo;
    private JTextField fechaField;
    private JComboBox<String> entrenadorCombo;
    private JSpinner horasSpinner;
    private JTextArea logArea;
    private JTextArea facturasArea;
    private JLabel montoLabel;
    private JLabel statusLabel;

    private Connection connection;
    private Channel channel;
    private Map<String, Reserva> reservasPendientes = new HashMap<>();

    public ServicioCliente() {
        setTitle("🏃 Sistema de Reservas Deportivas - Cliente");
        setSize(900, 800);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        inicializarRabbitMQ();
        crearInterfaz();

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void inicializarRabbitMQ() {
        try {
            connection = RabbitMQConfig.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(RabbitMQConfig.RESERVA_EXCHANGE, "fanout", true);
            channel.exchangeDeclare(RabbitMQConfig.PAGO_EXCHANGE, "direct", true);
            channel.exchangeDeclare(RabbitMQConfig.EVENTOS_EXCHANGE, "topic", true);

            channel.queueDeclare(RabbitMQConfig.CONFIRMACION_CLIENTE_QUEUE, true, false, false, null);
            channel.queueBind(RabbitMQConfig.CONFIRMACION_CLIENTE_QUEUE,
                    RabbitMQConfig.PAGO_EXCHANGE,
                    RabbitMQConfig.CONFIRMACION_ROUTING_KEY);

            actualizarStatus("🟢 Conectado a RabbitMQ", Color.GREEN);
            log("✅ Conexión establecida con RabbitMQ");
            log("📡 Exchange FANOUT: " + RabbitMQConfig.RESERVA_EXCHANGE);
            log("📡 Exchange DIRECT: " + RabbitMQConfig.PAGO_EXCHANGE);
            log("📡 Exchange TOPIC: " + RabbitMQConfig.EVENTOS_EXCHANGE);

            iniciarConsumidorFacturas();

        } catch (Exception e) {
            actualizarStatus("🔴 Error de conexión", Color.RED);
            log("❌ Error conectando a RabbitMQ: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "No se pudo conectar a RabbitMQ.\nAsegúrate de que esté corriendo en localhost:5672",
                    "Error de Conexión", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    private void crearInterfaz() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(new Color(245, 245, 250));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(63, 81, 181));
        headerPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel titleLabel = new JLabel("🏃 Sistema de Reservas Deportivas");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);

        statusLabel = new JLabel("🔴 Desconectado");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setForeground(Color.WHITE);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(statusLabel, BorderLayout.EAST);
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setDividerLocation(450);

        JPanel leftPanel = new JPanel(new BorderLayout(10, 10));
        leftPanel.setBackground(new Color(245, 245, 250));

        JPanel formPanel = crearPanelFormulario();
        leftPanel.add(formPanel, BorderLayout.NORTH);

        JPanel buttonsPanel = crearPanelBotones();
        leftPanel.add(buttonsPanel, BorderLayout.CENTER);

        JPanel rightPanel = new JPanel(new BorderLayout(10, 10));
        rightPanel.setBackground(new Color(245, 245, 250));

        facturasArea = new JTextArea(10, 30);
        facturasArea.setEditable(false);
        facturasArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        facturasArea.setBackground(new Color(255, 255, 240));
        facturasArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane facturasScroll = new JScrollPane(facturasArea);
        TitledBorder facturasBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(76, 175, 80), 2),
                "📄 Mis Facturas"
        );
        facturasBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        facturasBorder.setTitleColor(new Color(76, 175, 80));
        facturasScroll.setBorder(facturasBorder);

        logArea = new JTextArea(15, 30);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        logArea.setBackground(new Color(250, 250, 250));
        logArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane logScroll = new JScrollPane(logArea);
        TitledBorder logBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(158, 158, 158), 1),
                "📋 Registro de Actividad"
        );
        logBorder.setTitleFont(new Font("Arial", Font.BOLD, 12));
        logScroll.setBorder(logBorder);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, facturasScroll, logScroll);
        rightSplit.setDividerLocation(250);
        rightPanel.add(rightSplit, BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JPanel crearPanelFormulario() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        TitledBorder border = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(63, 81, 181), 2),
                "📅 Nueva Reserva"
        );
        border.setTitleFont(new Font("Arial", Font.BOLD, 16));
        border.setTitleColor(new Color(63, 81, 181));
        formPanel.setBorder(BorderFactory.createCompoundBorder(border, new EmptyBorder(15, 15, 15, 15)));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        JLabel deporteLabel = new JLabel("⚽ Deporte:");
        deporteLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(deporteLabel, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        deporteCombo = new JComboBox<>(new String[]{"Fútbol", "Tenis", "Natación", "Basketball"});
        deporteCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        deporteCombo.addActionListener(e -> calcularMonto());
        formPanel.add(deporteCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel fechaLabel = new JLabel("📅 Fecha:");
        fechaLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(fechaLabel, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        fechaField = new JTextField(new SimpleDateFormat("dd/MM/yyyy").format(new Date()));
        fechaField.setFont(new Font("Arial", Font.PLAIN, 13));
        formPanel.add(fechaField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        JLabel entrenadorLabel = new JLabel("👨‍🏫 Entrenador:");
        entrenadorLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(entrenadorLabel, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        entrenadorCombo = new JComboBox<>(new String[]{
                "Carlos Pérez", "María García", "Juan Rodríguez", "Ana Martínez", "Luis Fernández"
        });
        entrenadorCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        formPanel.add(entrenadorCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        JLabel horasLabel = new JLabel("⏰ Horas:");
        horasLabel.setFont(new Font("Arial", Font.BOLD, 13));
        formPanel.add(horasLabel, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        horasSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
        horasSpinner.setFont(new Font("Arial", Font.PLAIN, 13));
        horasSpinner.addChangeListener(e -> calcularMonto());
        formPanel.add(horasSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        JPanel montoPanel = new JPanel(new BorderLayout());
        montoPanel.setBackground(new Color(232, 245, 233));
        montoPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(76, 175, 80), 2),
                new EmptyBorder(10, 15, 10, 15)
        ));

        JLabel montoTitleLabel = new JLabel("💰 MONTO TOTAL:");
        montoTitleLabel.setFont(new Font("Arial", Font.BOLD, 14));

        montoLabel = new JLabel("$50.00");
        montoLabel.setFont(new Font("Arial", Font.BOLD, 28));
        montoLabel.setForeground(new Color(76, 175, 80));

        montoPanel.add(montoTitleLabel, BorderLayout.NORTH);
        montoPanel.add(montoLabel, BorderLayout.CENTER);
        formPanel.add(montoPanel, gbc);

        return formPanel;
    }

    private JPanel crearPanelBotones() {
        JPanel buttonsPanel = new JPanel(new GridBagLayout());
        buttonsPanel.setBackground(new Color(245, 245, 250));
        buttonsPanel.setBorder(new EmptyBorder(20, 15, 15, 15));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        gbc.gridx = 0; gbc.gridy = 0;
        JButton reservarBtn = crearBoton("📅 Crear Reserva", new Color(33, 150, 243), new Color(25, 118, 210));
        reservarBtn.addActionListener(e -> crearReserva());
        buttonsPanel.add(reservarBtn, gbc);

        gbc.gridy = 1;
        JButton pagarBtn = crearBoton("💳 Pagar Reserva Pendiente", new Color(76, 175, 80), new Color(56, 142, 60));
        pagarBtn.addActionListener(e -> pagarDirecto());
        buttonsPanel.add(pagarBtn, gbc);

        gbc.gridy = 2;
        JButton verReservasBtn = crearBoton("📋 Ver Reservas Pendientes", new Color(255, 152, 0), new Color(245, 124, 0));
        verReservasBtn.setPreferredSize(new Dimension(200, 45));
        verReservasBtn.addActionListener(e -> mostrarReservasPendientes());
        buttonsPanel.add(verReservasBtn, gbc);

        return buttonsPanel;
    }

    private JButton crearBoton(String texto, Color colorNormal, Color colorHover) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Arial", Font.BOLD, 15));
        btn.setPreferredSize(new Dimension(200, 50));
        btn.setBackground(colorNormal);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent evt) {
                btn.setBackground(colorHover);
            }
            public void mouseExited(MouseEvent evt) {
                btn.setBackground(colorNormal);
            }
        });
        return btn;
    }

    private void calcularMonto() {
        String deporte = (String) deporteCombo.getSelectedItem();
        int horas = (int) horasSpinner.getValue();
        Reserva temp = new Reserva(deporte, "", "", horas);
        montoLabel.setText(String.format("$%.2f", temp.getMonto()));
    }

    private boolean validarFormulario() {
        if (fechaField.getText().trim().isEmpty()) {
            mostrarError("Por favor ingrese una fecha válida");
            fechaField.requestFocus();
            return false;
        }

        if (!fechaField.getText().matches("\\d{2}/\\d{2}/\\d{4}")) {
            mostrarError("Formato de fecha inválido. Use dd/MM/yyyy");
            fechaField.requestFocus();
            return false;
        }

        return true;
    }

    private void crearReserva() {
        if (!validarFormulario()) return;

        try {
            Reserva reserva = new Reserva(
                    (String) deporteCombo.getSelectedItem(),
                    fechaField.getText(),
                    (String) entrenadorCombo.getSelectedItem(),
                    (int) horasSpinner.getValue()
            );

            reservasPendientes.put(reserva.getId(), reserva);

            String mensaje = reserva.toJSON();
            channel.basicPublish(RabbitMQConfig.RESERVA_EXCHANGE, "", null, mensaje.getBytes());

            log("\n🚀 PRODUCER: Reserva creada y enviada");
            log("📤 Exchange: " + RabbitMQConfig.RESERVA_EXCHANGE + " (FANOUT)");
            log("📋 " + reserva.toString());

            String routingKeyTopic = RabbitMQConfig.generarRoutingKeyTopic(reserva.getDeporte(), "reserva");
            channel.basicPublish(RabbitMQConfig.EVENTOS_EXCHANGE, routingKeyTopic, null, mensaje.getBytes());
            log("📊 Exchange TOPIC: " + routingKeyTopic);

            int opcion = JOptionPane.showConfirmDialog(
                    this,
                    String.format("Reserva creada exitosamente.\n\nID: %s\nDeporte: %s\nMonto: $%.2f\n\n¿Desea proceder con el pago ahora?",
                            reserva.getId(), reserva.getDeporte(), reserva.getMonto()),
                    "✅ Reserva Creada",
                    JOptionPane.YES_NO_OPTION
            );

            if (opcion == JOptionPane.YES_OPTION) {
                realizarPago(reserva);
            }

        } catch (Exception e) {
            log("❌ Error creando reserva: " + e.getMessage());
            mostrarError("Error al crear la reserva: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void pagarDirecto() {
        if (reservasPendientes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay reservas pendientes de pago",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String[] opciones = reservasPendientes.values().stream()
                .filter(r -> !r.isPagado())
                .map(r -> String.format("%s - %s - $%.2f", r.getId(), r.getDeporte(), r.getMonto()))
                .toArray(String[]::new);

        if (opciones.length == 0) {
            JOptionPane.showMessageDialog(this, "Todas las reservas han sido pagadas",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String seleccion = (String) JOptionPane.showInputDialog(this, "Seleccione la reserva a pagar:",
                "Pagar Reserva", JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

        if (seleccion != null) {
            String id = seleccion.split(" - ")[0];
            Reserva reserva = reservasPendientes.get(id);
            realizarPago(reserva);
        }
    }

    private void realizarPago(Reserva reserva) {
        try {
            reserva.setPagado(true);

            String mensajePago = String.format(
                    "{\"reservaId\":\"%s\",\"monto\":%.2f,\"deporte\":\"%s\"," +
                            "\"fecha\":\"%s\",\"entrenador\":\"%s\",\"horas\":%d," +
                            "\"metodoPago\":\"Tarjeta de Crédito\",\"timestamp\":\"%s\"}",
                    reserva.getId(), reserva.getMonto(), reserva.getDeporte(),
                    reserva.getFecha(), reserva.getEntrenador(), reserva.getHoras(),
                    new Date()
            );

            channel.basicPublish(RabbitMQConfig.PAGO_EXCHANGE, RabbitMQConfig.PAGO_ROUTING_KEY,
                    null, mensajePago.getBytes());

            log("\n💰 PRODUCER: Pago iniciado");
            log("📤 Exchange: " + RabbitMQConfig.PAGO_EXCHANGE + " (DIRECT)");
            log("🔑 Routing Key: " + RabbitMQConfig.PAGO_ROUTING_KEY);
            log("💳 Monto: $" + reserva.getMonto());
            log("⏳ Esperando confirmación de facturación...");

            String routingKeyTopic = RabbitMQConfig.generarRoutingKeyTopic(reserva.getDeporte(), "pago");
            channel.basicPublish(RabbitMQConfig.EVENTOS_EXCHANGE, routingKeyTopic, null, mensajePago.getBytes());

        } catch (Exception e) {
            log("❌ Error procesando pago: " + e.getMessage());
            mostrarError("Error al procesar el pago: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void iniciarConsumidorFacturas() {
        try {
            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String mensaje = new String(delivery.getBody(), "UTF-8");
                procesarFactura(mensaje);
            };

            channel.basicConsume(RabbitMQConfig.CONFIRMACION_CLIENTE_QUEUE, true, deliverCallback, consumerTag -> {});
            log("✅ Consumer iniciado para recibir facturas");

        } catch (Exception e) {
            log("❌ Error iniciando consumer de facturas: " + e.getMessage());
        }
    }

    private void procesarFactura(String mensajeJSON) {
        try {
            log("\n📥 CONSUMER: Factura recibida del servicio de facturación");
            log("📨 Confirmación de pago procesada");

            String numeroFactura = extraerValor(mensajeJSON, "numeroFactura");
            String reservaId = extraerValor(mensajeJSON, "reservaId");
            String monto = extraerValor(mensajeJSON, "monto");
            String estado = extraerValor(mensajeJSON, "estado");

            SwingUtilities.invokeLater(() -> {
                String factura = String.format(
                        "╔════════════════════════════════════════╗\n" +
                                "║     FACTURA DE PAGO RECIBIDA          ║\n" +
                                "╠════════════════════════════════════════╣\n" +
                                "║ Factura Nº: %-26s ║\n" +
                                "║ Reserva ID: %-26s ║\n" +
                                "║ Monto: $%-30s ║\n" +
                                "║ Estado: %-30s ║\n" +
                                "║ Fecha: %-31s ║\n" +
                                "╚════════════════════════════════════════╝\n\n",
                        numeroFactura, reservaId, monto, estado,
                        new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date())
                );

                facturasArea.append(factura);
                facturasArea.setCaretPosition(facturasArea.getDocument().getLength());

                JOptionPane.showMessageDialog(this,
                        "✅ Pago procesado exitosamente\n\n" +
                                "Factura Nº: " + numeroFactura + "\n" +
                                "Reserva: " + reservaId + "\n" +
                                "Monto: $" + monto,
                        "Confirmación de Pago", JOptionPane.INFORMATION_MESSAGE);
            });

            log("✅ Factura procesada y mostrada al cliente");

        } catch (Exception e) {
            log("❌ Error procesando factura: " + e.getMessage());
        }
    }

    private void mostrarReservasPendientes() {
        if (reservasPendientes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No hay reservas registradas",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════\n");
        sb.append("        RESERVAS REGISTRADAS          \n");
        sb.append("═══════════════════════════════════════\n\n");

        for (Reserva r : reservasPendientes.values()) {
            sb.append(String.format(
                    "ID: %s\nDeporte: %s\nFecha: %s\nMonto: $%.2f\nEstado: %s\n\n",
                    r.getId(), r.getDeporte(), r.getFecha(), r.getMonto(),
                    r.isPagado() ? "✅ PAGADO" : "⏰ PENDIENTE"
            ));
        }

        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(400, 300));

        JOptionPane.showMessageDialog(this, scrollPane, "Mis Reservas", JOptionPane.INFORMATION_MESSAGE);
    }

    private String extraerValor(String json, String campo) {
        try {
            int inicio = json.indexOf("\"" + campo + "\":\"") + campo.length() + 4;
            if (inicio < campo.length() + 4) {
                inicio = json.indexOf("\"" + campo + "\":") + campo.length() + 3;
                int fin = json.indexOf(",", inicio);
                if (fin == -1) fin = json.indexOf("}", inicio);
                if (inicio > campo.length() + 2) {
                    return json.substring(inicio, fin).trim();
                }
                return null;
            }
            int fin = json.indexOf("\"", inicio);
            return json.substring(inicio, fin);
        } catch (Exception e) {
            return "";
        }
    }

    private void actualizarStatus(String texto, Color color) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText(texto);
            statusLabel.setForeground(color);
        });
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
            logArea.append("[" + timestamp + "] " + mensaje + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        System.out.println("[CLIENTE] " + mensaje);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error de Validación", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ServicioCliente::new);
    }
}