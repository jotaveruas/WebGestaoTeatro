package web.gestaoteatro.common.enums;

public enum Papel {
    ADMIN("Administrador"),
    FUNCIONARIO("Funcionário"),
    ESPECTADOR("Espectador");

    private final String descricao;

    Papel(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
