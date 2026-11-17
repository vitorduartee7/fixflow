package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.util.Normalizador;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcessoRequest(

        @NotBlank(message = "E-mail é obrigatório.")
        @Email(message = "E-mail inválido.")
        @Size(max = 120, message = "E-mail deve ter no máximo 120 caracteres.")
        String email,

        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres.")
        String senha
) {

    public AcessoRequest normalizado() {
        return new AcessoRequest(Normalizador.email(email), senha);
    }
}