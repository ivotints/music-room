import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError, playlistsApi, tracksApi } from '../api';
import { subscribeChannel } from '../ws';
import type { PlaylistResponse, TrackResponse } from '../types';

interface PlaylistViewProps {
  onPlayTrack: (track: TrackResponse) => void;
}

export function PlaylistView({ onPlayTrack }: PlaylistViewProps) {
  const qc = useQueryClient();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [newTitle, setNewTitle] = useState('');
  const [newVisibility, setNewVisibility] = useState<'PUBLIC' | 'PRIVATE'>('PUBLIC');
  const [newLicense, setNewLicense] = useState<'EVERYONE' | 'INVITED'>('EVERYONE');
  const [inviteUserId, setInviteUserId] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const { data: playlists = [] } = useQuery({
    queryKey: ['playlists'],
    queryFn: () => playlistsApi.list(),
  });

  const { data: tracks = [] } = useQuery({
    queryKey: ['tracks'],
    queryFn: () => tracksApi.list(),
  });

  const { data: playlist } = useQuery({
    queryKey: ['playlist', selectedId],
    queryFn: () => playlistsApi.get(selectedId!),
    enabled: Boolean(selectedId),
  });

  useEffect(() => {
    if (!selectedId) return;
    return subscribeChannel('subscribe.playlist', { playlistId: selectedId }, (msg) => {
      if (msg.type.startsWith('playlist.')) {
        qc.invalidateQueries({ queryKey: ['playlist', selectedId] });
        qc.invalidateQueries({ queryKey: ['playlists'] });
      }
    });
  }, [selectedId, qc]);

  function handleMutationError(err: unknown) {
    if (err instanceof ApiError && err.status === 409 && err.playlist) {
      qc.setQueryData(['playlist', err.playlist.id], err.playlist);
      setError('Concurrent edit detected (409 Conflict). Refreshed to latest version.');
    } else {
      setError(err instanceof Error ? err.message : 'Action failed');
    }
  }

  async function handleCreate(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!newTitle.trim()) return;
    try {
      const created = await playlistsApi.create(newTitle.trim(), newVisibility, newLicense);
      setNewTitle('');
      setSelectedId(created.id);
      setMessage('Playlist created');
      await qc.invalidateQueries({ queryKey: ['playlists'] });
    } catch (err) {
      handleMutationError(err);
    }
  }

  async function updateMeta(
    p: PlaylistResponse,
    nextVisibility: 'PUBLIC' | 'PRIVATE',
    nextLicense: 'EVERYONE' | 'INVITED',
  ) {
    setError('');
    try {
      const updated = await playlistsApi.update(p.id, {
        title: p.title,
        visibility: nextVisibility,
        editLicense: nextLicense,
        version: p.version,
      });
      qc.setQueryData(['playlist', p.id], updated);
      await qc.invalidateQueries({ queryKey: ['playlists'] });
    } catch (err) {
      handleMutationError(err);
    }
  }

  async function handleAddTrack(trackId: string) {
    if (!playlist) return;
    setError('');
    try {
      const updated = await playlistsApi.addTrack(playlist.id, trackId, playlist.version);
      qc.setQueryData(['playlist', playlist.id], updated);
    } catch (err) {
      handleMutationError(err);
    }
  }

  async function handleRemoveTrack(trackId: string) {
    if (!playlist) return;
    setError('');
    try {
      const updated = await playlistsApi.removeTrack(playlist.id, trackId, playlist.version);
      qc.setQueryData(['playlist', playlist.id], updated);
    } catch (err) {
      handleMutationError(err);
    }
  }

  async function handleMove(trackId: string, direction: 'up' | 'down') {
    if (!playlist) return;
    const idx = playlist.tracks.findIndex((t) => t.track.id === trackId);
    if (idx < 0) return;
    const beforeTrackId = direction === 'up' ? playlist.tracks[idx - 1]?.track.id : null;
    const afterTrackId = direction === 'down' ? playlist.tracks[idx + 1]?.track.id : null;
    if (!beforeTrackId && !afterTrackId) return;
    setError('');
    try {
      const updated = await playlistsApi.moveTrack(playlist.id, trackId, {
        beforeTrackId,
        afterTrackId,
        version: playlist.version,
      });
      qc.setQueryData(['playlist', playlist.id], updated);
    } catch (err) {
      handleMutationError(err);
    }
  }

  async function handleInvite() {
    if (!playlist || !inviteUserId.trim()) return;
    setError('');
    try {
      const updated = await playlistsApi.invite(playlist.id, inviteUserId.trim());
      qc.setQueryData(['playlist', playlist.id], updated);
      setInviteUserId('');
      setMessage('User invited');
    } catch (err) {
      handleMutationError(err);
    }
  }

  return (
    <div className="space-y-6">
      <h2 className="text-xl font-bold text-white">Music Playlist Editor</h2>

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

      <form
        onSubmit={handleCreate}
        className="rounded-xl bg-slate-900 border border-slate-800 p-4 grid grid-cols-1 md:grid-cols-4 gap-3"
      >
        <input
          type="text"
          placeholder="New playlist title"
          value={newTitle}
          onChange={(e) => setNewTitle(e.target.value)}
          className="md:col-span-2 rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
        />
        <select
          value={newVisibility}
          onChange={(e) => setNewVisibility(e.target.value as 'PUBLIC' | 'PRIVATE')}
          className="rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
        >
          <option value="PUBLIC">PUBLIC</option>
          <option value="PRIVATE">PRIVATE</option>
        </select>
        <div className="flex gap-2">
          <select
            value={newLicense}
            onChange={(e) => setNewLicense(e.target.value as 'EVERYONE' | 'INVITED')}
            className="flex-1 rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          >
            <option value="EVERYONE">EVERYONE</option>
            <option value="INVITED">INVITED</option>
          </select>
          <button
            type="submit"
            className="px-4 py-2 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-sm font-semibold text-white"
          >
            Create
          </button>
        </div>
      </form>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="space-y-2">
          <h3 className="text-sm font-semibold text-slate-400 uppercase">Playlists</h3>
          {playlists.map((p) => (
            <button
              key={p.id}
              type="button"
              onClick={() => setSelectedId(p.id)}
              className={`w-full text-left rounded-xl p-3 border transition ${
                p.id === selectedId
                  ? 'bg-indigo-950/50 border-indigo-500'
                  : 'bg-slate-900 border-slate-800 hover:border-slate-700'
              }`}
            >
              <div className="font-medium text-white">{p.title}</div>
              <div className="text-xs text-slate-400 mt-1">
                {p.visibility} · {p.editLicense} · v{p.version}
              </div>
            </button>
          ))}
        </div>

        <div className="lg:col-span-2 space-y-4">
          {playlist ? (
            <>
              <div className="rounded-xl bg-slate-900 border border-slate-800 p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="font-semibold text-white">{playlist.title}</h3>
                    <p className="text-xs text-slate-400">
                      v{playlist.version} · {playlist.invitedUserIds.length} invited
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() =>
                        updateMeta(
                          playlist,
                          playlist.visibility === 'PUBLIC' ? 'PRIVATE' : 'PUBLIC',
                          playlist.editLicense,
                        )
                      }
                      className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-white"
                    >
                      {playlist.visibility}
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        updateMeta(
                          playlist,
                          playlist.visibility,
                          playlist.editLicense === 'EVERYONE' ? 'INVITED' : 'EVERYONE',
                        )
                      }
                      className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-white"
                    >
                      Edit: {playlist.editLicense}
                    </button>
                  </div>
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    placeholder="Invite user ID"
                    value={inviteUserId}
                    onChange={(e) => setInviteUserId(e.target.value)}
                    className="flex-1 rounded-lg bg-slate-800 border border-slate-700 px-3 py-1.5 text-xs text-white"
                  />
                  <button
                    type="button"
                    onClick={handleInvite}
                    className="px-3 py-1.5 rounded-lg bg-slate-700 hover:bg-slate-600 text-xs text-white"
                  >
                    Invite
                  </button>
                </div>
              </div>

              <div className="space-y-2">
                <h4 className="text-xs font-semibold text-slate-400 uppercase">Tracks in playlist</h4>
                {playlist.tracks.map((item, idx) => (
                  <div
                    key={item.track.id}
                    className="flex items-center justify-between gap-2 rounded-xl bg-slate-900 border border-slate-800 p-3"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="font-medium text-white truncate">{item.track.title}</div>
                      <div className="text-xs text-slate-400 truncate">{item.track.artist}</div>
                    </div>
                    <div className="flex gap-1.5">
                      <button
                        type="button"
                        onClick={() => onPlayTrack(item.track)}
                        className="px-2.5 py-1 rounded bg-slate-800 text-xs text-slate-200"
                      >
                        Play
                      </button>
                      <button
                        type="button"
                        disabled={idx === 0}
                        onClick={() => handleMove(item.track.id, 'up')}
                        className="px-2.5 py-1 rounded bg-slate-800 disabled:opacity-30 text-xs text-white"
                      >
                        ↑
                      </button>
                      <button
                        type="button"
                        disabled={idx === playlist.tracks.length - 1}
                        onClick={() => handleMove(item.track.id, 'down')}
                        className="px-2.5 py-1 rounded bg-slate-800 disabled:opacity-30 text-xs text-white"
                      >
                        ↓
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRemoveTrack(item.track.id)}
                        className="px-2.5 py-1 rounded bg-rose-900/70 text-xs text-rose-200"
                      >
                        ✕
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              <div className="space-y-2">
                <h4 className="text-xs font-semibold text-slate-400 uppercase">Add from catalog</h4>
                {tracks.map((t) => (
                  <div
                    key={t.id}
                    className="flex items-center justify-between gap-2 rounded-xl bg-slate-900/60 border border-slate-800 p-3"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="text-sm text-white truncate">{t.title}</div>
                      <div className="text-xs text-slate-400 truncate">{t.artist}</div>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleAddTrack(t.id)}
                      className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-xs font-semibold text-white"
                    >
                      Add
                    </button>
                  </div>
                ))}
              </div>
            </>
          ) : (
            <div className="rounded-xl bg-slate-900 border border-slate-800 p-8 text-center text-sm text-slate-500">
              Select a playlist to edit collaboratively
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
