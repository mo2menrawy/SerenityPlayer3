export interface Track {
  id: string;
  title: string;
  artist: string;
  album: string;
  duration: number; // in seconds
  filePath: string;
  artworkUri?: string;
  genre: string;
  isPodcast: boolean;
  podcastTitle?: string;
  episodeNumber?: number;
  seasonNumber?: number;
  description?: string;
  playbackPosition: number; // in seconds
  playCount: number;
  lastPlayed: number;
  isFavorite: boolean;
  dateAdded: number;
  lyrics?: string;
}

export interface Bookmark {
  id: string;
  trackId: string;
  title: string;
  positionSec: number;
  createdAt: number;
}

export interface Playlist {
  id: string;
  name: string;
  trackIds: string[];
  coverUrl?: string;
}

export type ThemeMode = 'SYSTEM' | 'DARK' | 'LIGHT' | 'AMOLED' | 'DYNAMIC';

export type Screen = 'HOME' | 'LIBRARY' | 'PODCASTS' | 'AMBIENT' | 'SETTINGS';

export type LibrarySection = 'SONGS' | 'ALBUMS' | 'ARTISTS' | 'GENRES';

export type LibraryFilterTab = 'ALL' | 'FAVORITES' | 'RECENT';
