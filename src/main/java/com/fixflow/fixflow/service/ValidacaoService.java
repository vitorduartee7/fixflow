package com.fixflow.fixflow.service;

import com.fixflow.fixflow.exception.RegraNegocioException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.TreeSet;

@Component
@RequiredArgsConstructor
public class ValidacaoService {

    private final Validator validator;

    public void validar(Object objeto) {
        Set<String> mensagens = new TreeSet<>();
        for (ConstraintViolation<Object> v : validator.validate(objeto)) {
            mensagens.add(v.getMessage());
        }
        if (!mensagens.isEmpty()) {
            throw new RegraNegocioException(String.join("\n", mensagens));
        }
    }
}