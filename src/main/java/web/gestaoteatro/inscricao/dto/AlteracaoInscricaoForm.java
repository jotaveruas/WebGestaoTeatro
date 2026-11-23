package web.gestaoteatro.inscricao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class AlteracaoInscricaoForm {
    @NotNull(message = "Recarregue a inscrição antes de continuar.")
    @PositiveOrZero(message = "Versão da inscrição inválida.")
    private Long versao;

    public Long getVersao() { return versao; }
    public void setVersao(Long versao) { this.versao = versao; }
}
