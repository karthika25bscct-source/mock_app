begin;

alter table public.vehicles
    add column if not exists vehicle_type text,
    add column if not exists manufacturing_year integer;

alter table public.vehicles
    drop constraint if exists vehicles_type_length,
    add constraint vehicles_type_length
        check (vehicle_type is null or char_length(btrim(vehicle_type)) <= 50),
    drop constraint if exists vehicles_manufacturing_year_valid,
    add constraint vehicles_manufacturing_year_valid
        check (manufacturing_year is null or manufacturing_year between 1900 and 2100);

commit;
