import React from 'react';
import { Bookmark } from '../types';
import { Bookmark as BookmarkIcon, Trash2, Play, X } from 'lucide-react';

interface BookmarksModalProps {
  bookmarks: Bookmark[];
  onDismiss: () => void;
  onSeek: (positionSec: number) => void;
  onDelete: (id: string) => void;
}

export const BookmarksModal: React.FC<BookmarksModalProps> = ({
  bookmarks,
  onDismiss,
  onSeek,
  onDelete
}) => {
  const formatTime = (secs: number) => {
    const mins = Math.floor(secs / 60);
    const remaining = Math.floor(secs % 60);
    return `${mins}:${remaining < 10 ? '0' : ''}${remaining}`;
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
      <div className="bg-card w-full max-w-md rounded-3xl border border-border shadow-2xl overflow-hidden flex flex-col max-h-[85vh]">
        <div className="p-4 border-b border-border flex items-center justify-between">
          <div className="flex items-center gap-2">
            <BookmarkIcon className="w-5 h-5 text-primary" />
            <h3 className="font-bold text-lg text-foreground">العلامات المرجعية</h3>
          </div>
          <button 
            onClick={onDismiss}
            className="w-8 h-8 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center hover:opacity-80"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-4 overflow-y-auto flex-1 space-y-3">
          {bookmarks.length === 0 ? (
            <div className="text-center py-10 text-muted-foreground">
              <BookmarkIcon className="w-12 h-12 mx-auto mb-2 opacity-30" />
              <p>لا توجد علامات مرجعية محفوظة لهذا المقطع.</p>
              <p className="text-xs mt-1">اضغط على زر العلامة المرجعية أثناء الاستماع لحفظ الموضع.</p>
            </div>
          ) : (
            bookmarks.map((bm) => (
              <div 
                key={bm.id} 
                className="flex items-center justify-between p-3 rounded-2xl bg-secondary/50 border border-border/50 hover:border-primary/50 transition-all"
              >
                <div>
                  <h4 className="font-semibold text-sm text-foreground">{bm.title}</h4>
                  <p className="text-xs text-primary font-mono mt-0.5">الموضع: {formatTime(bm.positionSec)}</p>
                </div>
                <div className="flex items-center gap-1">
                  <button
                    onClick={() => onSeek(bm.positionSec)}
                    className="p-2 rounded-xl bg-primary text-primary-foreground hover:opacity-90 transition-opacity"
                    title="الذهاب للموضع"
                  >
                    <Play className="w-4 h-4 fill-current" />
                  </button>
                  <button
                    onClick={() => onDelete(bm.id)}
                    className="p-2 rounded-xl bg-destructive/10 text-destructive hover:bg-destructive/20 transition-colors"
                    title="حذف"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))
          )}
        </div>

        <div className="p-4 border-t border-border bg-card/50 flex justify-end">
          <button
            onClick={onDismiss}
            className="px-5 py-2 rounded-xl bg-secondary text-secondary-foreground font-medium hover:opacity-90"
          >
            إغلاق
          </button>
        </div>
      </div>
    </div>
  );
};
