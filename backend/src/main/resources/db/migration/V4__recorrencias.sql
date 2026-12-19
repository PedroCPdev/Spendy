-- Séries de lançamentos recorrentes (mensais). As ocorrências são linhas reais em transactions,
-- geradas sob demanda até o mês consultado; generated_through é o último mês já gerado.
create table recurrences (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    type varchar(10) not null check (type in ('INCOME', 'EXPENSE')),
    category_id uuid not null references categories (id),
    description varchar(120) not null,
    amount numeric(12, 2) not null check (amount > 0),
    day_of_month integer not null check (day_of_month between 1 and 31),
    generated_through date not null,
    created_at timestamptz not null default now()
);

create index idx_recurrences_user on recurrences (user_id);
create index idx_recurrences_category on recurrences (category_id);

alter table transactions add column recurrence_id uuid references recurrences (id) on delete set null;
alter table transactions add column recurrence_month date;

-- Rede de segurança contra ocorrência duplicada no mesmo mês da mesma série.
create unique index ux_transactions_recurrence_month on transactions (recurrence_id, recurrence_month);
