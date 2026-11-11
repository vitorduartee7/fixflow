package com.fixflow.fixflow.dto;

import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;

public record UsuarioLogado(
        Integer idUsuario,
        String nome,
        String email,
        Perfil perfil,
        Integer idCliente,
        Integer idTecnico
) {
    public static UsuarioLogado de(Usuario u) {
        return new UsuarioLogado(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getPerfil(),
                u.getCliente() != null ? u.getCliente().getId() : null,
                u.getTecnico() != null ? u.getTecnico().getId() : null
        );
    }
}