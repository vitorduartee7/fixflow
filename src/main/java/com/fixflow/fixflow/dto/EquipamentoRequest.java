package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EquipamentoRequest(

        @NotBlank(message = "Tipo é obrigatório.")
        @Size(max = 50, message = "Tipo deve ter no máximo 50 caracteres.")
        String tipo,

        @NotBlank(message = "Marca é obrigatória.")
        @Size(max = 50, message = "Marca deve ter no máximo 50 caracteres.")
        String marca,

        @NotBlank(message = "Modelo é obrigatório.")
        @Size(max = 80, message = "Modelo deve ter no máximo 80 caracteres.")
        String modelo,

        @NotBlank(message = "Número de série é obrigatório.")
        @Size(max = 80, message = "Número de série deve ter no máximo 80 caracteres.")
        String numeroSerie
) {

    public EquipamentoRequest normalizado() {
        return new EquipamentoRequest(
                Normalizador.texto(tipo),
                Normalizador.texto(marca),
                Normalizador.texto(modelo),
                Normalizador.maiusculas(numeroSerie));
    }
}