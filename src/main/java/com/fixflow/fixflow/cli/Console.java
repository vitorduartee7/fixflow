package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.exception.EntradaEncerradaException;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Scanner;

@Component
public class Console {

    private final Scanner scanner = new Scanner(System.in);

    public String lerTexto(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo).trim();
            if (!valor.isEmpty()) {
                return valor;
            }
            erro("Campo obrigatório.");
        }
    }

    public String lerTextoOpcional(String rotulo) {
        return lerLinha(rotulo).trim();
    }

    public int lerInteiro(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo).trim();
            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException e) {
                erro("Digite um número válido.");
            }
        }
    }

    public String lerSenha(String rotulo) {
        java.io.Console console = System.console();
        if (console == null) {
            return lerLinha(rotulo);
        }
        char[] chars = console.readPassword(rotulo);
        if (chars == null) {
            throw new EntradaEncerradaException();
        }
        String senha = new String(chars);
        Arrays.fill(chars, ' ');
        return senha;
    }

    private String lerLinha(String rotulo) {
        System.out.print(rotulo);
        if (!scanner.hasNextLine()) {
            throw new EntradaEncerradaException();
        }
        return scanner.nextLine();
    }

    public void banner() {
        System.out.println("=================================");
        System.out.println("            FIXFLOW              ");
        System.out.println("=================================");
    }

    public void titulo(String titulo) {
        System.out.println();
        System.out.println("--- " + titulo + " ---");
    }

    public void info(String mensagem) {
        System.out.println("\n" + mensagem);
    }

    public void sucesso(String mensagem) {
        System.out.println("\n[OK] " + mensagem);
    }

    public void erro(String mensagem) {
        System.out.println("\n[ERRO] " + mensagem);
    }
}