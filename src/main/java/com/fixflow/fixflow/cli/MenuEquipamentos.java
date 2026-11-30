package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.ClienteResponse;
import com.fixflow.fixflow.dto.EquipamentoRequest;
import com.fixflow.fixflow.dto.EquipamentoResponse;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.service.ClienteService;
import com.fixflow.fixflow.service.EquipamentoService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class MenuEquipamentos extends SubMenu {

    private final EquipamentoService service;
    private final ClienteService clienteService;
    private final SessaoService sessao;

    public MenuEquipamentos(Console console, EquipamentoService service,
                            ClienteService clienteService, SessaoService sessao) {
        super(console);
        this.service = service;
        this.clienteService = clienteService;
        this.sessao = sessao;
        adicionar(1, "Listar equipamentos", this::listar);
        adicionar(2, "Cadastrar equipamento", this::cadastrar, this::temAcesso);
        adicionar(3, "Editar equipamento", this::editar, this::temAcesso);
        adicionar(4, "Excluir equipamento", this::excluir, this::temAcesso);
        adicionar(5, "Registrar entrada do equipamento na empresa", this::registrarEntrada, this::isAdmin);
    }

    @Override
    protected String titulo() {
        return switch (sessao.getPerfil()) {
            case ADMIN -> "EQUIPAMENTOS";
            case CLIENTE -> "MEUS EQUIPAMENTOS";
            case TECNICO -> "EQUIPAMENTOS DAS MINHAS ORDENS";
        };
    }

    private boolean isAdmin() {
        return sessao.getPerfil() == Perfil.ADMIN;
    }

    private void listar() {
        List<EquipamentoResponse> lista = service.listar();
        if (lista.isEmpty()) {
            console.info("Nenhum equipamento cadastrado.");
            return;
        }
        boolean admin = sessao.getPerfil() != Perfil.CLIENTE;
        String[] cabecalhos = admin
                ? new String[]{"ID", "Tipo", "Marca", "Modelo", "Nº de série", "Entrada", "Cliente"}
                : new String[]{"ID", "Tipo", "Marca", "Modelo", "Nº de série", "Entrada"};
        console.tabela(cabecalhos, lista.stream().map(e -> linha(e, admin)).toList());
    }

    private String[] linha(EquipamentoResponse e, boolean admin) {
        String entrada = e.dataEntrada() == null ? "Aguardando" : console.formatarData(e.dataEntrada());
        return admin
                ? new String[]{String.valueOf(e.id()), e.tipo(), e.marca(), e.modelo(),
                e.numeroSerie(), entrada, e.nomeCliente()}
                : new String[]{String.valueOf(e.id()), e.tipo(), e.marca(), e.modelo(),
                e.numeroSerie(), entrada};
    }

    private void cadastrar() {
        console.titulo("CADASTRAR EQUIPAMENTO");

        Integer idCliente = null;
        if (isAdmin()) {
            List<ClienteResponse> clientes = clienteService.listar();
            if (clientes.isEmpty()) {
                throw new RegraNegocioException("Cadastre um cliente antes de cadastrar equipamentos.");
            }
            clientes.forEach(c -> console.info(c.id() + " - " + c.nome()));
            idCliente = console.lerInteiro("ID do cliente dono do equipamento: ");
        }

        EquipamentoRequest request = new EquipamentoRequest(
                console.lerTextoOpcional("Tipo (ex.: notebook, impressora, desktop): "),
                console.lerTextoOpcional("Marca: "),
                console.lerTextoOpcional("Modelo: "),
                console.lerTextoOpcional("Número de série: "));
        EquipamentoResponse criado = service.cadastrar(request, idCliente);
        console.sucesso("Equipamento cadastrado com o ID " + criado.id() + ".");
    }

    private void editar() {
        int id = console.lerInteiro("ID do equipamento: ");
        EquipamentoResponse atual = service.buscar(id);
        console.info("Pressione Enter para manter o valor atual.");
        EquipamentoRequest request = new EquipamentoRequest(
                console.textoOuAtual("Tipo", atual.tipo()),
                console.textoOuAtual("Marca", atual.marca()),
                console.textoOuAtual("Modelo", atual.modelo()),
                console.textoOuAtual("Número de série", atual.numeroSerie()));
        service.atualizar(id, request);
        console.sucesso("Equipamento atualizado.");
    }

    private void excluir() {
        int id = console.lerInteiro("ID do equipamento: ");
        EquipamentoResponse atual = service.buscar(id);
        if (!console.confirmar("Excluir o equipamento " + atual.tipo() + " " + atual.marca()
                + " " + atual.modelo() + "?")) {
            console.info("Operação cancelada.");
            return;
        }
        service.excluir(id);
        console.sucesso("Equipamento excluído.");
    }

    private void registrarEntrada() {
        int id = console.lerInteiro("ID do equipamento: ");
        LocalDate data = console.dataOuHoje("Data de entrada (dd/MM/aaaa) [hoje]: ");
        service.registrarEntrada(id, data);
        console.sucesso("Entrada registrada.");
    }

    private boolean temAcesso() {
        return sessao.getPerfil() != Perfil.TECNICO;
    }
}