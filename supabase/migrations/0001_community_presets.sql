-- Attendly / Atveyn Community Timetable Presets Schema
-- PostgreSQL + Supabase Migration 0001

create extension if not exists pgcrypto;

-- 1. Core Preset Metadata Table
create table if not exists public.presets (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references auth.users(id) on delete cascade,
    schema_version int not null default 1 check (schema_version = 1),
    title text not null check (char_length(trim(title)) between 3 and 140),
    description text not null default '' check (char_length(description) <= 2000),
    institution text not null check (char_length(trim(institution)) between 2 and 160),
    course text not null default '' check (char_length(course) <= 120),
    semester text not null default '' check (char_length(semester) <= 60),
    tags text[] not null default '{}' check (coalesce(array_length(tags, 1), 0) <= 10),
    creator_name text not null default 'Community Student' check (char_length(creator_name) <= 80),
    download_count int not null default 0 check (download_count >= 0),
    report_count int not null default 0 check (report_count >= 0),
    status text not null default 'published' check (status in ('published', 'flagged', 'removed')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- 2. Reusable Preset Subjects (Zero attendance data)
create table if not exists public.preset_subjects (
    id uuid primary key default gen_random_uuid(),
    preset_id uuid not null references public.presets(id) on delete cascade,
    subject_key text not null check (char_length(trim(subject_key)) between 1 and 64),
    name text not null check (char_length(trim(name)) between 1 and 140),
    code text not null default '' check (char_length(code) <= 40),
    color_hex text not null default '#7059FE' check (color_hex ~ '^#[0-9A-Fa-f]{6}$'),
    unique (preset_id, subject_key)
);

-- 3. Reusable Weekly Class Schedules
create table if not exists public.preset_schedule_entries (
    id uuid primary key default gen_random_uuid(),
    preset_id uuid not null references public.presets(id) on delete cascade,
    subject_key text not null,
    day_of_week int not null check (day_of_week between 1 and 7),
    start_time text not null check (start_time ~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'),
    end_time text not null check (end_time ~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'),
    room text not null default '' check (char_length(room) <= 80),
    faculty text not null default '' check (char_length(faculty) <= 100),
    class_type text not null default 'LECTURE' check (class_type in ('LECTURE', 'PRACTICAL', 'TUTORIAL', 'LAB')),
    constraint preset_schedule_valid_time check (end_time > start_time),
    constraint preset_schedule_subject_fk foreign key (preset_id, subject_key)
        references public.preset_subjects(preset_id, subject_key) on delete cascade
);

-- 4. Moderation & Abuse Reports
create table if not exists public.preset_reports (
    id uuid primary key default gen_random_uuid(),
    preset_id uuid not null references public.presets(id) on delete cascade,
    reporter_id uuid not null references auth.users(id) on delete cascade,
    reason text not null check (reason in ('personal_info', 'spam', 'incorrect_schedule', 'inappropriate', 'other')),
    details text not null default '' check (char_length(details) <= 1000),
    created_at timestamptz not null default now(),
    unique (preset_id, reporter_id)
);

-- 5. Server-Side Upload Rate Limit Tracking
create table if not exists public.preset_upload_rate_limits (
    user_id uuid primary key references auth.users(id) on delete cascade,
    window_start timestamptz not null default now(),
    upload_count int not null default 0
);

-- Search & Performance Indexes
create index if not exists idx_presets_status_created on public.presets (status, created_at desc);
create index if not exists idx_presets_status_downloads on public.presets (status, download_count desc);
create index if not exists idx_presets_institution on public.presets (institution);
create index if not exists idx_presets_semester on public.presets (semester);
create index if not exists idx_presets_owner on public.presets (owner_id);
create index if not exists idx_presets_tags on public.presets using gin (tags);
create index if not exists idx_preset_subjects_preset on public.preset_subjects (preset_id);
create index if not exists idx_preset_schedule_preset_day on public.preset_schedule_entries (preset_id, day_of_week, start_time);

-- Trigger to keep updated_at fresh
create or replace function public.set_preset_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists trg_presets_updated_at on public.presets;
create trigger trg_presets_updated_at
before update on public.presets
for each row execute function public.set_preset_updated_at();

-- Trigger to increment report_count and auto-flag at threshold (>= 5 reports)
create or replace function public.handle_preset_report_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.presets
    set
        report_count = report_count + 1,
        status = case when report_count + 1 >= 5 then 'flagged' else status end
    where id = new.preset_id;
    return new;
end;
$$;

drop trigger if exists trg_preset_report_inserted on public.preset_reports;
create trigger trg_preset_report_inserted
after insert on public.preset_reports
for each row execute function public.handle_preset_report_insert();

-- Atomic Download Counter RPC (callable by anon / authenticated for published presets)
create or replace function public.increment_preset_download(preset_uuid uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.presets
    set download_count = download_count + 1
    where id = preset_uuid and status = 'published';
end;
$$;

grant execute on function public.increment_preset_download(uuid) to anon, authenticated;

-- Row Level Security (RLS)
alter table public.presets enable row level security;
alter table public.preset_subjects enable row level security;
alter table public.preset_schedule_entries enable row level security;
alter table public.preset_reports enable row level security;
alter table public.preset_upload_rate_limits enable row level security;

-- Presets RLS Policies
drop policy if exists "Public can view published presets" on public.presets;
create policy "Public can view published presets"
on public.presets for select
using (status = 'published' or auth.uid() = owner_id);

drop policy if exists "Authenticated owners can insert presets" on public.presets;
create policy "Authenticated owners can insert presets"
on public.presets for insert
to authenticated
with check (auth.uid() = owner_id);

drop policy if exists "Owners can update own presets" on public.presets;
create policy "Owners can update own presets"
on public.presets for update
to authenticated
using (auth.uid() = owner_id)
with check (auth.uid() = owner_id);

drop policy if exists "Owners can delete own presets" on public.presets;
create policy "Owners can delete own presets"
on public.presets for delete
to authenticated
using (auth.uid() = owner_id);

-- Preset Subjects RLS Policies
drop policy if exists "View subjects of visible presets" on public.preset_subjects;
create policy "View subjects of visible presets"
on public.preset_subjects for select
using (
    exists (
        select 1 from public.presets p
        where p.id = preset_id and (p.status = 'published' or p.owner_id = auth.uid())
    )
);

drop policy if exists "Owners manage subjects of own presets" on public.preset_subjects;
create policy "Owners manage subjects of own presets"
on public.preset_subjects for all
to authenticated
using (
    exists (select 1 from public.presets p where p.id = preset_id and p.owner_id = auth.uid())
)
with check (
    exists (select 1 from public.presets p where p.id = preset_id and p.owner_id = auth.uid())
);

-- Preset Schedule Entries RLS Policies
drop policy if exists "View schedule of visible presets" on public.preset_schedule_entries;
create policy "View schedule of visible presets"
on public.preset_schedule_entries for select
using (
    exists (
        select 1 from public.presets p
        where p.id = preset_id and (p.status = 'published' or p.owner_id = auth.uid())
    )
);

drop policy if exists "Owners manage schedule of own presets" on public.preset_schedule_entries;
create policy "Owners manage schedule of own presets"
on public.preset_schedule_entries for all
to authenticated
using (
    exists (select 1 from public.presets p where p.id = preset_id and p.owner_id = auth.uid())
)
with check (
    exists (select 1 from public.presets p where p.id = preset_id and p.owner_id = auth.uid())
);

-- Reports RLS Policies
drop policy if exists "Authenticated users can report published presets" on public.preset_reports;
create policy "Authenticated users can report published presets"
on public.preset_reports for insert
to authenticated
with check (auth.uid() = reporter_id);

drop policy if exists "Users view own reports" on public.preset_reports;
create policy "Users view own reports"
on public.preset_reports for select
to authenticated
using (auth.uid() = reporter_id);
