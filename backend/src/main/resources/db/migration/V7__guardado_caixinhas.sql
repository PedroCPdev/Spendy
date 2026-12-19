-- Várias caixinhas por usuário. A reserva única de "savings" vira a primeira caixinha e os movimentos passam a apontar para ela.
create table savings_boxes (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(60),
    amount numeric(12, 2) not null check (amount >= 0),
    investment varchar(30) not null,
    custom_rate numeric(5, 2) check (custom_rate > 0 and custom_rate <= 100),
    start_month date not null,
    created_at timestamptz not null default now()
);

create index idx_savings_boxes_user on savings_boxes (user_id, created_at);

insert into savings_boxes (id, user_id, name, amount, investment, custom_rate, start_month, created_at)
select gen_random_uuid(), user_id, null, amount, investment, custom_rate, start_month, updated_at
from savings;

-- Quem só registrou movimentos nunca salvou a reserva: ganha a Caixinha Nubank padrão a partir do primeiro movimento.
insert into savings_boxes (id, user_id, name, amount, investment, custom_rate, start_month)
select gen_random_uuid(), m.user_id, null, 0, 'NUBANK_CAIXINHA', null,
       date_trunc('month', min(m.occurred_on))::date
from savings_movements m
where not exists (select 1 from savings_boxes b where b.user_id = m.user_id)
group by m.user_id;

alter table savings_movements add column box_id uuid references savings_boxes (id) on delete cascade;

update savings_movements m
set box_id = (select b.id from savings_boxes b where b.user_id = m.user_id);

alter table savings_movements alter column box_id set not null;

create index idx_savings_movements_box on savings_movements (box_id);

drop table savings;
