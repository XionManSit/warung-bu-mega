begin;
create table public.menu (id uuid primary key default gen_random_uuid(), name text not null, price_rupiah bigint check(price_rupiah>=0), active boolean not null default false, updated_at timestamptz not null default now(), check(not active or price_rupiah is not null));
alter table public.menu enable row level security;
create policy menu_public_read on public.menu for select to anon, authenticated using(active);
create table public.sync_events (id uuid primary key, payload jsonb not null, received_at timestamptz not null default now());
alter table public.sync_events enable row level security;
-- No client write policies until role authorization and validated RPC are implemented.
insert into public.menu(name) values ('Nasi Kare Sapi'),('Lontong Kare Sapi'),('Nasi Kare Kambing'),('Lontong Kare Kambing'),('Es Teh'),('Teh Anget'),('Es Jeruk Peras'),('Jeruk Anget');
commit;