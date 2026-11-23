-- Mantém V1 e V2 intactas para bancos que já executaram a Etapa 4.
alter table inscricao add column versao bigint not null default 0;
alter table inscricao add column valor_reservado numeric(10,2);
update inscricao set valor_reservado = (select s.valor from sessao s where s.codigo = inscricao.codigo_sessao);
alter table inscricao alter column valor_reservado set not null;
alter table inscricao add constraint ck_inscricao_valor check (valor_reservado >= 0);

alter table inscricao add column reserva_ativa boolean;
update inscricao set reserva_ativa = true where situacao <> 'CANCELADA';
alter table inscricao add constraint ck_inscricao_reserva_ativa check (
    (situacao = 'CANCELADA' and reserva_ativa is null)
    or (situacao <> 'CANCELADA' and reserva_ativa is true)
);
-- NULL permite vários cancelamentos; TRUE admite apenas uma reserva por espectador/sessão.
alter table inscricao add constraint uk_inscricao_reserva_ativa
    unique (codigo_sessao, codigo_espectador, reserva_ativa);
create index idx_inscricao_sessao_situacao on inscricao(codigo_sessao, situacao);
