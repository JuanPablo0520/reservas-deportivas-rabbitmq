package com.deportes.servicios;

import com.deportes.config.RabbitMQConfig;
import com.rabbitmq.client.*;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ServicioEntrenador extends JFrame {
    private JTextArea logArea;
    private DefaultTableModel tableModel;
    private JTable reservasTable;
    private Connection connection;
    private Channel channel;
    private JLabel contadorLabel;
    private int reservasRecibidas = 0;

    public ServicioEntrenador() {
        setTitle("👨‍🏫 Servicio de Entrenadores - Consumer");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        crearInterfaz();
        inicializarRabbitMQ();

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void crearInterfaz() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.setBackground(new Color(245, 245, 250));

        JPanel statusPanel = new JPanel(new BorderLayout(10, 10));
        statusPanel.setBackground(new Color(33, 150, 243));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel statusLeft = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusLeft.setBackground(new Color(33, 150, 243));
        JLabel statusLabel = new JLabel("🟢 Sistema Activo - Gestionando Agenda");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.WHITE);
        statusLeft.add(statusLabel);

        JPanel statusRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        statusRight.setBackground(new Color(33, 150, 243));
        contadorLabel = new JLabel("📅 Reservas Asignadas: 0");
        contadorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        contadorLabel.setForeground(Color.WHITE);
        statusRight.add(contadorLabel);

        statusPanel.add(statusLeft, BorderLayout.WEST);
        statusPanel.add(statusRight, BorderLayout.EAST);
        mainPanel.add(statusPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);

        String[] columnas = {"ID", "Deporte", "Fecha", "Entrenador", "Horas", "Estado"};
        tableModel = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        reservasTable = new JTable(tableModel);
        reservasTable.setFont(new Font("Arial", Font.PLAIN, 12));
        reservasTable.setRowHeight(28);
        reservasTable.setGridColor(new Color(224, 224, 224));
        reservasTable.setSelectionBackground(new Color(187, 222, 251));
        reservasTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        reservasTable.getTableHeader().setBackground(new Color(33, 150, 243));
        reservasTable.getTableHeader().setForeground(Color.WHITE);

        JScrollPane tableScrollPane = new JScrollPane(reservasTable);
        TitledBorder tableBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(33, 150, 243), 2),
                "📅 Agenda de Entrenadores"
        );
        tableBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        tableBorder.setTitleColor(new Color(33, 150, 243));
        tableScrollPane.setBorder(tableBorder);
        splitPane.setTopComponent(tableScrollPane);

        logArea = new JTextArea(12, 50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logArea.setBackground(new Color(250, 250, 250));
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane logScrollPane = new JScrollPane(logArea);
        TitledBorder logBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(158, 158, 158), 1),
                "📋 Registro de Eventos"
        );
        logBorder.setTitleFont(new Font("Arial", Font.BOLD, 12));
        logScrollPane.setBorder(logBorder);
        splitPane.setBottomComponent(logScrollPane);

        splitPane.setDividerLocation(320);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private void inicializarRabbitMQ() {
        try {
            connection = RabbitMQConfig.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(RabbitMQConfig.RESERVA_EXCHANGE, "fanout", true);
            channel.queueDeclare(RabbitMQConfig.ENTRENADOR_QUEUE, true, false, false, null);
            channel.queueBind(RabbitMQConfig.ENTRENADOR_QUEUE, RabbitMQConfig.RESERVA_EXCHANGE, "");

            log("✅ Conexión establecida con RabbitMQ");
            log("📡 Suscrito al exchange: " + RabbitMQConfig.RESERVA_EXCHANGE + " (FANOUT)");
            log("📥 Queue: " + RabbitMQConfig.ENTRENADOR_QUEUE);
            log("🎯 Esperando asignaciones de reservas...\n");

            iniciarConsumer();

        } catch (Exception e) {
            log("❌ Error conectando a RabbitMQ: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void iniciarConsumer() {
        try {
            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String mensaje = new String(delivery.getBody(), "UTF-8");
                procesarReserva(mensaje);
            };

            channel.basicConsume(RabbitMQConfig.ENTRENADOR_QUEUE, true, deliverCallback, consumerTag -> {});

        } catch (Exception e) {
            log("❌ Error iniciando consumer: " + e.getMessage());
        }
    }

    private void procesarReserva(String mensajeJSON) {
        try {
            log("\n📩 CONSUMER: Mensaje recibido del exchange FANOUT");
            log("📨 Payload: " + mensajeJSON);

            Thread.sleep(300);

            String id = extraerValor(mensajeJSON, "id");
            String deporte = extraerValor(mensajeJSON, "deporte");
            String fecha = extraerValor(mensajeJSON, "fecha");
            String entrenador = extraerValor(mensajeJSON, "entrenador");
            String horas = extraerValor(mensajeJSON, "horas");

            agregarReservaATabla(id, deporte, fecha, entrenador, horas);

            log("✅ Reserva asignada al entrenador: " + entrenador);
            log("📋 Agenda actualizada");

            reservasRecibidas++;
            actualizarContador();

        } catch (Exception e) {
            log("❌ Error procesando reserva: " + e.getMessage());
        }
    }

    private void agregarReservaATabla(String id, String deporte, String fecha, String entrenador, String horas) {
        SwingUtilities.invokeLater(() -> {
            Object[] fila = {id, deporte, fecha, entrenador, horas + " hrs", "✅ Asignado"};
            tableModel.addRow(fila);
        });

        log("👨‍🏫 Notificación enviada al entrenador: " + entrenador);
    }

    private String extraerValor(String json, String campo) {
        int inicio = json.indexOf("\"" + campo + "\":\"") + campo.length() + 4;
        if (inicio < campo.length() + 4) {
            inicio = json.indexOf("\"" + campo + "\":") + campo.length() + 3;
            int fin = json.indexOf(",", inicio);
            if (fin == -1) fin = json.indexOf("}", inicio);
            return json.substring(inicio, fin).trim();
        }
        int fin = json.indexOf("\"", inicio);
        return json.substring(inicio, fin);
    }

    private void actualizarContador() {
        SwingUtilities.invokeLater(() -> {
            contadorLabel.setText("📅 Reservas Asignadas: " + reservasRecibidas);
        });
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(mensaje + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        System.out.println("[ENTRENADOR] " + mensaje);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ServicioEntrenador::new);
    }
}