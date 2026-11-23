package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

@Component
public class MenuCliente extends MenuLogado {

    public MenuCliente(Console console, AuthService authService, SessaoService sessao,
                       MenuEquipamentos menuEquipamentos, MenuOrdens menuOrdens) {
        super(console, authService, sessao);
        adicionar(1, "Meus equipamentos", menuEquipamentos::abrir);
        adicionar(2, "Minhas ordens de serviço", menuOrdens::abrir);
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO CLIENTE";
    }
}