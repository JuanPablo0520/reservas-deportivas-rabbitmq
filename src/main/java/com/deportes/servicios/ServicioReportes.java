package com.deportes.servicios;

import com.deportes.config.RabbitMQConfig;
import com.rabbitmq.client.*;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ServicioReportes extends JFrame {
    private JTextArea logArea;
    private DefaultTableModel tableModel;
    private JTable eventosTable;
    private Connection connection;
    private Channel channel;
    private JLabel contadorLabel;
    private JLabel futbolLabel;
    private JLabel tenisLabel;
    private JLabel natacionLabel;
    private JLabel basketballLabel;
    private int eventosRecibidos = 0;
    private Map<String, Integer> eventosPorDeporte = new HashMap<>();

    public ServicioReportes() {
        setTitle("📊 Servicio de Reportes - Consumer TOPIC");
        setSize(900, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        inicializarContadores();
        crearInterfaz();
        inicializarRabbitMQ();

        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void inicializarContadores() {
        eventosPorDeporte.put("fútbol", 0);
        eventosPorDeporte.put("tenis", 0);
        eventosPorDeporte.put("natación", 0);
        eventosPorDeporte.put("basketball", 0);
    }

    private void crearInterfaz() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.setBackground(new Color(245, 245, 250));

        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.setBackground(new Color(156, 39, 176));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel topStatus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topStatus.setBackground(new Color(156, 39, 176));
        JLabel statusLabel = new JLabel("🟢 Sistema Activo - Analizando Eventos (TOPIC)");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.WHITE);
        topStatus.add(statusLabel);

        JPanel rightStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightStatus.setBackground(new Color(156, 39, 176));
        contadorLabel = new JLabel("📊 Total Eventos: 0");
        contadorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        contadorLabel.setForeground(Color.WHITE);
        rightStatus.add(contadorLabel);

        statusPanel.add(topStatus, BorderLayout.WEST);
        statusPanel.add(rightStatus, BorderLayout.EAST);

        JPanel statsPanel = new JPanel(new GridLayout(2, 2, 15, 15));
        statsPanel.setBackground(new Color(156, 39, 176));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        futbolLabel = crearLabelDeporte("⚽ Fútbol: 0 eventos", new Color(76, 175, 80));
        tenisLabel = crearLabelDeporte("🎾 Tenis: 0 eventos", new Color(33, 150, 243));
        natacionLabel = crearLabelDeporte("🏊 Natación: 0 eventos", new Color(0, 188, 212));
        basketballLabel = crearLabelDeporte("🏀 Basketball: 0 eventos", new Color(255, 87, 34));

        statsPanel.add(futbolLabel);
        statsPanel.add(tenisLabel);
        statsPanel.add(natacionLabel);
        statsPanel.add(basketballLabel);

        JPanel statusWrapper = new JPanel(new BorderLayout());
        statusWrapper.add(statusPanel, BorderLayout.NORTH);
        statusWrapper.add(statsPanel, BorderLayout.CENTER);
        mainPanel.add(statusWrapper, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);

        String[] columnas = {"Timestamp", "Routing Key", "Deporte", "Tipo Evento", "Detalles"};
        tableModel = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        eventosTable = new JTable(tableModel);
        eventosTable.setFont(new Font("Arial", Font.PLAIN, 11));
        eventosTable.setRowHeight(28);
        eventosTable.setGridColor(new Color(224, 224, 224));
        eventosTable.setSelectionBackground(new Color(225, 190, 231));
        eventosTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
        eventosTable.getTableHeader().setBackground(new Color(156, 39, 176));
        eventosTable.getTableHeader().setForeground(Color.WHITE);

        eventosTable.getColumnModel().getColumn(0).setPreferredWidth(100);
        eventosTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        eventosTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        eventosTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        eventosTable.getColumnModel().getColumn(4).setPreferredWidth(220);

        JScrollPane tableScrollPane = new JScrollPane(eventosTable);
        TitledBorder tableBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(156, 39, 176), 2),
                "📈 Eventos en Tiempo Real (Pattern Matching)"
        );
        tableBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        tableBorder.setTitleColor(new Color(156, 39, 176));
        tableScrollPane.setBorder(tableBorder);
        splitPane.setTopComponent(tableScrollPane);

        logArea = new JTextArea(15, 50);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        logArea.setBackground(new Color(250, 250, 250));
        logArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane logScrollPane = new JScrollPane(logArea);
        TitledBorder logBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(158, 158, 158), 1),
                "📋 Registro Técnico"
        );
        logBorder.setTitleFont(new Font("Arial", Font.BOLD, 12));
        logScrollPane.setBorder(logBorder);
        splitPane.setBottomComponent(logScrollPane);

        splitPane.setDividerLocation(350);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JLabel crearLabelDeporte(String texto, Color color) {
        JLabel label = new JLabel(texto, SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 14));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
        ));
        label.setBackground(Color.WHITE);
        label.setForeground(color);
        label.setOpaque(true);
        return label;
    }

    private void inicializarRabbitMQ() {
        try {
            connection = RabbitMQConfig.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(RabbitMQConfig.EVENTOS_EXCHANGE, "topic", true);
            channel.queueDeclare(RabbitMQConfig.REPORTES_QUEUE, true, false, false, null);
            channel.queueBind(RabbitMQConfig.REPORTES_QUEUE,
                    RabbitMQConfig.EVENTOS_EXCHANGE,
                    RabbitMQConfig.TODOS_EVENTOS_PATTERN);

            log("✅ Conexión establecida con RabbitMQ");
            log("📡 Suscrito al exchange: " + RabbitMQConfig.EVENTOS_EXCHANGE + " (TOPIC)");
            log("📥 Queue: " + RabbitMQConfig.REPORTES_QUEUE);
            log("\n🔍 Patrones de Routing Keys suscritos:");
            log("   • " + RabbitMQConfig.TODOS_EVENTOS_PATTERN + " → Captura TODOS los eventos");
            log("\n🎯 Esperando eventos...\n");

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
                String routingKey = delivery.getEnvelope().getRoutingKey();
                procesarEvento(routingKey, mensaje);
            };

            channel.basicConsume(RabbitMQConfig.REPORTES_QUEUE, true, deliverCallback, consumerTag -> {});

        } catch (Exception e) {
            log("❌ Error iniciando consumer: " + e.getMessage());
        }
    }

    private void procesarEvento(String routingKey, String mensajeJSON) {
        try {
            log("\n📩 CONSUMER: Evento recibido en exchange TOPIC");
            log("🔑 Routing Key: " + routingKey);
            log("📨 Payload: " + mensajeJSON);

            String[] partes = routingKey.split("\\.");
            String deporte = partes.length > 1 ? partes[1] : "desconocido";
            String tipoEvento = partes.length > 2 ? partes[2] : "desconocido";

            String id = extraerValor(mensajeJSON, "id");
            if (id == null || id.isEmpty()) {
                id = extraerValor(mensajeJSON, "reservaId");
            }
            String monto = extraerValor(mensajeJSON, "monto");

            agregarEventoATabla(routingKey, deporte, tipoEvento, id, monto);
            actualizarEstadisticas(deporte);

            log("✅ Evento procesado y registrado en reportes");
            log("📊 Análisis: Deporte=" + deporte + ", Tipo=" + tipoEvento);

            eventosRecibidos++;
            actualizarContador();

        } catch (Exception e) {
            log("❌ Error procesando evento: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void agregarEventoATabla(String routingKey, String deporte, String tipoEvento, String id, String monto) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
            String detalles = "ID: " + id;
            if (monto != null && !monto.isEmpty()) {
                detalles += ", Monto: $" + monto;
            }

            Object[] fila = {timestamp, routingKey, capitalizar(deporte), capitalizar(tipoEvento), detalles};
            tableModel.insertRow(0, fila);

            if (tableModel.getRowCount() > 50) {
                tableModel.removeRow(50);
            }
        });
    }

    private void actualizarEstadisticas(String deporte) {
        String deporteLower = deporte.toLowerCase();
        if (eventosPorDeporte.containsKey(deporteLower)) {
            eventosPorDeporte.put(deporteLower, eventosPorDeporte.get(deporteLower) + 1);

            SwingUtilities.invokeLater(() -> {
                futbolLabel.setText("⚽ Fútbol: " + eventosPorDeporte.get("fútbol") + " eventos");
                tenisLabel.setText("🎾 Tenis: " + eventosPorDeporte.get("tenis") + " eventos");
                natacionLabel.setText("🏊 Natación: " + eventosPorDeporte.get("natación") + " eventos");
                basketballLabel.setText("🏀 Basketball: " + eventosPorDeporte.get("basketball") + " eventos");
            });
        }
    }

    private String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        return texto.substring(0, 1).toUpperCase() + texto.substring(1);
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
            return null;
        }
    }

    private void actualizarContador() {
        SwingUtilities.invokeLater(() -> {
            contadorLabel.setText("📊 Total Eventos: " + eventosRecibidos);
        });
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(mensaje + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        System.out.println("[REPORTES] " + mensaje);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ServicioReportes::new);
    }
}