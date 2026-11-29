-- Cria os usuários que se autenticam na API (issue #15).
--
-- O e-mail é gravado já normalizado (sem espaços nas pontas e em minúsculas), e a
-- unicidade fica no banco para valer também entre cadastros simultâneos. A senha nunca é
-- gravada: só o hash bcrypt dela.

create table if not exists usuario (
    id         bigint generated always as identity primary key,
    nome       varchar(120) not null,
    email      varchar(254) not null,
    senha_hash varchar(100) not null,
    papel      varchar(12)  not null default 'USUARIO',
    criado_em  timestamptz  not null default now(),
    constraint usuario_email_unico unique (email),
    constraint usuario_email_normalizado check (email = lower(btrim(email))),
    constraint usuario_papel_valido check (papel in ('USUARIO', 'ADMIN'))
);

-- Cada compra pertence a quem comprou: só o titular consulta a compra e o ingresso.
-- A coluna aceita nulo só por causa das compras gravadas antes da autenticação existir;
-- toda compra nova grava o usuário do token.
alter table compra add column if not exists usuario_id bigint references usuario (id);

create index if not exists compra_usuario_id_idx on compra (usuario_id);
