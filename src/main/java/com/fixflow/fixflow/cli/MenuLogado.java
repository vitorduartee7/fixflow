package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.UsuarioLogado;
import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;

public abstract class MenuLogado extends MenuBase {

    protected final AuthService authService;
    protected final SessaoService sessao;

    protected MenuLogado(Console console, AuthService authService, SessaoService sessao) {
        super(console);
        this.authService = authService;
        this.sessao = sessao;
        adicionar(9, "Meus dados de acesso", this::mostrarDados);
    }

    protected abstract String nomeDoMenu();

    @Override
    protected String titulo() {
        UsuarioLogado u = sessao.getUsuario();
        return nomeDoMenu() + " | " + u.nome();
    }

    @Override
    protected String rotuloZero() {
        return "Sair da conta";
    }

    @Override
    protected boolean aoEscolherZero() {
        authService.logout();
        console.info("Você saiu da conta.");
        return true;
    }

    private void mostrarDados() {
        UsuarioLogado u = sessao.getUsuario();
        console.titulo("MEUS DADOS DE ACESSO");
        console.info("Nome:   " + u.nome());
        console.info("E-mail: " + u.email());
        console.info("Perfil: " + u.perfil());
    }
}