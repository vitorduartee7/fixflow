package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.AcessoRequest;
import com.fixflow.fixflow.dto.TecnicoRequest;
import com.fixflow.fixflow.dto.TecnicoResponse;
import com.fixflow.fixflow.service.TecnicoService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MenuTecnicos extends SubMenu {

    private final TecnicoService service;

    public MenuTecnicos(Console console, TecnicoService service) {
        super(console);
        this.service = service;
        adicionar(1, "Listar técnicos", this::listar);
        adicionar(2, "Cadastrar técnico", this::cadastrar);
        adicionar(3, "Editar técnico", this::editar);
        adicionar(4, "Excluir técnico", this::excluir);
    }

    @Override
    protected String titulo() {
        return "TÉCNICOS";
    }

    private void listar() {
        List<TecnicoResponse> lista = service.listar();
        if (lista.isEmpty()) {
            console.info("Nenhum técnico cadastrado.");
            return;
        }
        console.tabela(
                new String[]{"ID", "Nome", "CPF", "Telefone", "Especialidade", "Contratação", "E-mail"},
                lista.stream().map(t -> new String[]{
                        String.valueOf(t.id()), t.nome(), t.cpf(), t.telefone(),
                        t.especialidade(), console.formatarData(t.dataContratacao()), t.email()}).toList());
    }

    private void cadastrar() {
        console.titulo("CADASTRAR TÉCNICO");
        TecnicoRequest request = new TecnicoRequest(
                console.lerTextoOpcional("Nome: "),
                console.lerTextoOpcional("CPF (somente números): "),
                console.lerTextoOpcional("Telefone com DDD: "),
                console.lerTextoOpcional("Especialidade (ex.: hardware, redes, software): "),
                console.data("Data de contratação (dd/MM/aaaa): "));
        AcessoRequest acesso = new AcessoRequest(
                console.lerTextoOpcional("E-mail de acesso: "),
                console.lerTexto("Senha (mín. 6 caracteres): "));
        TecnicoResponse criado = service.cadastrar(request, acesso);
        console.sucesso("Técnico cadastrado com o ID " + criado.id() + ".");
    }

    private void editar() {
        int id = console.lerInteiro("ID do técnico: ");
        TecnicoResponse atual = service.buscar(id);
        console.info("Pressione Enter para manter o valor atual.");
        TecnicoRequest request = new TecnicoRequest(
                console.textoOuAtual("Nome", atual.nome()),
                console.textoOuAtual("CPF", atual.cpf()),
                console.textoOuAtual("Telefone", atual.telefone()),
                console.textoOuAtual("Especialidade", atual.especialidade()),
                console.dataOuAtual("Data de contratação", atual.dataContratacao()));
        service.atualizar(id, request);
        console.sucesso("Técnico atualizado.");
    }

    private void excluir() {
        int id = console.lerInteiro("ID do técnico: ");
        TecnicoResponse atual = service.buscar(id);
        if (!console.confirmar("Excluir o técnico " + atual.nome() + "?")) {
            console.info("Operação cancelada.");
            return;
        }
        service.excluir(id);
        console.sucesso("Técnico excluído.");
    }
}