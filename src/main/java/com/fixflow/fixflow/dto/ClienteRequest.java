package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequest(

        @NotBlank(message = "Nome é obrigatório.")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres.")
        String nome,

        @NotBlank(message = "CPF/CNPJ é obrigatório.")
        @Pattern(regexp = "\\d{11}|\\d{14}", message = "CPF/CNPJ deve ter 11 ou 14 dígitos.")
        String cpfCnpj,

        @NotBlank(message = "Telefone é obrigatório.")
        @Pattern(regexp = "\\d{10,11}", message = "Telefone deve ter 10 ou 11 dígitos (com DDD).")
        String telefone,

        @Email(message = "E-mail inválido.")
        @Size(max = 120, message = "E-mail deve ter no máximo 120 caracteres.")
        String email,

        @NotBlank(message = "Endereço é obrigatório.")
        @Size(max = 255, message = "Endereço deve ter no máximo 255 caracteres.")
        String endereco
) {

    public ClienteRequest normalizado() {
        return new ClienteRequest(
                Normalizador.texto(nome),
                Normalizador.digitos(cpfCnpj),
                Normalizador.digitos(telefone),
                Normalizador.email(email),
                Normalizador.texto(endereco));
    }
}