import React, { useState } from 'react';
import { Track, Bookmark } from '../types';
import { Play, Pause, SkipForward, SkipPrevious, Shuffle, Repeat, Bookmark as BookmarkIcon, ListMusic, Volume2, Sparkles, Disc, ChevronDown, Clock, FileText } from 'lucide-react';

interface NowPlayingProps {
  track: Track | null;
  playing: boolean;
  position: number;
  duration: number;
  onToggle: () => void;
  onSeek: (value: number) => void;
  onPrevious: () => void;
  onNext: () => void;
  shuffle: boolean;
  onShuffle: () => void;
  repeatMode: number;
  onRepeat: () => void;
  speed: number;
  onSpeed: () => void;
  onSleepTimer: (durationMs: number) => void;
  onSleepEndOfTrack: () => void;
  onCancelSleepTimer: () => void;
  sleepTimerRemainingMs: number;
  bookmarkCount: number;
  onAddBookmark: () => void;
  onShowBookmarks: () => void;
  onShowQueue: () => void;
  onMinimize: () => void;
}

export const NowPlaying: React.FC<NowPlayingProps> = ({
  track,
  playing,
  position,
  duration,
  onToggle,
  onSeek,
  onPrevious,
  onNext,
  shuffle,
  onShuffle,
  repeatMode,
  onRepeat,
  speed,
  onSpeed,
  onSleepTimer,
  onSleepEndOfTrack,
  onCancelSleepTimer,
  sleepTimerRemainingMs,
  bookmarkCount,
  onAddBookmark,
  onShowBookmarks,
  onShowQueue,
  onMinimize
}) => {
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [showLyrics, setShowLyrics] = useState(false);

  const formatTime = (secs: number) => {
    if (isNaN(secs) || secs < 0) return '0:00';
    const mins = Math.floor(secs / 60);
    const remaining = Math.floor(secs % 60);
    return `${mins}:${remaining < 10 ? '0' : ''}${remaining}`;
  };

  if (!track) {
    return (
      <div className="max-w-2xl mx-auto p-8 text-center space-y-4">
        <Disc className="w-16 h-16 mx-auto text-primary animate-spin-slow opacity-50" />
        <h2 className="text-xl font-bold text-foreground">لا يوجد مقطع قيد التشغيل حالياً</h2>
        <p className="text-muted-foreground text-sm">اختر مقطعاً من المكتبة للبدء في الاستماع والاسترخاء.</p>
        <button
          onClick={onMinimize}
          className="px-6 py-2.5 rounded-2xl bg-primary text-primary-foreground font-bold"
        >
          العودة للرئيسية
        </button>
      </div>
    );
  }

  const safeDuration = duration > 0 ? duration : track.duration || 180;
  const progressPercent = (position / safeDuration) * 100;

  return (
    <div className="max-w-xl mx-auto p-4 sm:p-6 space-y-6 flex flex-col justify-between min-h-[80vh]">
      {/* Header with Minimize */}
      <div className="flex items-center justify-between">
        <button
          onClick={onMinimize}
          className="w-10 h-10 rounded-full bg-secondary/80 flex items-center justify-center text-foreground hover:bg-secondary"
          title="تصغير"
        >
          <ChevronDown className="w-6 h-6" />
        </button>
        <div className="text-center">
          <span className="text-xs font-bold text-primary uppercase tracking-wider">
            {track.isPodcast ? 'بودكاست حلقة' : 'مشغل الاسترخاء'}
          </span>
          <h3 className="text-xs text-muted-foreground truncate max-w-[200px]">{track.album}</h3>
        </div>
        <div className="flex items-center gap-1">
          <button
            onClick={onShowBookmarks}
            className="relative w-10 h-10 rounded-full bg-secondary/80 flex items-center justify-center text-foreground hover:bg-secondary"
            title="العلامات المرجعية"
          >
            <BookmarkIcon className="w-5 h-5 text-primary" />
            {bookmarkCount > 0 && (
              <span className="absolute -top-1 -right-1 w-5 h-5 rounded-full bg-primary text-primary-foreground text-[10px] font-bold flex items-center justify-center">
                {bookmarkCount}
              </span>
            )}
          </button>
          <button
            onClick={onShowQueue}
            className="w-10 h-10 rounded-full bg-secondary/80 flex items-center justify-center text-foreground hover:bg-secondary"
            title="قائمة الانتظار"
          >
            <ListMusic className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Main Artwork or Lyrics */}
      <div className="relative aspect-square max-w-[320px] mx-auto w-full rounded-3xl overflow-hidden shadow-2xl border-4 border-primary/20 bg-card group">
        {showLyrics ? (
          <div className="absolute inset-0 bg-card p-6 overflow-y-auto flex flex-col justify-center text-center">
            <h4 className="font-bold text-primary mb-3">كلمات / ملاحظات الحقة</h4>
            <p className="text-sm text-foreground/90 whitespace-pre-line leading-relaxed">
              {track.lyrics || track.description || 'لا توجد كلمات أو ملاحظات إضافية متاحة.'}
            </p>
          </div>
        ) : track.artworkUri ? (
          <img src={track.artworkUri} alt="" className="w-full h-full object-cover shadow-lg group-hover:scale-105 transition-transform duration-500" />
        ) : (
          <div className="w-full h-full bg-gradient-to-br from-primary/20 to-secondary flex items-center justify-center text-primary">
            <Disc className="w-24 h-24 animate-spin-slow" />
          </div>
        )}

        {/* Audio Visualizer Waves Simulation */}
        {playing && !showLyrics && (
          <div className="absolute bottom-3 left-3 right-3 flex items-center justify-center gap-1 bg-black/40 backdrop-blur-md py-2 px-4 rounded-2xl">
            {[40, 70, 30, 90, 60, 80, 50, 100, 45, 65].map((h, i) => (
              <div 
                key={i} 
                className="w-1 bg-primary rounded-full animate-pulse" 
                style={{ height: `${Math.max(12, (h * Math.random() * 0.8))}px` }} 
              />
            ))}
          </div>
        )}
      </div>

      {/* Track Title & Artist */}
      <div className="text-center space-y-1">
        <h2 className="text-xl sm:text-2xl font-black text-foreground truncate px-4">{track.title}</h2>
        <p className="text-muted-foreground text-sm font-medium">{track.artist || 'فنان غير معروف'}</p>
      </div>

      {/* Progress Slider */}
      <div className="space-y-2">
        <input
          type="range"
          min="0"
          max={safeDuration}
          value={position}
          onChange={(e) => onSeek(Number(e.target.value))}
          className="w-full accent-primary h-2 bg-secondary rounded-lg cursor-pointer"
        />
        <div className="flex justify-between text-xs font-mono text-muted-foreground">
          <span>{formatTime(position)}</span>
          <span>{formatTime(safeDuration)}</span>
        </div>
      </div>

      {/* Main Controls */}
      <div className="flex items-center justify-center gap-6">
        <button
          onClick={onShuffle}
          className={`p-3 rounded-full transition-colors ${shuffle ? 'text-primary bg-primary/10' : 'text-muted-foreground hover:text-foreground'}`}
          title="تشغيل عشوائي"
        >
          <Shuffle className="w-5 h-5" />
        </button>

        <button
          onClick={onPrevious}
          className="w-12 h-12 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center shadow hover:opacity-90 transition-opacity"
          title="السابق"
        >
          <SkipBack className="w-6 h-6" />
        </button>

        <button
          onClick={onToggle}
          className="w-18 h-18 rounded-full bg-primary text-primary-foreground flex items-center justify-center shadow-xl hover:scale-105 transition-transform"
          title={playing ? 'إيقاف مؤقت' : 'تشغيل'}
        >
          {playing ? <Pause className="w-8 h-8" /> : <Play className="w-8 h-8 fill-current ml-1" />}
        </button>

        <button
          onClick={onNext}
          className="w-12 h-12 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center shadow hover:opacity-90 transition-opacity"
          title="التالي"
        >
          <SkipForward className="w-6 h-6" />
        </button>

        <button
          onClick={onRepeat}
          className={`p-3 rounded-full transition-colors ${repeatMode > 0 ? 'text-primary bg-primary/10' : 'text-muted-foreground hover:text-foreground'}`}
          title="تكرار"
        >
          <Repeat className="w-5 h-5" />
        </button>
      </div>

      {/* Secondary Controls Bar (Speed, Sleep timer, Lyrics, Bookmark) */}
      <div className="flex items-center justify-between bg-card border border-border p-3 rounded-2xl shadow-sm">
        <button
          onClick={onSpeed}
          className="px-3 py-1.5 rounded-xl bg-secondary text-secondary-foreground text-xs font-bold hover:opacity-90"
          title="سرعة التشغيل"
        >
          {speed}x
        </button>

        <div className="relative">
          <button
            onClick={() => setShowSleepMenu(!showSleepMenu)}
            className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-colors ${
              sleepTimerRemainingMs > 0 ? 'bg-primary text-primary-foreground' : 'bg-secondary text-secondary-foreground'
            }`}
            title="مؤقت النوم"
          >
            <Clock className="w-3.5 h-3.5" />
            <span>{sleepTimerRemainingMs > 0 ? `${Math.ceil(sleepTimerRemainingMs / 60000)}د` : 'مؤقت النوم'}</span>
          </button>

          {showSleepMenu && (
            <div className="absolute bottom-full mb-2 left-1/2 -translate-x-1/2 bg-card border border-border rounded-2xl shadow-xl p-2 w-48 z-20 space-y-1">
              <button
                onClick={() => { onSleepTimer(5 * 60 * 1000); setShowSleepMenu(false); }}
                className="w-full text-right px-3 py-2 rounded-xl text-xs hover:bg-secondary text-foreground font-medium"
              >
                5 دقائق
              </button>
              <button
                onClick={() => { onSleepTimer(15 * 60 * 1000); setShowSleepMenu(false); }}
                className="w-full text-right px-3 py-2 rounded-xl text-xs hover:bg-secondary text-foreground font-medium"
              >
                15 دقيقة
              </button>
              <button
                onClick={() => { onSleepTimer(30 * 60 * 1000); setShowSleepMenu(false); }}
                className="w-full text-right px-3 py-2 rounded-xl text-xs hover:bg-secondary text-foreground font-medium"
              >
                30 دقيقة
              </button>
              <button
                onClick={() => { onSleepEndOfTrack(); setShowSleepMenu(false); }}
                className="w-full text-right px-3 py-2 rounded-xl text-xs hover:bg-secondary text-foreground font-medium"
              >
                نهاية المقطع الحالي
              </button>
              {sleepTimerRemainingMs > 0 && (
                <button
                  onClick={() => { onCancelSleepTimer(); setShowSleepMenu(false); }}
                  className="w-full text-right px-3 py-2 rounded-xl text-xs bg-destructive/10 text-destructive font-bold"
                >
                  إلغاء المؤقت
                </button>
              )}
            </div>
          )}
        </div>

        <button
          onClick={onAddBookmark}
          className="px-3 py-1.5 rounded-xl bg-secondary text-secondary-foreground text-xs font-bold hover:opacity-90 flex items-center gap-1"
          title="حفظ علامة مرجعية في الموضع الحالي"
        >
          <BookmarkIcon className="w-3.5 h-3.5 text-primary" />
          <span>إضافة علامة</span>
        </button>

        <button
          onClick={() => setShowLyrics(!showLyrics)}
          className={`p-2 rounded-xl transition-colors ${showLyrics ? 'bg-primary text-primary-foreground' : 'bg-secondary text-secondary-foreground'}`}
          title="الكلمات / ملاحظات"
        >
          <FileText className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};
