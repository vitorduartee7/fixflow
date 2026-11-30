package com.fixflow.fixflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NovaSenhaRequest(

        @NotBlank(message = "Nova senha é obrigatória.")
        @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres.")
        String senha
) {
}