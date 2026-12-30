begin;

alter table public.rotation_records
    add column if not exists mileage integer,
    add column if not exists rotation_pattern text;

alter table public.rotation_records
    drop constraint if exists rotation_records_mileage_valid,
    add constraint rotation_records_mileage_valid
        check (mileage is null or mileage >= 0),
    drop constraint if exists rotation_records_pattern_length,
    add constraint rotation_records_pattern_length
        check (rotation_pattern is null or char_length(btrim(rotation_pattern)) <= 100);

commit;
