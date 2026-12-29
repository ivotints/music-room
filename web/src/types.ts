export interface AuthUserSummary {
  id: string;
  email: string;
  displayName: string;
  emailVerified: boolean;
}

export interface AuthTokensResponse {
  accessToken: string;
  refreshToken: string;
  user: AuthUserSummary;
}

export interface ProfileResponse {
  id: string;
  email: string;
  displayName: string;
  emailVerified: boolean;
  publicBio: string | null;
  avatarUrl: string | null;
  friendsInfo: string | null;
  privateInfo: string | null;
  musicPreferences: string[];
}

export interface FriendUser {
  id: string;
  displayName: string;
  avatarUrl: string | null;
}

export interface FriendshipResponse {
  id: string;
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED';
  requester: FriendUser;
  addressee: FriendUser;
  createdAt: string;
  updatedAt: string;
}

export interface DeviceResponse {
  id: string;
  clientDeviceId: string;
  name: string;
  platform: string;
  appVersion: string | null;
  lastSeenAt: string;
  createdAt: string;
}

export interface TrackResponse {
  id: string;
  title: string;
  artist: string;
  mediaPath: string;
  durationMs: number | null;
  license: string;
  sourceUrl: string | null;
  createdAt: string;
}

export interface EventResponse {
  id: string;
  ownerId: string;
  title: string;
  visibility: 'PUBLIC' | 'PRIVATE';
  voteLicense: 'EVERYONE' | 'INVITED' | 'GEO';
  latitude: number | null;
  longitude: number | null;
  radiusMeters: number | null;
  startsAt: string | null;
  endsAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface EventQueueItem {
  track: TrackResponse;
  voteCount: number;
  votedByMe: boolean;
  position: number;
}

export interface EventQueueResponse {
  eventId: string;
  items: EventQueueItem[];
}

export interface PlaylistTrackResponse {
  track: TrackResponse;
  position: number;
  addedBy: string;
  createdAt: string;
}

export interface PlaylistResponse {
  id: string;
  ownerId: string;
  title: string;
  visibility: 'PUBLIC' | 'PRIVATE';
  editLicense: 'EVERYONE' | 'INVITED';
  invitedUserIds: string[];
  version: number;
  tracks: PlaylistTrackResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface DevicePlaybackStateResponse {
  deviceId: string;
  ownerId: string;
  deviceName: string;
  platform: string;
  currentTrack: TrackResponse | null;
  isPlaying: boolean;
  positionMs: number;
  updatedBy: string | null;
  updatedAt: string;
}

export interface DeviceDelegationResponse {
  deviceId: string;
  delegateUserId: string;
  delegateEmail: string;
  delegateDisplayName: string;
  createdAt: string;
}

export interface DelegatedDeviceResponse {
  deviceId: string;
  ownerId: string;
  ownerDisplayName: string;
  deviceName: string;
  platform: string;
  state: DevicePlaybackStateResponse;
}
