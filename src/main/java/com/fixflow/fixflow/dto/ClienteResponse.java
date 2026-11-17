package com.fixflow.fixflow.dto;

public record ClienteResponse(
        Integer id,
        String nome,
        String cpfCnpj,
        String telefone,
        String email,
        String endereco,
        boolean temAcesso
) {
}