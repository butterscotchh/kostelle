create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text unique not null,
    full_name text not null,
    role text not null check (role in ('TENANT', 'OWNER')),
    phone_number text not null default '',
    address text not null default '',
    occupation_or_business text not null default '',
    emergency_or_bank_info text not null default '',
    bio text not null default '',
    profile_image_url text not null default '',
    updated_at bigint not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists public.kos (
    id integer primary key,
    uuid text unique not null,
    owner_id uuid references auth.users(id) on delete set null,
    name text not null,
    category text not null,
    address text not null,
    price text not null,
    rating double precision not null default 5.0,
    review_count integer not null default 1,
    distance_to_campus text not null default '',
    facilities jsonb not null default '[]'::jsonb,
    image_res text not null default 'kos1',
    image_url text not null default '',
    price_int integer not null,
    electricity_fee integer not null default 0,
    water_fee integer not null default 0,
    laundry_fee integer not null default 0,
    available_rooms integer not null default 0,
    total_rooms integer not null default 1,
    room_type text not null default 'Campur',
    distance_meters integer not null default 1000,
    latitude double precision not null default -7.7689,
    longitude double precision not null default 110.3765,
    is_favorite boolean not null default false,
    updated_at bigint not null default 0,
    is_deleted boolean not null default false
);

create table if not exists public.room_units (
    uuid text primary key,
    kos_id integer not null references public.kos(id) on delete cascade,
    room_number text not null,
    is_occupied boolean not null default false,
    tenant_name text not null default '',
    updated_at bigint not null default 0,
    is_deleted boolean not null default false
);

create table if not exists public.rental_applications (
    id text primary key,
    uuid text unique not null,
    tenant_user_id uuid references auth.users(id) on delete set null,
    kos_id integer not null,
    kos_name text not null,
    room_number text not null,
    monthly_price integer not null,
    full_name text not null,
    phone_number text not null,
    email text not null,
    rental_duration text not null,
    start_date text not null,
    start_date_iso text not null default '',
    notes text not null default '',
    status text not null,
    invoice_id text not null default '',
    submitted_at text not null,
    ktp_image_url text not null default '',
    updated_at bigint not null default 0,
    is_deleted boolean not null default false
);

create table if not exists public.invoices (
    invoice_id text primary key,
    uuid text unique not null,
    tenant_user_id uuid references auth.users(id) on delete set null,
    kos_name text not null,
    room_number text not null,
    period text not null,
    due_date text not null,
    rent_amount integer not null,
    electricity_fee integer not null,
    water_fee integer not null,
    laundry_fee integer not null,
    total_amount integer not null,
    status text not null,
    va_number text not null,
    kos_id integer not null,
    tenant_name text not null,
    tenant_email text not null default '',
    application_id text not null default '',
    month_index integer not null default 1,
    duration_months integer not null default 1,
    due_date_epoch_day bigint not null default 0,
    payment_proof_url text not null default '',
    updated_at bigint not null default 0,
    is_deleted boolean not null default false
);

create table if not exists public.notifications (
    id text primary key,
    uuid text unique not null,
    title text not null,
    description text not null,
    timestamp text not null,
    type text not null,
    status_badge text,
    is_paid boolean not null default false,
    recipient_email text not null default '',
    updated_at bigint not null default 0,
    is_deleted boolean not null default false
);

create or replace function public.is_owner()
returns boolean
language sql
security definer
stable
set search_path = public
as $$
    select (
        upper(coalesce(auth.jwt() -> 'user_metadata' ->> 'role', '')) = 'OWNER'
        or exists (
            select 1
            from public.profiles
            where id = auth.uid()
              and role = 'OWNER'
        )
    );
$$;

create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    resolved_role text;
    resolved_name text;
begin
    resolved_role := case
        when upper(coalesce(new.raw_user_meta_data ->> 'role', '')) = 'OWNER' then 'OWNER'
        else 'TENANT'
    end;
    resolved_name := coalesce(
        nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
        split_part(coalesce(new.email, 'user'), '@', 1)
    );

    insert into public.profiles (id, email, full_name, role, updated_at)
    values (
        new.id,
        lower(coalesce(new.email, '')),
        resolved_name,
        resolved_role,
        extract(epoch from now())::bigint * 1000
    )
    on conflict (id) do update
    set email = excluded.email,
        full_name = case when public.profiles.full_name = '' then excluded.full_name else public.profiles.full_name end,
        role = coalesce(nullif(public.profiles.role, ''), excluded.role);

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_auth_user();

insert into public.profiles (id, email, full_name, role, updated_at)
select
    u.id,
    lower(coalesce(u.email, '')),
    coalesce(nullif(trim(u.raw_user_meta_data ->> 'full_name'), ''), split_part(coalesce(u.email, 'user'), '@', 1)),
    case when upper(coalesce(u.raw_user_meta_data ->> 'role', '')) = 'OWNER' then 'OWNER' else 'TENANT' end,
    extract(epoch from now())::bigint * 1000
from auth.users u
where coalesce(u.email, '') <> ''
on conflict (id) do nothing;

create extension if not exists pgcrypto;

create or replace function public.reset_password_direct(target_email text, new_password text)
returns void
language plpgsql
security definer
set search_path = public, extensions, auth
as $$
declare
    normalized_email text := lower(trim(coalesce(target_email, '')));
    updated_rows integer := 0;
begin
    if normalized_email = '' then
        raise exception 'Email tidak boleh kosong';
    end if;

    if length(coalesce(new_password, '')) < 6 then
        raise exception 'Kata sandi minimal 6 karakter';
    end if;

    update auth.users
    set encrypted_password = crypt(new_password, gen_salt('bf')),
        updated_at = now()
    where lower(email) = normalized_email;

    get diagnostics updated_rows = row_count;
    if updated_rows = 0 then
        raise exception 'Akun dengan email tersebut tidak ditemukan';
    end if;
end;
$$;

revoke all on function public.reset_password_direct(text, text) from public;
grant execute on function public.reset_password_direct(text, text) to anon, authenticated;

create index if not exists idx_room_units_kos_id on public.room_units(kos_id);
create index if not exists idx_rental_applications_email on public.rental_applications(lower(email));
create index if not exists idx_invoices_tenant_email on public.invoices(lower(tenant_email));
create index if not exists idx_notifications_recipient on public.notifications(lower(recipient_email));

alter table public.profiles enable row level security;
alter table public.kos enable row level security;
alter table public.room_units enable row level security;
alter table public.rental_applications enable row level security;
alter table public.invoices enable row level security;
alter table public.notifications enable row level security;

drop policy if exists "profiles_select_own" on public.profiles;
create policy "profiles_select_own" on public.profiles
    for select using (auth.uid() = id);

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own" on public.profiles
    for insert with check (auth.uid() = id);

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own" on public.profiles
    for update using (auth.uid() = id) with check (auth.uid() = id);

drop policy if exists "kos_select_public" on public.kos;
create policy "kos_select_public" on public.kos
    for select using (true);

drop policy if exists "kos_insert_owner" on public.kos;
create policy "kos_insert_owner" on public.kos
    for insert with check (public.is_owner());

drop policy if exists "kos_update_authenticated" on public.kos;
create policy "kos_update_authenticated" on public.kos
    for update using (auth.role() = 'authenticated') with check (auth.role() = 'authenticated');

drop policy if exists "kos_delete_owner" on public.kos;
create policy "kos_delete_owner" on public.kos
    for delete using (public.is_owner());

drop policy if exists "room_units_select_public" on public.room_units;
create policy "room_units_select_public" on public.room_units
    for select using (true);

drop policy if exists "room_units_write_authenticated" on public.room_units;
create policy "room_units_write_authenticated" on public.room_units
    for all using (auth.role() = 'authenticated') with check (auth.role() = 'authenticated');

drop policy if exists "applications_select_scoped" on public.rental_applications;
create policy "applications_select_scoped" on public.rental_applications
    for select using (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    );

drop policy if exists "applications_insert_tenant" on public.rental_applications;
create policy "applications_insert_tenant" on public.rental_applications
    for insert with check (
        public.is_owner()
        or (
            auth.role() = 'authenticated'
            and (
                tenant_user_id = auth.uid()
                or lower(email) = lower(coalesce(auth.jwt() ->> 'email', ''))
            )
        )
    );

drop policy if exists "applications_update_scoped" on public.rental_applications;
create policy "applications_update_scoped" on public.rental_applications
    for update using (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    )
    with check (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    );

drop policy if exists "invoices_select_scoped" on public.invoices;
create policy "invoices_select_scoped" on public.invoices
    for select using (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(tenant_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    );

drop policy if exists "invoices_insert_owner" on public.invoices;
create policy "invoices_insert_owner" on public.invoices
    for insert with check (
        public.is_owner()
        or (
            auth.role() = 'authenticated'
            and (
                tenant_user_id = auth.uid()
                or lower(tenant_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
            )
        )
    );

drop policy if exists "invoices_update_scoped" on public.invoices;
create policy "invoices_update_scoped" on public.invoices
    for update using (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(tenant_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    )
    with check (
        public.is_owner()
        or tenant_user_id = auth.uid()
        or lower(tenant_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    );

drop policy if exists "notifications_select_scoped" on public.notifications;
create policy "notifications_select_scoped" on public.notifications
    for select using (
        public.is_owner()
        or recipient_email = ''
        or lower(recipient_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
    );

drop policy if exists "notifications_insert_authenticated" on public.notifications;
create policy "notifications_insert_authenticated" on public.notifications
    for insert with check (auth.role() = 'authenticated');

drop policy if exists "notifications_update_authenticated" on public.notifications;
create policy "notifications_update_authenticated" on public.notifications
    for update using (auth.role() = 'authenticated') with check (auth.role() = 'authenticated');

insert into storage.buckets (id, name, public)
values ('kostella-media', 'kostella-media', true)
on conflict (id) do nothing;

drop policy if exists "kostella_media_public_read" on storage.objects;

drop policy if exists "kostella_media_auth_upload" on storage.objects;
create policy "kostella_media_auth_upload" on storage.objects
    for insert with check (bucket_id = 'kostella-media' and auth.role() = 'authenticated');

drop policy if exists "kostella_media_auth_update" on storage.objects;
create policy "kostella_media_auth_update" on storage.objects
    for update using (bucket_id = 'kostella-media' and auth.uid() = owner);

drop policy if exists "kostella_media_auth_delete" on storage.objects;
create policy "kostella_media_auth_delete" on storage.objects
    for delete using (bucket_id = 'kostella-media' and auth.uid() = owner);

insert into public.kos (
    id, uuid, name, category, address, price, rating, review_count,
    distance_to_campus, facilities, image_res, image_url, price_int,
    electricity_fee, water_fee, laundry_fee, available_rooms, total_rooms,
    room_type, distance_meters, latitude, longitude, is_favorite, updated_at, is_deleted
) values
(
    1, '00000000-0000-4000-8000-000000000001', 'Kos Cemara Residence', 'Putri · 3 kamar',
    'Jl. Kaliurang Km 4,5, Sleman, Yogyakarta', 'Rp1.200.000 /bulan', 4.8, 32,
    '800 m ke UGM', '["AC", "Wi-Fi", "KM dalam", "3 x 4 m"]'::jsonb, 'kos1', '', 1200000,
    100000, 50000, 75000, 3, 10,
    'Putri', 800, -7.7638, 110.3777, false, 1700000000000, false
),
(
    2, '00000000-0000-4000-8000-000000000002', 'Kos Taman Sari', 'Campur · 2 kamar',
    'Jl. Pogung Baru, Sinduadi, Mlati, Sleman', 'Rp1.350.000 /bulan', 4.7, 24,
    '1,2 km ke UGM', '["AC", "Wi-Fi", "KM dalam", "Parkir"]'::jsonb, 'kos2', '', 1350000,
    100000, 50000, 75000, 2, 8,
    'Campur', 1200, -7.7621, 110.3712, false, 1700000000000, false
),
(
    3, '00000000-0000-4000-8000-000000000003', 'Kos Melati Eksklusif', 'Putri · 4 kamar',
    'Jl. Pandega Marta No. 12, Depok, Sleman', 'Rp1.450.000 /bulan', 4.9, 41,
    '650 m ke UGM', '["AC", "Wi-Fi", "KM dalam", "Dapur"]'::jsonb, 'kos3', '', 1450000,
    120000, 50000, 75000, 4, 12,
    'Putri', 650, -7.7567, 110.3749, false, 1700000000000, false
),
(
    4, '00000000-0000-4000-8000-000000000004', 'Kos Graha Mandiri', 'Putra · 2 kamar',
    'Jl. Agro No. 8, Karangmalang, Sleman', 'Rp1.650.000 /bulan', 4.6, 19,
    '950 m ke UGM', '["AC", "Wi-Fi", "KM dalam", "Parkir", "Meja Kerja"]'::jsonb, 'kos4', '', 1650000,
    125000, 50000, 80000, 2, 6,
    'Putra', 950, -7.7729, 110.3842, false, 1700000000000, false
)
on conflict (id) do nothing;
