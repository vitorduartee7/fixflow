package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.exception.EntradaEncerradaException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

@Component
public class Console {

    private final Scanner scanner = new Scanner(System.in);

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private static final int LARGURA_MAXIMA_COLUNA = 40;

    private String lerLinha(String rotulo) {
        System.out.print(rotulo);
        if (!scanner.hasNextLine()) {
            throw new EntradaEncerradaException();
        }
        return scanner.nextLine();
    }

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

    public BigDecimal lerDecimal(String rotulo) {
        while (true) {
            String valor = lerLinha(rotulo).trim();
            if (valor.contains(",")) {
                valor = valor.replace(".", "").replace(",", ".");
            }
            try {
                return new BigDecimal(valor);
            } catch (NumberFormatException e) {
                erro("Valor inválido. Exemplo: 150,00");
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

    public int escolher(String titulo, List<String> opcoes) {
        info(titulo);
        for (int i = 0; i < opcoes.size(); i++) {
            info((i + 1) + " - " + opcoes.get(i));
        }
        info("0 - Cancelar");
        while (true) {
            int n = lerInteiro("Escolha: ");
            if (n == 0) {
                return -1;
            }
            if (n >= 1 && n <= opcoes.size()) {
                return n - 1;
            }
            erro("Opção inválida.");
        }
    }

    public String formatarData(LocalDate data) {
        return data == null ? "" : data.format(FORMATO_DATA);
    }

    public String formatarMoeda(BigDecimal valor) {
        return valor == null ? "" : String.format(PT_BR, "R$ %,.2f", valor);
    }

    public String formatarDataHora(LocalDateTime dataHora) {
        return dataHora == null ? "" : dataHora.format(FORMATO_DATA_HORA);
    }

    public void tabela(String[] cabecalhos, List<String[]> linhas) {
        int[] larguras = new int[cabecalhos.length];
        for (int coluna = 0; coluna < cabecalhos.length; coluna++) {
            larguras[coluna] = cabecalhos[coluna].length();
            for (String[] linha : linhas) {
                larguras[coluna] = Math.max(larguras[coluna], valorTabela(linha[coluna]).length());
            }
        }

        imprimirLinha(cabecalhos, larguras);
        System.out.println("-".repeat(Arrays.stream(larguras).sum() + 2 * larguras.length));
        for (String[] linha : linhas) {
            imprimirLinha(linha, larguras);
        }
    }

    private void imprimirLinha(String[] valores, int[] larguras) {
        StringBuilder texto = new StringBuilder();
        for (int coluna = 0; coluna < larguras.length; coluna++) {
            String valor = valorTabela(valores[coluna]);
            int espacos = larguras[coluna] - valor.length() + 2;
            texto.append(valor).append(" ".repeat(espacos));
        }
        System.out.println(texto);
    }

    private static String valorTabela(String valor) {
        if (valor == null || valor.isBlank()) {
            return "-";
        }
        return valor.length() > LARGURA_MAXIMA_COLUNA
                ? valor.substring(0, LARGURA_MAXIMA_COLUNA - 3) + "..."
                : valor;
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