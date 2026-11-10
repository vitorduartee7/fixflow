package com.fixflow.fixflow;

import com.fixflow.fixflow.model.*;
import com.fixflow.fixflow.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositoriesIntegrationTest {

    @Autowired ClienteRepository clientes;
    @Autowired TecnicoRepository tecnicos;
    @Autowired EquipamentoRepository equipamentos;
    @Autowired UsuarioRepository usuarios;
    @Autowired OrdemServicoRepository ordens;
    @Autowired ServicoRealizadoRepository servicos;
    @Autowired HistoricoStatusRepository historicos;

    private Cliente novoCliente() {
        Cliente c = new Cliente();
        c.setNome("Cliente Teste");
        c.setCpfCnpj("99999999999");
        c.setTelefone("82999990000");
        c.setEmail("cliente.teste@exemplo.com");
        c.setEndereco("Rua A, Centro, Maceió");
        return clientes.saveAndFlush(c);
    }

    private Equipamento novoEquipamento(Cliente dono) {
        Equipamento e = new Equipamento();
        e.setTipo("Notebook");
        e.setMarca("Dell");
        e.setModelo("Inspiron 15");
        e.setNumeroSerie("SERIE-TESTE-001");
        e.setCliente(dono);
        return equipamentos.saveAndFlush(e);
    }

    private Tecnico novoTecnico() {
        Tecnico t = new Tecnico();
        t.setNome("Técnico Teste");
        t.setCpf("88888888888");
        t.setTelefone("82988880000");
        t.setEspecialidade("Hardware");
        t.setDataContratacao(LocalDate.now().minusYears(1));
        return tecnicos.saveAndFlush(t);
    }

    private OrdemServico novaOrdem(Cliente c, Equipamento e) {
        OrdemServico o = new OrdemServico();
        o.setCliente(c);
        o.setEquipamento(e);
        o.setDescricaoProblema("Não liga");
        return ordens.saveAndFlush(o);
    }

    @Test
    void persisteFluxoCompleto() {
        Cliente cliente = novoCliente();
        Equipamento equipamento = novoEquipamento(cliente);
        Tecnico tecnico = novoTecnico();
        OrdemServico ordem = novaOrdem(cliente, equipamento);
        
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.ABERTA);
        assertThat(ordem.getDataAbertura()).isEqualTo(LocalDate.now());
        assertThat(ordem.getValorTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(ordem.getTecnico()).isNull();

        assertThat(ordens.findByStatusAndTecnicoIsNullOrderByDataAberturaAsc(StatusOrdem.ABERTA))
                .extracting(OrdemServico::getId)
                .contains(ordem.getId());

        ordem.setTecnico(tecnico);
        ordem.setStatus(StatusOrdem.EM_ANDAMENTO);
        ordens.saveAndFlush(ordem);

        for (StatusOrdem s : new StatusOrdem[]{StatusOrdem.ABERTA, StatusOrdem.EM_ANDAMENTO}) {
            HistoricoStatus h = new HistoricoStatus();
            h.setOrdem(ordem);
            h.setStatus(s);
            historicos.saveAndFlush(h);
        }
        assertThat(historicos.findByOrdemIdOrderByDataHoraAscIdAsc(ordem.getId()))
                .extracting(HistoricoStatus::getStatus)
                .containsExactly(StatusOrdem.ABERTA, StatusOrdem.EM_ANDAMENTO);

        for (String[] s : new String[][]{{"Troca de fonte", "100.50"}, {"Limpeza", "50.00"}}) {
            ServicoRealizado sr = new ServicoRealizado();
            sr.setOrdem(ordem);
            sr.setDescricao(s[0]);
            sr.setValor(new BigDecimal(s[1]));
            servicos.saveAndFlush(sr);
        }
        assertThat(servicos.somarValorPorOrdem(ordem.getId())).isEqualByComparingTo("150.50");

        Usuario u = new Usuario();
        u.setNome("Cliente Teste");
        u.setEmail("cliente.teste@exemplo.com");
        u.setSenhaHash("$2a$10$hashfalsoapenasparateste.................................");
        u.setPerfil(Perfil.CLIENTE);
        u.setCliente(cliente);
        usuarios.saveAndFlush(u);

        assertThat(usuarios.findByEmail("cliente.teste@exemplo.com")).isPresent();
        assertThat(u.getDataCadastro()).isNotNull();
    }

    @Test
    void bancoBarraOrdemEmAndamentoSemTecnico() {
        Cliente cliente = novoCliente();
        Equipamento equipamento = novoEquipamento(cliente);
        OrdemServico ordem = novaOrdem(cliente, equipamento);

        ordem.setStatus(StatusOrdem.EM_ANDAMENTO);

        assertThatThrownBy(() -> ordens.saveAndFlush(ordem))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bancoBarraEquipamentoDeOutroCliente() {
        Cliente dono = novoCliente();
        Equipamento equipamento = novoEquipamento(dono);

        Cliente outro = new Cliente();
        outro.setNome("Outro Cliente");
        outro.setCpfCnpj("77777777777");
        outro.setTelefone("82977770000");
        clientes.saveAndFlush(outro);

        OrdemServico ordem = new OrdemServico();
        ordem.setCliente(outro);
        ordem.setEquipamento(equipamento);
        ordem.setDescricaoProblema("Teste");

        assertThatThrownBy(() -> ordens.saveAndFlush(ordem))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}