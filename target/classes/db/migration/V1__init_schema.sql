create table if not exists meeting (
  id               bigserial primary key,
  uid              varchar(255) not null unique,
  subject          varchar(255) not null,
  description      text,
  starts_at_utc    timestamptz not null,
  ends_at_utc      timestamptz not null,
  organizer_email  varchar(255) not null,
  sequence         int not null default 0,
  created_at       timestamptz not null default now()
);

create table if not exists participant (
  id              bigserial primary key,
  meeting_id      bigint not null references meeting(id) on delete cascade,
  email           varchar(255) not null,
  status          varchar(16)  not null default 'PENDING',
  last_update_at  timestamptz,
  unique (meeting_id, email)
);

create table if not exists rsvp_event (
  id              bigserial primary key,
  meeting_uid     varchar(255) not null,
  attendee_email  varchar(255) not null,
  sequence        int not null,
  status          varchar(16) not null,
  raw_payload     jsonb,
  received_at     timestamptz not null default now()
);
