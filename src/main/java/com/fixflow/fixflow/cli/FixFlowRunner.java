package com.fixflow.fixflow.cli;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
public class FixFlowRunner implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        Integer tabelas = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name <> 'flyway_schema_history'
                """, Integer.class);

        System.out.println("=================================");
        System.out.println("            FIXFLOW              ");
        System.out.println("=================================");
        System.out.println("Banco conectado. Tabelas do sistema: " + tabelas);
    }
}