import http from 'k6/http';
import ws from 'k6/ws';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://nginx';
const WS_BASE_URL = __ENV.WS_BASE_URL || BASE_URL.replace(/^http/, 'ws');
const MAILPIT_URL = __ENV.MAILPIT_URL || 'http://mailpit:8025';

export const options = {
  scenarios: {
    rest_ramp_up: {
      executor: 'ramping-vus',
      exec: 'restScenario',
      startVUs: 0,
      stages: [
        { duration: '10s', target: 20 },
        { duration: '20s', target: 50 },
        { duration: '10s', target: 0 },
      ],
      gracefulRampDown: '5s',
    },
    ws_ramp_up: {
      executor: 'ramping-vus',
      exec: 'wsScenario',
      startVUs: 0,
      stages: [
        { duration: '10s', target: 15 },
        { duration: '20s', target: 25 },
        { duration: '10s', target: 0 },
      ],
      gracefulRampDown: '5s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<500'],
  },
};

function jsonHeaders(token) {
  const headers = {
    'Content-Type': 'application/json',
    'X-Platform': 'LOADTEST',
    'X-Device-Model': 'k6-runner',
    'X-App-Version': '1.0.0',
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

function extractVerificationToken(email) {
  for (let attempt = 0; attempt < 20; attempt += 1) {
    const res = http.get(`${MAILPIT_URL}/api/v1/messages?limit=20`);
    if (res.status === 200) {
      const data = res.json();
      const messages = data.messages || [];
      const matchMsg = messages.find((m) =>
        (m.To || []).some((to) => to.Address === email),
      );
      if (matchMsg) {
        const msgDetail = http.get(`${MAILPIT_URL}/api/v1/message/${matchMsg.ID}`);
        if (msgDetail.status === 200) {
          const text = msgDetail.json().Text || msgDetail.json().HTML || '';
          const tokenMatch = text.match(/token=([A-Za-z0-9\-_]+)/) ||
            text.match(/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/i) ||
            text.match(/Token:\s*([A-Za-z0-9\-_]+)/i);
          if (tokenMatch) {
            return tokenMatch[1];
          }
        }
      }
    }
    sleep(0.5);
  }
  throw new Error(`Verification email not received in Mailpit for ${email}`);
}

export function setup() {
  const email = `k6-${Date.now()}@musicroom.local`;
  const password = 'LoadTestPassword123!';

  const regRes = http.post(
    `${BASE_URL}/api/v1/auth/register`,
    JSON.stringify({ email, password, displayName: 'k6 Load Tester' }),
    { headers: jsonHeaders() },
  );
  if (regRes.status !== 201) {
    throw new Error(`Register failed: ${regRes.status} ${regRes.body}`);
  }

  const verifyToken = extractVerificationToken(email);
  const verifyRes = http.post(
    `${BASE_URL}/api/v1/auth/verify-email`,
    JSON.stringify({ token: verifyToken }),
    { headers: jsonHeaders() },
  );
  if (verifyRes.status !== 200) {
    throw new Error(`Verify email failed: ${verifyRes.status} ${verifyRes.body}`);
  }

  const loginRes = http.post(
    `${BASE_URL}/api/v1/auth/login`,
    JSON.stringify({ email, password }),
    { headers: jsonHeaders() },
  );
  if (loginRes.status !== 200) {
    throw new Error(`Login failed: ${loginRes.status} ${loginRes.body}`);
  }
  const accessToken = loginRes.json().accessToken;
  const authHeaders = { headers: jsonHeaders(accessToken) };

  const tracksRes = http.get(`${BASE_URL}/api/v1/tracks`, authHeaders);
  const tracks = tracksRes.json();
  if (!Array.isArray(tracks) || tracks.length === 0) {
    throw new Error('No tracks available in catalog');
  }
  const trackId = tracks[0].id;

  const eventRes = http.post(
    `${BASE_URL}/api/v1/events`,
    JSON.stringify({
      title: 'k6 Ramp-Up Event',
      visibility: 'PUBLIC',
      voteLicense: 'EVERYONE',
      trackIds: [trackId],
    }),
    authHeaders,
  );
  if (eventRes.status !== 200 && eventRes.status !== 201) {
    throw new Error(`Create event failed: ${eventRes.status} ${eventRes.body}`);
  }
  const eventId = eventRes.json().id;

  const playlistRes = http.post(
    `${BASE_URL}/api/v1/playlists`,
    JSON.stringify({
      title: 'k6 Ramp-Up Playlist',
      visibility: 'PUBLIC',
      editLicense: 'EVERYONE',
    }),
    authHeaders,
  );
  if (playlistRes.status !== 201) {
    throw new Error(`Create playlist failed: ${playlistRes.status} ${playlistRes.body}`);
  }
  const playlistId = playlistRes.json().id;

  const deviceRes = http.post(
    `${BASE_URL}/api/v1/devices`,
    JSON.stringify({
      clientDeviceId: `k6-device-${Date.now()}`,
      name: 'k6 Virtual Device',
      platform: 'LOADTEST',
      appVersion: '1.0.0',
    }),
    authHeaders,
  );
  if (deviceRes.status !== 200 && deviceRes.status !== 201) {
    throw new Error(`Register device failed: ${deviceRes.status} ${deviceRes.body}`);
  }
  const deviceId = deviceRes.json().id;

  return {
    accessToken,
    trackId,
    eventId,
    playlistId,
    deviceId,
  };
}

export function restScenario(data) {
  const params = {
    headers: jsonHeaders(data.accessToken),
    responseCallback: http.expectedStatuses({ min: 200, max: 299 }, 409),
  };

  const tracksRes = http.get(`${BASE_URL}/api/v1/tracks`, params);
  check(tracksRes, { 'tracks 200': (r) => r.status === 200 });

  const queueRes = http.get(`${BASE_URL}/api/v1/events/${data.eventId}/queue`, params);
  check(queueRes, { 'event queue 200': (r) => r.status === 200 });

  const voteRes = http.post(
    `${BASE_URL}/api/v1/events/${data.eventId}/vote/${data.trackId}`,
    JSON.stringify({}),
    params,
  );
  check(voteRes, { 'vote 200/409': (r) => r.status === 200 || r.status === 409 });

  const unvoteRes = http.del(
    `${BASE_URL}/api/v1/events/${data.eventId}/vote/${data.trackId}`,
    null,
    {
      headers: jsonHeaders(data.accessToken),
      responseCallback: http.expectedStatuses(200, 404),
    },
  );
  check(unvoteRes, { 'unvote 200/404': (r) => r.status === 200 || r.status === 404 });

  const playlistRes = http.get(`${BASE_URL}/api/v1/playlists/${data.playlistId}`, params);
  check(playlistRes, { 'playlist get 200': (r) => r.status === 200 });

  const playbackRes = http.get(`${BASE_URL}/api/v1/devices/${data.deviceId}/playback`, params);
  check(playbackRes, { 'device playback 200': (r) => r.status === 200 });

  const cmdRes = http.post(
    `${BASE_URL}/api/v1/devices/${data.deviceId}/playback/command`,
    JSON.stringify({ action: __ITER % 2 === 0 ? 'PLAY' : 'PAUSE' }),
    params,
  );
  check(cmdRes, { 'device command 200': (r) => r.status === 200 });

  sleep(0.2);
}

export function wsScenario(data) {
  const ticketRes = http.post(
    `${BASE_URL}/api/v1/ws-ticket`,
    null,
    { headers: jsonHeaders(data.accessToken) },
  );
  const okTicket = check(ticketRes, { 'ws-ticket 200': (r) => r.status === 200 });
  if (!okTicket) {
    sleep(1);
    return;
  }

  const ticket = ticketRes.json().ticket;
  const wsUrl = `${WS_BASE_URL}/ws?ticket=${ticket}`;
  const res = ws.connect(wsUrl, {}, function (socket) {
    let pongReceived = false;

    socket.on('open', () => {
      socket.send(JSON.stringify({ type: 'subscribe.event', payload: { eventId: data.eventId } }));
      socket.send(JSON.stringify({ type: 'subscribe.playlist', payload: { playlistId: data.playlistId } }));
      socket.send(JSON.stringify({ type: 'subscribe.device', payload: { deviceId: data.deviceId } }));
      socket.send(JSON.stringify({ type: 'ping' }));
    });

    socket.on('message', (msg) => {
      if (msg.includes('pong')) {
        pongReceived = true;
        socket.close();
      }
    });

    socket.setTimeout(() => {
      check(pongReceived, { 'ws pong received': (v) => v === true });
      socket.close();
    }, 3000);
  });

  check(res, { 'ws status 101': (r) => r && r.status === 101 });
  sleep(0.5);
}
