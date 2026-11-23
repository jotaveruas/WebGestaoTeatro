package web.gestaoteatro.inscricao.dto;

public record OcupacaoSessao(int capacidade, long pendentes, long confirmadas, long canceladas,
        boolean aberta) {
    public long ocupadas() { return pendentes + confirmadas; }
    public long disponiveis() { return Math.max(0, capacidade - ocupadas()); }
    public boolean permiteInscricao() { return aberta && disponiveis() > 0; }
}
