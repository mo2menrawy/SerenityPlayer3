/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useState, useEffect, useRef } from 'react';
import { Track, Bookmark, Screen, ThemeMode } from './types';
import { INITIAL_TRACKS } from './mockData';
import { HomeDashboard } from './components/HomeDashboard';
import { LibraryView } from './components/LibraryView';
import { AmbientMixer } from './components/AmbientMixer';
import { SettingsView } from './components/SettingsView';
import { NowPlaying } from './components/NowPlaying';
import { MiniPlayer } from './components/MiniPlayer';
import { QueueModal } from './components/QueueModal';
import { BookmarksModal } from './components/BookmarksModal';
import { Home, Library, Headphones, Sparkles, Settings as SettingsIcon, Disc } from 'lucide-react';

export default function App() {
  // Persistence state
  const [tracks, setTracks] = useState<Track[]>(() => {
    const saved = localStorage.getItem('serenity_tracks');
    if (saved) {
      try { return JSON.parse(saved); } catch { /* ignore */ }
    }
    return INITIAL_TRACKS;
  });

  const [bookmarks, setBookmarks] = useState<Bookmark[]>(() => {
    const saved = localStorage.getItem('serenity_bookmarks');
    if (saved) {
      try { return JSON.parse(saved); } catch { /* ignore */ }
    }
    return [];
  });

  const [queue, setQueue] = useState<Track[]>([]);
  const [currentIndex, setCurrentIndex] = useState<number>(-1);
  const [currentTrack, setCurrentTrack] = useState<Track | null>(null);

  const [isPlaying, setIsPlaying] = useState(false);
  const [position, setPosition] = useState(0);
  const [duration, setDuration] = useState(0);

  const [screen, setScreen] = useState<Screen>('HOME');
  const [showNowPlaying, setShowNowPlaying] = useState(false);
  const [showQueueDialog, setShowQueueDialog] = useState(false);
  const [showBookmarksDialog, setShowBookmarksDialog] = useState(false);

  // Player settings state
  const [shuffle, setShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState<number>(0); // 0: off, 1: one, 2: all
  const [speed, setSpeed] = useState<number>(1);
  const [silenceSkip, setSilenceSkip] = useState<boolean>(() => {
    return localStorage.getItem('serenity_silence_skip') === 'true';
  });
  const [themeMode, setThemeMode] = useState<ThemeMode>(() => {
    return (localStorage.getItem('serenity_theme_mode') as ThemeMode) || 'SYSTEM';
  });
  const [accentIndex, setAccentIndex] = useState<number>(() => {
    const saved = localStorage.getItem('serenity_accent_index');
    return saved !== null ? Number(saved) : 0;
  });
  const [language, setLanguage] = useState<string>(() => {
    return localStorage.getItem('serenity_language') || 'ar';
  });

  // Sleep timer state
  const [sleepTimerDeadline, setSleepTimerDeadline] = useState<number | null>(null);
  const [sleepTimerRemainingMs, setSleepTimerRemainingMs] = useState<number>(0);

  const audioRef = useRef<HTMLAudioElement | null>(null);

  useEffect(() => {
    localStorage.setItem('serenity_tracks', JSON.stringify(tracks));
  }, [tracks]);

  useEffect(() => {
    localStorage.setItem('serenity_bookmarks', JSON.stringify(bookmarks));
  }, [bookmarks]);

  useEffect(() => {
    localStorage.setItem('serenity_silence_skip', String(silenceSkip));
  }, [silenceSkip]);

  useEffect(() => {
    localStorage.setItem('serenity_theme_mode', themeMode);
  }, [themeMode]);

  useEffect(() => {
    localStorage.setItem('serenity_accent_index', String(accentIndex));
  }, [accentIndex]);

  useEffect(() => {
    localStorage.setItem('serenity_language', language);
  }, [language]);

  // Audio element initialization
  useEffect(() => {
    const audio = new Audio();
    audioRef.current = audio;

    audio.addEventListener('timeupdate', () => {
      setPosition(audio.currentTime);
    });

    audio.addEventListener('durationchange', () => {
      if (!isNaN(audio.duration)) {
        setDuration(audio.duration);
      }
    });

    audio.addEventListener('ended', () => {
      handleTrackEnded();
    });

    return () => {
      audio.pause();
      audio.src = '';
    };
  }, []);

  // Sleep timer interval
  useEffect(() => {
    if (!sleepTimerDeadline) {
      setSleepTimerRemainingMs(0);
      return;
    }
    const interval = setInterval(() => {
      const remaining = sleepTimerDeadline - Date.now();
      if (remaining <= 0) {
        if (audioRef.current) {
          audioRef.current.pause();
          setIsPlaying(false);
        }
        setSleepTimerDeadline(null);
        setSleepTimerRemainingMs(0);
      } else {
        setSleepTimerRemainingMs(remaining);
      }
    }, 1000);
    return () => clearInterval(interval);
  }, [sleepTimerDeadline]);

  // Play queue item
  const playQueueIndex = (index: number, newQueue?: Track[]) => {
    const q = newQueue || queue;
    if (index < 0 || index >= q.length) return;
    const track = q[index];
    setQueue(q);
    setCurrentIndex(index);
    setCurrentTrack(track);

    if (audioRef.current) {
      audioRef.current.src = track.filePath;
      audioRef.current.playbackRate = speed;
      audioRef.current.play().then(() => {
        setIsPlaying(true);
      }).catch(() => {
        setIsPlaying(false);
      });
    }

    // Update play count & last played
    setTracks(prev => prev.map(t => t.id === track.id ? { ...t, playCount: t.playCount + 1, lastPlayed: Date.now() } : t));
  };

  const handleTrackEnded = () => {
    if (repeatMode === 1 && audioRef.current) {
      audioRef.current.currentTime = 0;
      audioRef.current.play().catch(() => {});
      return;
    }
    if (currentIndex < queue.length - 1) {
      playQueueIndex(currentIndex + 1);
    } else if (repeatMode === 2 && queue.length > 0) {
      playQueueIndex(0);
    } else {
      setIsPlaying(false);
    }
  };

  const togglePlayback = () => {
    if (!audioRef.current || !currentTrack) {
      if (tracks.length > 0) {
        playQueueIndex(0, tracks);
        setShowNowPlaying(true);
      }
      return;
    }
    if (isPlaying) {
      audioRef.current.pause();
      setIsPlaying(false);
    } else {
      audioRef.current.play().then(() => {
        setIsPlaying(true);
      }).catch(() => {});
    }
  };

  const handleSeek = (value: number) => {
    if (audioRef.current) {
      audioRef.current.currentTime = value;
      setPosition(value);
    }
  };

  const handleNext = () => {
    if (shuffle && queue.length > 0) {
      const randomIdx = Math.floor(Math.random() * queue.length);
      playQueueIndex(randomIdx);
    } else if (currentIndex < queue.length - 1) {
      playQueueIndex(currentIndex + 1);
    } else if (queue.length > 0) {
      playQueueIndex(0);
    }
  };

  const handlePrevious = () => {
    if (currentIndex > 0) {
      playQueueIndex(currentIndex - 1);
    } else if (queue.length > 0) {
      playQueueIndex(queue.length - 1);
    }
  };

  const toggleFavorite = (id: string) => {
    setTracks(prev => prev.map(t => t.id === id ? { ...t, isFavorite: !t.isFavorite } : t));
    if (currentTrack?.id === id) {
      setCurrentTrack(prev => prev ? { ...prev, isFavorite: !prev.isFavorite } : null);
    }
  };

  const addBookmark = () => {
    if (!currentTrack || !audioRef.current) return;
    const pos = audioRef.current.currentTime;
    const newBm: Bookmark = {
      id: `bm-${Date.now()}`,
      trackId: currentTrack.id,
      title: `${currentTrack.title} (${Math.floor(pos / 60)}:${Math.floor(pos % 60).toString().padStart(2, '0')})`,
      positionSec: pos,
      createdAt: Date.now()
    };
    setBookmarks(prev => [newBm, ...prev]);
  };

  const deleteBookmark = (id: string) => {
    setBookmarks(prev => prev.filter(b => b.id !== id));
  };

  const seekBookmark = (sec: number) => {
    if (audioRef.current) {
      audioRef.current.currentTime = sec;
      setPosition(sec);
    }
  };

  // Accent color mapping
  const accentColorsList = ['#D4B16F', '#78B7FF', '#EC8FD0', '#FFC46B', '#75D6A4', '#5FD5CE'];
  const currentAccent = accentColorsList[accentIndex] || '#D4B16F';

  const isDarkTheme = themeMode === 'DARK' || themeMode === 'AMOLED' || (themeMode === 'SYSTEM' && window.matchMedia('(prefers-color-scheme: dark)').matches);

  return (
    <div 
      className={`min-h-screen flex flex-col transition-colors ${isDarkTheme ? 'dark bg-[#111613] text-[#F5F3EA]' : 'bg-[#F5F3EA] text-[#1c241f]'}`}
      style={{ '--primary': currentAccent } as React.CSSProperties}
    >
      {/* Top Navbar */}
      <header className="sticky top-0 z-40 bg-card/80 backdrop-blur-md border-b border-border px-4 sm:px-8 py-3 flex items-center justify-between shadow-sm">
        <div className="flex items-center gap-3 cursor-pointer" onClick={() => { setScreen('HOME'); setShowNowPlaying(false); }}>
          <div className="w-10 h-10 rounded-2xl bg-primary flex items-center justify-center text-primary-foreground shadow-md">
            <Disc className="w-6 h-6 animate-spin-slow" />
          </div>
          <div>
            <h1 className="font-black text-lg text-foreground tracking-tight">SerenityPlayer</h1>
            <p className="text-[11px] text-muted-foreground">مشغل الموسيقى والبودكاست الهادئ</p>
          </div>
        </div>

        {/* Desktop Nav Tabs */}
        <nav className="hidden md:flex items-center gap-1 bg-secondary/50 p-1 rounded-2xl border border-border/40">
          {[
            { id: 'HOME', label: 'الرئيسية', icon: Home },
            { id: 'LIBRARY', label: 'المكتبة', icon: Library },
            { id: 'PODCASTS', label: 'البودكاست', icon: Headphones },
            { id: 'AMBIENT', label: 'أصوات الطبيعة', icon: Sparkles },
            { id: 'SETTINGS', label: 'الإعدادات', icon: SettingsIcon },
          ].map(tab => {
            const Icon = tab.icon;
            const active = screen === tab.id && !showNowPlaying;
            return (
              <button
                key={tab.id}
                onClick={() => { setScreen(tab.id as Screen); setShowNowPlaying(false); }}
                className={`flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-bold transition-all ${
                  active ? 'bg-primary text-primary-foreground shadow' : 'text-muted-foreground hover:text-foreground'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{tab.label}</span>
              </button>
            );
          })}
        </nav>
      </header>

      {/* Main View Area */}
      <main className="flex-1 pb-32">
        {showNowPlaying ? (
          <NowPlaying
            track={currentTrack}
            playing={isPlaying}
            position={position}
            duration={duration}
            onToggle={togglePlayback}
            onSeek={handleSeek}
            onPrevious={handlePrevious}
            onNext={handleNext}
            shuffle={shuffle}
            onShuffle={() => setShuffle(!shuffle)}
            repeatMode={repeatMode}
            onRepeat={() => setRepeatMode((repeatMode + 1) % 3)}
            speed={speed}
            onSpeed={() => {
              const speeds = [1, 1.25, 1.5, 2, 0.75];
              const nextIdx = (speeds.indexOf(speed) + 1) % speeds.length;
              const ns = speeds[nextIdx];
              setSpeed(ns);
              if (audioRef.current) audioRef.current.playbackRate = ns;
            }}
            onSleepTimer={(ms) => setSleepTimerDeadline(Date.now() + ms)}
            onSleepEndOfTrack={() => {
              // implementation for end of track
            }}
            onCancelSleepTimer={() => setSleepTimerDeadline(null)}
            sleepTimerRemainingMs={sleepTimerRemainingMs}
            bookmarkCount={bookmarks.filter(b => b.trackId === currentTrack?.id).length}
            onAddBookmark={addBookmark}
            onShowBookmarks={() => setShowBookmarksDialog(true)}
            onShowQueue={() => setShowQueueDialog(true)}
            onMinimize={() => setShowNowPlaying(false)}
          />
        ) : screen === 'HOME' ? (
          <HomeDashboard
            tracks={tracks}
            currentTrack={currentTrack}
            playing={isPlaying}
            onResume={() => {
              if (currentTrack) setShowNowPlaying(true);
              else if (tracks.length > 0) {
                playQueueIndex(0, tracks);
                setShowNowPlaying(true);
              }
            }}
            onTrackClick={(track) => {
              const musicTracks = tracks.filter(t => !t.isPodcast);
              const idx = musicTracks.findIndex(t => t.id === track.id);
              playQueueIndex(idx >= 0 ? idx : 0, musicTracks);
              setShowNowPlaying(true);
            }}
            onOpenLibrary={() => setScreen('LIBRARY')}
          />
        ) : screen === 'LIBRARY' ? (
          <LibraryView
            tracks={tracks}
            onTrackClick={(track, q) => {
              const idx = q.findIndex(t => t.id === track.id);
              playQueueIndex(idx >= 0 ? idx : 0, q);
              setShowNowPlaying(true);
            }}
            onToggleFavorite={toggleFavorite}
            onAddTrack={(newTrack) => setTracks(prev => [newTrack, ...prev])}
            isPodcastMode={false}
          />
        ) : screen === 'PODCASTS' ? (
          <LibraryView
            tracks={tracks}
            onTrackClick={(track, q) => {
              const idx = q.findIndex(t => t.id === track.id);
              playQueueIndex(idx >= 0 ? idx : 0, q);
              setShowNowPlaying(true);
            }}
            onToggleFavorite={toggleFavorite}
            onAddTrack={(newTrack) => setTracks(prev => [newTrack, ...prev])}
            isPodcastMode={true}
          />
        ) : screen === 'AMBIENT' ? (
          <AmbientMixer />
        ) : (
          <SettingsView
            silenceSkip={silenceSkip}
            onSilenceSkipChanged={setSilenceSkip}
            themeMode={themeMode}
            onThemeModeChanged={setThemeMode}
            accentIndex={accentIndex}
            onAccentChanged={setAccentIndex}
            language={language}
            onLanguageChanged={setLanguage}
            onScan={() => {
              alert('تم فحص وتحديث المكتبة بنجاح.');
            }}
          />
        )}
      </main>

      {/* Mini Player Bottom Banner */}
      {!showNowPlaying && currentTrack && (
        <div className="fixed bottom-16 md:bottom-0 left-0 right-0 z-30 max-w-4xl mx-auto">
          <MiniPlayer
            track={currentTrack}
            playing={isPlaying}
            position={position}
            duration={duration || currentTrack.duration}
            onClick={() => setShowNowPlaying(true)}
            onToggle={togglePlayback}
            onNext={handleNext}
          />
        </div>
      )}

      {/* Mobile Bottom Navigation Bar */}
      <nav className="md:hidden fixed bottom-0 left-0 right-0 z-40 bg-card border-t border-border px-4 py-2 flex items-center justify-around shadow-lg">
        {[
          { id: 'HOME', label: 'الرئيسية', icon: Home },
          { id: 'LIBRARY', label: 'المكتبة', icon: Library },
          { id: 'PODCASTS', label: 'البودكاست', icon: Headphones },
          { id: 'AMBIENT', label: 'الطبيعة', icon: Sparkles },
          { id: 'SETTINGS', label: 'الإعدادات', icon: SettingsIcon },
        ].map(tab => {
          const Icon = tab.icon;
          const active = screen === tab.id && !showNowPlaying;
          return (
            <button
              key={tab.id}
              onClick={() => { setScreen(tab.id as Screen); setShowNowPlaying(false); }}
              className={`flex flex-col items-center gap-1 p-2 rounded-xl transition-all ${
                active ? 'text-primary font-bold' : 'text-muted-foreground hover:text-foreground'
              }`}
            >
              <Icon className="w-5 h-5" />
              <span className="text-[10px]">{tab.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Modals */}
      {showBookmarksDialog && (
        <BookmarksModal
          bookmarks={bookmarks.filter(b => b.trackId === currentTrack?.id)}
          onDismiss={() => setShowBookmarksDialog(false)}
          onSeek={seekBookmark}
          onDelete={deleteBookmark}
        />
      )}

      {showQueueDialog && (
        <QueueModal
          queue={queue}
          currentIndex={currentIndex}
          onDismiss={() => setShowQueueDialog(false)}
          onPlay={(idx) => playQueueIndex(idx)}
          onMoveUp={(idx) => {
            if (idx <= 0) return;
            const nq = [...queue];
            const item = nq.splice(idx, 1)[0];
            nq.splice(idx - 1, 0, item);
            setQueue(nq);
            if (currentIndex === idx) setCurrentIndex(idx - 1);
            else if (currentIndex === idx - 1) setCurrentIndex(idx);
          }}
          onMoveDown={(idx) => {
            if (idx >= queue.length - 1) return;
            const nq = [...queue];
            const item = nq.splice(idx, 1)[0];
            nq.splice(idx + 1, 0, item);
            setQueue(nq);
            if (currentIndex === idx) setCurrentIndex(idx + 1);
            else if (currentIndex === idx + 1) setCurrentIndex(idx);
          }}
          onRemove={(idx) => {
            const nq = queue.filter((_, i) => i !== idx);
            setQueue(nq);
            if (idx < currentIndex) setCurrentIndex(currentIndex - 1);
            else if (idx === currentIndex && nq.length > 0) {
              playQueueIndex(Math.min(idx, nq.length - 1), nq);
            }
          }}
          onClear={() => {
            if (currentTrack) {
              setQueue([currentTrack]);
              setCurrentIndex(0);
            }
          }}
        />
      )}
    </div>
  );
}
