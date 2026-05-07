create table if not exists public.contactos (
    id bigint generated always as identity primary key,
    owner_username varchar(20) not null,
    contact_username varchar(20) not null,
    created_at timestamptz not null default now(),
    constraint contactos_owner_username_format
        check (owner_username ~ '^[A-Za-z0-9_]{3,20}$'),
    constraint contactos_contact_username_format
        check (contact_username ~ '^[A-Za-z0-9_]{3,20}$'),
    constraint contactos_owner_contact_different
        check (owner_username <> contact_username),
    constraint contactos_owner_contact_unique
        unique (owner_username, contact_username)
);

alter table public.contactos enable row level security;

grant usage on schema public to anon, authenticated;
grant select, insert, delete on public.contactos to anon, authenticated;
grant usage, select on sequence public.contactos_id_seq to anon, authenticated;

create policy "contactos_select_public"
on public.contactos
for select
to anon, authenticated
using (true);

create policy "contactos_insert_public"
on public.contactos
for insert
to anon, authenticated
with check (true);

create policy "contactos_delete_public"
on public.contactos
for delete
to anon, authenticated
using (true);
