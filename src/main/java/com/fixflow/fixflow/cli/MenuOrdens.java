package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.StatusOrdem;
import com.fixflow.fixflow.service.EquipamentoService;
import com.fixflow.fixflow.service.OrdemServicoService;
import com.fixflow.fixflow.service.SessaoService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MenuOrdens extends SubMenu {

    private final OrdemServicoService service;
    private final EquipamentoService equipamentoService;
    private final SessaoService sessao;

    public MenuOrdens(Console console, OrdemServicoService service,
                      EquipamentoService equipamentoService, SessaoService sessao) {
        super(console);
        this.service = service;
        this.equipamentoService = equipamentoService;
        this.sessao = sessao;

        adicionar(1, "Listar ordens", this::listar);
        adicionar(2, "Ver detalhes de uma ordem", this::detalhes);
        adicionar(3, "Acompanhar histórico de uma ordem", this::linhaDoTempo);
        adicionar(4, "Abrir ordem de serviço", this::abrirOrdem, this::podeAbrir);
        adicionar(5, "Ver ordens abertas disponíveis", this::listarDisponiveis, this::isTecnico);
        adicionar(6, "Aceitar ordem", this::aceitar, this::isTecnico);
        adicionar(7, "Atualizar status", this::atualizarStatus, this::podeOperar);
        adicionar(8, "Registrar serviço realizado", this::registrarServico, this::podeOperar);
        adicionar(9, "Remover serviço registrado", this::removerServico, this::podeOperar);
    }

    @Override
    protected String titulo() {
        return sessao.getPerfil() == Perfil.CLIENTE ? "MINHAS ORDENS DE SERVIÇO" : "ORDENS DE SERVIÇO";
    }

    private boolean isTecnico() {
        return sessao.getPerfil() == Perfil.TECNICO;
    }

    private boolean podeAbrir() {
        return sessao.getPerfil() != Perfil.TECNICO;
    }

    private boolean podeOperar() {
        return sessao.getPerfil() != Perfil.CLIENTE;
    }

    private void listar() {
        imprimirOrdens(service.listar(), "Nenhuma ordem de serviço encontrada.");
    }

    private void listarDisponiveis() {
        imprimirOrdens(service.listarDisponiveis(), "Nenhuma ordem aberta aguardando técnico.");
    }

    private void imprimirOrdens(List<OrdemResumoResponse> lista, String mensagemVazia) {
        if (lista.isEmpty()) {
            console.info(mensagemVazia);
            return;
        }
        console.tabela(
                new String[]{"ID", "Abertura", "Status", "Cliente", "Equipamento", "Técnico", "Total"},
                lista.stream().map(o -> new String[]{
                        String.valueOf(o.id()),
                        console.formatarData(o.dataAbertura()),
                        o.status().getRotulo(),
                        o.nomeCliente(),
                        o.equipamento(),
                        o.nomeTecnico(),
                        console.formatarMoeda(o.valorTotal())}).toList());
    }

    private void detalhes() {
        int id = console.lerInteiro("ID da ordem: ");
        OrdemDetalheResponse d = service.detalhar(id);
        OrdemResumoResponse r = d.resumo();

        console.titulo("ORDEM #" + r.id() + " - " + r.status().getRotulo());
        console.info("Cliente:      " + r.nomeCliente());
        console.info("Equipamento:  " + r.equipamento() + " (série " + d.numeroSerie() + ")");
        console.info("Técnico:      " + (r.nomeTecnico() != null ? r.nomeTecnico() : "aguardando um técnico aceitar"));
        console.info("Aberta em:    " + console.formatarData(r.dataAbertura()));
        if (r.dataConclusao() != null) {
            console.info("Concluída em: " + console.formatarData(r.dataConclusao()));
        }
        console.info("Problema:     " + d.descricaoProblema());
        if (d.servicos().isEmpty()) {
            console.info("Serviços:     nenhum registrado");
        } else {
            console.info("Serviços realizados:");
            imprimirServicos(d.servicos());
        }
        console.info("Valor total:  " + console.formatarMoeda(r.valorTotal()));
    }

    private void imprimirServicos(List<ServicoResponse> servicos) {
        console.tabela(
                new String[]{"ID", "Descrição", "Data", "Valor"},
                servicos.stream().map(s -> new String[]{
                        String.valueOf(s.id()),
                        s.descricao(),
                        console.formatarData(s.dataExecucao()),
                        console.formatarMoeda(s.valor())}).toList());
    }

    private void linhaDoTempo() {
        int id = console.lerInteiro("ID da ordem: ");
        OrdemDetalheResponse d = service.detalhar(id);

        console.titulo("LINHA DO TEMPO - ORDEM #" + d.resumo().id() + " (" + d.resumo().equipamento() + ")");
        for (HistoricoResponse h : d.historico()) {
            console.info(console.formatarDataHora(h.dataHora()) + "  -  " + h.status().getRotulo());
        }
    }

    private void abrirOrdem() {
        console.titulo("ABRIR ORDEM DE SERVIÇO");

        List<EquipamentoResponse> equipamentos = equipamentoService.listar();
        if (equipamentos.isEmpty()) {
            console.info("Nenhum equipamento cadastrado. Cadastre um equipamento antes de abrir uma ordem.");
            return;
        }
        boolean admin = sessao.getPerfil() == Perfil.ADMIN;
        equipamentos.forEach(e -> console.info(e.id() + " - " + e.tipo() + " " + e.marca() + " "
                + e.modelo() + " (série " + e.numeroSerie() + ")" + (admin ? " | " + e.nomeCliente() : "")));

        AberturaOrdemRequest request = new AberturaOrdemRequest(
                console.lerInteiro("ID do equipamento: "),
                console.lerTextoOpcional("Descreva o problema: "));
        OrdemResumoResponse ordem = service.abrir(request);
        console.sucesso("Ordem #" + ordem.id() + " aberta. Agora é só aguardar um técnico aceitar.");
    }

    private void aceitar() {
        List<OrdemResumoResponse> disponiveis = service.listarDisponiveis();
        if (disponiveis.isEmpty()) {
            console.info("Nenhuma ordem aberta aguardando técnico.");
            return;
        }
        imprimirOrdens(disponiveis, "");
        int id = console.lerInteiro("ID da ordem que deseja aceitar: ");
        OrdemResumoResponse ordem = service.aceitar(id);
        console.sucesso("Ordem #" + ordem.id() + " aceita. Status: " + ordem.status().getRotulo() + ".");
    }

    private void atualizarStatus() {
        int id = console.lerInteiro("ID da ordem: ");
        List<StatusOrdem> opcoes = service.statusDisponiveis(id);
        if (opcoes.isEmpty()) {
            console.info("Esta ordem não aceita mais alterações de status.");
            return;
        }

        int escolha = console.escolher("Novo status:", opcoes.stream().map(StatusOrdem::getRotulo).toList());
        if (escolha < 0) {
            console.info("Operação cancelada.");
            return;
        }
        StatusOrdem destino = opcoes.get(escolha);
        if (destino == StatusOrdem.CANCELADA && !console.confirmar("Cancelar a ordem #" + id + "?")) {
            console.info("Operação cancelada.");
            return;
        }

        OrdemResumoResponse ordem = service.atualizarStatus(id, destino);
        console.sucesso("Status atualizado para " + ordem.status().getRotulo() + ".");
    }

    private void registrarServico() {
        int id = console.lerInteiro("ID da ordem: ");
        ServicoRequest request = new ServicoRequest(
                console.lerTextoOpcional("Descrição do serviço: "),
                console.lerDecimal("Valor (ex.: 150,00): "),
                console.dataOuHoje("Data de execução (dd/MM/aaaa) [hoje]: "));
        OrdemResumoResponse ordem = service.registrarServico(id, request);
        console.sucesso("Serviço registrado. Total da ordem: " + console.formatarMoeda(ordem.valorTotal()));
    }

    private void removerServico() {
        int idOrdem = console.lerInteiro("ID da ordem: ");
        OrdemDetalheResponse d = service.detalhar(idOrdem);
        if (d.servicos().isEmpty()) {
            console.info("Esta ordem não tem serviços registrados.");
            return;
        }
        imprimirServicos(d.servicos());

        int idServico = console.lerInteiro("ID do serviço a remover: ");
        if (!console.confirmar("Remover o serviço " + idServico + "?")) {
            console.info("Operação cancelada.");
            return;
        }
        OrdemResumoResponse ordem = service.removerServico(idServico);
        console.sucesso("Serviço removido. Total da ordem: " + console.formatarMoeda(ordem.valorTotal()));
    }
}