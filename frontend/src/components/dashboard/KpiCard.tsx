import type { LucideIcon } from 'lucide-react';

type Tone = 'emerald' | 'sky' | 'rose' | 'amber' | 'violet';

const TONES: Record<Tone, { bg: string; text: string; ring: string }> = {
  emerald: { bg: 'bg-emerald-50', text: 'text-emerald-700', ring: 'ring-emerald-100' },
  sky: { bg: 'bg-sky-50', text: 'text-sky-700', ring: 'ring-sky-100' },
  rose: { bg: 'bg-rose-50', text: 'text-rose-700', ring: 'ring-rose-100' },
  amber: { bg: 'bg-amber-50', text: 'text-amber-700', ring: 'ring-amber-100' },
  violet: { bg: 'bg-violet-50', text: 'text-violet-700', ring: 'ring-violet-100' },
};

interface KpiCardProps {
  title: string;
  value: string;
  subtitle?: string;
  icon: LucideIcon;
  tone?: Tone;
  badge?: string;
}

export function KpiCard({ title, value, subtitle, icon: Icon, tone = 'emerald', badge }: KpiCardProps) {
  const palette = TONES[tone];
  return (
    <div className={`rounded-xl bg-white p-4 shadow-sm ring-1 ${palette.ring}`}>
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">{title}</p>
          <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p>
          {subtitle && <p className="mt-1 text-xs text-slate-500">{subtitle}</p>}
        </div>
        <div className={`flex h-10 w-10 items-center justify-center rounded-lg ${palette.bg} ${palette.text}`}>
          <Icon className="h-5 w-5" />
        </div>
      </div>
      {badge && (
        <span className={`mt-3 inline-flex rounded-full px-2 py-0.5 text-xs font-semibold ${palette.bg} ${palette.text}`}>
          {badge}
        </span>
      )}
    </div>
  );
}
