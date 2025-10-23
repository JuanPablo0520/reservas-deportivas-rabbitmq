package com.deportes.servicios;

import com.deportes.config.RabbitMQConfig;
import com.rabbitmq.client.*;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ServicioFacturacion extends JFrame {
    private JTextArea logArea;
    private JTextArea facturasArea;
    private DefaultTableModel tableModel;
    private JTable facturasTable;
    private Connection connection;
    private Channel channel;
    private JLabel contadorLabel;
    private int facturasGeneradas = 0;

    public ServicioFacturacion() {
        setTitle("🧾 Servicio de Facturación - Consumer");
        setSize(900, 700);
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
        statusPanel.setBackground(new Color(255, 152, 0));
        statusPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel statusLeft = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusLeft.setBackground(new Color(255, 152, 0));
        JLabel statusLabel = new JLabel("🟢 Sistema Activo - Procesando Pagos");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setForeground(Color.WHITE);
        statusLeft.add(statusLabel);

        JPanel statusRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        statusRight.setBackground(new Color(255, 152, 0));
        contadorLabel = new JLabel("💰 Facturas Generadas: 0");
        contadorLabel.setFont(new Font("Arial", Font.BOLD, 14));
        contadorLabel.setForeground(Color.WHITE);
        statusRight.add(contadorLabel);

        statusPanel.add(statusLeft, BorderLayout.WEST);
        statusPanel.add(statusRight, BorderLayout.EAST);
        mainPanel.add(statusPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        centerPanel.setBackground(new Color(245, 245, 250));

        String[] columnas = {"Nº Factura", "Reserva ID", "Monto", "Fecha", "Estado"};
        tableModel = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        facturasTable = new JTable(tableModel);
        facturasTable.setFont(new Font("Arial", Font.PLAIN, 12));
        facturasTable.setRowHeight(28);
        facturasTable.setGridColor(new Color(224, 224, 224));
        facturasTable.setSelectionBackground(new Color(255, 224, 178));
        facturasTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        facturasTable.getTableHeader().setBackground(new Color(255, 152, 0));
        facturasTable.getTableHeader().setForeground(Color.WHITE);

        JScrollPane tableScrollPane = new JScrollPane(facturasTable);
        TitledBorder tableBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(255, 152, 0), 2),
                "💰 Registro de Facturas"
        );
        tableBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        tableBorder.setTitleColor(new Color(255, 152, 0));
        tableScrollPane.setBorder(tableBorder);
        centerPanel.add(tableScrollPane);

        facturasArea = new JTextArea();
        facturasArea.setEditable(false);
        facturasArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        facturasArea.setBackground(new Color(255, 248, 225));
        facturasArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane facturasScrollPane = new JScrollPane(facturasArea);
        TitledBorder facturasBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(255, 152, 0), 2),
                "📄 Facturas Detalladas"
        );
        facturasBorder.setTitleFont(new Font("Arial", Font.BOLD, 14));
        facturasBorder.setTitleColor(new Color(255, 152, 0));
        facturasScrollPane.setBorder(facturasBorder);
        centerPanel.add(facturasScrollPane);

        logArea = new JTextArea();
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
        centerPanel.add(logScrollPane);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        add(mainPanel);
    }

    private void inicializarRabbitMQ() {
        try {
            connection = RabbitMQConfig.createConnection();
            channel = connection.createChannel();

            channel.exchangeDeclare(RabbitMQConfig.PAGO_EXCHANGE, "direct", true);
            channel.queueDeclare(RabbitMQConfig.FACTURACION_QUEUE, true, false, false, null);
            channel.queueBind(RabbitMQConfig.FACTURACION_QUEUE,
                    RabbitMQConfig.PAGO_EXCHANGE,
                    RabbitMQConfig.PAGO_ROUTING_KEY);

            log("✅ Conexión establecida con RabbitMQ");
            log("📡 Suscrito al exchange: " + RabbitMQConfig.PAGO_EXCHANGE + " (DIRECT)");
            log("🔑 Routing Key: " + RabbitMQConfig.PAGO_ROUTING_KEY);
            log("📥 Queue: " + RabbitMQConfig.FACTURACION_QUEUE);
            log("🎯 Esperando mensajes de pagos...\n");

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
                procesarPago(mensaje);
            };

            channel.basicConsume(RabbitMQConfig.FACTURACION_QUEUE, true, deliverCallback, consumerTag -> {});

        } catch (Exception e) {
            log("❌ Error iniciando consumer: " + e.getMessage());
        }
    }

    private void procesarPago(String mensajeJSON) {
        try {
            log("\n📩 CONSUMER: Mensaje de pago recibido del exchange DIRECT");
            log("📨 Payload: " + mensajeJSON);

            if (!mensajeJSON.contains("reservaId") || !mensajeJSON.contains("monto")) {
                log("⚠️ Mensaje inválido: faltan campos requeridos");
                return;
            }

            log("⏳ Procesando pago...");
            Thread.sleep(800);

            String reservaId = extraerValor(mensajeJSON, "reservaId");
            String monto = extraerValor(mensajeJSON, "monto");
            String metodoPago = extraerValor(mensajeJSON, "metodoPago");

            generarFactura(reservaId, monto, metodoPago);

            log("✅ Pago procesado exitosamente");
            log("💳 Método de pago: " + metodoPago);
            log("💰 Monto: $" + monto);

            facturasGeneradas++;
            actualizarContador();

        } catch (Exception e) {
            log("❌ Error procesando pago: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void generarFactura(String reservaId, String monto, String metodoPago) {
        String numeroFactura = "FAC-" + (10000 + facturasGeneradas);
        String fecha = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date());

        SwingUtilities.invokeLater(() -> {
            Object[] fila = {numeroFactura, reservaId, "$" + monto, fecha, "✅ Pagado"};
            tableModel.addRow(fila);
        });

        String facturaDetallada = generarFacturaDetallada(numeroFactura, reservaId, monto, metodoPago, fecha);

        SwingUtilities.invokeLater(() -> {
            facturasArea.append(facturaDetallada);
            facturasArea.setCaretPosition(facturasArea.getDocument().getLength());
        });

        log("🧾 Factura generada: " + numeroFactura);

        enviarConfirmacionCliente(numeroFactura, reservaId, monto);
    }

    private void enviarConfirmacionCliente(String numeroFactura, String reservaId, String monto) {
        try {
            String mensajeConfirmacion = String.format(
                    "{\"numeroFactura\":\"%s\",\"reservaId\":\"%s\",\"monto\":%s," +
                            "\"estado\":\"PAGADO\",\"timestamp\":\"%s\"}",
                    numeroFactura, reservaId, monto, new Date()
            );

            channel.basicPublish(
                    RabbitMQConfig.PAGO_EXCHANGE,
                    RabbitMQConfig.CONFIRMACION_ROUTING_KEY,
                    null,
                    mensajeConfirmacion.getBytes()
            );

            log("📤 PRODUCER: Confirmación enviada al cliente");
            log("🔑 Routing Key: " + RabbitMQConfig.CONFIRMACION_ROUTING_KEY);
            log("✅ Cliente recibirá su factura");

        } catch (Exception e) {
            log("❌ Error enviando confirmación al cliente: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String generarFacturaDetallada(String numeroFactura, String reservaId,
                                           String monto, String metodoPago, String fecha) {
        return String.format(
                "╔═══════════════════════════════════════════════════════╗\n" +
                        "║            FACTURA DE SERVICIOS DEPORTIVOS           ║\n" +
                        "╠═══════════════════════════════════════════════════════╣\n" +
                        "║ DETALLE DEL PAGO                                      ║\n" +
                        "║ Método de Pago: %-38s ║\n" +
                        "║ Monto Total: $%-40s ║\n" +
                        "╠═══════════════════════════════════════════════════════╣\n" +
                        "║ Estado: PAGADO ✅                                     ║\n" +
                        "╚═══════════════════════════════════════════════════════╝\n\n",
                numeroFactura, fecha, reservaId, metodoPago, monto
        );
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

    private void actualizarContador() {
        SwingUtilities.invokeLater(() -> {
            contadorLabel.setText("💰 Facturas Generadas: " + facturasGeneradas);
        });
    }

    private void log(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(mensaje + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        System.out.println("[FACTURACION] " + mensaje);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ServicioFacturacion::new);
    }
}