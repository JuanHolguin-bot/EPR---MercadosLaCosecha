package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    Optional<Venta> findBySucursalIdAndNumeroFactura(Long sucursalId, String numeroFactura);

    List<Venta> findBySucursalId(Long sucursalId);

    List<Venta> findBySesionCajaId(Long sesionCajaId);

    List<Venta> findBySesionCajaIdOrderByFechaHoraDesc(Long sesionCajaId);

    Optional<Venta> findTopBySucursalIdOrderByIdDesc(Long sucursalId);

    long countBySucursalId(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findAllByOrderByFechaHoraDesc();

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findBySucursalIdOrderByFechaHoraDesc(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findByUsuarioCajeroIdOrderByFechaHoraDesc(Long usuarioCajeroId);

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findBySesionCajaIdOrderByFechaHoraAsc(Long sesionCajaId);

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findBySucursalIdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Long sucursalId, LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    List<Venta> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime desde, LocalDateTime hasta);

    /**
     * Historial de ventas con filtros de alcance, fecha y búsqueda de texto.
     * El patrón se envía ya normalizado (minúsculas y con comodines). Se aplica
     * en SQL para no cargar todo el histórico en memoria.
     */
    @EntityGraph(attributePaths = {"sucursal", "sesionCaja", "cliente", "usuarioCajero"})
    @Query("""
            select v from Venta v
            left join v.cliente c
            where (:sucursalId is null or v.sucursal.id = :sucursalId)
              and (:cajeroId is null or v.usuarioCajero.id = :cajeroId)
              and v.fechaHora >= :desde
              and v.fechaHora <= :hasta
              and (
                    lower(v.numeroFactura) like :patron
                 or lower(coalesce(c.nombre, '')) like :patron
                 or lower(v.usuarioCajero.nombre) like :patron
              )
            order by v.fechaHora desc
            """)
    List<Venta> buscarHistorial(@Param("sucursalId") Long sucursalId,
                                @Param("cajeroId") Long cajeroId,
                                @Param("desde") LocalDateTime desde,
                                @Param("hasta") LocalDateTime hasta,
                                @Param("patron") String patron,
                                Pageable pageable);

    /**
     * Carga la factura con sus detalles y producto. Los pagos se cargan de forma
     * perezosa dentro de la transacción (no se pueden traer dos colecciones en un
     * solo EntityGraph sin provocar MultipleBagFetchException).
     */
    @EntityGraph(attributePaths = {
            "sucursal", "sesionCaja", "cliente", "usuarioCajero",
            "detalles", "detalles.producto", "detalles.producto.categoria"
    })
    @Query("select v from Venta v where v.id = :id")
    Optional<Venta> findDetalleById(@Param("id") Long id);
}
