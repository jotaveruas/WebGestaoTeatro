package web.gestaoteatro.espectador.dto;

import web.gestaoteatro.espectador.Espectador;

public record EspectadorOpcao(Long codigo, String nome, String email) {
    public static EspectadorOpcao de(Espectador espectador) {
        return new EspectadorOpcao(espectador.getCodigo(), espectador.getNome(), espectador.getEmail());
    }
}
