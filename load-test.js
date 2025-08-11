import http from 'k6/http';
import { check, sleep } from 'k6';
import { SharedArray } from 'k6/data';

export const options = {
  vus: 50, // number of virtual users
  iterations: 1000,
};

const BASE_URL = 'http://localhost:8080';
const UID_PREFIX = 'loadtest-uid';

const distribution_type = __ENV.DISTRIBUTION_TYPE || 'uniform'; // uniform, spiky, normal

const allEmails = new SharedArray('emails', () =>
  Array.from({ length: 100 }, (_, i) => `user${i}@example.com`)
);

const meetingId = `${UID_PREFIX}@acme`;

function createMeetingOnce() {
  const payload = JSON.stringify({
    subject: 'RSVP Load Test',
    description: 'Testing RSVP distribution',
    startsAt: new Date(Date.now() + 60 * 60 * 1000).toISOString(),
    endsAt: new Date(Date.now() + 2 * 60 * 60 * 1000).toISOString(),
    organizerEmail: 'organizer@example.com',
    participants: allEmails,
  });

  const res = http.post(`${BASE_URL}/meetings`, payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  check(res, {
    'meeting created': (r) => r.status === 201 || r.status === 200,
  });
}

let created = false;

export default function () {
  if (!created) {
    createMeetingOnce();
    created = true;
  }

  const index = __ITER % allEmails.length;
  const email = allEmails[index];

  // RSVP SEQUENCE can vary if retry simulation is needed
  const sequence = 1;

  const rsvpPayload = `
BEGIN:VCALENDAR
VERSION:2.0
METHOD:REPLY
BEGIN:VEVENT
UID:${meetingId}
SEQUENCE:${sequence}
ATTENDEE;CN=Test User:mailto:${email}
PARTSTAT:ACCEPTED
END:VEVENT
END:VCALENDAR
`;

  const res = http.post(`${BASE_URL}/rsvp/webhook`, rsvpPayload, {
    headers: {
      'Content-Type': 'text/calendar',
      'X-Signature': 'sha256=dummy',
    },
  });

  check(res, {
    'RSVP accepted': (r) => r.status === 202,
  });

  simulateDelay();
}

// 🔄 Distribution behavior
function simulateDelay() {
  const d = distribution_type.toLowerCase();

  if (d === 'spiky') {
    if (Math.random() < 0.1) {
      sleep(Math.random() * 3); // bursts
    } else {
      sleep(0.01);
    }
  } else if (d === 'normal') {
    const gaussian = Math.abs(randn_bm()) * 3;
    sleep(Math.min(gaussian, 5));
  } else {
    // uniform
    sleep(Math.random() * 2);
  }
}

// 🎲 Gaussian distribution via Box–Muller
function randn_bm() {
  let u = 0, v = 0;
  while (u === 0) u = Math.random(); // avoid 0
  while (v === 0) v = Math.random();
  return Math.sqrt(-2.0 * Math.log(u)) * Math.cos(2.0 * Math.PI * v);
}
