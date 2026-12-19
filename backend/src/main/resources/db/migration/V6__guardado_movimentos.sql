-- Aporte mensal planejado sai: o guardado passa a ser valor inicial mais aportes e resgates registrados.
alter table savings drop column monthly_deposit;

create table savings_movements (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    type varchar(10) not null check (type in ('DEPOSIT', 'WITHDRAWAL')),
    amount numeric(12, 2) not null check (amount > 0),
    occurred_on date not null,
    created_at timestamptz not null default now()
);

create index idx_savings_movements_user_date on savings_movements (user_id, occurred_on);
