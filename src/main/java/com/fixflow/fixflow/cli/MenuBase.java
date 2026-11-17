package com.fixflow.fixflow.cli;

import com.fixflow.fixflow.exception.EntradaEncerradaException;
import com.fixflow.fixflow.exception.RegraNegocioException;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

@Slf4j
public abstract class MenuBase {

    private record Item(String rotulo, Runnable acao, BooleanSupplier visivel) {
    }

    protected final Console console;
    private final Map<Integer, Item> itens = new TreeMap<>();

    protected MenuBase(Console console) {
        this.console = console;
    }

    protected abstract String titulo();

    protected abstract String rotuloZero();

    protected abstract boolean aoEscolherZero();

    protected void adicionar(int codigo, String rotulo, Runnable acao) {
        adicionar(codigo, rotulo, acao, () -> true);
    }

    protected void adicionar(int codigo, String rotulo, Runnable acao, BooleanSupplier visivel) {
        itens.put(codigo, new Item(rotulo, acao, visivel));
    }

    /** @return true para continuar, false para encerrar este menu. */
    public boolean exibir() {
        console.titulo(titulo());
        itens.forEach((codigo, item) -> {
            if (item.visivel().getAsBoolean()) {
                console.info(codigo + " - " + item.rotulo());
            }
        });
        console.info("0 - " + rotuloZero());

        int opcao = console.lerInteiro("Escolha uma opção: ");
        if (opcao == 0) {
            return aoEscolherZero();
        }

        Item item = itens.get(opcao);
        if (item == null || !item.visivel().getAsBoolean()) {
            console.erro("Opção inválida.");
            return true;
        }

        try {
            item.acao().run();
        } catch (RegraNegocioException e) {
            console.erro(e.getMessage());
        } catch (EntradaEncerradaException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("Erro inesperado ao executar a opção {}", opcao, e);
            console.erro("Ocorreu um erro inesperado. Tente novamente.");
        }
        return true;
    }
}