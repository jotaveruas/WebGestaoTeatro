package web.gestaoteatro.inscricao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class InscricaoForm {
    @NotNull(message = "Selecione um espectador.")
    @Positive(message = "Selecione um espectador válido.")
    private Long codigoEspectador;

    public Long getCodigoEspectador() { return codigoEspectador; }
    public void setCodigoEspectador(Long codigoEspectador) { this.codigoEspectador = codigoEspectador; }
}
