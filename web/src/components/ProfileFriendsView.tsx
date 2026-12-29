import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { friendsApi, profileApi } from '../api';

export function ProfileFriendsView() {
  const qc = useQueryClient();
  const { data: profile } = useQuery({ queryKey: ['profile'], queryFn: () => profileApi.get() });
  const { data: friends = [] } = useQuery({ queryKey: ['friends'], queryFn: () => friendsApi.list() });
  const { data: requests = [] } = useQuery({
    queryKey: ['friend-requests'],
    queryFn: () => friendsApi.requests(),
  });

  const [displayName, setDisplayName] = useState('');
  const [publicBio, setPublicBio] = useState('');
  const [friendsInfo, setFriendsInfo] = useState('');
  const [privateInfo, setPrivateInfo] = useState('');
  const [prefs, setPrefs] = useState('');
  const [targetUserId, setTargetUserId] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!profile) return;
    setDisplayName(profile.displayName || '');
    setPublicBio(profile.publicBio || '');
    setFriendsInfo(profile.friendsInfo || '');
    setPrivateInfo(profile.privateInfo || '');
    setPrefs((profile.musicPreferences || []).join(', '));
  }, [profile]);

  async function saveProfile(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await profileApi.update({
        displayName: displayName.trim(),
        publicBio: publicBio.trim() || null,
        avatarUrl: profile?.avatarUrl || null,
        friendsInfo: friendsInfo.trim() || null,
        privateInfo: privateInfo.trim() || null,
        musicPreferences: prefs
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean),
      });
      setMessage('Profile saved');
      await qc.invalidateQueries({ queryKey: ['profile'] });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
    }
  }

  async function sendFriendRequest(e: React.FormEvent) {
    e.preventDefault();
    if (!targetUserId.trim()) return;
    setError('');
    try {
      await friendsApi.send(targetUserId.trim());
      setTargetUserId('');
      setMessage('Friend request sent');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Request failed');
    }
  }

  return (
    <div className="space-y-6">
      <h2 className="text-xl font-bold text-white">Profile & Friends</h2>

      {error && (
        <div className="rounded-lg bg-rose-950/70 border border-rose-700 px-3 py-2 text-sm text-rose-200">
          {error}
        </div>
      )}
      {message && (
        <div className="rounded-lg bg-emerald-950/70 border border-emerald-700 px-3 py-2 text-sm text-emerald-200">
          {message}
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form
          onSubmit={saveProfile}
          className="rounded-xl bg-slate-900 border border-slate-800 p-4 space-y-3"
        >
          <div className="flex items-center justify-between">
            <h3 className="font-semibold text-white">My Profile</h3>
            {profile && <span className="text-xs text-slate-400">ID: {profile.id}</span>}
          </div>
          <input
            type="text"
            value={displayName}
            onChange={(e) => setDisplayName(e.target.value)}
            placeholder="Display name"
            className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          />
          <input
            type="text"
            value={publicBio}
            onChange={(e) => setPublicBio(e.target.value)}
            placeholder="Public bio (visible to everyone)"
            className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          />
          <input
            type="text"
            value={friendsInfo}
            onChange={(e) => setFriendsInfo(e.target.value)}
            placeholder="Friends-only info"
            className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          />
          <input
            type="text"
            value={privateInfo}
            onChange={(e) => setPrivateInfo(e.target.value)}
            placeholder="Private info (only you)"
            className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          />
          <input
            type="text"
            value={prefs}
            onChange={(e) => setPrefs(e.target.value)}
            placeholder="Music preferences (comma-separated, e.g. classical, rock)"
            className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          />
          <button
            type="submit"
            className="px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-sm font-semibold text-white"
          >
            Save Profile
          </button>
        </form>

        <div className="rounded-xl bg-slate-900 border border-slate-800 p-4 space-y-4">
          <h3 className="font-semibold text-white">Friends</h3>
          <form onSubmit={sendFriendRequest} className="flex gap-2">
            <input
              type="text"
              value={targetUserId}
              onChange={(e) => setTargetUserId(e.target.value)}
              placeholder="Friend User ID"
              className="flex-1 rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
            />
            <button
              type="submit"
              className="px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-sm font-semibold text-white"
            >
              Add
            </button>
          </form>

          {requests.length > 0 && (
            <div className="space-y-2">
              <div className="text-xs font-semibold text-slate-400 uppercase">Incoming Requests</div>
              {requests.map((r) => (
                <div
                  key={r.id}
                  className="flex items-center justify-between rounded-lg bg-slate-800/70 px-3 py-2"
                >
                  <span className="text-sm text-white">{r.requester.displayName}</span>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() =>
                        friendsApi.accept(r.id).then(() => {
                          qc.invalidateQueries({ queryKey: ['friend-requests'] });
                          qc.invalidateQueries({ queryKey: ['friends'] });
                        })
                      }
                      className="px-2.5 py-1 rounded bg-emerald-600 text-xs text-white"
                    >
                      Accept
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        friendsApi.reject(r.id).then(() =>
                          qc.invalidateQueries({ queryKey: ['friend-requests'] }),
                        )
                      }
                      className="px-2.5 py-1 rounded bg-rose-800 text-xs text-white"
                    >
                      Reject
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          <div className="space-y-2">
            <div className="text-xs font-semibold text-slate-400 uppercase">
              Accepted Friends ({friends.length})
            </div>
            {friends.map((f) => {
              const other = f.requester.id === profile?.id ? f.addressee : f.requester;
              return (
                <div
                  key={f.id}
                  className="flex items-center justify-between rounded-lg bg-slate-800/50 px-3 py-2"
                >
                  <span className="text-sm text-white">{other.displayName}</span>
                  <span className="text-xs text-slate-400">{other.id}</span>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
