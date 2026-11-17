package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.exception.EntradaEncerradaException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

@Component
public class Console {

    private final Scanner scanner = new Scanner(System.in);

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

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

    /** Edição: Enter mantém o valor atual. */
    public String textoOuAtual(String rotulo, String atual) {
        String valor = lerLinha(rotulo + " [" + (atual == null ? "" : atual) + "]: ").trim();
        return valor.isEmpty() ? atual : valor;
    }

    public boolean confirmar(String pergunta) {
        while (true) {
            String r = lerLinha(pergunta + " (s/n): ").trim().toLowerCase();
            if (r.equals("s") || r.equals("sim")) {
                return true;
            }
            if (r.equals("n") || r.equals("nao") || r.equals("não")) {
                return false;
            }
            erro("Responda com s ou n.");
        }
    }

    public LocalDate data(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo).trim();
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                erro("Data inválida. Use o formato dd/MM/aaaa.");
            }
        }
    }

    public LocalDate dataOuHoje(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo).trim();
            if (valor.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                erro("Data inválida. Use o formato dd/MM/aaaa.");
            }
        }
    }

    public LocalDate dataOuAtual(String rotulo, LocalDate atual) {
        while (true) {
            String valor = lerLinha(rotulo + " [" + formatarData(atual) + "]: ").trim();
            if (valor.isEmpty()) {
                return atual;
            }
            try {
                return LocalDate.parse(valor, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                erro("Data inválida. Use o formato dd/MM/aaaa.");
            }
        }
    }

    public String formatarData(LocalDate data) {
        return data == null ? "" : data.format(FORMATO_DATA);
    }

    public void tabela(String[] cabecalhos, List<String[]> linhas) {
        int[] larguras = new int[cabecalhos.length];
        for (int i = 0; i < cabecalhos.length; i++) {
            larguras[i] = cabecalhos[i].length();
        }
        for (String[] linha : linhas) {
            for (int i = 0; i < linha.length; i++) {
                larguras[i] = Math.max(larguras[i], valorTabela(linha[i]).length());
            }
        }

        StringBuilder formato = new StringBuilder();
        int total = 0;
        for (int i = 0; i < larguras.length; i++) {
            formato.append(i > 0 ? "  " : "").append("%-").append(larguras[i]).append("s");
            total += larguras[i] + (i > 0 ? 2 : 0);
        }

        System.out.println(String.format(formato.toString(), (Object[]) cabecalhos));
        System.out.println("-".repeat(total));
        for (String[] linha : linhas) {
            String[] valores = new String[linha.length];
            for (int i = 0; i < linha.length; i++) {
                valores[i] = valorTabela(linha[i]);
            }
            System.out.println(String.format(formato.toString(), (Object[]) valores));
        }
    }

    private static String valorTabela(String valor) {
        return valor == null || valor.isBlank() ? "-" : valor;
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
        System.out.println(mensagem);
    }

    public void sucesso(String mensagem) {
        System.out.println("\n[OK] " + mensagem);
    }

    public void erro(String mensagem) {
        System.out.println("\n[ERRO] " + mensagem);
    }
}