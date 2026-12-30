begin;

alter table public.profiles enable row level security;
alter table public.vehicles enable row level security;
alter table public.tyres enable row level security;
alter table public.pressure_logs enable row level security;
alter table public.rotation_records enable row level security;
alter table public.maintenance_reminders enable row level security;

create policy profiles_select_own
on public.profiles for select to authenticated
using (id = auth.uid());

create policy profiles_insert_own
on public.profiles for insert to authenticated
with check (id = auth.uid());

create policy profiles_update_own
on public.profiles for update to authenticated
using (id = auth.uid())
with check (id = auth.uid());

create policy vehicles_all_own
on public.vehicles for all to authenticated
using (owner_id = auth.uid())
with check (owner_id = auth.uid());

create policy tyres_all_owned_vehicle
on public.tyres for all to authenticated
using (
    exists (
        select 1 from public.vehicles v
        where v.id = tyres.vehicle_id and v.owner_id = auth.uid()
    )
)
with check (
    exists (
        select 1 from public.vehicles v
        where v.id = tyres.vehicle_id and v.owner_id = auth.uid()
    )
);

create policy pressure_logs_all_owned_tyre
on public.pressure_logs for all to authenticated
using (
    exists (
        select 1 from public.vehicles v
        where v.id = pressure_logs.vehicle_id and v.owner_id = auth.uid()
    )
)
with check (
    exists (
        select 1 from public.vehicles v
        where v.id = pressure_logs.vehicle_id and v.owner_id = auth.uid()
    )
);

create policy rotation_records_all_owned_tyre
on public.rotation_records for all to authenticated
using (
    exists (
        select 1 from public.vehicles v
        where v.id = rotation_records.vehicle_id and v.owner_id = auth.uid()
    )
)
with check (
    exists (
        select 1 from public.vehicles v
        where v.id = rotation_records.vehicle_id and v.owner_id = auth.uid()
    )
);

create policy maintenance_reminders_all_owned_vehicle
on public.maintenance_reminders for all to authenticated
using (
    exists (
        select 1 from public.vehicles v
        where v.id = maintenance_reminders.vehicle_id and v.owner_id = auth.uid()
    )
)
with check (
    exists (
        select 1 from public.vehicles v
        where v.id = maintenance_reminders.vehicle_id and v.owner_id = auth.uid()
    )
);

grant select, insert, update, delete on public.profiles to authenticated;
grant select, insert, update, delete on public.vehicles to authenticated;
grant select, insert, update, delete on public.tyres to authenticated;
grant select, insert, update, delete on public.pressure_logs to authenticated;
grant select, insert, update, delete on public.rotation_records to authenticated;
grant select, insert, update, delete on public.maintenance_reminders to authenticated;

commit;
