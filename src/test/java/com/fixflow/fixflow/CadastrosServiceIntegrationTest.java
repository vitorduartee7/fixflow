package com.fixflow.fixflow;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Cliente;
import com.fixflow.fixflow.model.Equipamento;
import com.fixflow.fixflow.model.OrdemServico;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;
import com.fixflow.fixflow.repository.ClienteRepository;
import com.fixflow.fixflow.repository.EquipamentoRepository;
import com.fixflow.fixflow.repository.OrdemServicoRepository;
import com.fixflow.fixflow.repository.UsuarioRepository;
import com.fixflow.fixflow.service.ClienteService;
import com.fixflow.fixflow.service.EquipamentoService;
import com.fixflow.fixflow.service.SessaoService;
import com.fixflow.fixflow.service.TecnicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CadastrosServiceIntegrationTest {

    @Autowired ClienteService clienteService;
    @Autowired TecnicoService tecnicoService;
    @Autowired EquipamentoService equipamentoService;
    @Autowired SessaoService sessao;
    @Autowired UsuarioRepository usuarios;
    @Autowired ClienteRepository clientesRepo;
    @Autowired EquipamentoRepository equipamentosRepo;
    @Autowired OrdemServicoRepository ordens;

    @BeforeEach
    void limparSessao() {
        sessao.encerrar();
    }

    private void logarComo(Perfil perfil, Integer idCliente, Integer idTecnico) {
        sessao.iniciar(new UsuarioLogado(0, "Teste", "teste@exemplo.com", perfil, idCliente, idTecnico));
    }

    private void logarAdmin() {
        logarComo(Perfil.ADMIN, null, null);
    }

    private ClienteRequest clienteRequest(String cpf) {
        return new ClienteRequest("Cliente " + cpf, cpf, "82999990000", null, "Rua A, Centro");
    }

    private EquipamentoRequest equipRequest(String serie) {
        return new EquipamentoRequest("Notebook", "Dell", "Inspiron 15", serie);
    }

    @Test
    void somenteAdminGerenciaClientes() {
        logarComo(Perfil.CLIENTE, 1, null);
        assertThatThrownBy(() -> clienteService.listar())
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Acesso negado");
        assertThatThrownBy(() -> clienteService.cadastrar(clienteRequest("12345678909")))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Acesso negado");

        logarComo(Perfil.TECNICO, null, 1);
        assertThatThrownBy(() -> clienteService.listar())
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("Acesso negado");
    }

    @Test
    void adminCadastraClienteDeBalcaoECriaAcessoDepois() {
        logarAdmin();
        ClienteResponse c = clienteService.cadastrar(clienteRequest("12345678909"));
        assertThat(c.temAcesso()).isFalse();

        clienteService.criarAcesso(c.id(), new AcessoRequest("balcao.teste@exemplo.com", "segredo123"));

        assertThat(clienteService.buscar(c.id()).temAcesso()).isTrue();
        Usuario u = usuarios.findByEmail("balcao.teste@exemplo.com").orElseThrow();
        assertThat(u.getPerfil()).isEqualTo(Perfil.CLIENTE);

        assertThatThrownBy(() -> clienteService.criarAcesso(c.id(),
                new AcessoRequest("outro.teste@exemplo.com", "segredo123")))
                .hasMessageContaining("já possui acesso");
        assertThatThrownBy(() -> clienteService.cadastrar(clienteRequest("12345678909")))
                .hasMessageContaining("CPF/CNPJ");
    }

    @Test
    void excluirClienteRespeitaVinculos() {
        logarAdmin();
        ClienteResponse comEquipamento = clienteService.cadastrar(clienteRequest("12345678909"));
        equipamentoService.cadastrar(equipRequest("SERIE-CAD-001"), comEquipamento.id());
        assertThatThrownBy(() -> clienteService.excluir(comEquipamento.id()))
                .hasMessageContaining("equipamentos");

        ClienteResponse livre = clienteService.cadastrar(clienteRequest("98765432100"));
        clienteService.criarAcesso(livre.id(), new AcessoRequest("livre.teste@exemplo.com", "segredo123"));
        clienteService.excluir(livre.id());

        assertThat(clientesRepo.existsById(livre.id())).isFalse();
        assertThat(usuarios.existsByEmail("livre.teste@exemplo.com")).isFalse();
    }

    @Test
    void adminCadastraTecnicoComAcesso() {
        logarAdmin();
        TecnicoRequest form = new TecnicoRequest("Técnico Teste", "11122233344", "82988880000",
                "Hardware", LocalDate.now().minusYears(1));

        TecnicoResponse t = tecnicoService.cadastrar(form, new AcessoRequest("tec.cad.teste@exemplo.com", "segredo123"));

        Usuario u = usuarios.findByEmail("tec.cad.teste@exemplo.com").orElseThrow();
        assertThat(u.getPerfil()).isEqualTo(Perfil.TECNICO);
        assertThat(u.getTecnico().getId()).isEqualTo(t.id());
        assertThat(t.email()).isEqualTo("tec.cad.teste@exemplo.com");

        assertThatThrownBy(() -> tecnicoService.cadastrar(form,
                new AcessoRequest("outro.tec.teste@exemplo.com", "segredo123")))
                .hasMessageContaining("CPF");

        TecnicoRequest futuro = new TecnicoRequest("Futuro", "55566677788", "82977770000",
                "Redes", LocalDate.now().plusDays(1));
        assertThatThrownBy(() -> tecnicoService.cadastrar(futuro,
                new AcessoRequest("futuro.teste@exemplo.com", "segredo123")))
                .hasMessageContaining("não pode ser futura");
    }

    @Test
    void clienteSoEnxergaEGerenciaOsProprios() {
        logarAdmin();
        ClienteResponse a = clienteService.cadastrar(clienteRequest("12345678909"));
        ClienteResponse b = clienteService.cadastrar(clienteRequest("98765432100"));
        EquipamentoResponse deB = equipamentoService.cadastrar(equipRequest("SERIE-B-001"), b.id());

        logarComo(Perfil.CLIENTE, a.id(), null);
        // o id do cliente informado é ignorado: o equipamento é sempre do cliente logado
        EquipamentoResponse deA = equipamentoService.cadastrar(equipRequest("SERIE-A-001"), b.id());
        assertThat(deA.idCliente()).isEqualTo(a.id());
        assertThat(equipamentoService.listar()).extracting(EquipamentoResponse::id).containsExactly(deA.id());

        assertThatThrownBy(() -> equipamentoService.atualizar(deB.id(), equipRequest("SERIE-X-001")))
                .hasMessageContaining("não encontrado");
        assertThatThrownBy(() -> equipamentoService.excluir(deB.id()))
                .hasMessageContaining("não encontrado");
        assertThatThrownBy(() -> equipamentoService.cadastrar(equipRequest("serie-a-001"), null))
                .hasMessageContaining("número de série");

        // Na Fase 5 o técnico passa a ver os equipamentos das suas ordens; atualize este trecho.
        logarComo(Perfil.TECNICO, null, 1);
        assertThatThrownBy(() -> equipamentoService.listar()).hasMessageContaining("Acesso negado");
    }

    @Test
    void somenteAdminRegistraEntradaDoEquipamento() {
        logarAdmin();
        ClienteResponse c = clienteService.cadastrar(clienteRequest("12345678909"));
        EquipamentoResponse e = equipamentoService.cadastrar(equipRequest("SERIE-ENT-001"), c.id());
        assertThat(e.dataEntrada()).isNull();

        EquipamentoResponse recebido = equipamentoService.registrarEntrada(e.id(), null);
        assertThat(recebido.dataEntrada()).isEqualTo(LocalDate.now());
        assertThatThrownBy(() -> equipamentoService.registrarEntrada(e.id(), LocalDate.now().plusDays(1)))
                .hasMessageContaining("futura");

        logarComo(Perfil.CLIENTE, c.id(), null);
        assertThatThrownBy(() -> equipamentoService.registrarEntrada(e.id(), null))
                .hasMessageContaining("Acesso negado");
    }

    @Test
    void naoExcluiEquipamentoComOrdens() {
        logarAdmin();
        ClienteResponse c = clienteService.cadastrar(clienteRequest("12345678909"));
        EquipamentoResponse e = equipamentoService.cadastrar(equipRequest("SERIE-ORD-001"), c.id());

        Cliente cliente = clientesRepo.getReferenceById(c.id());
        Equipamento equipamento = equipamentosRepo.getReferenceById(e.id());
        OrdemServico ordem = new OrdemServico();
        ordem.setCliente(cliente);
        ordem.setEquipamento(equipamento);
        ordem.setDescricaoProblema("Não liga");
        ordens.saveAndFlush(ordem);

        assertThatThrownBy(() -> equipamentoService.excluir(e.id()))
                .hasMessageContaining("ordens");
    }
}