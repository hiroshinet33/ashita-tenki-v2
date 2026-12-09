import React from 'react';
import {Droplets} from 'lucide-react';
import {DailyWeatherSummary} from '../types/weather';
import {getWeatherCodeInfo} from '../utils/weatherCodes';
import {WeatherIllustration} from './WeatherIllustration';

interface SevenDayForecastProps {
  days: DailyWeatherSummary[];
  selectedDayIndex: number;
  onSelectDay: (index: number) => void;
  expanded?: boolean;
}

const WEEKDAYS_JA = ['日', '月', '火', '水', '木', '金', '土'];

export function formatDayLabel(dateStr: string, index: number): {short: string; full: string; weekday: string} {
  const [y, m, d] = dateStr.split('-').map(Number);
  const dateObj = new Date(y, (m || 1) - 1, d || 1);
  const wd = WEEKDAYS_JA[dateObj.getDay()] ?? '';
  const dateText = `${m}/${d}(${wd})`;
  if (index === 0) return {short: '今日', full: `今日 · ${m}月${d}日(${wd})`, weekday: dateText};
  if (index === 1) return {short: '明日', full: `明日 · ${m}月${d}日(${wd})`, weekday: dateText};
  if (index === 2) return {short: '明後日', full: `明後日 · ${m}月${d}日(${wd})`, weekday: dateText};
  return {short: dateText, full: `${m}月${d}日(${wd})`, weekday: dateText};
}

export const SevenDayForecast: React.FC<SevenDayForecastProps> = ({
  days,
  selectedDayIndex,
  onSelectDay,
  expanded = false,
}) => {
  if (days.length === 0) return null;

  const weekMin = Math.min(...days.map((d) => d.tempMin));
  const weekMax = Math.max(...days.map((d) => d.tempMax));
  const totalSpan = Math.max(1, weekMax - weekMin);

  return (
    <section
      className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-4 sm:p-6 overflow-hidden"
      aria-label="7日間予報"
    >
      <div className="flex items-center justify-between gap-2 mb-3">
        <div>
          <h2 className="font-display text-base sm:text-lg font-bold text-slate-900">
            7日間の天気と気温
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            気になる日をタップすると服装と時間別予報に切り替わります
          </p>
        </div>
      </div>

      <div className="divide-y divide-slate-100">
        {days.map((day, idx) => {
          const info = getWeatherCodeInfo(day.weatherCode);
          const labels = formatDayLabel(day.date, idx);
          const isSelected = idx === selectedDayIndex;

          const leftPercent = ((day.tempMin - weekMin) / totalSpan) * 100;
          const widthPercent = Math.max(8, ((day.tempMax - day.tempMin) / totalSpan) * 100);

          return (
            <button
              key={day.date}
              type="button"
              onClick={() => onSelectDay(idx)}
              className={`w-full min-h-[56px] flex items-center gap-2 sm:gap-3.5 px-2 sm:px-3 py-2.5 rounded-2xl text-left transition ${
                isSelected
                  ? 'bg-sky-50/95 ring-1 ring-sky-200'
                  : 'hover:bg-slate-50/80'
              }`}
            >
              {/* Day Label */}
              <div className="w-[68px] sm:w-24 shrink-0">
                <div
                  className={`text-sm font-bold truncate ${
                    isSelected ? 'text-sky-900' : 'text-slate-800'
                  }`}
                >
                  {labels.short}
                </div>
                <div className="text-[11px] text-slate-400 tabular-nums truncate">
                  {idx <= 2 ? labels.weekday : info.shortLabel}
                </div>
              </div>

              {/* Weather Illustration + Short Label */}
              <div className="flex items-center gap-2 w-9 sm:w-28 shrink-0 justify-center sm:justify-start">
                <WeatherIllustration weatherCode={day.weatherCode} size="sm" />
                <span className="text-xs text-slate-600 truncate hidden sm:inline">
                  {info.shortLabel}
                </span>
              </div>

              {/* Precipitation probability */}
              <div className="w-11 sm:w-12 shrink-0 flex items-center gap-0.5 text-xs text-sky-600 tabular-nums">
                <Droplets className="w-3.5 h-3.5 shrink-0 opacity-75" aria-hidden="true" />
                <span>{day.precipitationProbabilityMax}%</span>
              </div>

              {/* Temperature Min / Bar / Max */}
              <div className="flex-1 flex items-center gap-1.5 sm:gap-2 min-w-0">
                <span className="w-6 sm:w-7 text-right text-xs font-medium text-sky-700 tabular-nums shrink-0">
                  {day.tempMin}°
                </span>
                <div className="flex-1 min-w-[36px] h-2 rounded-full bg-slate-100 relative overflow-hidden">
                  <div
                    className="absolute top-0 bottom-0 rounded-full bg-gradient-to-r from-sky-400 to-amber-400"
                    style={{
                      left: `${leftPercent}%`,
                      width: `${widthPercent}%`,
                    }}
                  />
                </div>
                <span className="w-6 sm:w-7 text-right text-xs font-bold text-slate-900 tabular-nums shrink-0">
                  {day.tempMax}°
                </span>
              </div>

              {expanded && (
                <div className="hidden md:block w-16 text-right text-xs text-slate-500 tabular-nums shrink-0">
                  風 {day.windSpeedMax}m/s
                </div>
              )}
            </button>
          );
        })}
      </div>
    </section>
  );
};
