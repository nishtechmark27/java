-- ============================================================================
-- Promote an existing Supabase Auth user to DriveRent super_admin.
-- 1. First create/sign up the user in Supabase Auth (Dashboard -> Authentication -> Users).
-- 2. Replace 'admin@driverent.in' below and execute in Supabase SQL Editor.
-- ============================================================================

insert into public.admins (id, email, display_name, role, active)
select
  u.id,
  u.email,
  coalesce(u.raw_user_meta_data ->> 'full_name', 'DriveRent Super Admin'),
  'super_admin',
  true
from auth.users u
where u.email = 'admin@driverent.in'
on conflict (id) do update set
  role = 'super_admin',
  active = true,
  updated_at = now();
