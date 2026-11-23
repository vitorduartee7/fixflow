package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ServicoRequest(

        @NotBlank(message = "Descrição do serviço é obrigatória.")
        @Size(max = 255, message = "Descrição do serviço deve ter no máximo 255 caracteres.")
        String descricao,

        @NotNull(message = "Valor é obrigatório.")
        @PositiveOrZero(message = "Valor não pode ser negativo.")
        @Digits(integer = 8, fraction = 2, message = "Valor inválido (máximo de 8 inteiros e 2 decimais).")
        BigDecimal valor,

        LocalDate dataExecucao
) {

    public ServicoRequest normalizado() {
        return new ServicoRequest(Normalizador.texto(descricao), valor, dataExecucao);
    }
}
