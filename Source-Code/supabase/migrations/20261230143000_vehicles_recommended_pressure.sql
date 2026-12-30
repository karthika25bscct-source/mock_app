begin;

alter table public.vehicles
    add column if not exists recommended_pressure numeric(6,2),
    add column if not exists recommended_pressure_unit text not null default 'PSI';

alter table public.vehicles
    drop constraint if exists vehicles_recommended_pressure_unit_valid,
    add constraint vehicles_recommended_pressure_unit_valid
        check (recommended_pressure_unit in ('PSI', 'BAR')),
    drop constraint if exists vehicles_recommended_pressure_valid,
    add constraint vehicles_recommended_pressure_valid
        check (
            recommended_pressure is null
            or (recommended_pressure_unit = 'PSI' and recommended_pressure between 1 and 150)
            or (recommended_pressure_unit = 'BAR' and recommended_pressure between 0.1 and 10.3)
        );

commit;
