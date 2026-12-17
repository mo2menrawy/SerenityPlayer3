import React from 'react';
import { ThemeMode } from '../types';
import { Settings, Moon, Sun, Smartphone, Palette, Globe, VolumeX, Sparkles, RefreshCw } from 'lucide-react';

interface SettingsViewProps {
  silenceSkip: boolean;
  onSilenceSkipChanged: (val: boolean) => void;
  themeMode: ThemeMode;
  onThemeModeChanged: (mode: ThemeMode) => void;
  accentIndex: number;
  onAccentChanged: (index: number) => void;
  language: string;
  onLanguageChanged: (lang: string) => void;
  onScan: () => void;
}

const accentColors = [
  { name: 'ذهبي دافئ', color: '#D4B16F' },
  { name: 'أزرق هادئ', color: '#78B7FF' },
  { name: 'وردي ناعم', color: '#EC8FD0' },
  { name: 'برتقالي غروب', color: '#FFC46B' },
  { name: 'أخضر طبيعي', color: '#75D6A4' },
  { name: 'تركواز فيروزي', color: '#5FD5CE' },
];

export const SettingsView: React.FC<SettingsViewProps> = ({
  silenceSkip,
  onSilenceSkipChanged,
  themeMode,
  onThemeModeChanged,
  accentIndex,
  onAccentChanged,
  language,
  onLanguageChanged,
  onScan
}) => {
  return (
    <div className="max-w-3xl mx-auto p-4 sm:p-6 space-y-6">
      <div className="flex items-center gap-3 bg-card p-6 rounded-3xl border border-border">
        <div className="w-12 h-12 rounded-2xl bg-primary/20 flex items-center justify-center text-primary">
          <Settings className="w-6 h-6" />
        </div>
        <div>
          <h1 className="text-2xl font-black text-foreground">الإعدادات والتفضيلات</h1>
          <p className="text-muted-foreground text-sm">تخصيص مظهر وخصائص مشغل SerenityPlayer حسب ذوقك.</p>
        </div>
      </div>

      {/* Theme Modes */}
      <div className="bg-card border border-border p-6 rounded-3xl space-y-4 shadow-sm">
        <div className="flex items-center gap-2 text-foreground font-bold text-lg">
          <Palette className="w-5 h-5 text-primary" />
          <span>مظهر التطبيق والثيمات</span>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          {[
            { id: 'SYSTEM', label: 'حسب النظام', icon: Smartphone },
            { id: 'DARK', label: 'داكن', icon: Moon },
            { id: 'LIGHT', label: 'فاتح', icon: Sun },
            { id: 'AMOLED', label: 'AMOLED', icon: Sparkles },
          ].map(item => {
            const Icon = item.icon;
            const active = themeMode === item.id;
            return (
              <button
                key={item.id}
                onClick={() => onThemeModeChanged(item.id as ThemeMode)}
                className={`p-4 rounded-2xl border flex flex-col items-center gap-2 transition-all ${
                  active 
                    ? 'bg-primary/10 border-primary text-primary font-bold shadow-sm' 
                    : 'bg-secondary/40 border-border/40 text-foreground hover:border-primary/40'
                }`}
              >
                <Icon className="w-6 h-6" />
                <span className="text-sm">{item.label}</span>
              </button>
            );
          })}
        </div>

        {/* Accent Colors */}
        <div className="pt-2">
          <label className="block text-xs font-bold text-muted-foreground mb-3">لون التمييز الأساسي</label>
          <div className="flex flex-wrap gap-3">
            {accentColors.map((acc, idx) => (
              <button
                key={acc.name}
                onClick={() => onAccentChanged(idx)}
                className={`w-10 h-10 rounded-full transition-transform flex items-center justify-center shadow ${
                  accentIndex === idx ? 'ring-4 ring-primary/40 scale-110' : 'hover:scale-105'
                }`}
                style={{ backgroundColor: acc.color }}
                title={acc.name}
              />
            ))}
          </div>
        </div>
      </div>

      {/* Audio & Playback Options */}
      <div className="bg-card border border-border p-6 rounded-3xl space-y-5 shadow-sm">
        <div className="flex items-center gap-2 text-foreground font-bold text-lg">
          <VolumeX className="w-5 h-5 text-primary" />
          <span>خيارات التشغيل المتقدمة</span>
        </div>

        <div className="flex items-center justify-between py-2">
          <div>
            <h4 className="font-semibold text-sm text-foreground">تخطي المقاطع الصامتة</h4>
            <p className="text-xs text-muted-foreground mt-0.5">تخطي الفترات الصامتة تلقائياً أثناء تشغيل البودكاست والمقاطع.</p>
          </div>
          <input
            type="checkbox"
            checked={silenceSkip}
            onChange={(e) => onSilenceSkipChanged(e.target.checked)}
            className="w-5 h-5 accent-primary rounded cursor-pointer"
          />
        </div>

        <div className="pt-2 border-t border-border flex items-center justify-between">
          <div>
            <h4 className="font-semibold text-sm text-foreground">فحص وتحديث المكتبة</h4>
            <p className="text-xs text-muted-foreground mt-0.5">إعادة فحص وتحديث قائمة المقاطع الصوتية المتاحة.</p>
          </div>
          <button
            onClick={onScan}
            className="px-4 py-2 rounded-xl bg-secondary text-secondary-foreground font-semibold hover:opacity-90 flex items-center gap-2 text-sm"
          >
            <RefreshCw className="w-4 h-4" />
            <span>فحص الآن</span>
          </button>
        </div>
      </div>

      {/* Language */}
      <div className="bg-card border border-border p-6 rounded-3xl space-y-4 shadow-sm">
        <div className="flex items-center gap-2 text-foreground font-bold text-lg">
          <Globe className="w-5 h-5 text-primary" />
          <span>لغة التطبيق (Language)</span>
        </div>

        <div className="flex gap-3">
          <button
            onClick={() => onLanguageChanged('ar')}
            className={`flex-1 py-3 rounded-2xl border font-bold transition-all ${
              language === 'ar' ? 'bg-primary text-primary-foreground border-primary shadow' : 'bg-secondary/40 border-border text-foreground'
            }`}
          >
            العربية
          </button>
          <button
            onClick={() => onLanguageChanged('en')}
            className={`flex-1 py-3 rounded-2xl border font-bold transition-all ${
              language === 'en' ? 'bg-primary text-primary-foreground border-primary shadow' : 'bg-secondary/40 border-border text-foreground'
            }`}
          >
            English
          </button>
        </div>
      </div>
    </div>
  );
};
