package com.fixflow.fixflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CadastroClienteRequest(
        @NotBlank(message = "Nome é obrigatório.")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres.")
        String nome,

        @NotBlank(message = "CPF/CNPJ é obrigatório.")
        @Pattern(regexp = "\\d{11}|\\d{14}", message = "CPF/CNPJ deve ter 11 ou 14 dígitos.")
        String cpfCnpj,

        @NotBlank(message = "Telefone é obrigatório.")
        @Pattern(regexp = "\\d{10,11}", message = "Telefone deve ter 10 ou 11 dígitos (com DDD).")
        String telefone,

        @NotBlank(message = "E-mail é obrigatório.")
        @Email(message = "E-mail inválido.")
        @Size(max = 120, message = "E-mail deve ter no máximo 120 caracteres.")
        String email,

        @NotBlank(message = "Endereço é obrigatório.")
        @Size(max = 255, message = "Endereço deve ter no máximo 255 caracteres.")
        String endereco,

        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres.")
        String senha
) {

    public CadastroClienteRequest normalizado() {
        return new CadastroClienteRequest(
                nome == null ? null : nome.trim(),
                somenteDigitos(cpfCnpj),
                somenteDigitos(telefone),
                email == null ? null : email.trim().toLowerCase(),
                endereco == null || endereco.isBlank() ? null : endereco.trim(),
                senha
        );
    }

    private static String somenteDigitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }
}