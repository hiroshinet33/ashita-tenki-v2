import React from 'react';
import {Sunrise, Sunset, Umbrella, Wind} from 'lucide-react';
import {LifeIndices} from '../types/weather';

interface LifeIndicesSectionProps {
  indices: LifeIndices;
  dayLabel: string;
}

export const LifeIndicesSection: React.FC<LifeIndicesSectionProps> = ({indices, dayLabel}) => {
  const {umbrella, laundry, sun} = indices;

  const umbrellaAccent =
    umbrella.needLevel === 'high'
      ? 'text-sky-700'
      : umbrella.needLevel === 'medium'
        ? 'text-sky-600'
        : 'text-emerald-700';

  const ringRadius = 22;
  const ringCircumference = 2 * Math.PI * ringRadius;
  const ringOffset = ringCircumference * (1 - laundry.score / 100);

  return (
    <section aria-label={`${dayLabel}の生活指数と日の出・日の入`} className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
      {/* Umbrella Necessity Card */}
      <div className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 flex flex-col justify-between">
        <div>
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-semibold text-slate-500">傘の必要度</span>
            <Umbrella className={`w-5 h-5 ${umbrellaAccent}`} aria-hidden="true" />
          </div>
          <div className={`font-display text-lg font-bold mt-2 ${umbrellaAccent}`}>
            {umbrella.title}
          </div>
          <div className="text-xs text-slate-500 mt-0.5 tabular-nums">
            最大降水確率 {umbrella.maxProb}% · {umbrella.label}
          </div>
        </div>
        <p className="text-xs text-slate-600 leading-relaxed mt-3 pt-3 border-t border-slate-100">
          {umbrella.detail}
        </p>
      </div>

      {/* Laundry Index Card */}
      <div className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 flex flex-col justify-between">
        <div>
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-semibold text-slate-500">洗濯指数</span>
            <Wind className="w-4 h-4 text-sky-500" aria-hidden="true" />
          </div>
          <div className="mt-2 flex items-center gap-3">
            <div className="relative w-14 h-14 shrink-0 flex items-center justify-center">
              <svg className="w-14 h-14 -rotate-90" viewBox="0 0 56 56" aria-hidden="true">
                <circle
                  cx="28"
                  cy="28"
                  r={ringRadius}
                  fill="none"
                  stroke="#E0F2FE"
                  strokeWidth="5"
                />
                <circle
                  cx="28"
                  cy="28"
                  r={ringRadius}
                  fill="none"
                  stroke={laundry.score >= 60 ? '#0EA5E9' : '#94A3B8'}
                  strokeWidth="5"
                  strokeLinecap="round"
                  strokeDasharray={ringCircumference}
                  strokeDashoffset={ringOffset}
                />
              </svg>
              <span className="absolute text-sm font-bold text-slate-900 tabular-nums">
                {laundry.score}
              </span>
            </div>
            <div>
              <div className="font-display text-base font-bold text-slate-900">
                {laundry.label}
              </div>
              <div className="text-xs text-sky-700 font-medium mt-0.5">{laundry.bestWindow}</div>
            </div>
          </div>
        </div>
        <p className="text-xs text-slate-600 leading-relaxed mt-3 pt-3 border-t border-slate-100">
          {laundry.detail}
        </p>
      </div>

      {/* Sunrise & Sunset Card */}
      <div className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 flex flex-col justify-between">
        <div>
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-semibold text-slate-500">日の出・日の入</span>
            <span className="text-[11px] text-amber-700 font-medium tabular-nums">
              昼 {sun.daylightText}
            </span>
          </div>

          {/* Gentle Sun Arc SVG */}
          <svg viewBox="0 0 180 56" className="w-full h-12 mt-2 overflow-visible" aria-hidden="true">
            <line x1="12" y1="48" x2="168" y2="48" stroke="#E2E8F0" strokeWidth="1.5" />
            <path
              d="M 22 48 A 68 44 0 0 1 158 48"
              fill="none"
              stroke="#FCD34D"
              strokeWidth="2.5"
              strokeDasharray="4 4"
            />
            <circle cx="90" cy="14" r="7" fill="#FBBF24" />
            <circle cx="22" cy="48" r="3.5" fill="#F59E0B" />
            <circle cx="158" cy="48" r="3.5" fill="#EA580C" />
          </svg>
        </div>

        <div className="grid grid-cols-2 gap-2 pt-2 border-t border-slate-100 mt-1">
          <div className="flex items-center gap-1.5">
            <Sunrise className="w-4 h-4 text-amber-500 shrink-0" aria-hidden="true" />
            <div>
              <div className="text-[11px] text-slate-400">日の出</div>
              <div className="text-sm font-bold text-slate-900 tabular-nums">
                {sun.sunriseTime}
              </div>
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            <Sunset className="w-4 h-4 text-orange-500 shrink-0" aria-hidden="true" />
            <div>
              <div className="text-[11px] text-slate-400">日の入</div>
              <div className="text-sm font-bold text-slate-900 tabular-nums">
                {sun.sunsetTime}
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
};
