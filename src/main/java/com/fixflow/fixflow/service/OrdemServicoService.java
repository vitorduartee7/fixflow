package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.*;
import com.fixflow.fixflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Ciclo de vida da ordem de serviço. Regras de acesso (Quadro 2):
 * cliente abre e consulta as suas; técnico aceita, atualiza e registra serviços nas que aceitou;
 * admin consulta todas, abre em nome do cliente, atualiza status e registra serviços.
 */
@Service
@RequiredArgsConstructor
public class OrdemServicoService {

    private static final String ORDEM_NAO_ENCONTRADA = "Ordem de serviço não encontrada.";
    private static final String ORDEM_INDISPONIVEL = "Esta ordem não está mais disponível para aceite.";

    private final OrdemServicoRepository ordemServicoRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final TecnicoRepository tecnicoRepository;
    private final ServicoRealizadoRepository servicoRealizadoRepository;
    private final HistoricoStatusRepository historicoStatusRepository;
    private final PermissaoService permissao;
    private final ValidacaoService validacao;

    @Transactional(readOnly = true)
    public List<OrdemResumoResponse> listar() {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        List<OrdemServico> lista = switch (usuario.perfil()) {
            case ADMIN -> ordemServicoRepository.findAllByOrderByDataAberturaDesc();
            case CLIENTE -> ordemServicoRepository.findByClienteIdOrderByDataAberturaDesc(usuario.idCliente());
            case TECNICO -> ordemServicoRepository.findByTecnicoIdOrderByDataAberturaDesc(usuario.idTecnico());
        };
        return lista.stream().map(this::resumo).toList();
    }

    @Transactional(readOnly = true)
    public List<OrdemResumoResponse> listarDisponiveis() {
        permissao.exigirPerfil(Perfil.TECNICO);
        return ordemServicoRepository.findByStatusAndTecnicoIsNullOrderByDataAberturaAsc(StatusOrdem.ABERTA)
                .stream().map(this::resumo).toList();
    }

    @Transactional(readOnly = true)
    public OrdemDetalheResponse detalhar(Integer id) {
        OrdemServico ordem = carregarVisivel(id);
        List<ServicoResponse> listaServicos = servicoRealizadoRepository.findByOrdemIdOrderByDataExecucaoAscIdAsc(id).stream()
                .map(s -> new ServicoResponse(s.getId(), s.getDescricao(), s.getValor(), s.getDataExecucao()))
                .toList();
        List<HistoricoResponse> historico = historicoStatusRepository.findByOrdemIdOrderByDataHoraAscIdAsc(id).stream()
                .map(h -> new HistoricoResponse(h.getStatus(), h.getDataHora()))
                .toList();
        return new OrdemDetalheResponse(resumo(ordem), ordem.getDescricaoProblema(),
                ordem.getEquipamento().getNumeroSerie(), listaServicos, historico);
    }

    @Transactional(readOnly = true)
    public List<StatusOrdem> statusDisponiveis(Integer idOrdem) {
        OrdemServico ordem = verificarPermissao(idOrdem);
        return ordem.getStatus().proximos().stream()
                .filter(s -> ordem.getTecnico() != null || s == StatusOrdem.CANCELADA)
                .toList();
    }

    @Transactional
    public OrdemResumoResponse abrir(AberturaOrdemRequest entrada) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE);
        AberturaOrdemRequest request = entrada.normalizado();
        validacao.validar(request);

        Optional<Equipamento> encontrado = usuario.perfil() == Perfil.ADMIN
                ? equipamentoRepository.findById(request.idEquipamento())
                : equipamentoRepository.findByIdAndClienteId(request.idEquipamento(), usuario.idCliente());
        Equipamento equipamento = encontrado
                .orElseThrow(() -> new RegraNegocioException("Equipamento não encontrado."));

        if (ordemServicoRepository.existsByEquipamentoIdAndStatusIn(equipamento.getId(), StatusOrdem.ativos())) {
            throw new RegraNegocioException("Este equipamento já possui uma ordem de serviço em aberto.");
        }

        OrdemServico ordem = new OrdemServico();
        ordem.setCliente(equipamento.getCliente());
        ordem.setEquipamento(equipamento);
        ordem.setDescricaoProblema(request.descricaoProblema());
        ordemServicoRepository.save(ordem);

        registrarHistorico(ordem, StatusOrdem.ABERTA);
        return resumo(ordem);
    }

    @Transactional
    public OrdemResumoResponse aceitar(Integer idOrdem) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.TECNICO);

        OrdemServico ordem = ordemServicoRepository.findById(idOrdem)
                .orElseThrow(() -> new RegraNegocioException(ORDEM_NAO_ENCONTRADA));

        if (ordem.getTecnico() != null || ordem.getStatus() != StatusOrdem.ABERTA) {
            throw new RegraNegocioException(ORDEM_INDISPONIVEL);
        }

        Tecnico tecnico = tecnicoRepository.getReferenceById(usuario.idTecnico());
        if (ordemServicoRepository.aceitar(idOrdem, tecnico) == 0) {
            throw new RegraNegocioException(ORDEM_INDISPONIVEL);
        }

        OrdemServico aceita = ordemServicoRepository.findById(idOrdem).orElseThrow();
        registrarHistorico(aceita, StatusOrdem.EM_ANDAMENTO);
        return resumo(aceita);
    }

    @Transactional
    public OrdemResumoResponse atualizarStatus(Integer idOrdem, StatusOrdem status) {
        OrdemServico ordem = verificarPermissao(idOrdem);
        if (status == null) {
            throw new RegraNegocioException("Informe o novo status.");
        }

        StatusOrdem atual = ordem.getStatus();
        if (!atual.podeIrPara(status)) {
            throw new RegraNegocioException("Não é possível mudar de " + atual.getRotulo()
                    + " para " + status.getRotulo() + ".");
        }
        if (ordem.getTecnico() == null && status != StatusOrdem.CANCELADA) {
            throw new RegraNegocioException(
                    "A ordem ainda não possui técnico responsável; ela precisa ser aceita por um técnico.");
        }

        ordem.setStatus(status);
        if (status == StatusOrdem.CONCLUIDA) {
            ordem.setDataConclusao(LocalDate.now());
        }
        registrarHistorico(ordem, status);
        return resumo(ordem);
    }

    @Transactional
    public OrdemResumoResponse registrarServico(Integer idOrdem, ServicoRequest entrada) {
        OrdemServico ordem = verificarPermissao(idOrdem);
        ServicoRequest request = entrada.normalizado();
        validacao.validar(request);
        exigirEmAtendimento(ordem);

        LocalDate data = request.dataExecucao() != null ? request.dataExecucao() : LocalDate.now();
        if (data.isAfter(LocalDate.now())) {
            throw new RegraNegocioException("A data de execução não pode ser futura.");
        }
        if (data.isBefore(ordem.getDataAbertura())) {
            throw new RegraNegocioException("A data de execução não pode ser anterior à abertura da ordem.");
        }

        ServicoRealizado servico = new ServicoRealizado();
        servico.setOrdem(ordem);
        servico.setDescricao(request.descricao());
        servico.setValor(request.valor());
        servico.setDataExecucao(data);
        servicoRealizadoRepository.saveAndFlush(servico);

        recalcularTotal(ordem);
        return resumo(ordem);
    }

    @Transactional
    public OrdemResumoResponse removerServico(Integer idServico) {
        ServicoRealizado servico = servicoRealizadoRepository.findById(idServico)
                .orElseThrow(() -> new RegraNegocioException("Serviço não encontrado."));
        OrdemServico ordem = verificarPermissao(servico.getOrdem().getId());
        exigirEmAtendimento(ordem);

        servicoRealizadoRepository.delete(servico);
        servicoRealizadoRepository.flush();

        recalcularTotal(ordem);
        return resumo(ordem);
    }

    private OrdemServico carregarVisivel(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        OrdemServico ordem = ordemServicoRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException(ORDEM_NAO_ENCONTRADA));

        boolean visivel = switch (usuario.perfil()) {
            case ADMIN -> true;
            case CLIENTE -> ordem.getCliente().getId().equals(usuario.idCliente());
            case TECNICO -> ordem.getTecnico() == null
                    ? ordem.getStatus() == StatusOrdem.ABERTA
                    : ordem.getTecnico().getId().equals(usuario.idTecnico());
        };
        if (!visivel) {
            throw new RegraNegocioException(ORDEM_NAO_ENCONTRADA);
        }
        return ordem;
    }

    private OrdemServico verificarPermissao(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.TECNICO, Perfil.ADMIN);
        OrdemServico ordem = carregarVisivel(id);

        if (usuario.perfil() == Perfil.TECNICO
                && (ordem.getTecnico() == null || !ordem.getTecnico().getId().equals(usuario.idTecnico()))) {
            throw new RegraNegocioException("Você não é o técnico responsável por esta ordem.");
        }
        return ordem;
    }

    private void exigirEmAtendimento(OrdemServico ordem) {
        if (ordem.getStatus() != StatusOrdem.EM_ANDAMENTO
                && ordem.getStatus() != StatusOrdem.AGUARDANDO_PECA) {
            throw new RegraNegocioException(
                    "Só é possível alterar serviços de ordens em andamento ou aguardando peça.");
        }
    }

    private void recalcularTotal(OrdemServico ordem) {
        BigDecimal total = servicoRealizadoRepository.somarValorPorOrdem(ordem.getId());
        ordem.setValorTotal(total.setScale(2, RoundingMode.HALF_UP));
    }

    private void registrarHistorico(OrdemServico ordem, StatusOrdem status) {
        HistoricoStatus historico = new HistoricoStatus();
        historico.setOrdem(ordem);
        historico.setStatus(status);
        historicoStatusRepository.save(historico);
    }

    private OrdemResumoResponse resumo(OrdemServico o) {
        Equipamento e = o.getEquipamento();
        return new OrdemResumoResponse(
                o.getId(),
                o.getDataAbertura(),
                o.getDataConclusao(),
                o.getStatus(),
                o.getCliente().getNome(),
                e.getTipo() + " " + e.getMarca() + " " + e.getModelo(),
                o.getTecnico() != null ? o.getTecnico().getNome() : null,
                o.getValorTotal());
    }
}