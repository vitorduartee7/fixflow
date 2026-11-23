package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.model.StatusOrdem;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrdemResumoResponse(
        Integer id,
        LocalDate dataAbertura,
        LocalDate dataConclusao,
        StatusOrdem status,
        String nomeCliente,
        String equipamento,
        String nomeTecnico,
        BigDecimal valorTotal
) {
}