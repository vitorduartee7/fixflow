package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AberturaOrdemRequest(

        @NotNull(message = "Equipamento é obrigatório.")
        Integer idEquipamento,

        @NotBlank(message = "Descrição do problema é obrigatória.")
        @Size(max = 1000, message = "Descrição do problema deve ter no máximo 1000 caracteres.")
        String descricaoProblema
) {

    public AberturaOrdemRequest normalizado() {
        return new AberturaOrdemRequest(idEquipamento, Normalizador.texto(descricaoProblema));
    }
}
