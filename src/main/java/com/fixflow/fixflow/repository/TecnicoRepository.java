package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.Tecnico;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TecnicoRepository extends JpaRepository<Tecnico, Integer> {

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(@NotBlank(message = "CPF é obrigatório.") @Pattern(regexp = "\\d{11}", message = "CPF deve ter 11 dígitos.") String cpf, Integer id);
}