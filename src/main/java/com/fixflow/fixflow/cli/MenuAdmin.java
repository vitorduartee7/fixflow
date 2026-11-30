package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.AcessoRequest;
import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import com.fixflow.fixflow.service.UsuarioService;
import org.springframework.stereotype.Component;

@Component
public class MenuAdmin extends MenuLogado {

    private final UsuarioService usuarioService;

    public MenuAdmin(Console console, AuthService authService, SessaoService sessao,
                     MenuClientes menuClientes, MenuTecnicos menuTecnicos,
                     MenuEquipamentos menuEquipamentos, MenuOrdens menuOrdens, UsuarioService usuarioService) {
        super(console, authService, sessao);
        this.usuarioService = usuarioService;
        adicionar(1, "Clientes", menuClientes::abrir);
        adicionar(2, "Técnicos", menuTecnicos::abrir);
        adicionar(3, "Equipamentos", menuEquipamentos::abrir);
        adicionar(4, "Cadastrar administrador", this::cadastrarAdministrador);
        adicionar(5, "Ordens de serviço", menuOrdens::abrir);
    }

    @Override
    protected String nomeDoMenu() {
        return "MENU DO ADMINISTRADOR";
    }

    private void cadastrarAdministrador() {
        console.titulo("CADASTRAR ADMINISTRADOR");
        String nome = console.lerTextoOpcional("Nome: ");
        AcessoRequest acesso = new AcessoRequest(
                console.lerTextoOpcional("E-mail de acesso: "),
                console.lerTexto("Senha (mín. 6 caracteres): "));
        usuarioService.cadastrarAdministrador(nome, acesso);
        console.sucesso("Administrador cadastrado.");
    }
}