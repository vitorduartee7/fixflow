package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

@Component
public class MenuTecnico extends MenuLogado {

    public MenuTecnico(Console console, AuthService authService, SessaoService sessao,
                       MenuOrdens menuOrdens, MenuEquipamentos menuEquipamentos) {
        super(console, authService, sessao);
        adicionar(1, "Ordens de serviço", menuOrdens::abrir);
        adicionar(2, "Equipamentos das minhas ordens", menuEquipamentos::abrir);
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO TÉCNICO";
    }
}