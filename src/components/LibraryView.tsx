import React, { useState } from 'react';
import { Track, LibrarySection, LibraryFilterTab } from '../types';
import { Search, Heart, Play, Plus, Disc, Music, User, Album } from 'lucide-react';

interface LibraryViewProps {
  tracks: Track[];
  onTrackClick: (track: Track, queue: Track[]) => void;
  onToggleFavorite: (id: string) => void;
  onAddTrack: (track: Track) => void;
  isPodcastMode?: boolean;
}

export const LibraryView: React.FC<LibraryViewProps> = ({
  tracks,
  onTrackClick,
  onToggleFavorite,
  onAddTrack,
  isPodcastMode = false
}) => {
  const [searchQuery, setSearchQuery] = useState('');
  const [librarySection, setLibrarySection] = useState<LibrarySection>('SONGS');
  const [filterTab, setFilterTab] = useState<LibraryFilterTab>('ALL');
  const [selectedGroup, setSelectedGroup] = useState<string | null>(null);
  const [showUploadModal, setShowUploadModal] = useState(false);

  // New track form state
  const [newTitle, setNewTitle] = useState('');
  const [newArtist, setNewArtist] = useState('');
  const [newUrl, setNewUrl] = useState('');
  const [newArtwork, setNewArtwork] = useState('');

  const baseFiltered = tracks
    .filter(t => (isPodcastMode ? t.isPodcast : !t.isPodcast))
    .filter(t => {
      if (filterTab === 'FAVORITES') return t.isFavorite;
      if (filterTab === 'RECENT') return t.lastPlayed > 0;
      return true;
    })
    .filter(t => {
      if (!searchQuery) return true;
      const q = searchQuery.toLowerCase();
      return t.title.toLowerCase().includes(q) || t.artist.toLowerCase().includes(q) || t.album.toLowerCase().includes(q);
    });

  // Groupings
  const albums = Array.from(new Set(baseFiltered.map(t => t.album).filter(Boolean)));
  const artists = Array.from(new Set(baseFiltered.map(t => t.artist).filter(Boolean)));
  const genres = Array.from(new Set(baseFiltered.map(t => t.genre).filter(Boolean)));

  const handleUploadSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTitle || !newUrl) return;
    const newTrack: Track = {
      id: `custom-${Date.now()}`,
      title: newTitle,
      artist: newArtist || 'فنان مستقل',
      album: isPodcastMode ? 'بودكاست مخصص' : 'أغاني مخصصة',
      duration: 180,
      filePath: newUrl,
      artworkUri: newArtwork || undefined,
      genre: isPodcastMode ? 'Podcast' : 'Custom',
      isPodcast: isPodcastMode,
      playbackPosition: 0,
      playCount: 0,
      lastPlayed: 0,
      isFavorite: false,
      dateAdded: Date.now()
    };
    onAddTrack(newTrack);
    setShowUploadModal(false);
    setNewTitle('');
    setNewArtist('');
    setNewUrl('');
    setNewArtwork('');
  };

  const finalTracks = selectedGroup 
    ? baseFiltered.filter(t => {
        if (librarySection === 'ALBUMS') return t.album === selectedGroup;
        if (librarySection === 'ARTISTS') return t.artist === selectedGroup;
        if (librarySection === 'GENRES') return t.genre === selectedGroup;
        return true;
      })
    : baseFiltered;

  return (
    <div className="max-w-6xl mx-auto p-4 sm:p-6 space-y-6">
      {/* Top Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-black text-foreground">
            {isPodcastMode ? 'مكتبة البودكاست' : 'المكتبة الصوتية'}
          </h1>
          <p className="text-muted-foreground text-sm">
            {finalTracks.length} {isPodcastMode ? 'حلقة بودكاست' : 'مقطع صوتي'} متاح للاستماع
          </p>
        </div>
        <button
          onClick={() => setShowUploadModal(true)}
          className="px-5 py-2.5 rounded-2xl bg-primary text-primary-foreground font-bold shadow-md hover:opacity-90 transition-opacity flex items-center gap-2 self-start"
        >
          <Plus className="w-4 h-4" />
          <span>{isPodcastMode ? 'إضافة حلقة بودكاست' : 'إضافة ملف صوتي'}</span>
        </button>
      </div>

      {/* Search Bar */}
      <div className="relative">
        <Search className="absolute right-4 top-1/2 -translate-y-1/2 w-5 h-5 text-muted-foreground" />
        <input
          type="text"
          placeholder="ابحث في العنوان، الفنان، أو الألبوم..."
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          className="w-full bg-card border border-border rounded-2xl py-3 pr-12 pl-4 text-foreground placeholder:text-muted-foreground focus:outline-none focus:border-primary transition-colors shadow-sm"
        />
      </div>

      {/* Filter Tabs and Section Chips */}
      <div className="flex flex-wrap items-center gap-2 pb-2 border-b border-border">
        <button
          onClick={() => { setLibrarySection('SONGS'); setSelectedGroup(null); }}
          className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all ${
            librarySection === 'SONGS' && !selectedGroup ? 'bg-primary text-primary-foreground shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          {isPodcastMode ? 'جميع الحلقات' : 'الكل'}
        </button>
        <button
          onClick={() => { setLibrarySection('ALBUMS'); setSelectedGroup(null); }}
          className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all ${
            librarySection === 'ALBUMS' ? 'bg-primary text-primary-foreground shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          الألبومات
        </button>
        <button
          onClick={() => { setLibrarySection('ARTISTS'); setSelectedGroup(null); }}
          className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all ${
            librarySection === 'ARTISTS' ? 'bg-primary text-primary-foreground shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          الفنانون
        </button>
        <button
          onClick={() => { setLibrarySection('GENRES'); setSelectedGroup(null); }}
          className={`px-4 py-2 rounded-xl text-sm font-semibold transition-all ${
            librarySection === 'GENRES' ? 'bg-primary text-primary-foreground shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          التصنيفات
        </button>

        <div className="h-6 w-[1px] bg-border mx-1 hidden sm:block" />

        <button
          onClick={() => setFilterTab(filterTab === 'FAVORITES' ? 'ALL' : 'FAVORITES')}
          className={`px-3 py-2 rounded-xl text-sm font-medium flex items-center gap-1.5 transition-all ${
            filterTab === 'FAVORITES' ? 'bg-red-500 text-white shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          <Heart className={`w-4 h-4 ${filterTab === 'FAVORITES' ? 'fill-current' : ''}`} />
          <span>المفضلة</span>
        </button>
        <button
          onClick={() => setFilterTab(filterTab === 'RECENT' ? 'ALL' : 'RECENT')}
          className={`px-3 py-2 rounded-xl text-sm font-medium transition-all ${
            filterTab === 'RECENT' ? 'bg-primary text-primary-foreground shadow' : 'bg-secondary text-secondary-foreground hover:bg-secondary/80'
          }`}
        >
          الحديثة
        </button>

        {selectedGroup && (
          <button
            onClick={() => setSelectedGroup(null)}
            className="px-3 py-1.5 rounded-xl bg-accent text-accent-foreground text-xs font-bold"
          >
            إلغاء التصفية: {selectedGroup} ✕
          </button>
        )}
      </div>

      {/* Group View vs Song List */}
      {librarySection !== 'SONGS' && !selectedGroup ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-4">
          {(librarySection === 'ALBUMS' ? albums : librarySection === 'ARTISTS' ? artists : genres).map((group) => (
            <div
              key={group}
              onClick={() => setSelectedGroup(group)}
              className="bg-card border border-border p-5 rounded-3xl shadow-sm hover:border-primary cursor-pointer transition-all flex items-center gap-4 group"
            >
              <div className="w-12 h-12 rounded-2xl bg-primary/20 flex items-center justify-center text-primary group-hover:scale-105 transition-transform">
                {librarySection === 'ALBUMS' ? <Album className="w-6 h-6" /> : librarySection === 'ARTISTS' ? <User className="w-6 h-6" /> : <Music className="w-6 h-6" />}
              </div>
              <div className="truncate">
                <h3 className="font-bold text-foreground truncate">{group}</h3>
                <p className="text-xs text-muted-foreground mt-0.5">
                  {baseFiltered.filter(t => (librarySection === 'ALBUMS' ? t.album === group : librarySection === 'ARTISTS' ? t.artist === group : t.genre === group)).length} عنصر
                </p>
              </div>
            </div>
          ))}
        </div>
      ) : finalTracks.length === 0 ? (
        <div className="text-center py-16 text-muted-foreground bg-card rounded-3xl border border-border">
          <Disc className="w-16 h-16 mx-auto mb-3 opacity-30 animate-spin-slow" />
          <h3 className="text-lg font-bold text-foreground">لا توجد نتائج مطابقة</h3>
          <p className="text-sm mt-1">حاول البحث بكلمات أخرى أو أضف ملفات جديدة.</p>
        </div>
      ) : (
        <div className="space-y-2">
          {finalTracks.map((track, index) => (
            <div
              key={track.id}
              onClick={() => onTrackClick(track, finalTracks)}
              className="flex items-center justify-between p-3 sm:p-4 rounded-2xl bg-card border border-border/60 hover:border-primary/60 shadow-sm hover:shadow cursor-pointer transition-all group"
            >
              <div className="flex items-center gap-3 sm:gap-4 truncate">
                {track.artworkUri ? (
                  <img src={track.artworkUri} alt="" className="w-12 h-12 rounded-xl object-cover shadow group-hover:scale-105 transition-transform shrink-0" />
                ) : (
                  <div className="w-12 h-12 rounded-xl bg-primary/10 flex items-center justify-center text-primary shrink-0">
                    <Disc className="w-6 h-6" />
                  </div>
                )}
                <div className="truncate">
                  <h4 className="font-bold text-sm sm:text-base text-foreground truncate group-hover:text-primary transition-colors">
                    {track.title}
                  </h4>
                  <p className="text-xs text-muted-foreground truncate mt-0.5">
                    {track.artist} {track.album ? `• ${track.album}` : ''}
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-3 shrink-0" onClick={(e) => e.stopPropagation()}>
                <button
                  onClick={() => onToggleFavorite(track.id)}
                  className={`p-2 rounded-xl transition-colors ${
                    track.isFavorite ? 'text-red-500 bg-red-500/10' : 'text-muted-foreground hover:text-foreground bg-secondary/50'
                  }`}
                  title="المفضلة"
                >
                  <Heart className={`w-4 h-4 ${track.isFavorite ? 'fill-current' : ''}`} />
                </button>
                <button
                  onClick={() => onTrackClick(track, finalTracks)}
                  className="w-10 h-10 rounded-xl bg-primary text-primary-foreground flex items-center justify-center shadow hover:opacity-90 transition-opacity"
                  title="تشغيل"
                >
                  <Play className="w-4 h-4 fill-current ml-0.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Upload Custom Track Modal */}
      {showUploadModal && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-card w-full max-w-md rounded-3xl border border-border shadow-2xl overflow-hidden p-6 space-y-5">
            <div className="flex items-center justify-between">
              <h3 className="font-bold text-xl text-foreground">
                {isPodcastMode ? 'إضافة حلقة بودكاست جديدة' : 'إضافة ملف صوتي جديد'}
              </h3>
              <button 
                onClick={() => setShowUploadModal(false)}
                className="w-8 h-8 rounded-full bg-secondary text-secondary-foreground flex items-center justify-center"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleUploadSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-muted-foreground mb-1">عنوان المقطع *</label>
                <input
                  type="text"
                  required
                  placeholder="مثال: تأمل صباحي هادئ"
                  value={newTitle}
                  onChange={(e) => setNewTitle(e.target.value)}
                  className="w-full bg-secondary/50 border border-border rounded-xl p-3 text-foreground text-sm focus:outline-none focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-muted-foreground mb-1">اسم الفنان / المتحدث</label>
                <input
                  type="text"
                  placeholder="مثال: فنان آرام"
                  value={newArtist}
                  onChange={(e) => setNewArtist(e.target.value)}
                  className="w-full bg-secondary/50 border border-border rounded-xl p-3 text-foreground text-sm focus:outline-none focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-muted-foreground mb-1">رابط الملف الصوتي (MP3/URL) *</label>
                <input
                  type="url"
                  required
                  placeholder="https://example.com/audio.mp3"
                  value={newUrl}
                  onChange={(e) => setNewUrl(e.target.value)}
                  className="w-full bg-secondary/50 border border-border rounded-xl p-3 text-foreground text-sm focus:outline-none focus:border-primary"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-muted-foreground mb-1">رابط الغلاف (صورة)</label>
                <input
                  type="url"
                  placeholder="https://images.unsplash.com/..."
                  value={newArtwork}
                  onChange={(e) => setNewArtwork(e.target.value)}
                  className="w-full bg-secondary/50 border border-border rounded-xl p-3 text-foreground text-sm focus:outline-none focus:border-primary"
                />
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setShowUploadModal(false)}
                  className="px-5 py-2.5 rounded-xl bg-secondary text-secondary-foreground font-medium"
                >
                  إلغاء
                </button>
                <button
                  type="submit"
                  className="px-6 py-2.5 rounded-xl bg-primary text-primary-foreground font-bold shadow hover:opacity-90"
                >
                  إضافة
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
