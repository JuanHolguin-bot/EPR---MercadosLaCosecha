package com.lacosecha.erp.repository;

import com.lacosecha.erp.dto.chatbot.ChatbotPendingOrderResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotTopProductResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class ChatbotQueryRepository {

    private static final int LIMITE_ORDENES_PENDIENTES = 20;

    private final NamedParameterJdbcTemplate jdbc;

    public ChatbotQueryRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ChatbotTopProductResponse> productosMasVendidos(
            LocalDateTime desde,
            LocalDateTime hasta,
            Long sucursalId,
            int limite) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("desde", desde)
                .addValue("hasta", hasta)
                .addValue("limite", limite);
        StringBuilder sql = new StringBuilder(
                "SELECT p.id AS producto_id, p.nombre AS producto, c.nombre AS categoria, "
                        + "SUM(dv.cantidad) AS cantidad_vendida "
                        + "FROM venta v "
                        + "JOIN detalle_venta dv ON dv.venta_id = v.id "
                        + "JOIN producto p ON p.id = dv.producto_id "
                        + "JOIN categoria c ON c.id = p.categoria_id "
                        + "WHERE v.fecha_hora >= :desde AND v.fecha_hora < :hasta ");
        if (sucursalId != null) {
            sql.append("AND v.sucursal_id = :sucursalId ");
            params.addValue("sucursalId", sucursalId);
        }
        sql.append("GROUP BY p.id, p.nombre, c.nombre ")
                .append("ORDER BY cantidad_vendida DESC, p.nombre ASC LIMIT :limite");
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> new ChatbotTopProductResponse(
                rs.getLong("producto_id"),
                rs.getString("producto"),
                rs.getString("categoria"),
                rs.getBigDecimal("cantidad_vendida")));
    }

    public List<ChatbotPendingOrderResponse> ordenesPendientes(Long sucursalId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("limite", LIMITE_ORDENES_PENDIENTES);
        StringBuilder sql = new StringBuilder(
                "SELECT o.codigo_orden, pr.razon_social AS proveedor, s.nombre AS sucursal, "
                        + "CASE WHEN o.estado IN ('ENVIADA', 'RECIBIDA_PARCIAL') "
                        + "AND o.fecha_entrega_estimada < CURRENT_DATE THEN 'RETRASADA' "
                        + "ELSE o.estado END AS estado, "
                        + "o.fecha_emision, o.fecha_entrega_estimada "
                        + "FROM orden_compra o "
                        + "JOIN proveedor pr ON pr.id = o.proveedor_id "
                        + "JOIN sucursal s ON s.id = o.sucursal_destino_id "
                        + "WHERE o.estado IN ('ENVIADA', 'RETRASADA', 'RECIBIDA_PARCIAL') ");
        if (sucursalId != null) {
            sql.append("AND o.sucursal_destino_id = :sucursalId ");
            params.addValue("sucursalId", sucursalId);
        }
        sql.append("ORDER BY CASE WHEN o.estado = 'RETRASADA' "
                        + "OR (o.estado IN ('ENVIADA', 'RECIBIDA_PARCIAL') "
                        + "AND o.fecha_entrega_estimada < CURRENT_DATE) THEN 0 ELSE 1 END, "
                        + "o.fecha_entrega_estimada ASC LIMIT :limite");
        return jdbc.query(sql.toString(), params, (rs, rowNum) -> {
            Timestamp emision = rs.getTimestamp("fecha_emision");
            return new ChatbotPendingOrderResponse(
                    rs.getString("codigo_orden"),
                    rs.getString("proveedor"),
                    rs.getString("sucursal"),
                    rs.getString("estado"),
                    emision == null ? null : emision.toLocalDateTime(),
                    rs.getObject("fecha_entrega_estimada", java.time.LocalDate.class));
        });
    }
}
