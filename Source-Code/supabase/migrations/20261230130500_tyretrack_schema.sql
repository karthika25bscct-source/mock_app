begin;

create extension if not exists pgcrypto;

create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = public
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

create table public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    display_name text,
    avatar_url text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint profiles_display_name_length
        check (display_name is null or char_length(btrim(display_name)) between 1 and 100),
    constraint profiles_avatar_url_length
        check (avatar_url is null or char_length(avatar_url) <= 2048)
);

create table public.vehicles (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references public.profiles(id) on delete cascade,
    name text not null,
    registration text,
    make text,
    model text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint vehicles_name_length
        check (char_length(btrim(name)) between 1 and 100),
    constraint vehicles_registration_clean
        check (registration is null or char_length(btrim(registration)) between 1 and 20),
    constraint vehicles_make_length
        check (make is null or char_length(btrim(make)) <= 80),
    constraint vehicles_model_length
        check (model is null or char_length(btrim(model)) <= 80)
);

create table public.tyres (
    id uuid primary key default gen_random_uuid(),
    vehicle_id uuid not null references public.vehicles(id) on delete cascade,
    position text not null,
    brand text,
    install_date date,
    status text not null default 'active',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint tyres_position_valid
        check (position in ('Front Left', 'Front Right', 'Rear Left', 'Rear Right', 'Spare')),
    constraint tyres_status_valid
        check (status in ('active', 'spare', 'removed')),
    constraint tyres_brand_length
        check (brand is null or char_length(btrim(brand)) <= 100),
    constraint tyres_install_date_valid
        check (install_date is null or install_date <= current_date),
    constraint tyres_vehicle_position_unique unique (vehicle_id, position),
    constraint tyres_id_vehicle_unique unique (id, vehicle_id)
);

create table public.pressure_logs (
    id uuid primary key default gen_random_uuid(),
    tyre_id uuid not null,
    vehicle_id uuid not null,
    pressure numeric(6,2) not null,
    unit text not null default 'PSI',
    logged_at timestamptz not null default now(),
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint pressure_logs_tyre_vehicle_fk
        foreign key (tyre_id, vehicle_id)
        references public.tyres(id, vehicle_id)
        on delete cascade,
    constraint pressure_logs_unit_valid
        check (unit in ('PSI', 'BAR')),
    constraint pressure_logs_pressure_valid
        check (
            (unit = 'PSI' and pressure between 1 and 150)
            or (unit = 'BAR' and pressure between 0.1 and 10.3)
        ),
    constraint pressure_logs_notes_length
        check (notes is null or char_length(notes) <= 500)
);

create table public.rotation_records (
    id uuid primary key default gen_random_uuid(),
    tyre_id uuid not null,
    vehicle_id uuid not null,
    from_position text not null,
    to_position text not null,
    performed_at timestamptz not null default now(),
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint rotation_records_tyre_vehicle_fk
        foreign key (tyre_id, vehicle_id)
        references public.tyres(id, vehicle_id)
        on delete cascade,
    constraint rotation_records_from_position_valid
        check (from_position in ('Front Left', 'Front Right', 'Rear Left', 'Rear Right', 'Spare')),
    constraint rotation_records_to_position_valid
        check (to_position in ('Front Left', 'Front Right', 'Rear Left', 'Rear Right', 'Spare')),
    constraint rotation_records_positions_different
        check (from_position <> to_position),
    constraint rotation_records_notes_length
        check (notes is null or char_length(notes) <= 500)
);

create table public.maintenance_reminders (
    id uuid primary key default gen_random_uuid(),
    vehicle_id uuid not null references public.vehicles(id) on delete cascade,
    tyre_id uuid,
    reminder_type text not null,
    due_at timestamptz not null,
    snoozed_until timestamptz,
    status text not null default 'pending',
    completed_at timestamptz,
    notes text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint maintenance_reminders_tyre_vehicle_fk
        foreign key (tyre_id, vehicle_id)
        references public.tyres(id, vehicle_id)
        on delete cascade,
    constraint maintenance_reminders_type_valid
        check (reminder_type in ('pressure_check', 'rotation', 'tyre_replacement', 'service', 'other')),
    constraint maintenance_reminders_status_valid
        check (status in ('pending', 'snoozed', 'completed', 'cancelled')),
    constraint maintenance_reminders_snooze_valid
        check (status <> 'snoozed' or snoozed_until is not null),
    constraint maintenance_reminders_completed_valid
        check (
            (status = 'completed' and completed_at is not null)
            or (status <> 'completed' and completed_at is null)
        ),
    constraint maintenance_reminders_snooze_after_due
        check (snoozed_until is null or snoozed_until > due_at),
    constraint maintenance_reminders_notes_length
        check (notes is null or char_length(notes) <= 500),
    constraint maintenance_reminders_unique
        unique nulls not distinct (vehicle_id, tyre_id, reminder_type, due_at)
);

create trigger profiles_set_updated_at
before update on public.profiles
for each row execute function public.set_updated_at();

create trigger vehicles_set_updated_at
before update on public.vehicles
for each row execute function public.set_updated_at();

create trigger tyres_set_updated_at
before update on public.tyres
for each row execute function public.set_updated_at();

create trigger pressure_logs_set_updated_at
before update on public.pressure_logs
for each row execute function public.set_updated_at();

create trigger rotation_records_set_updated_at
before update on public.rotation_records
for each row execute function public.set_updated_at();

create trigger maintenance_reminders_set_updated_at
before update on public.maintenance_reminders
for each row execute function public.set_updated_at();

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    insert into public.profiles(id, display_name)
    values (
        new.id,
        coalesce(
            nullif(left(btrim(new.raw_user_meta_data->>'full_name'), 100), ''),
            nullif(left(split_part(coalesce(new.email, ''), '@', 1), 100), ''),
            'User'
        )
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();

commit;
