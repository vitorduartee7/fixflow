package com.fixflow.fixflow;

import com.fixflow.fixflow.dto.CadastroClienteRequest;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;
import com.fixflow.fixflow.repository.UsuarioRepository;
import com.fixflow.fixflow.service.AuthService;
import com.fixflow.fixflow.service.SessaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceIntegrationTest {

    @Autowired AuthService auth;
    @Autowired SessaoService sessao;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void limparSessao() {
        sessao.encerrar();
    }

    private CadastroClienteRequest dtoValido() {
        return new CadastroClienteRequest(
                "Maria Teste", "529.982.247-25", "(82) 99999-0000",
                "  Maria.Auth@Exemplo.com ", "Rua A, Centro", "segredo123");
    }

    @Test
    void cadastraClienteNormalizandoDadosEGuardandoHash() {
        auth.cadastrarCliente(dtoValido());

        Usuario u = usuarios.findByEmail("maria.auth@exemplo.com").orElseThrow();
        assertThat(u.getPerfil()).isEqualTo(Perfil.CLIENTE);
        assertThat(u.getCliente().getCpfCnpj()).isEqualTo("52998224725");
        assertThat(u.getCliente().getTelefone()).isEqualTo("82999990000");
        assertThat(u.getSenhaHash()).isNotEqualTo("segredo123");
        assertThat(encoder.matches("segredo123", u.getSenhaHash())).isTrue();
    }

    @Test
    void loginCorretoIniciaSessaoELogoutEncerra() {
        auth.cadastrarCliente(dtoValido());

        auth.login("MARIA.auth@exemplo.com", "segredo123");

        assertThat(sessao.estaLogado()).isTrue();
        assertThat(sessao.getPerfil()).isEqualTo(Perfil.CLIENTE);
        assertThat(sessao.getUsuario().idCliente()).isNotNull();
        assertThat(sessao.getUsuario().idTecnico()).isNull();

        auth.logout();
        assertThat(sessao.estaLogado()).isFalse();
    }

    @Test
    void loginComSenhaErradaOuEmailInexistenteFalhaComMesmaMensagem() {
        auth.cadastrarCliente(dtoValido());

        assertThatThrownBy(() -> auth.login("maria.auth@exemplo.com", "errada"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("E-mail ou senha inválidos.");
        assertThatThrownBy(() -> auth.login("nao.existe@exemplo.com", "segredo123"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("E-mail ou senha inválidos.");
        assertThat(sessao.estaLogado()).isFalse();
    }

    @Test
    void rejeitaEmailEDocumentoDuplicados() {
        auth.cadastrarCliente(dtoValido());

        CadastroClienteRequest mesmoEmail = new CadastroClienteRequest(
                "Outra", "11144477735", "82988880000",
                "maria.auth@exemplo.com", "Rua B, Farol", "segredo123");
        assertThatThrownBy(() -> auth.cadastrarCliente(mesmoEmail))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("e-mail");

        CadastroClienteRequest mesmoDocumento = new CadastroClienteRequest(
                "Outra", "52998224725", "82988880000",
                "outra.auth@exemplo.com", "Rua B, Farol", "segredo123");
        assertThatThrownBy(() -> auth.cadastrarCliente(mesmoDocumento))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("CPF/CNPJ");
    }

    @Test
    void validaCamposDoCadastro() {
        CadastroClienteRequest invalido = new CadastroClienteRequest(
                "", "123", "999", "sem-arroba", null, "123");

        assertThatThrownBy(() -> auth.cadastrarCliente(invalido))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Nome é obrigatório.")
                .hasMessageContaining("CPF/CNPJ deve ter 11 ou 14 dígitos.")
                .hasMessageContaining("Telefone deve ter 10 ou 11 dígitos")
                .hasMessageContaining("E-mail inválido.")
                .hasMessageContaining("Endereço é obrigatório.")
                .hasMessageContaining("Senha deve ter entre 6 e 72 caracteres.");
    }

    @Test
    void criaAdminSemVinculoEBarraEmailRepetido() {
        auth.criarAdmin("Admin Teste", "admin.auth.teste@exemplo.com", "admin123");

        Usuario admin = usuarios.findByEmail("admin.auth.teste@exemplo.com").orElseThrow();
        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
        assertThat(admin.getCliente()).isNull();
        assertThat(admin.getTecnico()).isNull();

        assertThatThrownBy(() -> auth.criarAdmin("Outro", "admin.auth.teste@exemplo.com", "admin123"))
                .isInstanceOf(RegraNegocioException.class);
    }
}