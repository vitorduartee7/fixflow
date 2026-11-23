package com.fixflow.fixflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ServicoResponse(Integer id, String descricao, BigDecimal valor, LocalDate dataExecucao) {
}