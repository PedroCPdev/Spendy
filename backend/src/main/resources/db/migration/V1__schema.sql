create table users (
    id uuid primary key,
    name varchar(100) not null,
    email varchar(255) not null unique,
    password_hash varchar(100) not null,
    salary numeric(12, 2) not null default 0 check (salary >= 0),
    created_at timestamptz not null default now()
);

create table transactions (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    type varchar(10) not null check (type in ('INCOME', 'EXPENSE')),
    category varchar(30) not null,
    description varchar(120) not null,
    amount numeric(12, 2) not null check (amount > 0),
    occurred_on date not null,
    created_at timestamptz not null default now()
);

create index idx_transactions_user_date on transactions (user_id, occurred_on);
