package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.model.StatusOrdem;

import java.time.LocalDateTime;

public record HistoricoResponse(StatusOrdem status, LocalDateTime dataHora) {
}