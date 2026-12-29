import { useCallback, useRef, useState } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { authApi, clearTokens, getTokens } from './api';
import { AuthView } from './components/AuthView';
import { TrackVoteView } from './components/TrackVoteView';
import { PlaylistView } from './components/PlaylistView';
import { DelegationView } from './components/DelegationView';
import { ProfileFriendsView } from './components/ProfileFriendsView';
import type { DevicePlaybackStateResponse, TrackResponse } from './types';

const queryClient = new QueryClient();

type Tab = 'vote' | 'playlists' | 'delegation' | 'profile';

export function App() {
  const [authed, setAuthed] = useState(() => Boolean(getTokens().accessToken));
  const [tab, setTab] = useState<Tab>('vote');
  const [currentTrack, setCurrentTrack] = useState<TrackResponse | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  const playTrack = useCallback((track: TrackResponse) => {
    setCurrentTrack(track);
    setTimeout(() => {
      if (audioRef.current) {
        audioRef.current.src = track.mediaPath;
        audioRef.current.play().catch(() => {});
      }
    }, 0);
  }, []);

  const handleRemoteCommand = useCallback(
    (action: string, state: DevicePlaybackStateResponse) => {
      const audio = audioRef.current;
      if (state.currentTrack && (action === 'SET_TRACK' || action === 'NEXT' || action === 'PREVIOUS')) {
        playTrack(state.currentTrack);
        return;
      }
      if (!audio) return;
      if (action === 'PLAY') {
        if (!currentTrack && state.currentTrack) {
          playTrack(state.currentTrack);
        } else {
          audio.play().catch(() => {});
        }
      } else if (action === 'PAUSE') {
        audio.pause();
      } else if (action === 'SEEK') {
        audio.currentTime = state.positionMs / 1000;
      }
    },
    [currentTrack, playTrack],
  );

  async function handleLogout() {
    const { refreshToken } = getTokens();
    if (refreshToken) {
      await authApi.logout(refreshToken).catch(() => {});
    }
    clearTokens();
    queryClient.clear();
    setAuthed(false);
  }

  if (!authed) {
    return (
      <QueryClientProvider client={queryClient}>
        <AuthView onAuthenticated={() => setAuthed(true)} />
      </QueryClientProvider>
    );
  }

  const tabs: { id: Tab; label: string }[] = [
    { id: 'vote', label: 'Track Vote' },
    { id: 'playlists', label: 'Playlists' },
    { id: 'delegation', label: 'Delegation' },
    { id: 'profile', label: 'Profile & Friends' },
  ];

  return (
    <QueryClientProvider client={queryClient}>
      <div className="min-h-screen flex flex-col bg-slate-950 text-slate-100 pb-24">
        <header className="sticky top-0 z-20 bg-slate-900/95 backdrop-blur border-b border-slate-800">
          <div className="max-w-6xl mx-auto px-4 py-3 flex flex-wrap items-center justify-between gap-3">
            <span className="text-lg font-bold text-white">Music Room</span>
            <nav className="flex flex-wrap gap-2">
              {tabs.map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setTab(t.id)}
                  className={`px-3 py-1.5 rounded-lg text-sm font-medium transition ${
                    tab === t.id
                      ? 'bg-indigo-600 text-white'
                      : 'bg-slate-800 text-slate-300 hover:bg-slate-700'
                  }`}
                >
                  {t.label}
                </button>
              ))}
              <button
                type="button"
                onClick={handleLogout}
                className="px-3 py-1.5 rounded-lg text-sm bg-slate-800 text-rose-300 hover:bg-slate-700"
              >
                Sign out
              </button>
            </nav>
          </div>
        </header>

        <main className="flex-1 max-w-6xl w-full mx-auto px-4 py-6">
          {tab === 'vote' && <TrackVoteView onPlayTrack={playTrack} />}
          {tab === 'playlists' && <PlaylistView onPlayTrack={playTrack} />}
          {tab === 'delegation' && <DelegationView onRemoteCommand={handleRemoteCommand} />}
          {tab === 'profile' && <ProfileFriendsView />}
        </main>

        <footer className="fixed bottom-0 inset-x-0 z-20 bg-slate-900/95 backdrop-blur border-t border-slate-800">
          <div className="max-w-6xl mx-auto px-4 py-3 flex flex-col sm:flex-row items-center justify-between gap-3">
            <div className="min-w-0">
              <div className="text-sm font-medium text-white truncate">
                {currentTrack ? currentTrack.title : 'No track playing'}
              </div>
              <div className="text-xs text-slate-400 truncate">
                {currentTrack ? currentTrack.artist : 'Select a track to play'}
              </div>
            </div>
            <audio ref={audioRef} controls className="w-full sm:w-96 h-9" />
          </div>
        </footer>
      </div>
    </QueryClientProvider>
  );
}

export default App;
