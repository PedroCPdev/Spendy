-- Dinheiro guardado: uma reserva por usuário. A taxa vem do enum SavingsOption; "CUSTOM" usa custom_rate. "investment" evita a palavra OPTION do SQL.
create table savings (
    user_id uuid primary key references users (id) on delete cascade,
    amount numeric(12, 2) not null check (amount >= 0),
    monthly_deposit numeric(12, 2) not null default 0 check (monthly_deposit >= 0),
    investment varchar(30) not null,
    custom_rate numeric(5, 2) check (custom_rate > 0 and custom_rate <= 100),
    start_month date not null,
    updated_at timestamptz not null default now()
);
