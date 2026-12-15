-- ============================================================================
-- DriveRent India (Sullia, Dakshina Kannada, Karnataka) — Supabase PostgreSQL Schema
-- Includes tables, indexes, Row-Level Security (RLS), Storage buckets,
-- trusted RPC functions (calculate_booking_quote, create_booking,
-- update_booking_status, record_payment_or_refund, send_admin_notification),
-- and automatic profile provisioning trigger.
-- ============================================================================

create extension if not exists "pgcrypto";
create extension if not exists "btree_gist";

-- ============================================================================
-- 1. TABLES
-- ============================================================================

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  full_name text not null check (char_length(full_name) between 2 and 100),
  phone text default '+91 ',
  address text default '',
  city text not null default 'Sullia',
  district text not null default 'Dakshina Kannada',
  state text not null default 'Karnataka',
  pin_code text not null default '574239',
  preferred_currency text not null default 'INR',
  timezone text not null default 'Asia/Kolkata',
  locale text not null default 'en-IN',
  driver_license_number text default '',
  driver_license_expiry text default '',
  license_verified boolean not null default false,
  account_status text not null default 'active' check (account_status in ('active', 'suspended')),
  avatar_url text default '',
  push_tokens text[] not null default '{}',
  total_bookings integer not null default 0 check (total_bookings >= 0),
  total_spent numeric(12,2) not null default 0 check (total_spent >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.admins (
  id uuid primary key references auth.users(id) on delete cascade,
  email text not null,
  display_name text not null,
  role text not null default 'fleet_manager' check (role in ('super_admin', 'fleet_manager', 'support_admin')),
  active boolean not null default true,
  last_login_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.categories (
  id text primary key,
  name text not null check (char_length(name) between 2 and 80),
  description text default '',
  icon_name text default 'directions_car',
  sort_order integer not null default 1 check (sort_order >= 0),
  deposit_multiplier numeric(4,2) not null default 1.00 check (deposit_multiplier between 0.50 and 5.00),
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.vehicles (
  id text primary key,
  make text not null,
  model text not null,
  year integer not null check (year between 1995 and 2035),
  title text not null,
  category_id text not null references public.categories(id),
  category_name text not null,
  daily_rate numeric(10,2) not null check (daily_rate > 0),
  security_deposit numeric(10,2) not null default 0 check (security_deposit >= 0),
  transmission text not null check (transmission in ('Automatic', 'Manual')),
  fuel_type text not null check (fuel_type in ('Electric', 'Hybrid', 'Petrol', 'Diesel')),
  seats integer not null default 5 check (seats between 2 and 15),
  doors integer not null default 4 check (doors between 2 and 6),
  luggage_capacity integer not null default 3 check (luggage_capacity >= 0),
  mileage_km numeric(10,1) not null default 0 check (mileage_km >= 0),
  license_plate text not null,
  vin text default '',
  color text default '',
  location text not null default 'Sullia Town Hub (KVG Circle), Karnataka 574239',
  description text default '',
  features text[] not null default '{}',
  image_urls text[] not null default '{}',
  status text not null default 'available' check (status in ('available', 'rented', 'maintenance', 'archived')),
  rating numeric(3,2) not null default 5.0 check (rating between 0 and 5),
  review_count integer not null default 0 check (review_count >= 0),
  archived boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.bookings (
  id uuid primary key default gen_random_uuid(),
  booking_code text not null unique,
  user_id uuid not null references public.profiles(id),
  customer_name text not null,
  customer_email text not null,
  customer_phone text default '',
  vehicle_id text not null references public.vehicles(id),
  vehicle_title text not null,
  vehicle_image_url text default '',
  pickup_location text not null,
  return_location text not null,
  pickup_date timestamptz not null,
  return_date timestamptz not null,
  rental_days integer not null check (rental_days >= 1),
  daily_rate numeric(10,2) not null check (daily_rate > 0),
  subtotal numeric(12,2) not null check (subtotal >= 0),
  discount_amount numeric(12,2) not null default 0 check (discount_amount >= 0),
  tax_rate numeric(5,4) not null default 0.18,
  tax_amount numeric(12,2) not null default 0 check (tax_amount >= 0),
  security_deposit numeric(12,2) not null default 0 check (security_deposit >= 0),
  total_amount numeric(12,2) not null check (total_amount >= 0),
  status text not null default 'pending' check (status in ('pending', 'confirmed', 'active', 'completed', 'cancelled', 'rejected')),
  payment_status text not null default 'pending' check (payment_status in ('pending', 'authorized', 'paid', 'partially_refunded', 'refunded', 'failed')),
  notes text default '',
  rejection_reason text default '',
  cancellation_reason text default '',
  cancellation_fee numeric(12,2) not null default 0,
  reviewed_by uuid references auth.users(id),
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (return_date > pickup_date),
  -- Database-level overlap prevention for active/pending/confirmed bookings on the same vehicle
  constraint bookings_no_overlap exclude using gist (
    vehicle_id with =,
    tstzrange(pickup_date, return_date, '[)') with &&
  ) where (status in ('pending', 'confirmed', 'active'))
);

-- Privacy-safe availability slots table for customer calendars (contains zero PII)
create table if not exists public.booked_slots (
  booking_id uuid primary key references public.bookings(id) on delete cascade,
  vehicle_id text not null references public.vehicles(id) on delete cascade,
  pickup_date timestamptz not null,
  return_date timestamptz not null,
  status text not null check (status in ('pending', 'confirmed', 'active')),
  updated_at timestamptz not null default now()
);

create table if not exists public.payments (
  id uuid primary key default gen_random_uuid(),
  booking_id uuid not null references public.bookings(id) on delete cascade,
  booking_code text not null,
  user_id uuid not null references public.profiles(id),
  customer_name text default '',
  amount numeric(12,2) not null check (amount >= 0),
  deposit_amount numeric(12,2) not null default 0 check (deposit_amount >= 0),
  refunded_amount numeric(12,2) not null default 0 check (refunded_amount >= 0),
  currency text not null default 'INR',
  method text not null default 'card' check (method in ('card', 'bank_transfer', 'cash_at_pickup', 'upi')),
  status text not null default 'pending' check (status in ('pending', 'authorized', 'paid', 'partially_refunded', 'refunded', 'failed')),
  deposit_status text not null default 'pending' check (deposit_status in ('pending', 'held', 'released', 'forfeited')),
  transaction_ref text default '',
  refund_reason text default '',
  processed_by text default 'system',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.maintenance (
  id text primary key,
  vehicle_id text not null references public.vehicles(id) on delete cascade,
  vehicle_title text not null,
  service_type text not null check (service_type in ('Routine Service', 'Tire Replacement', 'Brake Inspection', 'Body Repair', 'Detailing', 'Other')),
  description text not null,
  vendor text default '',
  cost numeric(12,2) not null default 0 check (cost >= 0),
  scheduled_date timestamptz not null default now(),
  completed_date timestamptz,
  status text not null default 'scheduled' check (status in ('scheduled', 'in_progress', 'completed', 'cancelled')),
  created_by uuid not null references auth.users(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id text not null, -- user UUID string or 'ALL'
  title text not null,
  body text not null,
  type text not null default 'system' check (type in ('booking_update', 'payment_update', 'promo', 'system')),
  related_booking_id text default '',
  read boolean not null default false,
  created_by text default 'system',
  created_at timestamptz not null default now()
);

create table if not exists public.settings (
  id text primary key,
  data jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_uid text not null,
  actor_email text default '',
  actor_role text not null,
  action text not null,
  entity_type text not null,
  entity_id text not null,
  summary text not null,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.support_tickets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  user_email text not null,
  subject text not null check (char_length(subject) between 3 and 120),
  message text not null check (char_length(message) between 10 and 2000),
  booking_code text default '',
  status text not null default 'open' check (status in ('open', 'resolved')),
  created_at timestamptz not null default now()
);

-- Indexes
create index if not exists idx_vehicles_archived_cat on public.vehicles(archived, category_id, daily_rate);
create index if not exists idx_bookings_user_created on public.bookings(user_id, created_at desc);
create index if not exists idx_bookings_vehicle_status on public.bookings(vehicle_id, status, pickup_date);
create index if not exists idx_booked_slots_vehicle on public.booked_slots(vehicle_id);
create index if not exists idx_payments_booking on public.payments(booking_id, created_at desc);
create index if not exists idx_notifications_user on public.notifications(user_id, created_at desc);
create index if not exists idx_audit_logs_created on public.audit_logs(created_at desc);

-- ============================================================================
-- 2. SECURITY HELPERS & TRIGGERS
-- ============================================================================

create or replace function public.is_active_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.admins a
    where a.id = auth.uid()
      and a.active = true
  );
$$;

-- Automatically create profile when a new user registers via Supabase Auth
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (
    id, email, full_name, phone, city, district, state, pin_code, preferred_currency, timezone, locale
  ) values (
    new.id,
    coalesce(new.email, ''),
    coalesce(new.raw_user_meta_data ->> 'full_name', split_part(coalesce(new.email, 'Customer'), '@', 1)),
    coalesce(new.raw_user_meta_data ->> 'phone', '+91 '),
    coalesce(new.raw_user_meta_data ->> 'city', 'Sullia'),
    coalesce(new.raw_user_meta_data ->> 'district', 'Dakshina Kannada'),
    coalesce(new.raw_user_meta_data ->> 'state', 'Karnataka'),
    coalesce(new.raw_user_meta_data ->> 'pin_code', '574239'),
    'INR',
    'Asia/Kolkata',
    'en-IN'
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

-- Keep vehicle status synchronized when maintenance becomes in_progress or completed
create or replace function public.sync_vehicle_on_maintenance()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if new.status = 'in_progress' then
    update public.vehicles set status = 'maintenance', updated_at = now()
    where id = new.vehicle_id and status = 'available';
  elsif new.status = 'completed' then
    update public.vehicles set status = 'available', updated_at = now()
    where id = new.vehicle_id and status = 'maintenance';
  end if;
  return new;
end;
$$;

drop trigger if exists trg_maintenance_vehicle_sync on public.maintenance;
create trigger trg_maintenance_vehicle_sync
  after insert or update on public.maintenance
  for each row execute procedure public.sync_vehicle_on_maintenance();

-- ============================================================================
-- 3. ROW-LEVEL SECURITY (RLS) POLICIES
-- ============================================================================

alter table public.profiles enable row level security;
alter table public.admins enable row level security;
alter table public.categories enable row level security;
alter table public.vehicles enable row level security;
alter table public.bookings enable row level security;
alter table public.booked_slots enable row level security;
alter table public.payments enable row level security;
alter table public.maintenance enable row level security;
alter table public.notifications enable row level security;
alter table public.settings enable row level security;
alter table public.audit_logs enable row level security;
alter table public.support_tickets enable row level security;

-- profiles
create policy "profiles_select_own_or_admin" on public.profiles
  for select using (auth.uid() = id or public.is_active_admin());

create policy "profiles_insert_own" on public.profiles
  for insert with check (
    auth.uid() = id
    and license_verified = false
    and account_status = 'active'
    and total_bookings = 0
    and total_spent = 0
  );

create policy "profiles_update_own_safe" on public.profiles
  for update using (auth.uid() = id)
  with check (
    auth.uid() = id
    and license_verified = (select p.license_verified from public.profiles p where p.id = auth.uid())
    and account_status = (select p.account_status from public.profiles p where p.id = auth.uid())
    and total_bookings = (select p.total_bookings from public.profiles p where p.id = auth.uid())
    and total_spent = (select p.total_spent from public.profiles p where p.id = auth.uid())
  );

create policy "profiles_update_admin" on public.profiles
  for update using (public.is_active_admin());

-- admins (read own or active admin; mutations via SQL/service role only)
create policy "admins_select_own_or_admin" on public.admins
  for select using (auth.uid() = id or public.is_active_admin());

-- categories
create policy "categories_select_active_or_admin" on public.categories
  for select using (active = true or public.is_active_admin());
create policy "categories_write_admin" on public.categories
  for all using (public.is_active_admin()) with check (public.is_active_admin());

-- vehicles
create policy "vehicles_select_non_archived_or_admin" on public.vehicles
  for select using (archived = false or public.is_active_admin());
create policy "vehicles_write_admin" on public.vehicles
  for all using (public.is_active_admin()) with check (public.is_active_admin());

-- booked_slots (public read, RPC-only writes)
create policy "booked_slots_select_all" on public.booked_slots
  for select using (true);

-- bookings (owner or active admin read; RPC-only writes to guarantee pricing & overlap checks)
create policy "bookings_select_owner_or_admin" on public.bookings
  for select using (auth.uid() = user_id or public.is_active_admin());

-- payments (owner or active admin read; RPC-only writes)
create policy "payments_select_owner_or_admin" on public.payments
  for select using (auth.uid() = user_id or public.is_active_admin());

-- maintenance (admin only)
create policy "maintenance_admin_all" on public.maintenance
  for all using (public.is_active_admin()) with check (public.is_active_admin());

-- notifications
create policy "notifications_select_target_or_admin" on public.notifications
  for select using (
    user_id = auth.uid()::text or user_id = 'ALL' or public.is_active_admin()
  );
create policy "notifications_insert_admin" on public.notifications
  for insert with check (public.is_active_admin());
create policy "notifications_update_owner_read" on public.notifications
  for update using (user_id = auth.uid()::text or public.is_active_admin())
  with check (user_id = auth.uid()::text or public.is_active_admin());
create policy "notifications_delete_admin" on public.notifications
  for delete using (public.is_active_admin());

-- settings (readable by all so public site & apps can load regional/tax policy; writable by admins)
create policy "settings_select_all" on public.settings
  for select using (true);
create policy "settings_write_admin" on public.settings
  for all using (public.is_active_admin()) with check (public.is_active_admin());

-- audit_logs (read-only for active admins)
create policy "audit_logs_select_admin" on public.audit_logs
  for select using (public.is_active_admin());

-- support_tickets
create policy "support_select_owner_or_admin" on public.support_tickets
  for select using (auth.uid() = user_id or public.is_active_admin());
create policy "support_insert_owner" on public.support_tickets
  for insert with check (auth.uid() = user_id and status = 'open');
create policy "support_update_admin" on public.support_tickets
  for update using (public.is_active_admin());

-- ============================================================================
-- 4. TRUSTED SERVER-SIDE RPC FUNCTIONS (SECURITY DEFINER)
-- ============================================================================

create or replace function public.calculate_booking_quote(
  p_vehicle_id text,
  p_pickup_date timestamptz,
  p_return_date timestamptz
)
returns jsonb
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  v_veh public.vehicles%rowtype;
  v_dep_mult numeric := 1.0;
  v_pricing jsonb := '{}'::jsonb;
  v_policy jsonb := '{}'::jsonb;
  v_tax_rate numeric := 0.18;
  v_weekly_disc numeric := 10;
  v_max_days integer := 60;
  v_diff_hours numeric;
  v_whole_days integer;
  v_rem_hours numeric;
  v_days integer;
  v_subtotal numeric;
  v_discount numeric;
  v_taxable numeric;
  v_tax numeric;
  v_deposit numeric;
  v_total numeric;
begin
  if p_return_date <= p_pickup_date then
    raise exception 'Return date must be after pickup date.';
  end if;

  select * into v_veh from public.vehicles where id = p_vehicle_id and archived = false;
  if not found then
    raise exception 'Vehicle not found.';
  end if;

  select deposit_multiplier into v_dep_mult from public.categories where id = v_veh.category_id;
  v_dep_mult := coalesce(v_dep_mult, 1.0);

  select data into v_pricing from public.settings where id = 'pricing';
  select data into v_policy from public.settings where id = 'bookingPolicy';

  v_tax_rate := coalesce((v_pricing ->> 'taxRate')::numeric, 0.18);
  v_weekly_disc := coalesce((v_pricing ->> 'weeklyDiscountPercent')::numeric, 10);
  v_max_days := coalesce((v_policy ->> 'maxRentalDays')::integer, 60);

  v_diff_hours := extract(epoch from (p_return_date - p_pickup_date)) / 3600.0;
  v_whole_days := floor(v_diff_hours / 24.0)::integer;
  v_rem_hours := v_diff_hours - (v_whole_days * 24.0);
  if v_whole_days = 0 then
    v_days := 1;
  elsif v_rem_hours > 2.0 then
    v_days := v_whole_days + 1;
  else
    v_days := v_whole_days;
  end if;

  if v_days > v_max_days then
    raise exception 'Maximum rental duration is % days.', v_max_days;
  end if;

  v_subtotal := round(v_veh.daily_rate * v_days, 2);
  v_discount := case when v_days >= 7 then round(v_subtotal * (greatest(0, v_weekly_disc) / 100.0), 2) else 0 end;
  v_taxable := round(v_subtotal - v_discount, 2);
  v_tax := round(v_taxable * greatest(0, v_tax_rate), 2);
  v_deposit := round(v_veh.security_deposit * greatest(0.5, v_dep_mult), 2);
  v_total := round(v_taxable + v_tax + v_deposit, 2);

  return jsonb_build_object(
    'rentalDays', v_days,
    'dailyRate', round(v_veh.daily_rate, 2),
    'subtotal', v_subtotal,
    'discountAmount', v_discount,
    'taxRate', v_tax_rate,
    'taxAmount', v_tax,
    'securityDeposit', v_deposit,
    'totalAmount', v_total,
    'currency', coalesce(v_pricing ->> 'currency', 'INR'),
    'autoConfirmBookings', coalesce((v_policy ->> 'autoConfirmBookings')::boolean, false),
    'freeCancellationHours', coalesce((v_policy ->> 'freeCancellationHours')::integer, 24),
    'lateCancellationFeePercent', coalesce((v_policy ->> 'lateCancellationFeePercent')::numeric, 20)
  );
end;
$$;

create or replace function public.create_booking(
  p_vehicle_id text,
  p_pickup_date timestamptz,
  p_return_date timestamptz,
  p_pickup_location text default null,
  p_return_location text default null,
  p_payment_method text default 'card',
  p_notes text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_profile public.profiles%rowtype;
  v_veh public.vehicles%rowtype;
  v_policy jsonb := '{}'::jsonb;
  v_quote jsonb;
  v_booking_id uuid := gen_random_uuid();
  v_booking_code text;
  v_status text;
  v_pay_status text;
  v_pickup_loc text;
  v_return_loc text;
  v_method text;
begin
  if v_uid is null then
    raise exception 'Sign in required to book a vehicle.';
  end if;
  if p_pickup_date < now() - interval '15 minutes' then
    raise exception 'Pickup date cannot be in the past.';
  end if;

  select * into v_profile from public.profiles where id = v_uid;
  if not found then
    raise exception 'Complete your profile before booking.';
  end if;
  if v_profile.account_status = 'suspended' then
    raise exception 'Your account is currently suspended.';
  end if;

  select data into v_policy from public.settings where id = 'bookingPolicy';
  if coalesce((v_policy ->> 'requireLicenseVerification')::boolean, false) and not v_profile.license_verified then
    raise exception 'Driver license verification is required before booking.';
  end if;

  -- Lock vehicle row to serialize concurrent booking checks
  select * into v_veh from public.vehicles where id = p_vehicle_id and archived = false for update;
  if not found then
    raise exception 'Vehicle not available.';
  end if;
  if v_veh.status in ('maintenance', 'archived') then
    raise exception 'Vehicle is currently unavailable for booking.';
  end if;

  if exists (
    select 1 from public.bookings b
    where b.vehicle_id = p_vehicle_id
      and b.status in ('pending', 'confirmed', 'active')
      and tstzrange(b.pickup_date, b.return_date, '[)') && tstzrange(p_pickup_date, p_return_date, '[)')
  ) then
    raise exception 'Selected dates conflict with an existing reservation for this vehicle.';
  end if;

  v_quote := public.calculate_booking_quote(p_vehicle_id, p_pickup_date, p_return_date);
  v_booking_code := 'DR-' || extract(year from now())::integer || '-' || upper(substr(replace(v_booking_id::text, '-', ''), 1, 6));
  v_status := case when coalesce((v_policy ->> 'autoConfirmBookings')::boolean, false) then 'confirmed' else 'pending' end;
  v_method := case when p_payment_method in ('card', 'bank_transfer', 'cash_at_pickup', 'upi') then p_payment_method else 'card' end;
  v_pay_status := case when v_method = 'cash_at_pickup' then 'pending' else 'authorized' end;
  v_pickup_loc := left(coalesce(nullif(trim(p_pickup_location), ''), v_veh.location, 'Sullia Town Hub (KVG Circle), Karnataka 574239'), 120);
  v_return_loc := left(coalesce(nullif(trim(p_return_location), ''), v_pickup_loc), 120);

  insert into public.bookings (
    id, booking_code, user_id, customer_name, customer_email, customer_phone,
    vehicle_id, vehicle_title, vehicle_image_url, pickup_location, return_location,
    pickup_date, return_date, rental_days, daily_rate, subtotal, discount_amount,
    tax_rate, tax_amount, security_deposit, total_amount, status, payment_status, notes
  ) values (
    v_booking_id, v_booking_code, v_uid, v_profile.full_name, v_profile.email, coalesce(v_profile.phone, ''),
    p_vehicle_id, v_veh.title, coalesce(v_veh.image_urls[1], ''), v_pickup_loc, v_return_loc,
    p_pickup_date, p_return_date,
    (v_quote ->> 'rentalDays')::integer,
    (v_quote ->> 'dailyRate')::numeric,
    (v_quote ->> 'subtotal')::numeric,
    (v_quote ->> 'discountAmount')::numeric,
    (v_quote ->> 'taxRate')::numeric,
    (v_quote ->> 'taxAmount')::numeric,
    (v_quote ->> 'securityDeposit')::numeric,
    (v_quote ->> 'totalAmount')::numeric,
    v_status, v_pay_status, left(coalesce(p_notes, ''), 500)
  );

  insert into public.payments (
    booking_id, booking_code, user_id, customer_name, amount, deposit_amount,
    currency, method, status, deposit_status, transaction_ref
  ) values (
    v_booking_id, v_booking_code, v_uid, v_profile.full_name,
    round((v_quote ->> 'subtotal')::numeric - (v_quote ->> 'discountAmount')::numeric + (v_quote ->> 'taxAmount')::numeric, 2),
    (v_quote ->> 'securityDeposit')::numeric,
    coalesce(v_quote ->> 'currency', 'INR'),
    v_method, v_pay_status,
    case when v_pay_status = 'authorized' then 'held' else 'pending' end,
    'TXN-' || v_booking_code
  );

  insert into public.booked_slots (booking_id, vehicle_id, pickup_date, return_date, status)
  values (v_booking_id, p_vehicle_id, p_pickup_date, p_return_date, v_status);

  update public.profiles set total_bookings = total_bookings + 1, updated_at = now() where id = v_uid;

  insert into public.notifications (user_id, title, body, type, related_booking_id)
  values (
    v_uid::text,
    case when v_status = 'confirmed' then 'Booking Confirmed' else 'Booking Submitted' end,
    case when v_status = 'confirmed'
      then 'Your reservation ' || v_booking_code || ' for ' || v_veh.title || ' is confirmed.'
      else 'Your reservation ' || v_booking_code || ' for ' || v_veh.title || ' is pending admin review.'
    end,
    'booking_update',
    v_booking_id::text
  );

  insert into public.audit_logs (actor_uid, actor_email, actor_role, action, entity_type, entity_id, summary, metadata)
  values (
    v_uid::text, v_profile.email, 'customer', 'BOOKING_CREATED', 'booking', v_booking_id::text,
    'Booking ' || v_booking_code || ' created (' || v_status || ') for ' || v_veh.title,
    jsonb_build_object('totalAmount', (v_quote ->> 'totalAmount')::numeric, 'currency', coalesce(v_quote ->> 'currency', 'INR'))
  );

  return jsonb_build_object(
    'bookingId', v_booking_id,
    'bookingCode', v_booking_code,
    'status', v_status,
    'paymentStatus', v_pay_status,
    'quote', v_quote,
    'vehicleTitle', v_veh.title
  );
end;
$$;

create or replace function public.update_booking_status(
  p_booking_id uuid,
  p_next_status text,
  p_reason text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_is_admin boolean := public.is_active_admin();
  v_b public.bookings%rowtype;
  v_policy jsonb := '{}'::jsonb;
  v_free_hours integer := 24;
  v_late_pct numeric := 20;
  v_hours_until numeric;
  v_cancel_fee numeric := 0;
  v_pay public.payments%rowtype;
  v_refund_status text;
  v_actor_email text := '';
begin
  if v_uid is null then
    raise exception 'Authentication required.';
  end if;

  select * into v_b from public.bookings where id = p_booking_id for update;
  if not found then
    raise exception 'Booking not found.';
  end if;

  if not v_is_admin then
    if v_b.user_id <> v_uid then
      raise exception 'Permission denied.';
    end if;
    if p_next_status <> 'cancelled' then
      raise exception 'Customers can only cancel bookings.';
    end if;
  end if;

  if not (
    (v_b.status = 'pending' and p_next_status in ('confirmed', 'rejected', 'cancelled')) or
    (v_b.status = 'confirmed' and p_next_status in ('active', 'cancelled')) or
    (v_b.status = 'active' and p_next_status = 'completed')
  ) then
    raise exception 'Cannot transition booking from % to %.', v_b.status, p_next_status;
  end if;

  if p_next_status = 'rejected' and char_length(trim(coalesce(p_reason, ''))) < 3 then
    raise exception 'A rejection reason is required.';
  end if;

  select data into v_policy from public.settings where id = 'bookingPolicy';
  v_free_hours := coalesce((v_policy ->> 'freeCancellationHours')::integer, 24);
  v_late_pct := coalesce((v_policy ->> 'lateCancellationFeePercent')::numeric, 20);

  if p_next_status = 'cancelled' and not v_is_admin then
    v_hours_until := extract(epoch from (v_b.pickup_date - now())) / 3600.0;
    if v_hours_until < v_free_hours then
      v_cancel_fee := round(greatest(0, v_b.subtotal - v_b.discount_amount) * (greatest(0, v_late_pct) / 100.0), 2);
    end if;
  end if;

  update public.bookings set
    status = p_next_status,
    rejection_reason = case when p_next_status = 'rejected' then left(trim(p_reason), 400) else rejection_reason end,
    cancellation_reason = case when p_next_status = 'cancelled' then left(coalesce(nullif(trim(p_reason), ''), 'Cancelled by user'), 400) else cancellation_reason end,
    cancellation_fee = case when p_next_status = 'cancelled' then v_cancel_fee else cancellation_fee end,
    reviewed_by = case when v_is_admin then v_uid else reviewed_by end,
    reviewed_at = case when v_is_admin then now() else reviewed_at end,
    updated_at = now()
  where id = p_booking_id;

  if p_next_status in ('cancelled', 'rejected', 'completed') then
    delete from public.booked_slots where booking_id = p_booking_id;
  else
    update public.booked_slots set status = p_next_status, updated_at = now() where booking_id = p_booking_id;
  end if;

  if p_next_status = 'active' then
    update public.vehicles set status = 'rented', updated_at = now() where id = v_b.vehicle_id;
  elsif p_next_status in ('completed', 'cancelled') and v_b.status = 'active' then
    update public.vehicles set status = 'available', updated_at = now() where id = v_b.vehicle_id;
  end if;

  if p_next_status = 'completed' then
    update public.profiles
    set total_spent = total_spent + round(v_b.subtotal - v_b.discount_amount + v_b.tax_amount, 2),
        updated_at = now()
    where id = v_b.user_id;
  end if;

  select * into v_pay from public.payments where booking_id = p_booking_id limit 1;
  if found and p_next_status in ('rejected', 'cancelled') then
    v_refund_status := case
      when v_pay.status = 'pending' then 'failed'
      when v_pay.status = 'paid' and v_cancel_fee > 0 then 'partially_refunded'
      else 'refunded'
    end;
    update public.payments set
      status = v_refund_status,
      deposit_status = 'released',
      refunded_amount = case when v_pay.status = 'paid' then greatest(0, round(v_pay.amount - v_cancel_fee, 2)) else 0 end,
      refund_reason = case when p_next_status = 'rejected' then 'Booking rejected' else 'Booking cancelled' end,
      updated_at = now()
    where id = v_pay.id;

    update public.bookings set payment_status = v_refund_status, updated_at = now() where id = p_booking_id;
  end if;

  insert into public.notifications (user_id, title, body, type, related_booking_id, created_by)
  values (
    v_b.user_id::text,
    case p_next_status
      when 'confirmed' then 'Booking Confirmed'
      when 'rejected' then 'Booking Declined'
      when 'active' then 'Rental Started'
      when 'completed' then 'Rental Completed'
      else 'Booking Cancelled'
    end,
    case when p_next_status = 'rejected'
      then 'Booking ' || v_b.booking_code || ' (' || v_b.vehicle_title || ') was declined: ' || p_reason
      else 'Booking ' || v_b.booking_code || ' (' || v_b.vehicle_title || ') is now ' || p_next_status || '.'
    end,
    'booking_update',
    p_booking_id::text,
    case when v_is_admin then v_uid::text else 'system' end
  );

  select email into v_actor_email from auth.users where id = v_uid;
  insert into public.audit_logs (actor_uid, actor_email, actor_role, action, entity_type, entity_id, summary, metadata)
  values (
    v_uid::text, coalesce(v_actor_email, ''), case when v_is_admin then 'admin' else 'customer' end,
    'BOOKING_' || upper(p_next_status), 'booking', p_booking_id::text,
    'Booking ' || v_b.booking_code || ' changed from ' || v_b.status || ' to ' || p_next_status,
    jsonb_build_object('reason', coalesce(p_reason, ''), 'cancellationFee', v_cancel_fee)
  );

  return jsonb_build_object(
    'bookingId', p_booking_id,
    'bookingCode', v_b.booking_code,
    'previousStatus', v_b.status,
    'nextStatus', p_next_status,
    'cancellationFee', v_cancel_fee
  );
end;
$$;

create or replace function public.record_payment_or_refund(
  p_payment_id uuid,
  p_action text,
  p_refund_amount numeric default 0,
  p_reason text default '',
  p_transaction_ref text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_pay public.payments%rowtype;
  v_next_pay_status text := null;
  v_next_dep_status text := null;
  v_new_refunded numeric;
  v_actor_email text := '';
begin
  if not public.is_active_admin() then
    raise exception 'Active administrator privileges required.';
  end if;

  select * into v_pay from public.payments where id = p_payment_id for update;
  if not found then
    raise exception 'Payment record not found.';
  end if;

  if p_action = 'mark_paid' then
    v_next_pay_status := 'paid';
    v_next_dep_status := 'held';
    update public.payments set
      status = 'paid',
      deposit_status = 'held',
      transaction_ref = coalesce(nullif(trim(p_transaction_ref), ''), transaction_ref),
      processed_by = v_uid::text,
      updated_at = now()
    where id = p_payment_id;
  elsif p_action = 'refund' then
    if p_refund_amount <= 0 or p_refund_amount > v_pay.amount then
      raise exception 'Refund amount must be between 0 and payment amount.';
    end if;
    v_new_refunded := round(v_pay.refunded_amount + p_refund_amount, 2);
    if v_new_refunded > v_pay.amount then
      raise exception 'Total refunded exceeds original payment amount.';
    end if;
    v_next_pay_status := case when v_new_refunded >= v_pay.amount then 'refunded' else 'partially_refunded' end;
    update public.payments set
      refunded_amount = v_new_refunded,
      status = v_next_pay_status,
      refund_reason = left(coalesce(nullif(trim(p_reason), ''), 'Admin refund'), 300),
      processed_by = v_uid::text,
      updated_at = now()
    where id = p_payment_id;
  elsif p_action = 'release_deposit' then
    v_next_dep_status := 'released';
    update public.payments set deposit_status = 'released', processed_by = v_uid::text, updated_at = now() where id = p_payment_id;
  elsif p_action = 'forfeit_deposit' then
    v_next_dep_status := 'forfeited';
    update public.payments set
      deposit_status = 'forfeited',
      refund_reason = left(coalesce(nullif(trim(p_reason), ''), 'Deposit retained'), 300),
      processed_by = v_uid::text,
      updated_at = now()
    where id = p_payment_id;
  else
    raise exception 'Unsupported payment action: %', p_action;
  end if;

  if v_next_pay_status is not null then
    update public.bookings set payment_status = v_next_pay_status, updated_at = now() where id = v_pay.booking_id;
  end if;

  insert into public.notifications (user_id, title, body, type, related_booking_id, created_by)
  values (
    v_pay.user_id::text,
    'Payment Update',
    'Payment update for booking ' || v_pay.booking_code || ': ' || replace(p_action, '_', ' ') || '.',
    'payment_update',
    v_pay.booking_id::text,
    v_uid::text
  );

  select email into v_actor_email from auth.users where id = v_uid;
  insert into public.audit_logs (actor_uid, actor_email, actor_role, action, entity_type, entity_id, summary, metadata)
  values (
    v_uid::text, coalesce(v_actor_email, ''), 'admin',
    'PAYMENT_' || upper(p_action), 'payment', p_payment_id::text,
    'Payment ' || v_pay.booking_code || ' action=' || p_action,
    jsonb_build_object('refundAmount', p_refund_amount, 'reason', coalesce(p_reason, ''))
  );

  return jsonb_build_object(
    'paymentId', p_payment_id,
    'bookingId', v_pay.booking_id,
    'status', coalesce(v_next_pay_status, v_pay.status),
    'depositStatus', coalesce(v_next_dep_status, v_pay.deposit_status)
  );
end;
$$;

create or replace function public.send_admin_notification(
  p_user_id text default 'ALL',
  p_title text default '',
  p_body text default '',
  p_type text default 'system',
  p_related_booking_id text default ''
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid uuid := auth.uid();
  v_actor_email text := '';
begin
  if not public.is_active_admin() then
    raise exception 'Active administrator privileges required.';
  end if;
  if trim(coalesce(p_title, '')) = '' or trim(coalesce(p_body, '')) = '' then
    raise exception 'Title and message body are required.';
  end if;

  insert into public.notifications (user_id, title, body, type, related_booking_id, created_by)
  values (coalesce(nullif(trim(p_user_id), ''), 'ALL'), left(p_title, 160), left(p_body, 2000), p_type, coalesce(p_related_booking_id, ''), v_uid::text);

  select email into v_actor_email from auth.users where id = v_uid;
  insert into public.audit_logs (actor_uid, actor_email, actor_role, action, entity_type, entity_id, summary)
  values (v_uid::text, coalesce(v_actor_email, ''), 'admin', 'NOTIFICATION_SENT', 'notification', coalesce(p_user_id, 'ALL'), 'Sent notification "' || p_title || '"');

  return jsonb_build_object('sent', true);
end;
$$;

-- ============================================================================
-- 5. SUPABASE STORAGE BUCKETS & POLICIES
-- ============================================================================

insert into storage.buckets (id, name, public)
values ('vehicle-images', 'vehicle-images', true)
on conflict (id) do nothing;

insert into storage.buckets (id, name, public)
values ('user-avatars', 'user-avatars', true)
on conflict (id) do nothing;

create policy "vehicle_images_public_read" on storage.objects
  for select using (bucket_id = 'vehicle-images');

create policy "vehicle_images_admin_write" on storage.objects
  for insert with check (bucket_id = 'vehicle-images' and public.is_active_admin());

create policy "vehicle_images_admin_delete" on storage.objects
  for delete using (bucket_id = 'vehicle-images' and public.is_active_admin());

create policy "user_avatars_public_read" on storage.objects
  for select using (bucket_id = 'user-avatars');

create policy "user_avatars_owner_write" on storage.objects
  for insert with check (
    bucket_id = 'user-avatars'
    and auth.uid()::text = (storage.foldername(name))[1]
  );
