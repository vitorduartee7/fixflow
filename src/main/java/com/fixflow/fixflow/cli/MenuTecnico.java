package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

@Component
public class MenuTecnico extends MenuLogado {

    public MenuTecnico(Console console, AuthService authService, SessaoService sessao) {
        super(console, authService, sessao);
        // Fase 5: ordens abertas, aceitar, minhas ordens, atualizar status, registrar serviços.
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO TÉCNICO";
    }
}