package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.SesionCaja;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SesionCajaRepository extends JpaRepository<SesionCaja, Long> {

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    Optional<SesionCaja> findByUsuarioCajeroIdAndFechaCierreIsNull(Long usuarioCajeroId);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    Optional<SesionCaja> findBySucursalIdAndNumeroCajaAndFechaCierreIsNull(Long sucursalId, String numeroCaja);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findBySucursalId(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findByUsuarioCajeroIdOrderByFechaAperturaDesc(Long usuarioCajeroId);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findBySucursalIdOrderByFechaAperturaDesc(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findAllByOrderByFechaAperturaDesc();

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findBySucursalIdAndFechaAperturaBetweenOrderByFechaAperturaDesc(
            Long sucursalId, LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    List<SesionCaja> findByFechaAperturaBetweenOrderByFechaAperturaDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"sucursal", "usuarioCajero"})
    @Query("""
            select s from SesionCaja s
            where (:sucursalId is null or s.sucursal.id = :sucursalId)
              and (:cajeroId is null or s.usuarioCajero.id = :cajeroId)
              and s.fechaApertura >= :desde
              and s.fechaApertura <= :hasta
              and (
                    lower(s.numeroCaja) like :patron
                 or lower(s.sucursal.nombre) like :patron
                 or lower(s.usuarioCajero.nombre) like :patron
              )
            order by s.fechaApertura desc
            """)
    List<SesionCaja> buscarHistorial(@Param("sucursalId") Long sucursalId,
                                     @Param("cajeroId") Long cajeroId,
                                     @Param("desde") LocalDateTime desde,
                                     @Param("hasta") LocalDateTime hasta,
                                     @Param("patron") String patron,
                                     Pageable pageable);
}
