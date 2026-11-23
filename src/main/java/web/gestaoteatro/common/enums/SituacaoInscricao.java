package web.gestaoteatro.common.enums;

public enum SituacaoInscricao {
    PENDENTE("Pendente"), CONFIRMADA("Confirmada"), CANCELADA("Cancelada");

    private final String descricao;
    SituacaoInscricao(String descricao) { this.descricao = descricao; }
    public String getDescricao() { return descricao; }
}
