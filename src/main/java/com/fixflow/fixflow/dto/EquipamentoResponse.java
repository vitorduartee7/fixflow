package com.fixflow.fixflow.dto;

import java.time.LocalDate;

public record EquipamentoResponse(
        Integer id,
        String tipo,
        String marca,
        String modelo,
        String numeroSerie,
        LocalDate dataEntrada,
        Integer idCliente,
        String nomeCliente) {
}
