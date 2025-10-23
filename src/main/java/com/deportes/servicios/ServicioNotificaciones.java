package com.deportes.servicios;

import com.deportes.config.RabbitMQConfig;
import com.rabbitmq.client.*;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.Date;

public class ServicioNotificaciones extends JFrame {
    private JTextArea logArea;
    private JTextArea notificacionesArea;
    private Connection connection;
    private Channel channel;
    private int notificacionesEnviadas = 0;
    private JLabel contadorLabel;

    public ServicioNotificaciones() {
        setTitle("📧 Servicio de Notificaciones - Consumer");
        setSize(700, 600);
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
        statusPanel.setBackground(new Color(76, 175, 80));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel statusLeft = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusLeft.setBackground(new Color(76, 175, 80));
        JLabel statusLabel = new JLabel("🟢 Sistema Activo - Monitoreando Reservas");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.WHITE);
        statusLeft.add(statusLabel);

        JPanel statusRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        statusRight.setBackground(new Color(76, 175, 80));
        contadorLabel = new JLabel("📧 Notificaciones: 0");
        contadorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        contadorLabel.setForeground(Color.WHITE);
        statusRight.add(contadorLabel);

        statusPanel.add(statusLeft, BorderLayout.WEST);
        statusPanel.add(statusRight, BorderLayout.EAST);
        mainPanel.add(statusPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);

        notificacionesArea = new JTextArea(12, 50);
        notificacionesArea.setEditable(false);
        notificacionesArea.setFont(new Font("Arial", Font.PLAIN, 12));
        notificacionesArea.setBackground(new Color(232, 245, 233));
        notificacionesArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane notifScrollPane = new JScrollPane(notificacionesArea);
        TitledBorder notifBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(76, 175, 80), 2),
                "📬 Notificaciones Enviadas a Clientes"
        );
        notifBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        notifBorder.setTitleColor(new Color(76, 175, 80));
        notifScrollPane.setBorder(notifBorder);
        splitPane.setTopComponent(notifScrollPane);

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

        splitPane.setDividerLocation(300);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private void inicializarRabbitMQ() {
        try {
            connection = RabbitMQConfig.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(RabbitMQConfig.RESERVA_EXCHANGE, "fanout", true);
            channel.queueDeclare(RabbitMQConfig.NOTIFICACIONES_QUEUE, true, false, false, null);
            channel.queueBind(RabbitMQConfig.NOTIFICACIONES_QUEUE, RabbitMQConfig.RESERVA_EXCHANGE, "");

            log("✅ Conexión establecida con RabbitMQ");
            log("📡 Suscrito al exchange: " + RabbitMQConfig.RESERVA_EXCHANGE + " (FANOUT)");
            log("📥 Queue: " + RabbitMQConfig.NOTIFICACIONES_QUEUE);
            log("🎯 Esperando mensajes de reservas...\n");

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

            channel.basicConsume(RabbitMQConfig.NOTIFICACIONES_QUEUE, true, deliverCallback, consumerTag -> {});

        } catch (Exception e) {
            log("❌ Error iniciando consumer: " + e.getMessage());
        }
    }

    private void procesarReserva(String mensajeJSON) {
        try {
            log("\n📩 CONSUMER: Mensaje recibido del exchange FANOUT");
            log("📨 Payload: " + mensajeJSON);

            Thread.sleep(500);

            String id = extraerValor(mensajeJSON, "id");
            String deporte = extraerValor(mensajeJSON, "deporte");
            String fecha = extraerValor(mensajeJSON, "fecha");
            String entrenador = extraerValor(mensajeJSON, "entrenador");

            enviarNotificacion(id, deporte, fecha, entrenador);

            log("✅ Notificación procesada exitosamente");
            notificacionesEnviadas++;
            actualizarContador();

        } catch (Exception e) {
            log("❌ Error procesando reserva: " + e.getMessage());
        }
    }

    private void enviarNotificacion(String id, String deporte, String fecha, String entrenador) {
        String notificacion = String.format(
                "═══════════════════════════════════════\n" +
                        "📧 NUEVA RESERVA CONFIRMADA\n" +
                        "─────────────────────────────────────\n" +
                        "ID: %s\n" +
                        "Deporte: %s\n" +
                        "Fecha: %s\n" +
                        "Entrenador: %s\n" +
                        "Hora: %s\n" +
                        "─────────────────────────────────────\n" +
                        "✉️  Email enviado al cliente\n" +
                        "📱 SMS enviado al cliente\n" +
                        "═══════════════════════════════════════\n\n",
                id, deporte, fecha, entrenador, new Date()
        );

        SwingUtilities.invokeLater(() -> {
            notificacionesArea.append(notificacion);
            notificacionesArea.setCaretPosition(notificacionesArea.getDocument().getLength());
        });

        log("📧 Notificación enviada por email y SMS");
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
            contadorLabel.setText("📧 Notificaciones: " + notificacionesEnviadas);
        });
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(mensaje + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        System.out.println("[NOTIFICACIONES] " + mensaje);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ServicioNotificaciones::new);
    }
}