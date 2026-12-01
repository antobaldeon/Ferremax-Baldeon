package com.ferremax.ferremax_api_baldeon;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "despachos")
public class Despacho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String producto;
    private int cantidad;
    private String almacen;
    private LocalDate fechaDespacho;
    private String destinatario;
    private String estado;

    protected Despacho() {
    }

    Despacho(String producto, int cantidad, String almacen, LocalDate fechaDespacho, String destinatario) {
        actualizar(producto, cantidad, almacen, fechaDespacho, destinatario);
        this.estado = "PREPARANDO";
    }

    void actualizar(String producto, int cantidad, String almacen, LocalDate fechaDespacho, String destinatario) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.almacen = almacen;
        this.fechaDespacho = fechaDespacho;
        this.destinatario = destinatario;
    }

    public Long getId() {
        return id;
    }

    public String getProducto() {
        return producto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public String getAlmacen() {
        return almacen;
    }

    public LocalDate getFechaDespacho() {
        return fechaDespacho;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public String getEstado() {
        return estado;
    }
}
