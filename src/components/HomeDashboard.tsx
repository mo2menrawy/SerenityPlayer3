import React from 'react';
import { Track } from '../types';
import { Play, Pause, Disc, Sparkles, Flame, Clock, Music } from 'lucide-react';

interface HomeDashboardProps {
  tracks: Track[];
  currentTrack: Track | null;
  playing: boolean;
  onResume: () => void;
  onTrackClick: (track: Track) => void;
  onOpenLibrary: () => void;
}

export const HomeDashboard: React.FC<HomeDashboardProps> = ({
  tracks,
  currentTrack,
  playing,
  onResume,
  onTrackClick,
  onOpenLibrary
}) => {
  const music = tracks.filter(t => !t.isPodcast);
  const recentlyPlayed = music.filter(t => t.lastPlayed > 0).sort((a, b) => b.lastPlayed - a.lastPlayed).slice(0, 8);
  const recentlyAdded = [...music].sort((a, b) => b.dateAdded - a.dateAdded).slice(0, 8);
  const mostPlayed = music.filter(t => t.playCount > 0).sort((a, b) => b.playCount - a.playCount).slice(0, 8);

  return (
    <div className="max-w-6xl mx-auto p-4 sm:p-6 space-y-8">
      {/* Greeting banner */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 bg-gradient-to-r from-primary/15 via-card to-secondary/30 p-6 sm:p-8 rounded-3xl border border-primary/20 shadow-sm">
        <div className="space-y-1">
          <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-primary/20 text-primary text-xs font-semibold">
            <Sparkles className="w-3.5 h-3.5" />
            <span>مرحباً بك في SerenityPlayer</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-black text-foreground">هدوء، استرخاء وتركيز عميق</h1>
          <p className="text-muted-foreground text-sm">استمتع بمكتبتك الصوتية والبودكاست مع ميزات التشغيل المتقدمة.</p>
        </div>
        <button
          onClick={onOpenLibrary}
          className="px-6 py-3 rounded-2xl bg-primary text-primary-foreground font-bold shadow-md hover:opacity-90 transition-opacity flex items-center justify-center gap-2 self-start md:self-auto"
        >
          <Music className="w-4 h-4" />
          <span>تصفح المكتبة</span>
        </button>
      </div>

      {/* Continue listening banner */}
      {currentTrack && (
        <div 
          onClick={onResume}
          className="bg-card border border-primary/30 rounded-3xl p-5 shadow-md cursor-pointer hover:border-primary transition-all group flex items-center gap-4"
        >
          {currentTrack.artworkUri ? (
            <img src={currentTrack.artworkUri} alt="" className="w-16 h-16 rounded-2xl object-cover shadow group-hover:scale-105 transition-transform" />
          ) : (
            <div className="w-16 h-16 rounded-2xl bg-primary/20 flex items-center justify-center text-primary">
              <Disc className="w-8 h-8 animate-spin-slow" />
            </div>
          )}
          <div className="flex-1 truncate">
            <span className="text-xs font-semibold text-primary uppercase tracking-wider">متابعة الاستماع</span>
            <h3 className="text-base sm:text-lg font-bold text-foreground truncate mt-0.5">{currentTrack.title}</h3>
            <p className="text-xs text-muted-foreground truncate">{currentTrack.artist}</p>
          </div>
          <div className="w-12 h-12 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-md group-hover:scale-105 transition-transform shrink-0">
            {playing ? <Pause className="w-6 h-6" /> : <Play className="w-6 h-6 fill-current ml-0.5" />}
          </div>
        </div>
      )}

      {/* Recently Played */}
      {recentlyPlayed.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center gap-2">
            <Clock className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">التشغيل الأخير</h2>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-4 gap-4">
            {recentlyPlayed.map(track => (
              <TrackCard key={track.id} track={track} onClick={() => onTrackClick(track)} />
            ))}
          </div>
        </section>
      )}

      {/* Recently Added */}
      {recentlyAdded.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">أضيفت حديثاً</h2>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-4 gap-4">
            {recentlyAdded.map(track => (
              <TrackCard key={track.id} track={track} onClick={() => onTrackClick(track)} />
            ))}
          </div>
        </section>
      )}

      {/* Most Played */}
      {mostPlayed.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center gap-2">
            <Flame className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">الأكثر تشغيلاً</h2>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-4 gap-4">
            {mostPlayed.map(track => (
              <TrackCard key={track.id} track={track} onClick={() => onTrackClick(track)} />
            ))}
          </div>
        </section>
      )}
    </div>
  );
};

interface TrackCardProps {
  track: Track;
  onClick: () => void;
}

const TrackCard: React.FC<TrackCardProps> = ({ track, onClick }) => {
  return (
    <div 
      onClick={onClick}
      className="bg-card border border-border/60 hover:border-primary/50 p-3 rounded-3xl shadow-sm hover:shadow-md cursor-pointer transition-all group flex flex-col justify-between"
    >
      <div>
        {track.artworkUri ? (
          <div className="relative aspect-square rounded-2xl overflow-hidden mb-3 shadow">
            <img src={track.artworkUri} alt="" className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300" />
            <div className="absolute inset-0 bg-black/20 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
              <div className="w-10 h-10 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-lg">
                <Play className="w-5 h-5 fill-current ml-0.5" />
              </div>
            </div>
          </div>
        ) : (
          <div className="aspect-square rounded-2xl bg-secondary flex items-center justify-center text-primary mb-3">
            <Disc className="w-10 h-10 animate-spin-slow" />
          </div>
        )}
        <h4 className="font-bold text-sm text-foreground truncate">{track.title}</h4>
      </div>
      <p className="text-xs text-muted-foreground truncate mt-1">{track.artist || 'فنان غير معروف'}</p>
    </div>
  );
};
