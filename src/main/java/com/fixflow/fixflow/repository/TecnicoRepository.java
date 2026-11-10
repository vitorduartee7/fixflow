package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.Tecnico;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TecnicoRepository extends JpaRepository<Tecnico, Integer> {

    boolean existsByCpf(String cpf);
}