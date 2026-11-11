package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

@Component
public class MenuAdmin extends MenuLogado {

    public MenuAdmin(Console console, AuthService authService, SessaoService sessao) {
        super(console, authService, sessao);
        // Fase 4: CRUD de clientes, técnicos, equipamentos e usuários. Fase 5: todas as ordens.
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO ADMINISTRADOR";
    }
}