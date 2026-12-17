import React, { useState, useEffect, useRef } from 'react';
import { AMBIENT_SOUNDS } from '../mockData';
import { CloudRain, TreePine, Waves, Flame, Volume2, VolumeX, Play, Pause, Sparkles } from 'lucide-react';

export const AmbientMixer: React.FC = () => {
  const [volumes, setVolumes] = useState<{ [key: string]: number }>({
    rain: 0,
    forest: 0,
    waves: 0,
    fire: 0
  });
  const [isPlaying, setIsPlaying] = useState(false);
  const audioRefs = useRef<{ [key: string]: HTMLAudioElement }>({});

  useEffect(() => {
    AMBIENT_SOUNDS.forEach((sound) => {
      if (!audioRefs.current[sound.id]) {
        const audio = new Audio(sound.url);
        audio.loop = true;
        audio.volume = 0;
        audioRefs.current[sound.id] = audio;
      }
    });

    return () => {
      Object.values(audioRefs.current).forEach((audio) => {
        audio.pause();
        audio.src = '';
      });
    };
  }, []);

  const handleVolumeChange = (id: string, val: number) => {
    setVolumes(prev => ({ ...prev, [id]: val }));
    const audio = audioRefs.current[id];
    if (audio) {
      audio.volume = val / 100;
      if (val > 0 && isPlaying && audio.paused) {
        audio.play().catch(() => {});
      } else if (val === 0 && !audio.paused) {
        audio.pause();
      }
    }
  };

  const toggleAll = () => {
    const nextPlaying = !isPlaying;
    setIsPlaying(nextPlaying);
    AMBIENT_SOUNDS.forEach((sound) => {
      const audio = audioRefs.current[sound.id];
      if (audio) {
        if (nextPlaying && volumes[sound.id] > 0) {
          audio.play().catch(() => {});
        } else {
          audio.pause();
        }
      }
    });
  };

  const getIcon = (iconName: string) => {
    switch (iconName) {
      case 'CloudRain': return <CloudRain className="w-6 h-6 text-blue-400" />;
      case 'TreePine': return <TreePine className="w-6 h-6 text-emerald-400" />;
      case 'Waves': return <Waves className="w-6 h-6 text-cyan-400" />;
      case 'Flame': return <Flame className="w-6 h-6 text-orange-400" />;
      default: return <Volume2 className="w-6 h-6 text-primary" />;
    }
  };

  return (
    <div className="max-w-4xl mx-auto p-4 sm:p-6 space-y-6">
      <div className="text-center space-y-2 bg-gradient-to-r from-primary/10 via-secondary/20 to-primary/10 p-8 rounded-3xl border border-primary/20">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-primary/20 text-primary text-xs font-semibold mb-2">
          <Sparkles className="w-3.5 h-3.5" />
          <span>الأصوات المحيطية الطبيعية</span>
        </div>
        <h2 className="text-2xl sm:text-3xl font-extrabold text-foreground">واحة الاسترخاء والصفاء الذهني</h2>
        <p className="text-muted-foreground text-sm max-w-lg mx-auto">
          امزج أصوات الطبيعة الهادئة (المطر، الغابة، الأمواج، النيران) بالنسب التي تفضلها لخلق بيئة مثالية للتركيز والتأمل والنوم.
        </p>

        <button
          onClick={toggleAll}
          className={`mt-4 px-8 py-3 rounded-2xl font-bold shadow-lg flex items-center gap-2 mx-auto transition-all ${
            isPlaying 
              ? 'bg-destructive text-destructive-foreground hover:opacity-90' 
              : 'bg-primary text-primary-foreground hover:opacity-90'
          }`}
        >
          {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5 fill-current" />}
          <span>{isPlaying ? 'إيقاف الكل' : 'تشغيل الكل'}</span>
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        {AMBIENT_SOUNDS.map((sound) => {
          const vol = volumes[sound.id] || 0;
          return (
            <div 
              key={sound.id}
              className="bg-card border border-border p-5 rounded-3xl shadow-sm hover:border-primary/40 transition-all space-y-4"
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <div className="w-12 h-12 rounded-2xl bg-secondary/80 flex items-center justify-center">
                    {getIcon(sound.icon)}
                  </div>
                  <div>
                    <h3 className="font-bold text-foreground text-base">{sound.name}</h3>
                    <p className="text-xs text-muted-foreground">{vol > 0 ? `مستوى الصدى: ${vol}%` : 'متوقف'}</p>
                  </div>
                </div>
                <button
                  onClick={() => handleVolumeChange(sound.id, vol > 0 ? 0 : 50)}
                  className="w-10 h-10 rounded-xl bg-secondary/50 flex items-center justify-center text-muted-foreground hover:text-foreground"
                >
                  {vol > 0 ? <Volume2 className="w-5 h-5 text-primary" /> : <VolumeX className="w-5 h-5" />}
                </button>
              </div>

              <div className="space-y-1">
                <input
                  type="range"
                  min="0"
                  max="100"
                  value={vol}
                  onChange={(e) => handleVolumeChange(sound.id, Number(e.target.value))}
                  className="w-full accent-primary h-2 bg-secondary rounded-lg cursor-pointer"
                />
                <div className="flex justify-between text-[11px] text-muted-foreground">
                  <span>صامت</span>
                  <span>50%</span>
                  <span>100%</span>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
