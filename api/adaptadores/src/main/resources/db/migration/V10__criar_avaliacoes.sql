create table if not exists avaliacao (
    id         bigint generated always as identity primary key,
    filme_id   bigint        not null references filme (id),
    usuario_id bigint        not null references usuario (id),
    nota       smallint      not null,
    texto      varchar(2000) not null,
    criado_em  timestamptz   not null default now(),
    constraint avaliacao_unica_por_usuario_e_filme unique (filme_id, usuario_id),
    constraint avaliacao_nota_valida check (nota between 1 and 5),
    constraint avaliacao_texto_preenchido check (length(btrim(texto)) > 0)
);

create index if not exists avaliacao_filme_criado_em_idx on avaliacao (filme_id, criado_em desc, id desc);
