package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.service.SessaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MenuRouter {

    private final SessaoService sessao;
    private final MenuInicial menuInicial;
    private final MenuCliente menuCliente;
    private final MenuTecnico menuTecnico;
    private final MenuAdmin menuAdmin;

    public void iniciar() {
        boolean continuar = true;
        while (continuar) {
            continuar = menuAtual().exibir();
        }
    }

    private MenuBase menuAtual() {
        if (!sessao.estaLogado()) {
            return menuInicial;
        }
        return switch (sessao.getPerfil()) {
            case CLIENTE -> menuCliente;
            case TECNICO -> menuTecnico;
            case ADMIN -> menuAdmin;
        };
    }
}