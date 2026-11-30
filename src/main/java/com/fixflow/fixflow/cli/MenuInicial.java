package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.CadastroClienteRequest;
import com.fixflow.fixflow.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class MenuInicial extends MenuBase {

    private final AuthService authService;

    public MenuInicial(Console console, AuthService authService) {
        super(console);
        this.authService = authService;
        adicionar(1, "Entrar", this::entrar);
        adicionar(2, "Cadastrar-se como cliente", this::cadastrar);
    }

    @Override
    protected String titulo() {
        return "MENU INICIAL";
    }

    @Override
    protected String rotuloZero() {
        return "Fechar o sistema";
    }

    @Override
    protected boolean aoEscolherZero() {
        console.info("Até logo!");
        return false;
    }

    private void entrar() {
        console.titulo("ENTRAR");
        String email = console.lerTexto("E-mail: ");
        String senha = console.lerTexto("Senha: ");
        authService.login(email, senha);
        console.sucesso("Login realizado com sucesso.");
    }

    private void cadastrar() {
        console.titulo("CADASTRO DE CLIENTE");
        CadastroClienteRequest dto = new CadastroClienteRequest(
                console.lerTextoOpcional("Nome: "),
                console.lerTextoOpcional("CPF/CNPJ (somente números): "),
                console.lerTextoOpcional("Telefone com DDD: "),
                console.lerTextoOpcional("E-mail: "),
                console.lerTextoOpcional("Endereço: "),
                console.lerTextoOpcional("Senha (mín. 6 caracteres): ")
        );
        authService.cadastrarCliente(dto);
        console.sucesso("Cadastro realizado. Agora é só entrar com seu e-mail e senha.");
    }
}