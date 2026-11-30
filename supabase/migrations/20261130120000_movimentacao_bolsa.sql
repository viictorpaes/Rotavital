-- ===================================================================
-- Rota Vital — Histórico de movimentação das bolsas (Parte 3 de SO, HU-11).
--
-- Cada mudança de status de uma bolsa (reservar, enviar, receber, usar,
-- descartar) vira uma linha: é a entidade Movimentacao do agregado Bolsa
-- (docs/arquitetura_SO/B-modelo-tatico.md). Na reserva, guarda a requisição
-- como texto (ex.: R-001) até o contexto Requisição ser persistido.
--
-- Só cria tabela nova: nenhuma tabela existente muda.
-- ===================================================================

create table public.movimentacao_bolsa
(
    id              bigint generated always as identity primary key,
    bolsa_id        text not null,
    -- Posição da movimentação dentro da bolsa: 1, 2, 3…
    sequencia       integer not null,
    status_anterior text not null,
    status_novo     text not null,
    dia             date not null,
    requisicao_id   text,
    registrada_em   timestamptz not null default now(),
    constraint fk_movimentacao_bolsa
        foreign key (bolsa_id) references public.bolsa_hemocomponente (id) on delete cascade,
    constraint uq_movimentacao_bolsa_sequencia unique (bolsa_id, sequencia),
    constraint ck_movimentacao_sequencia check (sequencia > 0),
    constraint ck_movimentacao_status_anterior
        check (status_anterior in ('DISPONIVEL', 'RESERVADA', 'EM_TRANSITO', 'ENTREGUE', 'UTILIZADA', 'DESCARTADA')),
    constraint ck_movimentacao_status_novo
        check (status_novo in ('DISPONIVEL', 'RESERVADA', 'EM_TRANSITO', 'ENTREGUE', 'UTILIZADA', 'DESCARTADA'))
);

-- O histórico de uma bolsa é sempre lido por ela, na ordem.
create index idx_movimentacao_bolsa on public.movimentacao_bolsa (bolsa_id, sequencia);

-- Mesmo padrão das outras tabelas: o backend acessa com o papel do banco; a API pública do Supabase não.
alter table public.movimentacao_bolsa enable row level security;
