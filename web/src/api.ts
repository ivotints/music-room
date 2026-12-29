import type {
  AuthTokensResponse,
  AuthUserSummary,
  DelegatedDeviceResponse,
  DeviceDelegationResponse,
  DevicePlaybackStateResponse,
  DeviceResponse,
  EventQueueResponse,
  EventResponse,
  FriendshipResponse,
  PlaylistResponse,
  ProfileResponse,
  TrackResponse,
} from './types';

const ACCESS_KEY = 'mr_access_token';
const REFRESH_KEY = 'mr_refresh_token';

export function getTokens() {
  return {
    accessToken: localStorage.getItem(ACCESS_KEY),
    refreshToken: localStorage.getItem(REFRESH_KEY),
  };
}

export function setTokens(accessToken: string, refreshToken: string) {
  localStorage.setItem(ACCESS_KEY, accessToken);
  localStorage.setItem(REFRESH_KEY, refreshToken);
}

export function clearTokens() {
  localStorage.removeItem(ACCESS_KEY);
  localStorage.removeItem(REFRESH_KEY);
}

export class ApiError extends Error {
  status: number;
  code: string;
  playlist?: PlaylistResponse;

  constructor(status: number, code: string, message: string, playlist?: PlaylistResponse) {
    super(message);
    this.status = status;
    this.code = code;
    this.playlist = playlist;
  }
}

async function tryRefresh(): Promise<string | null> {
  const { refreshToken } = getTokens();
  if (!refreshToken) return null;
  const res = await fetch('/api/v1/auth/refresh', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Platform': 'WEB',
      'X-Device-Model': navigator.userAgent.slice(0, 60),
      'X-App-Version': '1.0.0',
    },
    body: JSON.stringify({ refreshToken }),
  });
  if (!res.ok) {
    clearTokens();
    return null;
  }
  const data = (await res.json()) as AuthTokensResponse;
  setTokens(data.accessToken, data.refreshToken);
  return data.accessToken;
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {},
  retry = true,
): Promise<T> {
  const { accessToken } = getTokens();
  const headers = new Headers(options.headers || {});
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  headers.set('X-Platform', 'WEB');
  headers.set('X-Device-Model', navigator.userAgent.slice(0, 60));
  headers.set('X-App-Version', '1.0.0');
  if (accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`);
  }

  const res = await fetch(path, { ...options, headers });

  if (res.status === 401 && retry) {
    const refreshed = await tryRefresh();
    if (refreshed) {
      return apiFetch<T>(path, options, false);
    }
  }

  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new ApiError(
      res.status,
      body.code || `HTTP_${res.status}`,
      body.message || `Request failed (${res.status})`,
      body.playlist,
    );
  }

  if (res.status === 204) {
    return undefined as T;
  }
  return (await res.json()) as T;
}

export const authApi = {
  register: (email: string, password: string, displayName: string) =>
    apiFetch<AuthUserSummary>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify({ email, password, displayName }),
    }, false),
  verifyEmail: (token: string) =>
    apiFetch<{ message: string }>('/api/v1/auth/verify-email', {
      method: 'POST',
      body: JSON.stringify({ token }),
    }, false),
  login: (email: string, password: string) =>
    apiFetch<AuthTokensResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }, false),
  logout: (refreshToken: string) =>
    apiFetch<{ message: string }>('/api/v1/auth/logout', {
      method: 'POST',
      body: JSON.stringify({ refreshToken }),
    }, false),
};

export const profileApi = {
  get: () => apiFetch<ProfileResponse>('/api/v1/profile/me'),
  update: (payload: {
    displayName: string;
    publicBio: string | null;
    avatarUrl: string | null;
    friendsInfo: string | null;
    privateInfo: string | null;
    musicPreferences: string[];
  }) =>
    apiFetch<ProfileResponse>('/api/v1/profile/me', {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
};

export const friendsApi = {
  list: () => apiFetch<FriendshipResponse[]>('/api/v1/friends'),
  requests: () => apiFetch<FriendshipResponse[]>('/api/v1/friends/requests'),
  send: (userId: string) =>
    apiFetch<FriendshipResponse>(`/api/v1/friends/requests/${userId}`, { method: 'POST' }),
  accept: (friendshipId: string) =>
    apiFetch<FriendshipResponse>(`/api/v1/friends/requests/${friendshipId}/accept`, {
      method: 'POST',
    }),
  reject: (friendshipId: string) =>
    apiFetch<FriendshipResponse>(`/api/v1/friends/requests/${friendshipId}/reject`, {
      method: 'POST',
    }),
};

export const devicesApi = {
  list: () => apiFetch<DeviceResponse[]>('/api/v1/devices'),
  register: (name: string) =>
    apiFetch<DeviceResponse>('/api/v1/devices', {
      method: 'POST',
      body: JSON.stringify({
        clientDeviceId: localStorage.getItem('mr_web_device_id') || (() => {
          const id = `web-${crypto.randomUUID()}`;
          localStorage.setItem('mr_web_device_id', id);
          return id;
        })(),
        name,
        platform: 'WEB',
        appVersion: '1.0.0',
      }),
    }),
  remove: (id: string) =>
    apiFetch<void>(`/api/v1/devices/${id}`, { method: 'DELETE' }),
};

export const tracksApi = {
  list: (q?: string) =>
    apiFetch<TrackResponse[]>(
      q ? `/api/v1/tracks?q=${encodeURIComponent(q)}` : '/api/v1/tracks',
    ),
};

export const eventsApi = {
  list: () => apiFetch<EventResponse[]>('/api/v1/events'),
  create: (payload: {
    title: string;
    visibility: 'PUBLIC' | 'PRIVATE';
    voteLicense: 'EVERYONE' | 'INVITED' | 'GEO';
    trackIds: string[];
    latitude?: number;
    longitude?: number;
    radiusMeters?: number;
  }) =>
    apiFetch<EventResponse>('/api/v1/events', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  queue: (eventId: string) =>
    apiFetch<EventQueueResponse>(`/api/v1/events/${eventId}/queue`),
  vote: (eventId: string, trackId: string, coords?: { latitude: number; longitude: number }) =>
    apiFetch<EventQueueResponse>(`/api/v1/events/${eventId}/vote/${trackId}`, {
      method: 'POST',
      body: JSON.stringify(coords || {}),
    }),
  unvote: (eventId: string, trackId: string) =>
    apiFetch<EventQueueResponse>(`/api/v1/events/${eventId}/vote/${trackId}`, {
      method: 'DELETE',
    }),
  invite: (eventId: string, userId: string) =>
    apiFetch<void>(`/api/v1/events/${eventId}/invite/${userId}`, { method: 'POST' }),
};

export const playlistsApi = {
  list: () => apiFetch<PlaylistResponse[]>('/api/v1/playlists'),
  get: (id: string) => apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}`),
  create: (title: string, visibility: 'PUBLIC' | 'PRIVATE', editLicense: 'EVERYONE' | 'INVITED') =>
    apiFetch<PlaylistResponse>('/api/v1/playlists', {
      method: 'POST',
      body: JSON.stringify({ title, visibility, editLicense }),
    }),
  update: (
    id: string,
    payload: {
      title: string;
      visibility: 'PUBLIC' | 'PRIVATE';
      editLicense: 'EVERYONE' | 'INVITED';
      version: number;
    },
  ) =>
    apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
  invite: (id: string, userId: string) =>
    apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}/invite/${userId}`, { method: 'POST' }),
  addTrack: (id: string, trackId: string, version: number) =>
    apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}/tracks`, {
      method: 'POST',
      body: JSON.stringify({ trackId, version }),
    }),
  removeTrack: (id: string, trackId: string, version: number) =>
    apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}/tracks/${trackId}?version=${version}`, {
      method: 'DELETE',
    }),
  moveTrack: (
    id: string,
    trackId: string,
    payload: { beforeTrackId?: string | null; afterTrackId?: string | null; version: number },
  ) =>
    apiFetch<PlaylistResponse>(`/api/v1/playlists/${id}/tracks/${trackId}/position`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
};

export const delegationApi = {
  delegatedToMe: () => apiFetch<DelegatedDeviceResponse[]>('/api/v1/delegations/devices'),
  deviceDelegations: (deviceId: string) =>
    apiFetch<DeviceDelegationResponse[]>(`/api/v1/devices/${deviceId}/delegations`),
  grant: (deviceId: string, friendUserId: string) =>
    apiFetch<DeviceDelegationResponse[]>(
      `/api/v1/devices/${deviceId}/delegations/${friendUserId}`,
      { method: 'POST' },
    ),
  revoke: (deviceId: string, friendUserId: string) =>
    apiFetch<DeviceDelegationResponse[]>(
      `/api/v1/devices/${deviceId}/delegations/${friendUserId}`,
      { method: 'DELETE' },
    ),
  getState: (deviceId: string) =>
    apiFetch<DevicePlaybackStateResponse>(`/api/v1/devices/${deviceId}/playback`),
  sendCommand: (
    deviceId: string,
    action: 'PLAY' | 'PAUSE' | 'SEEK' | 'NEXT' | 'PREVIOUS' | 'SET_TRACK',
    trackId?: string,
    positionMs?: number,
  ) =>
    apiFetch<DevicePlaybackStateResponse>(`/api/v1/devices/${deviceId}/playback/command`, {
      method: 'POST',
      body: JSON.stringify({ action, trackId, positionMs }),
    }),
};

export const wsTicketApi = {
  create: () => apiFetch<{ ticket: string }>('/api/v1/ws-ticket', { method: 'POST' }),
};
