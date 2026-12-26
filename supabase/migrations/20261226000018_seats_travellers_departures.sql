-- Fixes: deleting travellers who have flown, abandoned checkouts that kept their seats, departures
-- still on sale after take-off, and the local arrival time for My trips, hotels and cars.
-- Only adds columns and keeps every signature, so app 1.1.0 keeps working.

-- ---------------------------------------------------------------------------------------------
-- Travellers can be deleted; their boarding passes keep the name they were booked under
-- ---------------------------------------------------------------------------------------------
alter table public.booking_seats add column if not exists passenger_name text;

update public.booking_seats bs
set passenger_name = p.full_name
from public.passengers p
where p.id = bs.passenger_id and bs.passenger_name is null;

alter table public.booking_seats drop constraint if exists booking_seats_passenger_id_fkey;
alter table public.booking_seats add constraint booking_seats_passenger_id_fkey
    foreign key (passenger_id) references public.passengers (id) on delete set null;

alter table public.booking_passengers drop constraint if exists booking_passengers_passenger_id_fkey;
alter table public.booking_passengers add constraint booking_passengers_passenger_id_fkey
    foreign key (passenger_id) references public.passengers (id) on delete cascade;

create or replace function public.boarding_pass(p_booking_id uuid)
returns table (
    booking_id uuid, pnr text, status text, seat text, cabin text, boarding_zone text, bags int, total_usd numeric,
    airline_code text, airline_name text, airline_color text, airline_logo text, flight_number text, aircraft text,
    origin text, origin_city text, destination text, destination_city text,
    departure_local timestamp, arrival_local timestamp, duration_minutes int, stops int, stop_airport text,
    gate text, boarding_time time, flight_status text, passenger_names text[], passenger_seats text[]
)
language sql
stable
set search_path = ''
as $$
    with travellers as (
        select bs.booking_id,
            array_agg(coalesce(bs.passenger_name, p.full_name, 'Traveller') order by p.is_primary desc nulls last, p.created_at, bs.seat) as names,
            array_agg(bs.seat order by p.is_primary desc nulls last, p.created_at, bs.seat) as seats
        from public.booking_seats bs
        left join public.passengers p on p.id = bs.passenger_id
        where bs.booking_id = p_booking_id
        group by bs.booking_id
    )
    select
        b.id, b.pnr, b.status, b.seat, b.cabin,
        case when b.cabin in ('business', 'first') then 'Priority' when b.cabin = 'premium' then 'Group 1' else 'Group 2' end,
        b.bags, b.total_usd,
        a.code, a.name, a.brand_color, a.logo_url, f.flight_number, f.aircraft,
        f.origin::text, o.city, f.destination::text, d.city,
        fi.departure_date + f.departure_time,
        ((((fi.departure_date + f.departure_time) at time zone o.tz)
            + make_interval(mins => f.duration_minutes)) at time zone d.tz),
        f.duration_minutes, f.stops, f.stop_airport::text, fi.gate, fi.boarding_time, fi.status,
        coalesce(t.names, '{}'), coalesce(t.seats, array[b.seat])
    from public.bookings b
    join public.flight_instances fi on fi.id = b.instance_id
    join public.flights f on f.id = fi.flight_id
    join public.airlines a on a.code = f.airline_code
    join public.airports o on o.code = f.origin
    join public.airports d on d.code = f.destination
    left join travellers t on t.booking_id = b.id
    where b.id = p_booking_id and b.user_id = (select auth.uid());
$$;

-- ---------------------------------------------------------------------------------------------
-- Seats: an unpaid booking holds its seats for 15 minutes, and never against its own traveller
-- ---------------------------------------------------------------------------------------------
create or replace function public.get_seat_map(p_instance_id uuid, p_cabin text default 'economy')
returns table (
    seat text, row_num int, letter text, seat_type text, extra_fee_usd numeric, taken boolean,
    layout text, exit_row boolean, cabin text
)
language sql
stable
security definer
set search_path = ''
as $$
    with inst as (
        select fi.id, public.aircraft_family(f.aircraft) as family
        from public.flight_instances fi join public.flights f on f.id = fi.flight_id
        where fi.id = p_instance_id
    ),
    lay as (
        select l.*
        from inst
        join public.cabin_layouts l on l.family = inst.family
        where l.cabin in (p_cabin, 'business', 'economy')
        order by case when l.cabin = p_cabin then 0 when l.cabin = 'business' and p_cabin = 'first' then 1 when l.cabin = 'economy' then 2 else 3 end
        limit 1
    ),
    letters as (
        select lay.*, l.letter, l.ord
        from lay, regexp_split_to_table(replace(lay.layout, '-', ''), '') with ordinality as l(letter, ord)
    ),
    seats as (
        select letters.*, r as row_num, r::text || letters.letter as code
        from letters, generate_series(letters.first_row, letters.last_row) as r
    )
    select
        s.code,
        s.row_num,
        s.letter,
        case when s.cabin <> 'economy' then s.cabin when s.row_num = any (s.legroom_rows) then 'legroom' else 'standard' end,
        case when s.cabin = 'economy' and s.row_num = any (s.legroom_rows) then 39 else 0 end::numeric,
        (abs(hashtext(p_instance_id::text || s.code)::bigint) % 100) < 30 + (abs(hashtext(p_instance_id::text)::bigint) % 45)
            or exists (
                select 1 from public.booking_seats bs
                join public.bookings b on b.id = bs.booking_id
                where bs.instance_id = p_instance_id and bs.seat = s.code
                  and (b.status = 'confirmed'
                      or (b.status = 'pending' and b.user_id is distinct from auth.uid() and b.created_at > now() - interval '15 minutes'))
            ),
        s.layout,
        s.row_num = any (s.exit_rows),
        s.cabin
    from seats s
    order by s.row_num, s.ord;
$$;

create or replace function public.create_booking(
    p_instance_id uuid,
    p_cabin text,
    p_seats text[],
    p_bags int,
    p_idempotency_key uuid,
    p_passenger_ids uuid[],
    p_promo text default null
)
returns public.bookings
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user      uuid := auth.uid();
    v_booking   public.bookings;
    v_count     int := coalesce(array_length(p_passenger_ids, 1), 0);
    v_price     numeric;
    v_fare      numeric;
    v_discount  numeric := 0;
    v_promo     text;
    v_percent   int;
    v_taxes     numeric;
    v_seat_fee  numeric;
    v_bags      numeric;
begin
    if v_user is null then
        raise exception 'not_authenticated' using errcode = '28000';
    end if;

    select * into v_booking from public.bookings
    where user_id = v_user and idempotency_key = p_idempotency_key
    for update;
    if found and v_booking.status <> 'pending' then
        return v_booking;
    end if;

    if p_cabin not in ('economy', 'premium', 'business', 'first') then
        raise exception 'invalid_cabin' using errcode = '22023';
    end if;
    if v_count not between 1 and 9 or coalesce(array_length(p_seats, 1), 0) <> v_count
        or coalesce(p_bags, 0) not between 0 and 3 then
        raise exception 'invalid_quantity' using errcode = '22023';
    end if;
    if (select count(distinct s) from unnest(p_seats) s) <> v_count then
        raise exception 'duplicate_seat' using errcode = '22023';
    end if;
    if exists (
        select 1 from unnest(p_passenger_ids) as pid
        where not exists (select 1 from public.passengers p where p.id = pid and p.user_id = v_user)
    ) then
        raise exception 'invalid_passenger' using errcode = '22023';
    end if;

    -- Unpaid bookings that no longer hold their seats: this traveller's own on this departure (a
    -- retry may have changed the promo code or the bags, so it is priced again) and expired ones.
    delete from public.bookings b
    where b.status = 'pending'
      and ((b.user_id = v_user and (b.instance_id = p_instance_id or b.idempotency_key = p_idempotency_key))
          or (b.instance_id = p_instance_id and b.created_at <= now() - interval '15 minutes'));

    -- Every seat must exist on this departure's map and be free.
    select sum(m.extra_fee_usd) into v_seat_fee
    from public.get_seat_map(p_instance_id, p_cabin) m
    where m.seat = any (p_seats) and not m.taken;
    if (select count(*) from public.get_seat_map(p_instance_id, p_cabin) m where m.seat = any (p_seats) and not m.taken) <> v_count then
        raise exception 'seat_taken' using errcode = '23505';
    end if;

    select round(f.base_fare_usd * fi.date_factor * public.cabin_factor(p_cabin))
    into v_price
    from public.flight_instances fi
    join public.flights f on f.id = fi.flight_id
    join public.airports o on o.code = f.origin
    where fi.id = p_instance_id and fi.status <> 'cancelled'
      and ((fi.departure_date + f.departure_time) at time zone o.tz) > now();
    if v_price is null then
        raise exception 'flight_not_found' using errcode = 'P0002';
    end if;

    if p_promo is not null and trim(p_promo) <> '' then
        select code, percent_off into v_promo, v_percent from public.check_promo(p_promo);
        if v_promo is null then
            raise exception 'invalid_promo' using errcode = '22023';
        end if;
    end if;

    v_fare := v_price * v_count;
    v_discount := case when v_percent is null then 0 else round(v_fare * v_percent / 100.0) end;
    v_taxes := round((v_fare - v_discount) * 0.12);
    v_bags := 35 * coalesce(p_bags, 0);

    insert into public.bookings (
        user_id, instance_id, cabin, passengers, seat, bags,
        fare_usd, taxes_usd, seat_fee_usd, bags_usd, total_usd, idempotency_key, promo_code, discount_usd
    ) values (
        v_user, p_instance_id, p_cabin, v_count, p_seats[1], coalesce(p_bags, 0),
        v_fare, v_taxes, coalesce(v_seat_fee, 0), v_bags, v_fare - v_discount + v_taxes + coalesce(v_seat_fee, 0) + v_bags,
        p_idempotency_key, v_promo, v_discount
    )
    returning * into v_booking;

    begin
        insert into public.booking_seats (instance_id, seat, booking_id, passenger_id, passenger_name)
        select p_instance_id, s.seat, v_booking.id, s.pid, p.full_name
        from unnest(p_seats, p_passenger_ids) as s(seat, pid)
        join public.passengers p on p.id = s.pid;
    exception when unique_violation then
        raise exception 'seat_taken' using errcode = '23505';
    end;

    insert into public.booking_passengers (booking_id, passenger_id)
    select v_booking.id, pid from unnest(p_passenger_ids) as pid
    on conflict do nothing;

    return v_booking;
end;
$$;

-- ---------------------------------------------------------------------------------------------
-- Flights that have left are no longer on sale
-- ---------------------------------------------------------------------------------------------
create or replace function public.search_flights(
    p_origin text,
    p_destination text,
    p_date date,
    p_cabin text default 'economy',
    p_passengers int default 1
)
returns table (
    instance_id uuid, flight_id uuid, airline_code text, airline_name text, airline_color text, airline_logo text,
    flight_number text, aircraft text, origin text, origin_city text, destination text, destination_city text,
    departure_local timestamp, arrival_local timestamp, duration_minutes int, stops int, stop_airport text,
    gate text, boarding_time time, status text, delay_minutes int, rating numeric, perks text[],
    price_usd numeric, total_usd numeric, is_best_value boolean
)
language sql
stable
set search_path = ''
as $$
    with results as (
        select
            fi.id as instance_id, f.id as flight_id, a.code as airline_code, a.name as airline_name,
            a.brand_color as airline_color, a.logo_url as airline_logo, f.flight_number, f.aircraft,
            f.origin::text as origin, o.city as origin_city, f.destination::text as destination, d.city as destination_city,
            (fi.departure_date + f.departure_time) as departure_local,
            ((((fi.departure_date + f.departure_time) at time zone o.tz)
                + make_interval(mins => f.duration_minutes)) at time zone d.tz) as arrival_local,
            f.duration_minutes, f.stops, f.stop_airport::text as stop_airport, fi.gate, fi.boarding_time,
            fi.status, fi.delay_minutes, f.rating, f.perks,
            round(f.base_fare_usd * fi.date_factor * public.cabin_factor(p_cabin)) as price_usd
        from public.flights f
        join public.flight_instances fi on fi.flight_id = f.id
        join public.airlines a on a.code = f.airline_code
        join public.airports o on o.code = f.origin
        join public.airports d on d.code = f.destination
        where f.origin = upper(p_origin)
          and f.destination = upper(p_destination)
          and fi.departure_date = p_date
          and fi.status <> 'cancelled'
          and ((fi.departure_date + f.departure_time) at time zone o.tz) > now()
    )
    select
        r.instance_id, r.flight_id, r.airline_code, r.airline_name, r.airline_color, r.airline_logo,
        r.flight_number, r.aircraft, r.origin, r.origin_city, r.destination, r.destination_city,
        r.departure_local, r.arrival_local, r.duration_minutes, r.stops, r.stop_airport,
        r.gate, r.boarding_time, r.status, r.delay_minutes, r.rating, r.perks,
        r.price_usd,
        r.price_usd * greatest(p_passengers, 1),
        coalesce(r.stops = 0 and r.price_usd = min(r.price_usd) filter (where r.stops = 0) over (), false)
    from results r
    order by r.price_usd, r.departure_local;
$$;

create or replace function public.date_price_strip(
    p_origin text,
    p_destination text,
    p_center date,
    p_cabin text default 'economy'
)
returns table (day date, min_price_usd numeric)
language sql
stable
set search_path = ''
as $$
    select
        g.day::date,
        (
            select min(round(f.base_fare_usd * fi.date_factor * public.cabin_factor(p_cabin)))
            from public.flights f
            join public.flight_instances fi on fi.flight_id = f.id
            join public.airports o on o.code = f.origin
            where f.origin = upper(p_origin)
              and f.destination = upper(p_destination)
              and fi.departure_date = g.day::date
              and fi.status <> 'cancelled'
              and ((fi.departure_date + f.departure_time) at time zone o.tz) > now()
        )
    from generate_series(p_center - 2, p_center + 2, interval '1 day') as g(day)
    order by 1;
$$;

create or replace function public.flight_offer(
    p_instance_id uuid,
    p_cabin text default 'economy',
    p_passengers int default 1
)
returns table (
    instance_id uuid, flight_id uuid, airline_code text, airline_name text, airline_color text, airline_logo text,
    flight_number text, aircraft text, origin text, origin_city text, destination text, destination_city text,
    departure_local timestamp, arrival_local timestamp, duration_minutes int, stops int, stop_airport text,
    gate text, boarding_time time, status text, delay_minutes int, rating numeric, perks text[],
    price_usd numeric, total_usd numeric, is_best_value boolean
)
language sql
stable
set search_path = ''
as $$
    select
        fi.id, f.id, a.code, a.name, a.brand_color, a.logo_url, f.flight_number, f.aircraft,
        f.origin::text, o.city, f.destination::text, d.city,
        fi.departure_date + f.departure_time,
        ((((fi.departure_date + f.departure_time) at time zone o.tz)
            + make_interval(mins => f.duration_minutes)) at time zone d.tz),
        f.duration_minutes, f.stops, f.stop_airport::text, fi.gate, fi.boarding_time, fi.status, fi.delay_minutes,
        f.rating, f.perks,
        round(f.base_fare_usd * fi.date_factor * public.cabin_factor(p_cabin)),
        round(f.base_fare_usd * fi.date_factor * public.cabin_factor(p_cabin)) * greatest(p_passengers, 1),
        false
    from public.flight_instances fi
    join public.flights f on f.id = fi.flight_id
    join public.airlines a on a.code = f.airline_code
    join public.airports o on o.code = f.origin
    join public.airports d on d.code = f.destination
    where fi.id = p_instance_id
      and ((fi.departure_date + f.departure_time) at time zone o.tz) > now();
$$;

-- ---------------------------------------------------------------------------------------------
-- Trips carry their local arrival time (departure + duration ignores the time zones)
-- ---------------------------------------------------------------------------------------------
drop function if exists public.next_trip();
create or replace function public.next_trip()
returns table (
    booking_id uuid, pnr text, seat text, cabin text, instance_id uuid,
    airline_code text, airline_name text, airline_color text, airline_logo text, flight_number text,
    origin text, origin_city text, destination text, destination_city text,
    departure_local timestamp, duration_minutes int, gate text, boarding_time time, status text, delay_minutes int,
    arrival_local timestamp
)
language sql
stable
set search_path = ''
as $$
    select
        b.id, b.pnr, b.seat, b.cabin, fi.id,
        a.code, a.name, a.brand_color, a.logo_url, f.flight_number,
        f.origin::text, o.city, f.destination::text, d.city,
        fi.departure_date + f.departure_time,
        f.duration_minutes, fi.gate, fi.boarding_time, fi.status, fi.delay_minutes,
        ((((fi.departure_date + f.departure_time) at time zone o.tz)
            + make_interval(mins => f.duration_minutes)) at time zone d.tz)
    from public.bookings b
    join public.flight_instances fi on fi.id = b.instance_id
    join public.flights f on f.id = fi.flight_id
    join public.airlines a on a.code = f.airline_code
    join public.airports o on o.code = f.origin
    join public.airports d on d.code = f.destination
    where b.user_id = (select auth.uid())
      and b.status = 'confirmed'
      and ((fi.departure_date + f.departure_time) at time zone o.tz) > now() - interval '3 hours'
    order by ((fi.departure_date + f.departure_time) at time zone o.tz)
    limit 1;
$$;
revoke execute on function public.next_trip() from public, anon;
grant execute on function public.next_trip() to authenticated;

drop function if exists public.my_flights();
create or replace function public.my_flights()
returns table (
    booking_id uuid, pnr text, seat text, cabin text, instance_id uuid,
    airline_code text, airline_name text, airline_color text, airline_logo text, flight_number text,
    origin text, origin_city text, destination text, destination_city text,
    departure_local timestamp, duration_minutes int, gate text, boarding_time time, status text, delay_minutes int,
    total_usd numeric, passengers int,
    arrival_local timestamp
)
language sql
stable
set search_path = ''
as $$
    select
        b.id, b.pnr, b.seat, b.cabin, fi.id,
        a.code, a.name, a.brand_color, a.logo_url, f.flight_number,
        f.origin::text, o.city, f.destination::text, d.city,
        fi.departure_date + f.departure_time,
        f.duration_minutes, fi.gate, fi.boarding_time, fi.status, fi.delay_minutes,
        b.total_usd, b.passengers,
        ((((fi.departure_date + f.departure_time) at time zone o.tz)
            + make_interval(mins => f.duration_minutes)) at time zone d.tz)
    from public.bookings b
    join public.flight_instances fi on fi.id = b.instance_id
    join public.flights f on f.id = fi.flight_id
    join public.airlines a on a.code = f.airline_code
    join public.airports o on o.code = f.origin
    join public.airports d on d.code = f.destination
    where b.user_id = (select auth.uid())
      and b.status = 'confirmed'
    order by fi.departure_date + f.departure_time;
$$;
revoke execute on function public.my_flights() from public, anon;
grant execute on function public.my_flights() to authenticated;

-- ---------------------------------------------------------------------------------------------
-- Hotels: "today" for a traveller in the Americas is still yesterday in UTC, the server's clock
-- ---------------------------------------------------------------------------------------------
create or replace function public.reserve_hotel(
    p_hotel uuid,
    p_room text,
    p_check_in date,
    p_check_out date,
    p_guests int,
    p_idempotency_key uuid,
    p_guest_name text default null,
    p_guest_email text default null,
    p_guest_phone text default null,
    p_arrival text default null,
    p_requests text[] default '{}',
    p_note text default null
)
returns table (reference text, total_usd numeric, nights int, nightly_usd numeric)
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user     uuid := auth.uid();
    v_price    numeric;
    v_factor   numeric;
    v_capacity int;
    v_nights   int;
    v_nightly  numeric;
    v_total    numeric;
    v_ref      text;
    v_alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
begin
    if v_user is null then
        raise exception 'not_signed_in' using errcode = '28000';
    end if;

    return query
        select r.reference, r.total_usd, (r.check_out - r.check_in)::int, r.nightly_usd
        from public.hotel_reservations r
        where r.user_id = v_user and r.idempotency_key = p_idempotency_key;
    if found then
        return;
    end if;

    select h.price_usd into v_price from public.hotels h where h.id = p_hotel;
    if v_price is null then
        raise exception 'hotel_not_found' using errcode = 'P0002';
    end if;

    case p_room
        when 'standard' then v_factor := 1.0;  v_capacity := 2;
        when 'deluxe'   then v_factor := 1.35; v_capacity := 3;
        when 'suite'    then v_factor := 1.9;  v_capacity := 4;
        else raise exception 'invalid_room' using errcode = '22023';
    end case;

    if p_guests < 1 or p_guests > v_capacity then
        raise exception 'too_many_guests' using errcode = '22023';
    end if;

    v_nights := p_check_out - p_check_in;
    if p_check_in < current_date - 1 or v_nights < 1 or v_nights > 30 then
        raise exception 'invalid_dates' using errcode = '22023';
    end if;

    if p_guest_name is not null and char_length(trim(p_guest_name)) < 2 then
        raise exception 'invalid_guest' using errcode = '22023';
    end if;
    if p_guest_email is not null and p_guest_email !~ '^[^@\s]+@[^@\s]+\.[^@\s]+$' then
        raise exception 'invalid_guest' using errcode = '22023';
    end if;
    if exists (
        select 1 from unnest(coalesce(p_requests, '{}')) q
        where q not in ('high_floor', 'quiet_room', 'early_check_in', 'late_check_out', 'twin_beds', 'baby_cot')
    ) then
        raise exception 'invalid_request' using errcode = '22023';
    end if;

    v_nightly := round(v_price * v_factor);
    v_total := v_nightly * v_nights;

    loop
        v_ref := 'SKH' || (
            select string_agg(substr(v_alphabet, 1 + floor(random() * length(v_alphabet))::int, 1), '')
            from generate_series(1, 3)
        );
        exit when not exists (select 1 from public.hotel_reservations x where x.reference = v_ref);
    end loop;

    insert into public.hotel_reservations (
        user_id, hotel_id, room, check_in, check_out, guests, total_usd, reference, idempotency_key,
        guest_name, guest_email, guest_phone, arrival_window, requests, note, nightly_usd
    )
    values (
        v_user, p_hotel, p_room, p_check_in, p_check_out, p_guests, v_total, v_ref, p_idempotency_key,
        nullif(trim(p_guest_name), ''), nullif(trim(p_guest_email), ''), nullif(trim(p_guest_phone), ''),
        p_arrival, coalesce(p_requests, '{}'), nullif(trim(p_note), ''), v_nightly
    );

    return query select v_ref, v_total, v_nights, v_nightly;
end;
$$;
