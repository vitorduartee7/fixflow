package com.fixflow.fixflow;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static com.fixflow.fixflow.model.StatusOrdem.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrdemServicoIntegrationTest {

    @Autowired OrdemServicoService ordemService;
    @Autowired ClienteService clienteService;
    @Autowired TecnicoService tecnicoService;
    @Autowired EquipamentoService equipamentoService;
    @Autowired SessaoService sessao;

    private record Cenario(ClienteResponse cliente, EquipamentoResponse equipamento) {
    }

    @BeforeEach
    void limparSessao() {
        sessao.encerrar();
    }

    // ---------- apoio ----------

    private void logarComo(Perfil perfil, Integer idCliente, Integer idTecnico) {
        sessao.iniciar(new UsuarioLogado(0, "Teste", "teste@exemplo.com", perfil, idCliente, idTecnico));
    }

    private void logarAdmin() {
        logarComo(Perfil.ADMIN, null, null);
    }

    private void logarCliente(Cenario c) {
        logarComo(Perfil.CLIENTE, c.cliente().id(), null);
    }

    private void logarTecnico(TecnicoResponse t) {
        logarComo(Perfil.TECNICO, null, t.id());
    }

    private Cenario criarCenario(String cpf, String serie) {
        logarAdmin();
        ClienteResponse c = clienteService.cadastrar(
                new ClienteRequest("Cliente " + cpf, cpf, "82999990000", null, "Rua A, Centro"));
        EquipamentoResponse e = equipamentoService.cadastrar(
                new EquipamentoRequest("Notebook", "Dell", "Inspiron 15", serie), c.id());
        return new Cenario(c, e);
    }

    private TecnicoResponse criarTecnico(String cpf, String email) {
        logarAdmin();
        return tecnicoService.cadastrar(
                new TecnicoRequest("Técnico " + cpf, cpf, "82988880000", "Hardware", LocalDate.now().minusYears(1)),
                new AcessoRequest(email, "segredo123"));
    }

    private OrdemResumoResponse abrirComoCliente(Cenario c, String descricao) {
        logarCliente(c);
        return ordemService.abrir(new AberturaOrdemRequest(c.equipamento().id(), descricao));
    }

    // ---------- testes ----------

    @Test
    void clienteAbreOrdemSomenteParaOsProprios() {
        Cenario a = criarCenario("12345678909", "SERIE-OS-A1");
        Cenario b = criarCenario("98765432100", "SERIE-OS-B1");

        OrdemResumoResponse ordem = abrirComoCliente(a, "Não liga");

        assertThat(ordem.status()).isEqualTo(ABERTA);
        assertThat(ordem.nomeTecnico()).isNull();
        assertThat(ordem.valorTotal()).isEqualByComparingTo("0");
        assertThat(ordemService.detalhar(ordem.id()).historico())
                .extracting(HistoricoResponse::status).containsExactly(ABERTA);

        assertThatThrownBy(() -> ordemService.abrir(new AberturaOrdemRequest(b.equipamento().id(), "Teste")))
                .hasMessageContaining("Equipamento não encontrado");
        assertThatThrownBy(() -> ordemService.abrir(new AberturaOrdemRequest(a.equipamento().id(), "De novo")))
                .hasMessageContaining("em aberto");
        assertThatThrownBy(() -> ordemService.abrir(new AberturaOrdemRequest(a.equipamento().id(), " ")))
                .hasMessageContaining("Descrição do problema é obrigatória");

        logarComo(Perfil.TECNICO, null, -1);
        assertThatThrownBy(() -> ordemService.abrir(new AberturaOrdemRequest(a.equipamento().id(), "Teste")))
                .hasMessageContaining("Acesso negado");
    }

    @Test
    void soUmTecnicoAceitaAOrdem() {
        Cenario a = criarCenario("12345678909", "SERIE-OS-A1");
        TecnicoResponse t1 = criarTecnico("11122233347", "tec1.os@exemplo.com");
        TecnicoResponse t2 = criarTecnico("55566677788", "tec2.os@exemplo.com");
        OrdemResumoResponse ordem = abrirComoCliente(a, "Não liga");

        logarTecnico(t2);
        assertThat(ordemService.listarDisponiveis()).extracting(OrdemResumoResponse::id).contains(ordem.id());
        assertThat(equipamentoService.listar()).isEmpty(); // ainda não é uma ordem dele

        OrdemResumoResponse aceita = ordemService.aceitar(ordem.id());
        assertThat(aceita.status()).isEqualTo(EM_ANDAMENTO);
        assertThat(aceita.nomeTecnico()).isEqualTo(t2.nome());
        assertThat(ordemService.listar()).extracting(OrdemResumoResponse::id).containsExactly(ordem.id());
        assertThat(equipamentoService.listar()).extracting(EquipamentoResponse::id)
                .containsExactly(a.equipamento().id());
        assertThat(ordemService.detalhar(ordem.id()).historico())
                .extracting(HistoricoResponse::status).containsExactly(ABERTA, EM_ANDAMENTO);

        logarTecnico(t1);
        assertThat(ordemService.listarDisponiveis()).extracting(OrdemResumoResponse::id).doesNotContain(ordem.id());
        assertThatThrownBy(() -> ordemService.aceitar(ordem.id()))
                .hasMessageContaining("não está mais disponível");

        logarCliente(a);
        assertThatThrownBy(() -> ordemService.aceitar(ordem.id()))
                .hasMessageContaining("Acesso negado");
    }

    @Test
    void statusSegueTransicoesERegistraHistorico() {
        Cenario a = criarCenario("12345678909", "SERIE-OS-A1");
        TecnicoResponse t = criarTecnico("11122233345", "tec1.os@exemplo.com");
        OrdemResumoResponse ordem = abrirComoCliente(a, "Não liga");

        assertThatThrownBy(() -> ordemService.atualizarStatus(ordem.id(), CANCELADA))
                .hasMessageContaining("Acesso negado"); // cliente não altera status

        logarTecnico(t);
        ordemService.aceitar(ordem.id());
        assertThatThrownBy(() -> ordemService.atualizarStatus(ordem.id(), ABERTA))
                .hasMessageContaining("Não é possível mudar");

        ordemService.atualizarStatus(ordem.id(), AGUARDANDO_PECA);
        ordemService.atualizarStatus(ordem.id(), EM_ANDAMENTO);
        OrdemResumoResponse concluida = ordemService.atualizarStatus(ordem.id(), CONCLUIDA);

        assertThat(concluida.dataConclusao()).isEqualTo(LocalDate.now());
        assertThat(ordemService.detalhar(ordem.id()).historico())
                .extracting(HistoricoResponse::status)
                .containsExactly(ABERTA, EM_ANDAMENTO, AGUARDANDO_PECA, EM_ANDAMENTO, CONCLUIDA);
        assertThatThrownBy(() -> ordemService.atualizarStatus(ordem.id(), EM_ANDAMENTO))
                .hasMessageContaining("Não é possível mudar");
        assertThat(ordemService.statusDisponiveis(ordem.id())).isEmpty();
    }

    @Test
    void servicosAtualizamOTotalDaOrdem() {
        Cenario a = criarCenario("12345678909", "SERIE-OS-A1");
        TecnicoResponse t1 = criarTecnico("11122233346", "tec1.os@exemplo.com");
        TecnicoResponse t2 = criarTecnico("55566677788", "tec2.os@exemplo.com");
        OrdemResumoResponse ordem = abrirComoCliente(a, "Não liga");

        ServicoRequest fonte = new ServicoRequest("Troca de fonte", new BigDecimal("100.50"), null);
        ServicoRequest limpeza = new ServicoRequest("Limpeza", new BigDecimal("50.00"), null);

        logarTecnico(t1);
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(), fonte))
                .hasMessageContaining("responsável"); // ainda não aceitou

        logarAdmin();
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(), fonte))
                .hasMessageContaining("em andamento"); // ordem ainda aberta

        logarTecnico(t1);
        ordemService.aceitar(ordem.id());
        ordemService.registrarServico(ordem.id(), fonte);
        OrdemResumoResponse comDois = ordemService.registrarServico(ordem.id(), limpeza);
        assertThat(comDois.valorTotal()).isEqualByComparingTo("150.50");

        Integer idFonte = ordemService.detalhar(ordem.id()).servicos().get(0).id();
        assertThat(ordemService.removerServico(idFonte).valorTotal()).isEqualByComparingTo("50.00");

        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(),
                new ServicoRequest("Teste", new BigDecimal("-1"), null)))
                .hasMessageContaining("Valor não pode ser negativo");
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(),
                new ServicoRequest("Teste", new BigDecimal("10"), LocalDate.now().plusDays(1))))
                .hasMessageContaining("futura");

        logarTecnico(t2);
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(), limpeza))
                .hasMessageContaining("não encontrada"); // ordem de outro técnico

        logarCliente(a);
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(), limpeza))
                .hasMessageContaining("Acesso negado");

        logarTecnico(t1);
        ordemService.atualizarStatus(ordem.id(), CONCLUIDA);
        assertThatThrownBy(() -> ordemService.registrarServico(ordem.id(), limpeza))
                .hasMessageContaining("em andamento");
    }

    @Test
    void visibilidadePorPerfilEAcoesDoAdmin() {
        Cenario a = criarCenario("12345678909", "SERIE-OS-A1");
        Cenario b = criarCenario("98765432100", "SERIE-OS-B1");
        Cenario c = criarCenario("11122233344", "SERIE-OS-C1");
        OrdemResumoResponse oa = abrirComoCliente(a, "Problema A");
        OrdemResumoResponse ob = abrirComoCliente(b, "Problema B");

        logarCliente(a);
        assertThat(ordemService.listar()).extracting(OrdemResumoResponse::id).containsExactly(oa.id());
        assertThatThrownBy(() -> ordemService.detalhar(ob.id())).hasMessageContaining("não encontrada");

        logarAdmin();
        assertThat(ordemService.listar()).extracting(OrdemResumoResponse::id).contains(oa.id(), ob.id());

        OrdemResumoResponse oc = ordemService.abrir(new AberturaOrdemRequest(c.equipamento().id(), "Aberta pelo balcão"));
        assertThat(oc.nomeCliente()).isEqualTo(c.cliente().nome());

        assertThatThrownBy(() -> ordemService.atualizarStatus(oa.id(), EM_ANDAMENTO))
                .hasMessageContaining("técnico"); // só o aceite tira a ordem de "aberta"
        assertThat(ordemService.statusDisponiveis(oa.id())).containsExactly(CANCELADA);

        OrdemResumoResponse cancelada = ordemService.atualizarStatus(oa.id(), CANCELADA);
        assertThat(cancelada.status()).isEqualTo(CANCELADA);
        assertThat(ordemService.detalhar(oa.id()).historico())
                .extracting(HistoricoResponse::status).containsExactly(ABERTA, CANCELADA);
    }
}