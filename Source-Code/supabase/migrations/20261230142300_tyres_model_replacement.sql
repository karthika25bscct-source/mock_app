begin;

alter table public.tyres
    add column if not exists model text,
    add column if not exists replacement_info text;

alter table public.tyres
    drop constraint if exists tyres_model_length,
    add constraint tyres_model_length
        check (model is null or char_length(btrim(model)) <= 100),
    drop constraint if exists tyres_replacement_info_length,
    add constraint tyres_replacement_info_length
        check (replacement_info is null or char_length(replacement_info) <= 500);

commit;
