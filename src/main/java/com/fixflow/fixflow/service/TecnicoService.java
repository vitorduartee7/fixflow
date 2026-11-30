package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.AcessoRequest;
import com.fixflow.fixflow.dto.TecnicoRequest;
import com.fixflow.fixflow.dto.TecnicoResponse;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Tecnico;
import com.fixflow.fixflow.model.Usuario;
import com.fixflow.fixflow.repository.OrdemServicoRepository;
import com.fixflow.fixflow.repository.TecnicoRepository;
import com.fixflow.fixflow.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TecnicoService {

    private final TecnicoRepository tecnicoRepository;
    private final UsuarioRepository usuarioRepository;
    private final OrdemServicoRepository ordemServicoRepository;
    private final PermissaoService permissaoService;
    private final ValidacaoService validacao;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<TecnicoResponse> listar() {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        return tecnicoRepository.findAll(Sort.by("nome")).stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public TecnicoResponse buscar(Integer id) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        return paraDTO(carregar(id));
    }

    @Transactional
    public TecnicoResponse cadastrar(TecnicoRequest entrada, AcessoRequest acessoRequest) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        TecnicoRequest request = entrada.normalizado();
        AcessoRequest acesso = acessoRequest.normalizado();
        validacao.validar(request);
        validacao.validar(acesso);

        if (tecnicoRepository.existsByCpf(request.cpf())) {
            throw new RegraNegocioException("Já existe um técnico com este CPF.");
        }
        if (usuarioRepository.existsByEmail(acesso.email())) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }

        Tecnico tecnico = new Tecnico();
        aplicar(tecnico, request);
        tecnicoRepository.save(tecnico);

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(acesso.email());
        usuario.setSenhaHash(encoder.encode(acesso.senha()));
        usuario.setPerfil(Perfil.TECNICO);
        usuario.setTecnico(tecnico);
        usuarioRepository.save(usuario);

        return paraDTO(tecnico);
    }

    @Transactional
    public TecnicoResponse atualizar(Integer id, TecnicoRequest entrada) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        Tecnico tecnico = carregar(id);
        TecnicoRequest request = entrada.normalizado();
        validacao.validar(request);

        if (tecnicoRepository.existsByCpfAndIdNot(request.cpf(), id)) {
            throw new RegraNegocioException("Já existe outro técnico com este CPF.");
        }

        aplicar(tecnico, request);
        usuarioRepository.findByTecnicoId(id).ifPresent(u -> u.setNome(request.nome()));
        return paraDTO(tecnico);
    }

    @Transactional
    public void excluir(Integer id) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        Tecnico tecnico = carregar(id);

        if (ordemServicoRepository.existsByTecnicoId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o técnico possui ordens de serviço vinculadas.");
        }

        usuarioRepository.findByTecnicoId(id).ifPresent(usuarioRepository::delete);
        usuarioRepository.flush();
        tecnicoRepository.delete(tecnico);
    }

    private Tecnico carregar(Integer id) {
        return tecnicoRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Técnico não encontrado."));
    }

    private void aplicar(Tecnico t, TecnicoRequest f) {
        t.setNome(f.nome());
        t.setCpf(f.cpf());
        t.setTelefone(f.telefone());
        t.setEspecialidade(f.especialidade());
        t.setDataContratacao(f.dataContratacao());
    }

    private TecnicoResponse paraDTO(Tecnico t) {
        String email = usuarioRepository.findByTecnicoId(t.getId()).map(Usuario::getEmail).orElse(null);
        return new TecnicoResponse(t.getId(), t.getNome(), t.getCpf(), t.getTelefone(),
                t.getEspecialidade(), t.getDataContratacao(), email);
    }
}