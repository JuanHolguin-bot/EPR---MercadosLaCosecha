package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.analitica.AnaliticaFiltros;
import com.lacosecha.erp.dto.chatbot.ChatbotPendingOrderResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotSalesByBranchResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotStockRiskResponse;
import com.lacosecha.erp.dto.chatbot.ChatbotToolContext;
import com.lacosecha.erp.dto.chatbot.ChatbotTopProductResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.repository.AnaliticaQueryRepository;
import com.lacosecha.erp.repository.ChatbotQueryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ChatbotToolService {

    private static final int LIMITE_MINIMO = 1;
    private static final int LIMITE_MAXIMO = 20;
    private static final int DIAS_INACTIVIDAD_DEFAULT = 30;

    private final ChatbotToolAccessService accessService;
    private final ChatbotQueryRepository chatbotQueryRepository;
    private final AnaliticaQueryRepository analiticaQueryRepository;

    public ChatbotToolService(ChatbotToolAccessService accessService,
                              ChatbotQueryRepository chatbotQueryRepository,
                              AnaliticaQueryRepository analiticaQueryRepository) {
        this.accessService = accessService;
        this.chatbotQueryRepository = chatbotQueryRepository;
        this.analiticaQueryRepository = analiticaQueryRepository;
    }

    @Transactional(readOnly = true)
    public List<ChatbotTopProductResponse> productosMasVendidos(
            String authorization,
            LocalDate desde,
            LocalDate hasta,
            Long requestedBranchId,
            Integer requestedLimit) {
        ChatbotToolContext context = accessService.validar(authorization);
        Long branchId = accessService.sucursalPermitida(context, requestedBranchId);
        DateRange range = resolveDateRange(desde, hasta);
        int limit = requestedLimit == null ? 10 : requestedLimit;
        if (limit < LIMITE_MINIMO || limit > LIMITE_MAXIMO) {
            throw new BusinessException("El límite debe estar entre 1 y 20");
        }
        return chatbotQueryRepository.productosMasVendidos(
                range.desde().atStartOfDay(),
                range.hasta().plusDays(1).atStartOfDay(),
                branchId,
                limit);
    }

    @Transactional(readOnly = true)
    public List<ChatbotStockRiskResponse> productosEnRiesgo(String authorization, Long requestedBranchId) {
        ChatbotToolContext context = accessService.validar(authorization);
        Long branchId = accessService.sucursalPermitida(context, requestedBranchId);
        AnaliticaFiltros filtros = new AnaliticaFiltros(
                LocalDate.now().minusDays(1),
                LocalDate.now(),
                branchId,
                null,
                null,
                DIAS_INACTIVIDAD_DEFAULT);
        return analiticaQueryRepository.topRiesgo(filtros).stream()
                .map(row -> new ChatbotStockRiskResponse(
                        row.sucursalId(),
                        row.sucursal(),
                        row.productoId(),
                        row.producto(),
                        row.categoria(),
                        row.stockActual(),
                        row.stockMinimo(),
                        row.faltante()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatbotSalesByBranchResponse> ventasPorSucursal(
            String authorization,
            LocalDate desde,
            LocalDate hasta) {
        ChatbotToolContext context = accessService.validar(authorization);
        Long branchId = accessService.sucursalPermitida(context, null);
        DateRange range = resolveDateRange(desde, hasta);
        AnaliticaFiltros filtros = new AnaliticaFiltros(
                range.desde(),
                range.hasta(),
                branchId,
                null,
                null,
                DIAS_INACTIVIDAD_DEFAULT);
        return analiticaQueryRepository.ventasPorSucursal(filtros).stream()
                .map(row -> new ChatbotSalesByBranchResponse(
                        row.sucursalId(),
                        row.nombre(),
                        row.total(),
                        row.facturas()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatbotPendingOrderResponse> ordenesPendientes(
            String authorization,
            Long requestedBranchId) {
        ChatbotToolContext context = accessService.validar(authorization);
        Long branchId = accessService.sucursalPermitida(context, requestedBranchId);
        return chatbotQueryRepository.ordenesPendientes(branchId);
    }

    private DateRange resolveDateRange(LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) {
            LocalDate end = LocalDate.now();
            return new DateRange(end.minusDays(29), end);
        }
        if (desde == null || hasta == null) {
            throw new BusinessException("Debes indicar ambas fechas: desde y hasta");
        }
        AnaliticaCalculos.validarRango(desde, hasta);
        return new DateRange(desde, hasta);
    }

    private record DateRange(LocalDate desde, LocalDate hasta) {
    }
}
