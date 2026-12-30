begin;

alter table public.tyres
    add column if not exists replacement_date date;

commit;
