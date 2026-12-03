package com.lacosecha.erp.model.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "producto_proveedor",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_producto_proveedor", columnNames = {"proveedor_id", "producto_id"})
    }
)
public class ProductoProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proveedor_id", nullable = false)
    private Proveedor proveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(name = "precio_compra", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioCompra;

    @Column(name = "tiempo_entrega_pactado_dias", nullable = false)
    private Integer tiempoEntregaPactadoDias;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public Integer getTiempoEntregaPactadoDias() {
        return tiempoEntregaPactadoDias;
    }

    public void setTiempoEntregaPactadoDias(Integer tiempoEntregaPactadoDias) {
        this.tiempoEntregaPactadoDias = tiempoEntregaPactadoDias;
    }
}
