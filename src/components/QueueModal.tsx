import React from 'react';
import { Track } from '../types';
import { ListMusic, Trash2, Play, X, ArrowUp, ArrowDown } from 'lucide-react';

interface QueueModalProps {
  queue: Track[];
  currentIndex: number;
  onDismiss: () => void;
  onPlay: (index: number) => void;
  onMoveUp: (index: number) => void;
  onMoveDown: (index: number) => void;
  onRemove: (index: number) => void;
  onClear: () => void;
}

export const QueueModal: React.FC<QueueModalProps> = ({
  queue,
  currentIndex,
  onDismiss,
  onPlay,
  onMoveUp,
  onMoveDown,
  onRemove,
  onClear
}) => {
  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="bg-card w-full max-w-lg rounded-3xl border border-border shadow-2xl overflow-hidden flex flex-col max-h-[85vh]">
        <div className="p-4 border-b border-border flex items-center justify-between">
          <div className="flex items-center gap-2">
            <ListMusic className="w-5 h-5 text-primary" />
            <h3 className="font-bold text-lg text-foreground">قائمة التشغيل الحالية ({queue.length})</h3>
          </div>
          <button 
            onClick={onDismiss}
            className="w-8 h-8 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center hover:opacity-80"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-4 overflow-y-auto flex-1 space-y-2">
          {queue.length === 0 ? (
            <div className="text-center py-10 text-muted-foreground">
              <ListMusic className="w-12 h-12 mx-auto mb-2 opacity-30" />
              <p>قائمة التشغيل فارغة حالياً.</p>
            </div>
          ) : (
            queue.map((track, index) => {
              const isCurrent = index === currentIndex;
              return (
                <div 
                  key={`${track.id}-${index}`}
                  className={`flex items-center justify-between p-3 rounded-2xl border transition-all ${
                    isCurrent 
                      ? 'bg-primary/10 border-primary shadow-sm' 
                      : 'bg-secondary/40 border-border/40 hover:border-primary/40'
                  }`}
                >
                  <div className="flex items-center gap-3 truncate cursor-pointer flex-1" onClick={() => onPlay(index)}>
                    {track.artworkUri ? (
                      <img src={track.artworkUri} alt="" className="w-10 h-10 rounded-xl object-cover" />
                    ) : (
                      <div className="w-10 h-10 rounded-xl bg-primary/20 flex items-center justify-center text-primary font-bold text-xs">
                        {index + 1}
                      </div>
                    )}
                    <div className="truncate">
                      <h4 className={`text-sm font-semibold truncate ${isCurrent ? 'text-primary' : 'text-foreground'}`}>
                        {track.title}
                      </h4>
                      <p className="text-xs text-muted-foreground truncate">{track.artist}</p>
                    </div>
                  </div>

                  <div className="flex items-center gap-1 ml-2">
                    {index > 0 && (
                      <button
                        onClick={() => onMoveUp(index)}
                        className="p-1.5 rounded-lg bg-secondary text-secondary-foreground hover:opacity-80"
                        title="تحريك لأعلى"
                      >
                        <ArrowUp className="w-3.5 h-3.5" />
                      </button>
                    )}
                    {index < queue.length - 1 && (
                      <button
                        onClick={() => onMoveDown(index)}
                        className="p-1.5 rounded-lg bg-secondary text-secondary-foreground hover:opacity-80"
                        title="تحريك لأسفل"
                      >
                        <ArrowDown className="w-3.5 h-3.5" />
                      </button>
                    )}
                    <button
                      onClick={() => onRemove(index)}
                      className="p-1.5 rounded-lg bg-destructive/10 text-destructive hover:bg-destructive/20"
                      title="إزالة من القائمة"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>
              );
            })
          )}
        </div>

        <div className="p-4 border-t border-border bg-card/50 flex items-center justify-between">
          <button
            onClick={onClear}
            disabled={queue.length <= 1}
            className="px-4 py-2 rounded-xl bg-destructive/10 text-destructive font-medium hover:bg-destructive/20 disabled:opacity-40"
          >
            مسح القائمة
          </button>
          <button
            onClick={onDismiss}
            className="px-5 py-2 rounded-xl bg-primary text-primary-foreground font-medium hover:opacity-90"
          >
            إغلاق
          </button>
        </div>
      </div>
    </div>
  );
};
