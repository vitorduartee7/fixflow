package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPerfil(Perfil perfil);

    Optional<Usuario> findByClienteId(Integer idCliente);

    Optional<Usuario> findByTecnicoId(Integer idTecnico);

    boolean existsByClienteId(Integer idCliente);
}