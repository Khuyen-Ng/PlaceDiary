-- PlaceDiary – lược đồ Supabase
-- Chạy toàn bộ file này trong Supabase Dashboard > SQL Editor.
-- 9 đối tượng dữ liệu: User (auth.users), profiles, user_settings, places, groups,
-- group_members, check_ins, check_in_photos, notifications.

create extension if not exists pgcrypto;

-- ============================================================ BẢNG

create table if not exists public.profiles (
  id          uuid primary key references auth.users (id) on delete cascade,
  full_name   text not null default '',
  email       text,
  avatar_url  text,
  created_at  timestamptz not null default now()
);

create table if not exists public.user_settings (
  user_id             uuid primary key references auth.users (id) on delete cascade,
  check_in_reminder   boolean not null default true,
  group_notifications boolean not null default true
);

create table if not exists public.places (
  id          uuid primary key,
  name        text not null,
  category    text not null default '',
  address     text not null default '',
  latitude    double precision,
  longitude   double precision,
  created_by  uuid default auth.uid() references auth.users (id) on delete set null,
  created_at  timestamptz not null default now()
);

create table if not exists public.groups (
  id           uuid primary key default gen_random_uuid(),
  name         text not null,
  description  text not null default '',
  cover_url    text,
  invite_code  text not null unique,
  created_by   uuid not null references auth.users (id) on delete cascade,
  created_at   timestamptz not null default now()
);

create table if not exists public.group_members (
  id         uuid primary key default gen_random_uuid(),
  group_id   uuid not null references public.groups (id) on delete cascade,
  user_id    uuid not null references auth.users (id) on delete cascade,
  role       text not null default 'member' check (role in ('owner', 'member')),
  joined_at  timestamptz not null default now(),
  unique (group_id, user_id)
);

create table if not exists public.check_ins (
  id          uuid primary key,
  user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
  group_id    uuid references public.groups (id) on delete cascade,
  place_id    uuid not null references public.places (id),
  rating      smallint not null check (rating between 1 and 5),
  note        text not null default '',
  visited_at  timestamptz not null,
  cost        bigint not null default 0 check (cost >= 0),
  created_at  timestamptz not null default now()
);
create index if not exists check_ins_user_idx on public.check_ins (user_id, visited_at desc);
create index if not exists check_ins_group_idx on public.check_ins (group_id, visited_at desc);

create table if not exists public.check_in_photos (
  id            uuid primary key,
  check_in_id   uuid not null references public.check_ins (id) on delete cascade,
  storage_path  text not null,
  position      smallint not null default 0
);
create index if not exists check_in_photos_checkin_idx on public.check_in_photos (check_in_id);

create table if not exists public.notifications (
  id          uuid primary key default gen_random_uuid(),
  user_id     uuid not null references auth.users (id) on delete cascade,
  content     text not null,
  detail      text not null default '',
  type        text not null,
  is_read     boolean not null default false,
  ref_id      uuid,
  created_at  timestamptz not null default now()
);
create index if not exists notifications_user_idx on public.notifications (user_id, created_at desc);

-- ============================================================ HÀM HỖ TRỢ

-- security definer để tránh đệ quy RLS khi kiểm tra tư cách thành viên
create or replace function public.is_group_member(gid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from public.group_members where group_id = gid and user_id = auth.uid());
$$;

create or replace function public.shares_group_with(uid uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.group_members a
    join public.group_members b on a.group_id = b.group_id
    where a.user_id = auth.uid() and b.user_id = uid
  );
$$;

-- Tự tạo hồ sơ + cài đặt khi người dùng đăng nhập Google lần đầu
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, full_name, email, avatar_url)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'full_name', new.raw_user_meta_data ->> 'name', split_part(new.email, '@', 1)),
    new.email,
    coalesce(new.raw_user_meta_data ->> 'avatar_url', new.raw_user_meta_data ->> 'picture')
  )
  on conflict (id) do nothing;
  insert into public.user_settings (user_id) values (new.id) on conflict do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users for each row execute function public.handle_new_user();

-- Thông báo cho các thành viên khác khi nhóm có check-in mới
create or replace function public.notify_group_checkin()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  author_name text;
  place_name  text;
  group_name  text;
begin
  if new.group_id is null then
    return new;
  end if;
  select full_name into author_name from public.profiles where id = new.user_id;
  select name into place_name from public.places where id = new.place_id;
  select name into group_name from public.groups where id = new.group_id;

  insert into public.notifications (user_id, content, detail, type, ref_id)
  select m.user_id,
         coalesce(nullif(author_name, ''), 'Một thành viên') || ' vừa check-in ' || coalesce(place_name, 'một địa điểm'),
         coalesce(group_name, '') || ' · ★ ' || new.rating::text || '.0',
         'group_checkin',
         new.id
  from public.group_members m
  left join public.user_settings s on s.user_id = m.user_id
  where m.group_id = new.group_id
    and m.user_id <> new.user_id
    and coalesce(s.group_notifications, true);
  return new;
end;
$$;

drop trigger if exists on_check_in_created on public.check_ins;
create trigger on_check_in_created
  after insert on public.check_ins for each row execute function public.notify_group_checkin();

-- Thông báo cho các thành viên cũ khi có người tham gia nhóm
create or replace function public.notify_member_joined()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  member_name text;
  group_name  text;
  member_cnt  int;
begin
  if new.role = 'owner' then
    return new; -- người tạo nhóm, chưa có ai để báo
  end if;
  select full_name into member_name from public.profiles where id = new.user_id;
  select name into group_name from public.groups where id = new.group_id;
  select count(*) into member_cnt from public.group_members where group_id = new.group_id;

  insert into public.notifications (user_id, content, detail, type, ref_id)
  select m.user_id,
         coalesce(nullif(member_name, ''), 'Một thành viên') || ' đã tham gia nhóm ' || coalesce(group_name, ''),
         'Nhóm hiện có ' || member_cnt || ' thành viên',
         'member_joined',
         new.group_id
  from public.group_members m
  left join public.user_settings s on s.user_id = m.user_id
  where m.group_id = new.group_id
    and m.user_id <> new.user_id
    and coalesce(s.group_notifications, true);
  return new;
end;
$$;

drop trigger if exists on_member_joined on public.group_members;
create trigger on_member_joined
  after insert on public.group_members for each row execute function public.notify_member_joined();

-- Khi một người rời hoặc bị xóa khỏi nhóm, kỷ niệm của họ được giữ lại dưới dạng kỷ niệm cá nhân
create or replace function public.detach_member_checkins()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  update public.check_ins set group_id = null where group_id = old.group_id and user_id = old.user_id;
  return old;
end;
$$;

drop trigger if exists on_member_removed on public.group_members;
create trigger on_member_removed
  after delete on public.group_members for each row execute function public.detach_member_checkins();

-- ============================================================ RPC NHÓM

create or replace function public.generate_invite_code()
returns text language plpgsql as $$
declare
  alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  code text;
begin
  loop
    code := '';
    for i in 1..6 loop
      code := code || substr(alphabet, 1 + floor(random() * length(alphabet))::int, 1);
    end loop;
    exit when not exists (select 1 from public.groups where invite_code = code);
  end loop;
  return code;
end;
$$;

create or replace function public.create_group(p_name text, p_description text default '', p_cover_url text default null)
returns public.groups language plpgsql security definer set search_path = public as $$
declare
  g public.groups;
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  if length(trim(p_name)) = 0 then raise exception 'invalid_name'; end if;
  insert into public.groups (name, description, cover_url, invite_code, created_by)
  values (trim(p_name), coalesce(p_description, ''), p_cover_url, public.generate_invite_code(), auth.uid())
  returning * into g;
  insert into public.group_members (group_id, user_id, role) values (g.id, auth.uid(), 'owner');
  return g;
end;
$$;

create or replace function public.join_group(p_code text)
returns public.groups language plpgsql security definer set search_path = public as $$
declare
  g public.groups;
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  select * into g from public.groups where invite_code = upper(trim(p_code));
  if not found then raise exception 'invalid_code'; end if;
  insert into public.group_members (group_id, user_id, role) values (g.id, auth.uid(), 'member')
  on conflict (group_id, user_id) do nothing;
  return g;
end;
$$;

-- Thêm địa điểm nếu chưa có (không ghi đè địa điểm của người khác; tránh vướng RLS khi dùng chung địa điểm OSM)
create or replace function public.ensure_place(
  p_id uuid, p_name text, p_category text, p_address text,
  p_latitude double precision, p_longitude double precision
) returns void language plpgsql security definer set search_path = public as $
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  insert into public.places (id, name, category, address, latitude, longitude, created_by)
  values (p_id, p_name, coalesce(p_category, ''), coalesce(p_address, ''), p_latitude, p_longitude, auth.uid())
  on conflict (id) do nothing;
end;
$;

-- Xem trước nhóm theo mã mời (người chưa tham gia không đọc được bảng groups nên cần RPC)
create or replace function public.preview_group(p_code text)
returns table (id uuid, name text, cover_url text, member_count bigint, owner_name text)
language sql stable security definer set search_path = public as $$
  select g.id, g.name, g.cover_url,
         (select count(*) from public.group_members m where m.group_id = g.id),
         coalesce((select p.full_name from public.profiles p where p.id = g.created_by), '')
  from public.groups g
  where g.invite_code = upper(trim(p_code));
$$;

-- Rời nhóm: trưởng nhóm phải chuyển quyền trước (trừ khi là người cuối cùng).
-- Kỷ niệm của người rời nhóm được giữ lại dưới dạng kỷ niệm cá nhân.
create or replace function public.leave_group(p_group_id uuid)
returns void language plpgsql security definer set search_path = public as $$
declare
  was_owner boolean;
  others int;
begin
  select role = 'owner' into was_owner from public.group_members
  where group_id = p_group_id and user_id = auth.uid();
  if was_owner is null then return; end if;

  select count(*) into others from public.group_members
  where group_id = p_group_id and user_id <> auth.uid();
  if was_owner and others > 0 then raise exception 'owner_must_transfer'; end if;

  delete from public.group_members where group_id = p_group_id and user_id = auth.uid();
  if others = 0 then
    delete from public.groups where id = p_group_id;
  end if;
end;
$$;

-- Chuyển quyền trưởng nhóm cho một thành viên khác
create or replace function public.transfer_ownership(p_group_id uuid, p_user_id uuid)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not exists (select 1 from public.group_members
                 where group_id = p_group_id and user_id = auth.uid() and role = 'owner') then
    raise exception 'not_owner';
  end if;
  if not exists (select 1 from public.group_members where group_id = p_group_id and user_id = p_user_id) then
    raise exception 'not_member';
  end if;
  update public.group_members set role = 'member' where group_id = p_group_id and user_id = auth.uid();
  update public.group_members set role = 'owner' where group_id = p_group_id and user_id = p_user_id;
  update public.groups set created_by = p_user_id where id = p_group_id;
end;
$$;

-- Tạo lại mã mời (mã cũ hết hiệu lực)
create or replace function public.regenerate_invite_code(p_group_id uuid)
returns text language plpgsql security definer set search_path = public as $$
declare
  code text;
begin
  if not exists (select 1 from public.group_members
                 where group_id = p_group_id and user_id = auth.uid() and role = 'owner') then
    raise exception 'not_owner';
  end if;
  code := public.generate_invite_code();
  update public.groups set invite_code = code where id = p_group_id;
  return code;
end;
$$;

-- Xóa nhóm (chỉ trưởng nhóm). Kỷ niệm của mọi thành viên được giữ lại dưới dạng kỷ niệm cá nhân.
create or replace function public.delete_group(p_group_id uuid)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not exists (select 1 from public.group_members
                 where group_id = p_group_id and user_id = auth.uid() and role = 'owner') then
    raise exception 'not_owner';
  end if;
  update public.check_ins set group_id = null where group_id = p_group_id;
  delete from public.groups where id = p_group_id;
end;
$$;

-- ============================================================ RLS

alter table public.profiles        enable row level security;
alter table public.user_settings   enable row level security;
alter table public.places          enable row level security;
alter table public.groups          enable row level security;
alter table public.group_members   enable row level security;
alter table public.check_ins       enable row level security;
alter table public.check_in_photos enable row level security;
alter table public.notifications   enable row level security;

-- profiles
create policy profiles_select on public.profiles for select to authenticated
  using (id = auth.uid() or public.shares_group_with(id));
create policy profiles_insert on public.profiles for insert to authenticated with check (id = auth.uid());
create policy profiles_update on public.profiles for update to authenticated
  using (id = auth.uid()) with check (id = auth.uid());

-- user_settings
create policy settings_all on public.user_settings for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- places
create policy places_select on public.places for select to authenticated using (true);
create policy places_insert on public.places for insert to authenticated with check (created_by = auth.uid());
create policy places_update on public.places for update to authenticated
  using (created_by = auth.uid()) with check (created_by = auth.uid());

-- groups (tạo/tham gia qua RPC)
create policy groups_select on public.groups for select to authenticated using (public.is_group_member(id));
create policy groups_update on public.groups for update to authenticated
  using (created_by = auth.uid()) with check (created_by = auth.uid());

-- group_members
create policy members_select on public.group_members for select to authenticated
  using (public.is_group_member(group_id));
create policy members_delete on public.group_members for delete to authenticated
  using (
    user_id = auth.uid()
    or exists (select 1 from public.group_members o
               where o.group_id = group_members.group_id and o.user_id = auth.uid() and o.role = 'owner')
  );

-- check_ins
create policy checkins_select on public.check_ins for select to authenticated
  using (user_id = auth.uid() or (group_id is not null and public.is_group_member(group_id)));
create policy checkins_insert on public.check_ins for insert to authenticated
  with check (user_id = auth.uid() and (group_id is null or public.is_group_member(group_id)));
create policy checkins_update on public.check_ins for update to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid() and (group_id is null or public.is_group_member(group_id)));
create policy checkins_delete on public.check_ins for delete to authenticated using (user_id = auth.uid());

-- check_in_photos (kế thừa quyền xem từ check_ins nhờ RLS trong truy vấn con)
create policy photos_select on public.check_in_photos for select to authenticated
  using (exists (select 1 from public.check_ins c where c.id = check_in_id));
create policy photos_write on public.check_in_photos for all to authenticated
  using (exists (select 1 from public.check_ins c where c.id = check_in_id and c.user_id = auth.uid()))
  with check (exists (select 1 from public.check_ins c where c.id = check_in_id and c.user_id = auth.uid()));

-- notifications (chỉ trigger được thêm)
create policy notifications_select on public.notifications for select to authenticated using (user_id = auth.uid());
create policy notifications_update on public.notifications for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy notifications_delete on public.notifications for delete to authenticated using (user_id = auth.uid());

-- ============================================================ STORAGE (ảnh kỷ niệm, bucket riêng tư)
-- Đường dẫn ảnh: {user_id}/{check_in_id}/{photo_id}.jpg

insert into storage.buckets (id, name, public)
values ('checkin-photos', 'checkin-photos', false)
on conflict (id) do nothing;

create policy photos_storage_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'checkin-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy photos_storage_update on storage.objects for update to authenticated
  using (bucket_id = 'checkin-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy photos_storage_delete on storage.objects for delete to authenticated
  using (bucket_id = 'checkin-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy photos_storage_select on storage.objects for select to authenticated
  using (
    bucket_id = 'checkin-photos'
    and (
      (storage.foldername(name))[1] = auth.uid()::text
      or exists (select 1 from public.check_in_photos p where p.storage_path = name)
    )
  );

-- ============================================================ QUYỀN GỌI RPC
revoke all on function public.create_group(text, text, text) from public, anon;
revoke all on function public.join_group(text) from public, anon;
revoke all on function public.ensure_place(uuid, text, text, text, double precision, double precision) from public, anon;
grant execute on function public.ensure_place(uuid, text, text, text, double precision, double precision) to authenticated;
revoke all on function public.preview_group(text) from public, anon;
revoke all on function public.leave_group(uuid) from public, anon;
revoke all on function public.transfer_ownership(uuid, uuid) from public, anon;
revoke all on function public.regenerate_invite_code(uuid) from public, anon;
revoke all on function public.delete_group(uuid) from public, anon;
grant execute on function public.create_group(text, text, text) to authenticated;
grant execute on function public.join_group(text) to authenticated;
grant execute on function public.preview_group(text) to authenticated;
grant execute on function public.leave_group(uuid) to authenticated;
grant execute on function public.transfer_ownership(uuid, uuid) to authenticated;
grant execute on function public.regenerate_invite_code(uuid) to authenticated;
grant execute on function public.delete_group(uuid) to authenticated;

-- ============================================================ STORAGE (ảnh bìa nhóm, bucket công khai)
-- Đường dẫn: {user_id}/{tên file}. Ai cũng đọc được, chỉ chủ file được ghi.
insert into storage.buckets (id, name, public)
values ('covers', 'covers', true)
on conflict (id) do nothing;

-- Tải lên với upsert cần cả quyền đọc, dù bucket công khai
create policy covers_select on storage.objects for select to authenticated
  using (bucket_id = 'covers');
create policy covers_insert on storage.objects for insert to authenticated
  with check (bucket_id = 'covers' and (storage.foldername(name))[1] = auth.uid()::text);
create policy covers_update on storage.objects for update to authenticated
  using (bucket_id = 'covers' and (storage.foldername(name))[1] = auth.uid()::text);
create policy covers_delete on storage.objects for delete to authenticated
  using (bucket_id = 'covers' and (storage.foldername(name))[1] = auth.uid()::text);

-- XÓA TÀI KHOẢN
-- Trưởng nhóm phải chuyển quyền (transfer_ownership) trước khi xóa tài khoản.
-- Nếu nhóm không còn ai khác thì nhóm được xóa theo tài khoản (cascade).

-- Địa điểm do người dùng tạo có thể đang được check-in của người khác tham chiếu,
-- nên khi xóa người tạo chỉ gỡ liên kết, không xóa địa điểm (nếu không sẽ chặn việc xóa tài khoản).
alter table public.places alter column created_by drop not null;
alter table public.places drop constraint if exists places_created_by_fkey;
alter table public.places add constraint places_created_by_fkey
  foreign key (created_by) references auth.users (id) on delete set null;

create or replace function public.prevent_owner_deletion()
returns trigger language plpgsql security definer set search_path = public as $$
begin
  if exists (
    select 1 from public.group_members o
    where o.user_id = old.id and o.role = 'owner'
      and exists (select 1 from public.group_members m where m.group_id = o.group_id and m.user_id <> old.id)
  ) then
    raise exception 'owner_must_transfer';
  end if;
  return old;
end;
$$;

drop trigger if exists on_auth_user_deleting on auth.users;
create trigger on_auth_user_deleting
  before delete on auth.users for each row execute function public.prevent_owner_deletion();

create or replace function public.delete_my_account()
returns void language plpgsql security definer set search_path = public as $$
begin
  if auth.uid() is null then raise exception 'not_authenticated'; end if;
  delete from auth.users where id = auth.uid();
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
