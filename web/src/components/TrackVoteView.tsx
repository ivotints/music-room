import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { eventsApi, tracksApi } from '../api';
import { subscribeChannel } from '../ws';
import type { EventResponse, TrackResponse } from '../types';

interface TrackVoteViewProps {
  onPlayTrack: (track: TrackResponse) => void;
}

export function TrackVoteView({ onPlayTrack }: TrackVoteViewProps) {
  const qc = useQueryClient();
  const [selectedEventId, setSelectedEventId] = useState<string | null>(null);
  const [title, setTitle] = useState('');
  const [visibility, setVisibility] = useState<'PUBLIC' | 'PRIVATE'>('PUBLIC');
  const [voteLicense, setVoteLicense] = useState<'EVERYONE' | 'INVITED' | 'GEO'>('EVERYONE');
  const [inviteUserId, setInviteUserId] = useState('');
  const [coords, setCoords] = useState<{ latitude: number; longitude: number } | null>(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const { data: tracks = [] } = useQuery({
    queryKey: ['tracks'],
    queryFn: () => tracksApi.list(),
  });

  const { data: events = [] } = useQuery({
    queryKey: ['events'],
    queryFn: () => eventsApi.list(),
  });

  const selectedEvent: EventResponse | undefined = events.find((e) => e.id === selectedEventId);

  const { data: queue } = useQuery({
    queryKey: ['event-queue', selectedEventId],
    queryFn: () => eventsApi.queue(selectedEventId!),
    enabled: Boolean(selectedEventId),
  });

  useEffect(() => {
    if (!selectedEventId) return;
    return subscribeChannel('subscribe.event', { eventId: selectedEventId }, (msg) => {
      if (msg.type === 'event.queue.updated') {
        qc.invalidateQueries({ queryKey: ['event-queue', selectedEventId] });
      }
    });
  }, [selectedEventId, qc]);

  function detectLocation(): Promise<{ latitude: number; longitude: number }> {
    return new Promise((resolve, reject) => {
      if (!navigator.geolocation) {
        reject(new Error('Geolocation is not supported by this browser'));
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const loc = { latitude: pos.coords.latitude, longitude: pos.coords.longitude };
          setCoords(loc);
          resolve(loc);
        },
        (err) => reject(new Error(err.message)),
      );
    });
  }

  async function handleCreateEvent(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    setMessage('');
    if (!title.trim() || tracks.length === 0) return;
    try {
      let geoFields: { latitude?: number; longitude?: number; radiusMeters?: number } = {};
      if (voteLicense === 'GEO') {
        const loc = coords || (await detectLocation());
        geoFields = { latitude: loc.latitude, longitude: loc.longitude, radiusMeters: 500 };
      }
      const created = await eventsApi.create({
        title: title.trim(),
        visibility,
        voteLicense,
        trackIds: tracks.map((t) => t.id),
        ...geoFields,
      });
      setTitle('');
      setSelectedEventId(created.id);
      setMessage('Event created');
      await qc.invalidateQueries({ queryKey: ['events'] });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create event');
    }
  }

  async function handleVote(trackId: string, votedByMe: boolean) {
    if (!selectedEventId) return;
    setError('');
    try {
      if (votedByMe) {
        await eventsApi.unvote(selectedEventId, trackId);
      } else {
        let voteCoords = coords || undefined;
        if (selectedEvent?.voteLicense === 'GEO' && !voteCoords) {
          voteCoords = await detectLocation();
        }
        await eventsApi.vote(selectedEventId, trackId, voteCoords);
      }
      await qc.invalidateQueries({ queryKey: ['event-queue', selectedEventId] });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Vote failed');
    }
  }

  async function handleInvite() {
    if (!selectedEventId || !inviteUserId.trim()) return;
    setError('');
    try {
      await eventsApi.invite(selectedEventId, inviteUserId.trim());
      setInviteUserId('');
      setMessage('User invited to event');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Invite failed');
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-xl font-bold text-white">Music Track Vote</h2>
        <button
          type="button"
          onClick={() => detectLocation().catch((e) => setError(e.message))}
          className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-slate-200 border border-slate-700"
        >
          {coords
            ? `Geo: ${coords.latitude.toFixed(3)}, ${coords.longitude.toFixed(3)}`
            : 'Update Browser Geolocation'}
        </button>
      </div>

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
        onSubmit={handleCreateEvent}
        className="rounded-xl bg-slate-900 border border-slate-800 p-4 grid grid-cols-1 md:grid-cols-4 gap-3"
      >
        <input
          type="text"
          placeholder="New event title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          className="md:col-span-2 rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
        />
        <select
          value={visibility}
          onChange={(e) => setVisibility(e.target.value as 'PUBLIC' | 'PRIVATE')}
          className="rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
        >
          <option value="PUBLIC">PUBLIC</option>
          <option value="PRIVATE">PRIVATE</option>
        </select>
        <div className="flex gap-2">
          <select
            value={voteLicense}
            onChange={(e) => setVoteLicense(e.target.value as 'EVERYONE' | 'INVITED' | 'GEO')}
            className="flex-1 rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white"
          >
            <option value="EVERYONE">EVERYONE</option>
            <option value="INVITED">INVITED</option>
            <option value="GEO">GEO</option>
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
          <h3 className="text-sm font-semibold text-slate-400 uppercase">Events</h3>
          {events.length === 0 ? (
            <p className="text-sm text-slate-500">No events yet</p>
          ) : (
            events.map((ev) => (
              <button
                key={ev.id}
                type="button"
                onClick={() => setSelectedEventId(ev.id)}
                className={`w-full text-left rounded-xl p-3 border transition ${
                  ev.id === selectedEventId
                    ? 'bg-indigo-950/50 border-indigo-500'
                    : 'bg-slate-900 border-slate-800 hover:border-slate-700'
                }`}
              >
                <div className="font-medium text-white">{ev.title}</div>
                <div className="text-xs text-slate-400 mt-1">
                  {ev.visibility} · {ev.voteLicense}
                </div>
              </button>
            ))
          )}
        </div>

        <div className="lg:col-span-2 space-y-4">
          {selectedEvent ? (
            <>
              <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-slate-900 border border-slate-800 p-4">
                <div>
                  <h3 className="font-semibold text-white">{selectedEvent.title}</h3>
                  <p className="text-xs text-slate-400">
                    {selectedEvent.visibility} · License: {selectedEvent.voteLicense}
                  </p>
                </div>
                <div className="flex gap-2">
                  <input
                    type="text"
                    placeholder="Invite user ID"
                    value={inviteUserId}
                    onChange={(e) => setInviteUserId(e.target.value)}
                    className="rounded-lg bg-slate-800 border border-slate-700 px-3 py-1.5 text-xs text-white"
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
                {(queue?.items || []).map((item) => (
                  <div
                    key={item.track.id}
                    className="flex items-center justify-between gap-3 rounded-xl bg-slate-900 border border-slate-800 p-3"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="font-medium text-white truncate">{item.track.title}</div>
                      <div className="text-xs text-slate-400 truncate">
                        {item.track.artist} · {item.voteCount} votes
                      </div>
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => onPlayTrack(item.track)}
                        className="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs text-slate-200"
                      >
                        Play
                      </button>
                      <button
                        type="button"
                        onClick={() => handleVote(item.track.id, item.votedByMe)}
                        className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
                          item.votedByMe
                            ? 'bg-emerald-600 text-white'
                            : 'bg-indigo-600 hover:bg-indigo-500 text-white'
                        }`}
                      >
                        {item.votedByMe ? 'Voted' : 'Vote'}
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </>
          ) : (
            <div className="rounded-xl bg-slate-900 border border-slate-800 p-8 text-center text-sm text-slate-500">
              Select an event to view and vote on the live queue
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
