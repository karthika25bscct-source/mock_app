begin;

alter table public.vehicles
    add column if not exists rotation_interval_days integer,
    add column if not exists rotation_interval_mileage integer;

alter table public.vehicles
    drop constraint if exists vehicles_rotation_interval_days_valid,
    add constraint vehicles_rotation_interval_days_valid
        check (rotation_interval_days is null or rotation_interval_days between 1 and 3650),
    drop constraint if exists vehicles_rotation_interval_mileage_valid,
    add constraint vehicles_rotation_interval_mileage_valid
        check (rotation_interval_mileage is null or rotation_interval_mileage between 100 and 200000);

commit;
