package com.fixflow.fixflow.dto;

import java.time.LocalDate;

public record TecnicoResponse(
        Integer id,
        String nome,
        String cpf,
        String telefone,
        String especialidade,
        LocalDate dataContratacao,
        String email
) {
}