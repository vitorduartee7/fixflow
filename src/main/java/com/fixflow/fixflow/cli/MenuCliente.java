package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

@Component
public class MenuCliente extends MenuLogado {

    public MenuCliente(Console console, AuthService authService, SessaoService sessao) {
        super(console, authService, sessao);
        // Fase 4: meus equipamentos. Fase 5: abrir ordem, minhas ordens e linha do tempo.
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO CLIENTE";
    }
}