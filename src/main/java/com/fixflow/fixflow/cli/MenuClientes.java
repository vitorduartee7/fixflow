package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.AcessoRequest;
import com.fixflow.fixflow.dto.ClienteRequest;
import com.fixflow.fixflow.dto.ClienteResponse;
import com.fixflow.fixflow.service.ClienteService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MenuClientes extends SubMenu {

    private final ClienteService service;

    public MenuClientes(Console console, ClienteService service) {
        super(console);
        this.service = service;
        adicionar(1, "Listar clientes", this::listar);
        adicionar(2, "Cadastrar cliente", this::cadastrar);
        adicionar(3, "Editar cliente", this::editar);
        adicionar(4, "Excluir cliente", this::excluir);
        adicionar(5, "Criar acesso ao sistema para um cliente", this::criarAcesso);
    }

    @Override
    protected String titulo() {
        return "CLIENTES";
    }

    private void listar() {
        List<ClienteResponse> lista = service.listar();
        if (lista.isEmpty()) {
            console.info("Nenhum cliente cadastrado.");
            return;
        }
        console.tabela(
                new String[]{"ID", "Nome", "CPF/CNPJ", "Telefone", "E-mail", "Acesso"},
                lista.stream().map(c -> new String[]{
                        String.valueOf(c.id()), c.nome(), c.cpfCnpj(), c.telefone(),
                        c.email(), c.temAcesso() ? "Sim" : "Não"}).toList());
    }

    private void cadastrar() {
        console.titulo("CADASTRAR CLIENTE");
        ClienteRequest request = new ClienteRequest(
                console.lerTextoOpcional("Nome: "),
                console.lerTextoOpcional("CPF/CNPJ (somente números): "),
                console.lerTextoOpcional("Telefone com DDD: "),
                console.lerTextoOpcional("E-mail (opcional): "),
                console.lerTextoOpcional("Endereço: "));
        ClienteResponse criado = service.cadastrar(request);
        console.sucesso("Cliente cadastrado com o ID " + criado.id() + ".");
    }

    private void editar() {
        int id = console.lerInteiro("ID do cliente: ");
        ClienteResponse atual = service.buscar(id);
        console.info("Pressione Enter para manter o valor atual.");
        ClienteRequest request = new ClienteRequest(
                console.textoOuAtual("Nome", atual.nome()),
                console.textoOuAtual("CPF/CNPJ", atual.cpfCnpj()),
                console.textoOuAtual("Telefone", atual.telefone()),
                console.textoOuAtual("E-mail", atual.email()),
                console.textoOuAtual("Endereço", atual.endereco()));
        service.atualizar(id, request);
        console.sucesso("Cliente atualizado.");
    }

    private void excluir() {
        int id = console.lerInteiro("ID do cliente: ");
        ClienteResponse atual = service.buscar(id);
        if (!console.confirmar("Excluir o cliente " + atual.nome() + "?")) {
            console.info("Operação cancelada.");
            return;
        }
        service.excluir(id);
        console.sucesso("Cliente excluído.");
    }

    private void criarAcesso() {
        int id = console.lerInteiro("ID do cliente: ");
        ClienteResponse atual = service.buscar(id);
        console.info("Criando acesso para " + atual.nome() + ".");
        AcessoRequest acesso = new AcessoRequest(
                console.lerTextoOpcional("E-mail de acesso: "),
                console.lerSenha("Senha (mín. 6 caracteres): "));
        service.criarAcesso(id, acesso);
        console.sucesso("Acesso criado. O cliente já pode entrar com este e-mail e senha.");
    }
}