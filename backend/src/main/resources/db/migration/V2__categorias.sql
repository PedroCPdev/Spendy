-- Categorias viram tabela: as 14 padrão (user_id nulo) + as criadas por cada usuário.
create table categories (
    id uuid primary key,
    user_id uuid references users (id) on delete cascade,
    type varchar(10) not null check (type in ('INCOME', 'EXPENSE')),
    name varchar(40) not null,
    color varchar(7) not null check (color ~ '^#[0-9a-f]{6}$'),
    created_at timestamptz not null default now()
);

-- Nome único por dono e tipo, sem diferenciar maiúsculas. As padrão contam como dono "zero".
create unique index ux_categories_owner_type_name
    on categories (coalesce(user_id, '00000000-0000-0000-0000-000000000000'), type, lower(name));

create table legacy_category_map (code varchar(30) primary key, category_id uuid not null);

insert into categories (id, user_id, type, name, color) values
    ('00000000-0000-0000-0000-000000000101', null, 'EXPENSE', 'Comida', '#f97316'),
    ('00000000-0000-0000-0000-000000000102', null, 'EXPENSE', 'Transporte', '#0ea5e9'),
    ('00000000-0000-0000-0000-000000000103', null, 'EXPENSE', 'Lazer', '#d946ef'),
    ('00000000-0000-0000-0000-000000000104', null, 'EXPENSE', 'Educação', '#6366f1'),
    ('00000000-0000-0000-0000-000000000105', null, 'EXPENSE', 'Saúde', '#f43f5e'),
    ('00000000-0000-0000-0000-000000000106', null, 'EXPENSE', 'Moradia', '#d97706'),
    ('00000000-0000-0000-0000-000000000107', null, 'EXPENSE', 'Contas', '#64748b'),
    ('00000000-0000-0000-0000-000000000108', null, 'EXPENSE', 'Compras', '#14b8a6'),
    ('00000000-0000-0000-0000-000000000109', null, 'EXPENSE', 'Outros', '#a1a1aa'),
    ('00000000-0000-0000-0000-000000000201', null, 'INCOME', 'Freelance', '#10b981'),
    ('00000000-0000-0000-0000-000000000202', null, 'INCOME', 'Investimentos', '#059669'),
    ('00000000-0000-0000-0000-000000000203', null, 'INCOME', 'Presente', '#84cc16'),
    ('00000000-0000-0000-0000-000000000204', null, 'INCOME', 'Reembolso', '#22c55e'),
    ('00000000-0000-0000-0000-000000000205', null, 'INCOME', 'Outros', '#4ade80');

insert into legacy_category_map (code, category_id) values
    ('COMIDA', '00000000-0000-0000-0000-000000000101'),
    ('TRANSPORTE', '00000000-0000-0000-0000-000000000102'),
    ('LAZER', '00000000-0000-0000-0000-000000000103'),
    ('EDUCACAO', '00000000-0000-0000-0000-000000000104'),
    ('SAUDE', '00000000-0000-0000-0000-000000000105'),
    ('MORADIA', '00000000-0000-0000-0000-000000000106'),
    ('CONTAS', '00000000-0000-0000-0000-000000000107'),
    ('COMPRAS', '00000000-0000-0000-0000-000000000108'),
    ('OUTROS', '00000000-0000-0000-0000-000000000109'),
    ('FREELANCE', '00000000-0000-0000-0000-000000000201'),
    ('INVESTIMENTOS', '00000000-0000-0000-0000-000000000202'),
    ('PRESENTE', '00000000-0000-0000-0000-000000000203'),
    ('REEMBOLSO', '00000000-0000-0000-0000-000000000204'),
    ('OUTRAS_ENTRADAS', '00000000-0000-0000-0000-000000000205');

alter table transactions add column category_id uuid references categories (id);

update transactions t
set category_id = m.category_id
from legacy_category_map m
where m.code = t.category;

alter table transactions alter column category_id set not null;
alter table transactions drop column category;
drop table legacy_category_map;

create index idx_transactions_category on transactions (category_id);
