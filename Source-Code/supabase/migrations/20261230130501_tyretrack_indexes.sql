begin;

create unique index vehicles_owner_registration_unique
on public.vehicles(owner_id, lower(btrim(registration)))
where registration is not null;

create index vehicles_owner_created_idx
on public.vehicles(owner_id, created_at desc);

create index vehicles_owner_name_idx
on public.vehicles(owner_id, lower(name));

create index tyres_vehicle_status_idx
on public.tyres(vehicle_id, status);

create index tyres_vehicle_position_idx
on public.tyres(vehicle_id, position);

create index pressure_logs_tyre_logged_idx
on public.pressure_logs(tyre_id, logged_at desc);

create index pressure_logs_vehicle_logged_idx
on public.pressure_logs(vehicle_id, logged_at desc);

create index pressure_logs_unit_logged_idx
on public.pressure_logs(unit, logged_at desc);

create index rotation_records_tyre_performed_idx
on public.rotation_records(tyre_id, performed_at desc);

create index rotation_records_vehicle_performed_idx
on public.rotation_records(vehicle_id, performed_at desc);

create index maintenance_reminders_vehicle_due_idx
on public.maintenance_reminders(vehicle_id, due_at);

create index maintenance_reminders_tyre_due_idx
on public.maintenance_reminders(tyre_id, due_at)
where tyre_id is not null;

create index maintenance_reminders_status_due_idx
on public.maintenance_reminders(status, due_at)
where status in ('pending', 'snoozed');

create index maintenance_reminders_open_due_idx
on public.maintenance_reminders(due_at)
where status in ('pending', 'snoozed');

commit;
