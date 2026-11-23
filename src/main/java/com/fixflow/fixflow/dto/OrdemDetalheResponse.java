package com.fixflow.fixflow.dto;

import java.util.List;

public record OrdemDetalheResponse(
        OrdemResumoResponse resumo,
        String descricaoProblema,
        String numeroSerie,
        List<ServicoResponse> servicos,
        List<HistoricoResponse> historico
) {
}