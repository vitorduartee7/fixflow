package com.fixflow.fixflow.model;

import java.util.EnumSet;
import java.util.Set;

public enum StatusOrdem {
    ABERTA("Aberta"),
    EM_ANDAMENTO("Em andamento"),
    AGUARDANDO_PECA("Aguardando peça"),
    CONCLUIDA("Concluída"),
    CANCELADA("Cancelada");

    private final String rotulo;

    StatusOrdem(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    public Set<StatusOrdem> proximos() {
        return switch (this) {
            case ABERTA -> EnumSet.of(EM_ANDAMENTO, CANCELADA);
            case EM_ANDAMENTO -> EnumSet.of(AGUARDANDO_PECA, CONCLUIDA, CANCELADA);
            case AGUARDANDO_PECA -> EnumSet.of(EM_ANDAMENTO, CANCELADA);
            case CONCLUIDA, CANCELADA -> EnumSet.noneOf(StatusOrdem.class);
        };
    }

    public boolean podeIrPara(StatusOrdem destino) {
        return proximos().contains(destino);
    }

    public static Set<StatusOrdem> ativos() {
        return EnumSet.of(ABERTA, EM_ANDAMENTO, AGUARDANDO_PECA);
    }
}