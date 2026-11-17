package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TecnicoRequest(

        @NotBlank(message = "Nome é obrigatório.")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres.")
        String nome,

        @NotBlank(message = "CPF é obrigatório.")
        @Pattern(regexp = "\\d{11}", message = "CPF deve ter 11 dígitos.")
        String cpf,

        @NotBlank(message = "Telefone é obrigatório.")
        @Pattern(regexp = "\\d{10,11}", message = "Telefone deve ter 10 ou 11 dígitos (com DDD).")
        String telefone,

        @NotBlank(message = "Especialidade é obrigatória.")
        @Size(max = 50, message = "Especialidade deve ter no máximo 50 caracteres.")
        String especialidade,

        @NotNull(message = "Data de contratação é obrigatória.")
        @PastOrPresent(message = "Data de contratação não pode ser futura.")
        LocalDate dataContratacao
) {

    public TecnicoRequest normalizado() {
        return new TecnicoRequest(
                Normalizador.texto(nome),
                Normalizador.digitos(cpf),
                Normalizador.digitos(telefone),
                Normalizador.texto(especialidade),
                dataContratacao);
    }
}