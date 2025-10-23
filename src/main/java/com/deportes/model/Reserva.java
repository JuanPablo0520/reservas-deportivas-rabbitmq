package com.deportes.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Reserva implements Serializable {
    private String id;
    private String deporte;
    private String fecha;
    private String entrenador;
    private int horas;
    private double monto;
    private boolean pagado;

    public Reserva() {
        this.id = "RES-" + System.currentTimeMillis();
    }

    public Reserva(String deporte, String fecha, String entrenador, int horas) {
        this();
        this.deporte = deporte;
        this.fecha = fecha;
        this.entrenador = entrenador;
        this.horas = horas;
        this.monto = calcularMonto(deporte, horas);
        this.pagado = false;
    }

    private double calcularMonto(String deporte, int horas) {
        double tarifaPorHora = 0;
        switch (deporte) {
            case "Fútbol": tarifaPorHora = 50.0; break;
            case "Tenis": tarifaPorHora = 60.0; break;
            case "Natación": tarifaPorHora = 45.0; break;
            case "Basketball": tarifaPorHora = 55.0; break;
            default: tarifaPorHora = 50.0;
        }
        return tarifaPorHora * horas;
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDeporte() { return deporte; }
    public void setDeporte(String deporte) { this.deporte = deporte; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public String getEntrenador() { return entrenador; }
    public void setEntrenador(String entrenador) { this.entrenador = entrenador; }

    public int getHoras() { return horas; }
    public void setHoras(int horas) { this.horas = horas; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public boolean isPagado() { return pagado; }
    public void setPagado(boolean pagado) { this.pagado = pagado; }

    @Override
    public String toString() {
        return "Reserva{" +
                "id='" + id + '\'' +
                ", deporte='" + deporte + '\'' +
                ", fecha='" + fecha + '\'' +
                ", entrenador='" + entrenador + '\'' +
                ", horas=" + horas +
                ", monto=" + monto +
                ", pagado=" + pagado +
                '}';
    }

    public String toJSON() {
        return "{" +
                "\"id\":\"" + id + "\"," +
                "\"deporte\":\"" + deporte + "\"," +
                "\"fecha\":\"" + fecha + "\"," +
                "\"entrenador\":\"" + entrenador + "\"," +
                "\"horas\":" + horas + "," +
                "\"monto\":" + monto + "," +
                "\"pagado\":" + pagado +
                "}";
    }
}