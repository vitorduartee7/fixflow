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

    private final TecnicoRepository tecnicos;
    private final UsuarioRepository usuarios;
    private final OrdemServicoRepository ordens;
    private final PermissaoService permissao;
    private final ValidacaoService validacao;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<TecnicoResponse> listar() {
        permissao.exigirPerfil(Perfil.ADMIN);
        return tecnicos.findAll(Sort.by("nome")).stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public TecnicoResponse buscar(Integer id) {
        permissao.exigirPerfil(Perfil.ADMIN);
        return paraDTO(carregar(id));
    }

    /** Cria o Tecnico e o Usuario (perfil TECNICO) na mesma transação. */
    @Transactional
    public TecnicoResponse cadastrar(TecnicoRequest entradaForm, AcessoRequest entradaAcesso) {
        permissao.exigirPerfil(Perfil.ADMIN);
        TecnicoRequest form = entradaForm.normalizado();
        AcessoRequest acesso = entradaAcesso.normalizado();
        validacao.validar(form);
        validacao.validar(acesso);

        if (tecnicos.existsByCpf(form.cpf())) {
            throw new RegraNegocioException("Já existe um técnico com este CPF.");
        }
        if (usuarios.existsByEmail(acesso.email())) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }

        Tecnico tecnico = new Tecnico();
        aplicar(tecnico, form);
        tecnicos.save(tecnico);

        Usuario usuario = new Usuario();
        usuario.setNome(form.nome());
        usuario.setEmail(acesso.email());
        usuario.setSenhaHash(encoder.encode(acesso.senha()));
        usuario.setPerfil(Perfil.TECNICO);
        usuario.setTecnico(tecnico);
        usuarios.save(usuario);

        return paraDTO(tecnico);
    }

    @Transactional
    public TecnicoResponse atualizar(Integer id, TecnicoRequest entrada) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Tecnico tecnico = carregar(id);
        TecnicoRequest form = entrada.normalizado();
        validacao.validar(form);

        if (tecnicos.existsByCpfAndIdNot(form.cpf(), id)) {
            throw new RegraNegocioException("Já existe outro técnico com este CPF.");
        }

        aplicar(tecnico, form);
        usuarios.findByTecnicoId(id).ifPresent(u -> u.setNome(form.nome()));
        return paraDTO(tecnico);
    }

    @Transactional
    public void excluir(Integer id) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Tecnico tecnico = carregar(id);

        if (ordens.existsByTecnicoId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o técnico possui ordens de serviço vinculadas.");
        }

        usuarios.findByTecnicoId(id).ifPresent(usuarios::delete);
        usuarios.flush();
        tecnicos.delete(tecnico);
    }

    private Tecnico carregar(Integer id) {
        return tecnicos.findById(id)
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
        String email = usuarios.findByTecnicoId(t.getId()).map(Usuario::getEmail).orElse(null);
        return new TecnicoResponse(t.getId(), t.getNome(), t.getCpf(), t.getTelefone(),
                t.getEspecialidade(), t.getDataContratacao(), email);
    }
}