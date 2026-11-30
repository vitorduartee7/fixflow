package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.CadastroClienteRequest;
import com.fixflow.fixflow.dto.NovaSenhaRequest;
import com.fixflow.fixflow.dto.UsuarioLogado;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Cliente;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;
import com.fixflow.fixflow.repository.ClienteRepository;
import com.fixflow.fixflow.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder encoder;
    private final SessaoService sessao;
    private final ValidacaoService validator;

    @Transactional
    public void cadastrarCliente(CadastroClienteRequest entrada) {
        CadastroClienteRequest dto = entrada.normalizado();
        validator.validar(dto);

        if (usuarioRepository.existsByEmail(dto.email())) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }
        if (clienteRepository.existsByCpfCnpj(dto.cpfCnpj())) {
            throw new RegraNegocioException(
                    "CPF/CNPJ já cadastrado. Procure a empresa para vincular um acesso ao seu cadastro.");
        }

        Cliente cliente = clienteRepository.save(Cliente.builder()
                .nome(dto.nome())
                .cpfCnpj(dto.cpfCnpj())
                .telefone(dto.telefone())
                .email(dto.email())
                .endereco(dto.endereco())
                .build());

        usuarioRepository.save(Usuario.builder()
                .nome(dto.nome())
                .email(dto.email())
                .senhaHash(encoder.encode(dto.senha()))
                .perfil(Perfil.CLIENTE)
                .cliente(cliente)
                .build());
    }

    @Transactional
    public void alterarSenha(String senhaAtual, String novaSenha) {
        UsuarioLogado logado = sessao.getUsuario();
        Usuario usuario = usuarioRepository.findById(logado.idUsuario())
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));

        if (senhaAtual == null || !encoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraNegocioException("Senha atual incorreta.");
        }
        validator.validar(new NovaSenhaRequest(novaSenha));
        usuario.setSenhaHash(encoder.encode(novaSenha));
    }

    @Transactional
    public void criarAdmin(String nome, String email, String senha) {
        String emailNormalizado = email == null ? "" : email.trim().toLowerCase();

        if (nome == null || nome.isBlank()) {
            throw new RegraNegocioException("Nome é obrigatório.");
        }
        if (emailNormalizado.isEmpty()) {
            throw new RegraNegocioException("E-mail é obrigatório.");
        }
        if (senha == null || senha.length() < 6 || senha.length() > 72) {
            throw new RegraNegocioException("Senha deve ter entre 6 e 72 caracteres.");
        }
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }

        usuarioRepository.save(Usuario.builder()
                .nome(nome.trim())
                .email(emailNormalizado)
                .senhaHash(encoder.encode(senha))
                .perfil(Perfil.ADMIN)
                .build());
    }

    @Transactional(readOnly = true)
    public void login(String email, String senha) {
        String emailNormalizado = email == null ? "" : email.trim().toLowerCase();

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .filter(u -> senha != null && encoder.matches(senha, u.getSenhaHash()))
                .orElseThrow(() -> new RegraNegocioException(CREDENCIAIS_INVALIDAS));

        sessao.iniciar(UsuarioLogado.de(usuario));
    }

    public void logout() {
        sessao.encerrar();
    }
}