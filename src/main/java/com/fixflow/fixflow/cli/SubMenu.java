package com.fixflow.fixflow.cli;

public abstract class SubMenu extends MenuBase {

    protected SubMenu(Console console) {
        super(console);
    }

    @Override
    protected String rotuloZero() {
        return "Voltar";
    }

    @Override
    protected boolean aoEscolherZero() {
        return false;
    }

    public void abrir() {
        while (exibir()) {
        }
    }
}
