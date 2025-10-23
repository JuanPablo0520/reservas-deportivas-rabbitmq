package com.deportes.config;

import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

public class RabbitMQConfig {
    private static final String HOST = "localhost";
    private static final int PORT = 5672;

    // Exchanges
    public static final String RESERVA_EXCHANGE = "reserva.exchange";
    public static final String PAGO_EXCHANGE = "pago.exchange";
    public static final String EVENTOS_EXCHANGE = "eventos.exchange";  // TOPIC

    // Queues
    public static final String NOTIFICACIONES_QUEUE = "notificaciones.queue";
    public static final String ENTRENADOR_QUEUE = "entrenador.queue";
    public static final String FACTURACION_QUEUE = "facturacion.queue";
    public static final String REPORTES_QUEUE = "reportes.queue";
    public static final String CONFIRMACION_CLIENTE_QUEUE = "confirmacion.cliente.queue";

    // Routing Keys para DIRECT
    public static final String RESERVA_ROUTING_KEY = "reserva.nueva";
    public static final String PAGO_ROUTING_KEY = "pago.realizado";
    public static final String CONFIRMACION_ROUTING_KEY = "factura.confirmacion";

    // Routing Keys para TOPIC (patron: categoria.deporte.evento)
    public static final String RESERVA_CREADA_PATTERN = "evento.*.reserva";
    public static final String PAGO_REALIZADO_PATTERN = "evento.*.pago";
    public static final String TODOS_EVENTOS_PATTERN = "evento.#";

    public static Connection createConnection() throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(HOST);
        factory.setPort(PORT);
        return factory.newConnection();
    }

    // Método para generar routing key TOPIC
    public static String generarRoutingKeyTopic(String deporte, String tipoEvento) {
        return "evento." + deporte.toLowerCase().replace(" ", "").replace("ó", "o").replace("í", "i") + "." + tipoEvento;
    }
}