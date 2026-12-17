import React from 'react';
import { Track } from '../types';
import { Play, Pause, SkipForward, Disc } from 'lucide-react';

interface MiniPlayerProps {
  track: Track;
  playing: boolean;
  position: number;
  duration: number;
  onClick: () => void;
  onToggle: () => void;
  onNext?: () => void;
}

export const MiniPlayer: React.FC<MiniPlayerProps> = ({
  track,
  playing,
  position,
  duration,
  onClick,
  onToggle,
  onNext
}) => {
  const progressPercent = duration > 0 ? (position / duration) * 100 : 0;

  return (
    <div 
      onClick={onClick}
      className="mx-3 mb-2 rounded-2xl bg-surface-card border border-primary/20 shadow-lg cursor-pointer backdrop-blur-md overflow-hidden transition-all hover:border-primary/40 group"
    >
      {/* Progress bar top line */}
      <div className="w-full bg-black/10 h-1">
        <div 
          className="bg-primary h-full transition-all duration-300"
          style={{ width: `${progressPercent}%` }}
        />
      </div>

      <div className="p-3 flex items-center justify-between gap-3">
        <div className="flex items-center gap-3 overflow-hidden">
          {track.artworkUri ? (
            <img 
              src={track.artworkUri} 
              alt={track.title} 
              className="w-12 h-12 rounded-xl object-cover shadow-md group-hover:scale-105 transition-transform" 
            />
          ) : (
            <div className="w-12 h-12 rounded-xl bg-primary/20 flex items-center justify-center text-primary">
              <Disc className="w-6 h-6 animate-spin-slow" />
            </div>
          )}
          <div className="truncate">
            <h4 className="text-sm font-semibold truncate text-foreground">{track.title}</h4>
            <p className="text-xs text-muted-foreground truncate">{track.artist || 'فنان غير معروف'}</p>
          </div>
        </div>

        <div className="flex items-center gap-2" onClick={(e) => e.stopPropagation()}>
          <button
            onClick={onToggle}
            className="w-10 h-10 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-md hover:opacity-90 transition-opacity"
            aria-label={playing ? 'إيقاف مؤقت' : 'تشغيل'}
          >
            {playing ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 fill-current ml-0.5" />}
          </button>
          {onNext && (
            <button
              onClick={onNext}
              className="w-9 h-9 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center hover:opacity-90 transition-opacity hidden sm:flex"
              aria-label="التالي"
            >
              <SkipForward className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
