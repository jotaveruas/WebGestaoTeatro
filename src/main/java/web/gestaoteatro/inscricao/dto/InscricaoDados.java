package web.gestaoteatro.inscricao.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import web.gestaoteatro.common.enums.SituacaoInscricao;
import web.gestaoteatro.inscricao.Inscricao;

public record InscricaoDados(Long codigo, Long versao, LocalDateTime dataInscricao,
        SituacaoInscricao situacao, Long codigoEspectador, String nomeEspectador,
        Long codigoSessao, String nomePeca, LocalDateTime inicio, String local, BigDecimal valorReservado) {
    public static InscricaoDados de(Inscricao inscricao) {
        var sessao = inscricao.getSessao();
        return new InscricaoDados(inscricao.getCodigo(), inscricao.getVersao(), inscricao.getDataInscricao(),
                inscricao.getSituacao(), inscricao.getEspectador().getCodigo(), inscricao.getEspectador().getNome(),
                sessao.getCodigo(), sessao.getPeca().getNome(), LocalDateTime.of(sessao.getData(), sessao.getHorario()),
                sessao.getLocal(), inscricao.getValorReservado());
    }
}
