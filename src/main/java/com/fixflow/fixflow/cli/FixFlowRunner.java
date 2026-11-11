package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.exception.EntradaEncerradaException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class FixFlowRunner implements CommandLineRunner {

    private final Console console;
    private final MenuRouter router;

    @Override
    public void run(String... args) {
        console.banner();
        try {
            router.iniciar();
        } catch (EntradaEncerradaException e) {
            console.info("\nEntrada encerrada. Até logo!");
        }
    }
}