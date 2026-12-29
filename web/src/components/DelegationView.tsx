import { useEffect, useState } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { delegationApi, devicesApi, friendsApi, profileApi, tracksApi } from '../api';
import { subscribeChannel } from '../ws';
import type { DevicePlaybackStateResponse, TrackResponse } from '../types';

interface DelegationViewProps {
  onRemoteCommand: (action: string, state: DevicePlaybackStateResponse) => void;
}

export function DelegationView({ onRemoteCommand }: DelegationViewProps) {
  const qc = useQueryClient();
  const [selectedMyDeviceId, setSelectedMyDeviceId] = useState<string | null>(null);
  const [listeningDeviceId, setListeningDeviceId] = useState<string | null>(null);
  const [selectedRemoteDeviceId, setSelectedRemoteDeviceId] = useState<string | null>(null);
  const [deviceName, setDeviceName] = useState('Web Browser');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const { data: me } = useQuery({ queryKey: ['profile'], queryFn: () => profileApi.get() });
  const { data: myDevices = [] } = useQuery({ queryKey: ['devices'], queryFn: () => devicesApi.list() });
  const { data: friendships = [] } = useQuery({ queryKey: ['friends'], queryFn: () => friendsApi.list() });
  const { data: delegatedToMe = [] } = useQuery({
    queryKey: ['delegated-devices'],
    queryFn: () => delegationApi.delegatedToMe(),
  });
  const { data: tracks = [] } = useQuery({ queryKey: ['tracks'], queryFn: () => tracksApi.list() });

  const activeMyDeviceId = selectedMyDeviceId || myDevices[0]?.id || null;

  const { data: delegations = [] } = useQuery({
    queryKey: ['device-delegations', activeMyDeviceId],
    queryFn: () => delegationApi.deviceDelegations(activeMyDeviceId!),
    enabled: Boolean(activeMyDeviceId),
  });

  const { data: remoteState } = useQuery({
    queryKey: ['remote-playback', selectedRemoteDeviceId],
    queryFn: () => delegationApi.getState(selectedRemoteDeviceId!),
    enabled: Boolean(selectedRemoteDeviceId),
  });

  useEffect(() => {
    if (!listeningDeviceId) return;
    return subscribeChannel('subscribe.device', { deviceId: listeningDeviceId }, (msg) => {
      if (msg.type === 'device.command' || msg.type === 'device.state') {
        const payload = msg.payload as { action?: string; state?: DevicePlaybackStateResponse } | undefined;
        if (payload?.state) {
          onRemoteCommand(payload.action || 'STATE', payload.state);
        }
      }
    });
  }, [listeningDeviceId, onRemoteCommand]);

  useEffect(() => {
    if (!selectedRemoteDeviceId) return;
    return subscribeChannel('subscribe.device', { deviceId: selectedRemoteDeviceId }, (msg) => {
      if (msg.type === 'device.command' || msg.type === 'device.state') {
        qc.invalidateQueries({ queryKey: ['remote-playback', selectedRemoteDeviceId] });
      }
    });
  }, [selectedRemoteDeviceId, qc]);

  const friends = friendships.map((f) =>
    f.requester.id === me?.id ? f.addressee : f.requester,
  );

  async function handleRegisterDevice(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    try {
      const dev = await devicesApi.register(deviceName.trim() || 'Web Browser');
      setSelectedMyDeviceId(dev.id);
      setMessage('Browser device registered');
      await qc.invalidateQueries({ queryKey: ['devices'] });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Register failed');
    }
  }

  async function toggleGrant(friendId: string, granted: boolean) {
    if (!activeMyDeviceId) return;
    setError('');
    try {
      if (granted) {
        await delegationApi.revoke(activeMyDeviceId, friendId);
      } else {
        await delegationApi.grant(activeMyDeviceId, friendId);
      }
      await qc.invalidateQueries({ queryKey: ['device-delegations', activeMyDeviceId] });
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delegation update failed');
    }
  }

  async function sendCmd(
    action: 'PLAY' | 'PAUSE' | 'SEEK' | 'NEXT' | 'PREVIOUS' | 'SET_TRACK',
    track?: TrackResponse,
    positionMs?: number,
  ) {
    if (!selectedRemoteDeviceId) return;
    setError('');
    try {
      const updated = await delegationApi.sendCommand(
        selectedRemoteDeviceId,
        action,
        track?.id,
        positionMs,
      );
      qc.setQueryData(['remote-playback', selectedRemoteDeviceId], updated);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Command failed');
    }
  }

  return (
    <div className="space-y-6">
      <h2 className="text-xl font-bold text-white">Devices & Music Control Delegation</h2>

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
        <div className="rounded-xl bg-slate-900 border border-slate-800 p-4 space-y-4">
          <h3 className="font-semibold text-white">My Devices (Grant / Revoke Friends)</h3>

          <form onSubmit={handleRegisterDevice} className="flex gap-2">
            <input
              type="text"
              value={deviceName}
              onChange={(e) => setDeviceName(e.target.value)}
              className="flex-1 rounded-lg bg-slate-800 border border-slate-700 px-3 py-1.5 text-sm text-white"
              placeholder="Device name"
            />
            <button
              type="submit"
              className="px-3 py-1.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 text-xs font-semibold text-white"
            >
              Register Browser
            </button>
          </form>

          <div className="space-y-2">
            {myDevices.map((dev) => (
              <div
                key={dev.id}
                className={`flex items-center justify-between gap-2 rounded-lg p-3 border ${
                  dev.id === activeMyDeviceId
                    ? 'bg-indigo-950/40 border-indigo-500'
                    : 'bg-slate-800/60 border-slate-700'
                }`}
              >
                <div>
                  <div className="text-sm font-medium text-white">{dev.name}</div>
                  <div className="text-xs text-slate-400">{dev.platform}</div>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setSelectedMyDeviceId(dev.id)}
                    className="px-2.5 py-1 rounded bg-slate-700 text-xs text-white"
                  >
                    Manage
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setListeningDeviceId(listeningDeviceId === dev.id ? null : dev.id)
                    }
                    className={`px-2.5 py-1 rounded text-xs font-semibold ${
                      listeningDeviceId === dev.id
                        ? 'bg-emerald-600 text-white'
                        : 'bg-slate-700 text-slate-200'
                    }`}
                  >
                    {listeningDeviceId === dev.id ? 'Listening' : 'Listen'}
                  </button>
                </div>
              </div>
            ))}
          </div>

          {activeMyDeviceId && (
            <div className="space-y-2 pt-2 border-t border-slate-800">
              <div className="text-xs font-semibold text-slate-400 uppercase">Friends Access</div>
              {friends.length === 0 ? (
                <p className="text-xs text-slate-500">Add friends first to delegate control.</p>
              ) : (
                friends.map((friend) => {
                  const granted = delegations.some((d) => d.delegateUserId === friend.id);
                  return (
                    <div
                      key={friend.id}
                      className="flex items-center justify-between rounded-lg bg-slate-800/50 px-3 py-2"
                    >
                      <span className="text-sm text-white">{friend.displayName}</span>
                      <button
                        type="button"
                        onClick={() => toggleGrant(friend.id, granted)}
                        className={`px-3 py-1 rounded text-xs font-semibold ${
                          granted
                            ? 'bg-rose-800 hover:bg-rose-700 text-white'
                            : 'bg-indigo-600 hover:bg-indigo-500 text-white'
                        }`}
                      >
                        {granted ? 'Revoke' : 'Grant'}
                      </button>
                    </div>
                  );
                })
              )}
            </div>
          )}
        </div>

        <div className="rounded-xl bg-slate-900 border border-slate-800 p-4 space-y-4">
          <h3 className="font-semibold text-white">Delegated to Me (Remote Control)</h3>

          {delegatedToMe.length === 0 ? (
            <p className="text-sm text-slate-500">No friends have delegated a device to you.</p>
          ) : (
            <div className="space-y-2">
              {delegatedToMe.map((d) => (
                <button
                  key={d.deviceId}
                  type="button"
                  onClick={() => setSelectedRemoteDeviceId(d.deviceId)}
                  className={`w-full text-left rounded-lg p-3 border ${
                    d.deviceId === selectedRemoteDeviceId
                      ? 'bg-indigo-950/40 border-indigo-500'
                      : 'bg-slate-800/60 border-slate-700'
                  }`}
                >
                  <div className="text-sm font-medium text-white">
                    {d.deviceName} ({d.ownerDisplayName})
                  </div>
                  <div className="text-xs text-slate-400">{d.platform}</div>
                </button>
              ))}
            </div>
          )}

          {remoteState && (
            <div className="rounded-xl bg-slate-800/70 border border-slate-700 p-4 space-y-3">
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-sm font-semibold text-white">
                    {remoteState.currentTrack?.title || 'No track selected'}
                  </div>
                  <div className="text-xs text-slate-400">
                    {remoteState.isPlaying ? 'Playing' : 'Paused'} ·{' '}
                    {Math.floor(remoteState.positionMs / 1000)}s
                  </div>
                </div>
                <div className="flex gap-1.5">
                  <button
                    type="button"
                    onClick={() => sendCmd('PREVIOUS')}
                    className="px-2.5 py-1.5 rounded bg-slate-700 text-xs text-white"
                  >
                    Prev
                  </button>
                  <button
                    type="button"
                    onClick={() => sendCmd(remoteState.isPlaying ? 'PAUSE' : 'PLAY')}
                    className="px-3 py-1.5 rounded bg-indigo-600 text-xs font-semibold text-white"
                  >
                    {remoteState.isPlaying ? 'Pause' : 'Play'}
                  </button>
                  <button
                    type="button"
                    onClick={() => sendCmd('NEXT')}
                    className="px-2.5 py-1.5 rounded bg-slate-700 text-xs text-white"
                  >
                    Next
                  </button>
                </div>
              </div>

              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {tracks.map((t) => (
                  <div
                    key={t.id}
                    className="flex items-center justify-between rounded bg-slate-900/80 px-2.5 py-1.5"
                  >
                    <span className="text-xs text-slate-200 truncate">{t.title}</span>
                    <button
                      type="button"
                      onClick={() => sendCmd('SET_TRACK', t)}
                      className="px-2 py-0.5 rounded bg-indigo-600 text-xs text-white"
                    >
                      Play
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
