import React from 'react';
import {
  Briefcase,
  CheckCircle2,
  Flame,
  Globe,
  Shirt,
  Snowflake,
  Sparkles,
  Thermometer,
  User,
} from 'lucide-react';
import {
  OutfitGender,
  OutfitRecommendation,
  OutfitStyleMode,
  TempSensitivity,
} from '../types/weather';
import {OutfitIllustration} from './OutfitIllustration';
import {WeatherIllustration} from './WeatherIllustration';

interface OutfitAdvisorCardProps {
  recommendation: OutfitRecommendation;
  styleMode: OutfitStyleMode;
  onChangeStyleMode: (mode: OutfitStyleMode) => void;
  gender: OutfitGender;
  onChangeGender: (gender: OutfitGender) => void;
  sensitivity: TempSensitivity;
  onChangeSensitivity: (sensitivity: TempSensitivity) => void;
  isRainy: boolean;
  dayLabel: string;
}

export const OutfitAdvisorCard: React.FC<OutfitAdvisorCardProps> = ({
  recommendation,
  styleMode,
  onChangeStyleMode,
  gender,
  onChangeGender,
  sensitivity,
  onChangeSensitivity,
  isRainy,
  dayLabel,
}) => {
  const outerwearTone =
    recommendation.outerwearLevel === 'heavy'
      ? 'bg-sky-50 border-sky-200 text-sky-950'
      : recommendation.outerwearLevel === 'medium'
        ? 'bg-sky-50/70 border-sky-200/80 text-slate-900'
        : recommendation.outerwearLevel === 'light'
          ? 'bg-amber-50/60 border-amber-200/70 text-slate-900'
          : 'bg-emerald-50/60 border-emerald-200/70 text-slate-900';

  const isRegionalFormal = Boolean(
    recommendation.localStyleNote &&
      styleMode === 'work' &&
      recommendation.clothingTier >= 4 &&
      (recommendation.items.top.includes('かりゆし') ||
        recommendation.items.top.includes('バロン') ||
        recommendation.items.top.includes('フィリピニアナ') ||
        recommendation.items.top.includes('バティック'))
  );

  return (
    <section
      className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 sm:p-6 space-y-5"
      aria-label={`${dayLabel}のおすすめの服装`}
    >
      {/* Header + Gender / Style / Cold-Warm Switchers */}
      <div className="space-y-3">
        <div>
          <h2 className="font-display text-lg font-bold text-slate-900">
            {dayLabel}の服装アドバイス
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            気温・体感・風速・寒暖差（{recommendation.tempRangeDiff}℃）から提案
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {/* Interactive Gender Switcher */}
          <div
            className="inline-flex items-center p-1 rounded-2xl bg-sky-50/90 border border-sky-100"
            role="group"
            aria-label="性別の切替"
          >
            <button
              type="button"
              onClick={() => onChangeGender('male')}
              aria-pressed={gender === 'male'}
              className={`min-h-[38px] inline-flex items-center gap-1 px-3 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                gender === 'male'
                  ? 'bg-white text-sky-900 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <User className="w-3.5 h-3.5 text-sky-600" aria-hidden="true" />
              <span>男性</span>
            </button>
            <button
              type="button"
              onClick={() => onChangeGender('female')}
              aria-pressed={gender === 'female'}
              className={`min-h-[38px] inline-flex items-center gap-1 px-3 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                gender === 'female'
                  ? 'bg-white text-rose-800 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <User className="w-3.5 h-3.5 text-rose-500" aria-hidden="true" />
              <span>女性</span>
            </button>
          </div>

          {/* Interactive Style Mode Segmented Control */}
          <div
            className="inline-flex items-center p-1 rounded-2xl bg-sky-50/90 border border-sky-100"
            role="group"
            aria-label="服装のスタイル切替"
          >
            <button
              type="button"
              onClick={() => onChangeStyleMode('work')}
              aria-pressed={styleMode === 'work'}
              className={`min-h-[38px] inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                styleMode === 'work'
                  ? 'bg-white text-sky-900 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Briefcase className="w-3.5 h-3.5" aria-hidden="true" />
              <span>仕事（きれいめ）</span>
            </button>
            <button
              type="button"
              onClick={() => onChangeStyleMode('casual')}
              aria-pressed={styleMode === 'casual'}
              className={`min-h-[38px] inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                styleMode === 'casual'
                  ? 'bg-white text-sky-900 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Shirt className="w-3.5 h-3.5" aria-hidden="true" />
              <span>休日（カジュアル）</span>
            </button>
          </div>

          {/* Interactive Temperature Sensitivity Segmented Control */}
          <div
            className="inline-flex items-center p-1 rounded-2xl bg-sky-50/90 border border-sky-100"
            role="group"
            aria-label="体感タイプの切替"
          >
            <button
              type="button"
              onClick={() => onChangeSensitivity('cold')}
              aria-pressed={sensitivity === 'cold'}
              className={`min-h-[38px] inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                sensitivity === 'cold'
                  ? 'bg-white text-sky-800 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Snowflake className="w-3.5 h-3.5 text-sky-500" aria-hidden="true" />
              <span>寒がり</span>
            </button>
            <button
              type="button"
              onClick={() => onChangeSensitivity('normal')}
              aria-pressed={sensitivity === 'normal'}
              className={`min-h-[38px] inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                sensitivity === 'normal'
                  ? 'bg-white text-slate-900 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Thermometer className="w-3.5 h-3.5 text-emerald-600" aria-hidden="true" />
              <span>標準</span>
            </button>
            <button
              type="button"
              onClick={() => onChangeSensitivity('warm')}
              aria-pressed={sensitivity === 'warm'}
              className={`min-h-[38px] inline-flex items-center gap-1 px-2.5 py-1.5 rounded-xl text-xs font-semibold transition whitespace-nowrap shrink-0 ${
                sensitivity === 'warm'
                  ? 'bg-white text-amber-800 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Flame className="w-3.5 h-3.5 text-amber-500" aria-hidden="true" />
              <span>暑がり</span>
            </button>
          </div>
        </div>
      </div>

      {/* Outerwear Necessity Callout (clean hairline border, no thick left bar) */}
      <div className={`rounded-2xl border p-4 ${outerwearTone}`}>
        <div className="flex items-start gap-3">
          <CheckCircle2 className="w-5 h-5 text-sky-600 shrink-0 mt-0.5" aria-hidden="true" />
          <div>
            <div className="text-xs font-medium text-sky-800">上着の必要性</div>
            <div className="font-display text-base font-bold mt-0.5">
              {recommendation.outerwearLabel}
            </div>
            <p className="text-xs sm:text-sm text-slate-700 leading-relaxed mt-1">
              {recommendation.outerwearReason}
            </p>
          </div>
        </div>
      </div>

      {/* Regional Business / Formal Attire Note (when applicable) */}
      {recommendation.localStyleNote && (
        <div className="rounded-2xl bg-sky-50/55 border border-sky-200/75 p-4">
          <div className="flex items-start gap-2.5">
            <Globe className="w-4 h-4 text-sky-600 shrink-0 mt-0.5" aria-hidden="true" />
            <div>
              <div className="text-xs font-bold text-sky-900">
                {recommendation.localStyleNote.title}
              </div>
              <p className="text-xs text-slate-700 leading-relaxed mt-1">
                {recommendation.localStyleNote.detail}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Recommended Outfit Summary + Silhouette */}
      <div className="flex flex-col sm:flex-row items-start gap-4 pt-1">
        <OutfitIllustration
          tier={recommendation.clothingTier}
          styleMode={styleMode}
          gender={gender}
          rainy={isRainy}
          regionalFormal={isRegionalFormal}
        />

        <div className="flex-1 min-w-0 space-y-3">
          <div>
            <div className="flex items-center gap-1.5 text-xs font-medium text-sky-700">
              <Sparkles className="w-3.5 h-3.5 text-amber-500" aria-hidden="true" />
              <span>
                おすすめの服装（{gender === 'male' ? '男性' : '女性'} ·{' '}
                {styleMode === 'work' ? 'きれいめ' : 'カジュアル'}）
              </span>
            </div>
            <h3 className="font-display text-base sm:text-lg font-bold text-slate-900 mt-1">
              {recommendation.headline}
            </h3>
            <p className="text-sm text-slate-600 leading-relaxed mt-1">{recommendation.summary}</p>
          </div>

          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-2 pt-2 border-t border-slate-100 text-xs sm:text-sm">
            <div>
              <dt className="text-slate-400 text-[11px]">アウター</dt>
              <dd className="font-medium text-slate-800 mt-0.5">{recommendation.items.outerwear}</dd>
            </div>
            <div>
              <dt className="text-slate-400 text-[11px]">トップス</dt>
              <dd className="font-medium text-slate-800 mt-0.5">{recommendation.items.top}</dd>
            </div>
            <div>
              <dt className="text-slate-400 text-[11px]">ボトムス</dt>
              <dd className="font-medium text-slate-800 mt-0.5">{recommendation.items.bottom}</dd>
            </div>
            <div>
              <dt className="text-slate-400 text-[11px]">足元・持ち物</dt>
              <dd className="font-medium text-slate-800 mt-0.5">
                {recommendation.items.shoes} · {recommendation.items.extra}
              </dd>
            </div>
          </dl>
        </div>
      </div>

      {/* Morning / Noon / Evening / Night Outfit Guide */}
      <div className="pt-4 border-t border-slate-100">
        <h3 className="font-display text-sm font-bold text-slate-900 mb-3">
          朝・昼・夕・夜の服装目安
        </h3>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
          {recommendation.timeSlots.map((slot) => (
            <div
              key={slot.period}
              className="rounded-2xl bg-sky-50/45 border border-sky-100/90 p-3 flex flex-col justify-between"
            >
              <div>
                <div className="flex items-center justify-between gap-1">
                  <div className="text-xs font-bold text-slate-900">
                    {slot.period}
                    <span className="font-normal text-slate-500 ml-1 tabular-nums">
                      {slot.timeRange}
                    </span>
                  </div>
                  <WeatherIllustration weatherCode={slot.weatherCode} size="sm" />
                </div>

                <div className="mt-1 flex items-baseline gap-1.5 tabular-nums">
                  <span className="text-lg font-bold text-slate-900">{slot.temp}°</span>
                  <span className="text-[11px] text-slate-500">体感 {slot.apparentTemp}°</span>
                </div>
              </div>

              <div className="mt-2.5 pt-2 border-t border-sky-100/80 space-y-1">
                <div className="text-[11px] font-semibold text-sky-800">
                  上着：{slot.outerwearNeed}
                </div>
                <div className="text-xs font-semibold text-slate-800 leading-snug">
                  {slot.keyItem}
                </div>
                <p className="text-[11px] text-slate-600 leading-snug">{slot.clothingTip}</p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};
