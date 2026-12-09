import React, {useMemo, useState} from 'react';
import {HourlyWeatherPoint} from '../types/weather';
import {getWeatherCodeInfo} from '../utils/weatherCodes';
import {WeatherIllustration} from './WeatherIllustration';

interface HourlyTempChartProps {
  hourly: HourlyWeatherPoint[];
}

export const HourlyTempChart: React.FC<HourlyTempChartProps> = ({hourly}) => {
  const points = useMemo(() => {
    if (hourly.length === 0) return [];
    // Ensure sorted 0..23
    return [...hourly].sort((a, b) => a.hour - b.hour);
  }, [hourly]);

  const [selectedHour, setSelectedHour] = useState<number | null>(null);

  const activePoint = useMemo(() => {
    if (points.length === 0) return null;
    if (selectedHour !== null) {
      return points.find((p) => p.hour === selectedHour) ?? points[0];
    }
    return points.find((p) => p.hour === 12) ?? points[Math.floor(points.length / 2)];
  }, [points, selectedHour]);

  const chartData = useMemo(() => {
    if (points.length === 0) return null;
    const width = 640;
    const height = 186;
    const padX = 24;
    const padTop = 32;
    const padBottom = 38;
    const usableW = width - padX * 2;
    const usableH = height - padTop - padBottom;

    const allTemps = points.flatMap((p) => [p.temperature, p.apparentTemperature]);
    const rawMin = Math.min(...allTemps);
    const rawMax = Math.max(...allTemps);
    const minT = Math.floor(rawMin - 2);
    const maxT = Math.ceil(rawMax + 2);
    const span = Math.max(4, maxT - minT);

    const coords = points.map((p, idx) => {
      const x = padX + (idx / Math.max(1, points.length - 1)) * usableW;
      const y = padTop + ((maxT - p.temperature) / span) * usableH;
      const yApp = padTop + ((maxT - p.apparentTemperature) / span) * usableH;
      return {...p, x, y, yApp};
    });

    const buildSmoothPath = (pts: Array<{x: number; y: number}>) => {
      if (pts.length === 0) return '';
      if (pts.length === 1) return `M ${pts[0].x} ${pts[0].y}`;
      let d = `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)}`;
      for (let i = 0; i < pts.length - 1; i++) {
        const p0 = pts[i === 0 ? i : i - 1];
        const p1 = pts[i];
        const p2 = pts[i + 1];
        const p3 = pts[i + 2 < pts.length ? i + 2 : i + 1];
        const cp1x = p1.x + (p2.x - p0.x) / 6;
        const cp1y = p1.y + (p2.y - p0.y) / 6;
        const cp2x = p2.x - (p3.x - p1.x) / 6;
        const cp2y = p2.y - (p3.y - p1.y) / 6;
        d += ` C ${cp1x.toFixed(1)} ${cp1y.toFixed(1)}, ${cp2x.toFixed(1)} ${cp2y.toFixed(1)}, ${p2.x.toFixed(1)} ${p2.y.toFixed(1)}`;
      }
      return d;
    };

    const tempPath = buildSmoothPath(coords.map((c) => ({x: c.x, y: c.y})));
    const appPath = buildSmoothPath(coords.map((c) => ({x: c.x, y: c.yApp})));
    const baselineY = height - padBottom;
    const areaPath = `${tempPath} L ${coords[coords.length - 1].x.toFixed(1)} ${baselineY} L ${coords[0].x.toFixed(1)} ${baselineY} Z`;

    return {width, height, baselineY, coords, tempPath, appPath, areaPath};
  }, [points]);

  if (!chartData || !activePoint) {
    return (
      <div className="rounded-3xl bg-white border border-sky-100 p-5 text-sm text-slate-500">
        時間帯別のデータを読み込んでいます…
      </div>
    );
  }

  const activeInfo = getWeatherCodeInfo(activePoint.weatherCode);

  return (
    <section
      className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 sm:p-6"
      aria-label="時間帯別の気温推移"
    >
      <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
        <div>
          <h2 className="font-display text-base sm:text-lg font-bold text-slate-900">
            時間帯別の気温推移
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            実線: 気温 · 破線: 体感温度（タップで各時刻の詳細を確認）
          </p>
        </div>

        {/* Selected hour readout */}
        <div className="flex items-center gap-2.5 rounded-2xl bg-sky-50/80 border border-sky-100 px-3 py-1.5">
          <WeatherIllustration weatherCode={activePoint.weatherCode} size="sm" />
          <div className="text-xs leading-snug">
            <div className="font-semibold text-slate-800 tabular-nums">
              {activePoint.hour}時 · {activeInfo.shortLabel}
            </div>
            <div className="text-slate-600 tabular-nums">
              {activePoint.temperature}°C（体感 {activePoint.apparentTemperature}°C） · 降水 {activePoint.precipitationProbability}%
            </div>
          </div>
        </div>
      </div>

      {/* Responsive SVG Line & Area Chart */}
      <div className="w-full overflow-x-auto pb-1">
        <div className="min-w-[500px]">
          <svg
            viewBox={`0 0 ${chartData.width} ${chartData.height}`}
            className="w-full h-auto overflow-visible"
            role="img"
            aria-label="24時間の気温と体感温度の推移グラフ"
          >
            <defs>
              <linearGradient id="tempAreaGrad" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="#38BDF8" stopOpacity="0.28" />
                <stop offset="100%" stopColor="#38BDF8" stopOpacity="0.02" />
              </linearGradient>
            </defs>

            {/* Subtle daytime highlight band (09:00 - 17:00) */}
            {chartData.coords.length >= 18 && (
              <rect
                x={chartData.coords[9].x}
                y={18}
                width={chartData.coords[17].x - chartData.coords[9].x}
                height={chartData.baselineY - 18}
                rx="8"
                fill="#FEF9C3"
                opacity="0.26"
              />
            )}

            {/* Horizontal hairline grid */}
            <line
              x1={24}
              y1={chartData.baselineY}
              x2={chartData.width - 24}
              y2={chartData.baselineY}
              stroke="#E2E8F0"
              strokeWidth="1"
            />

            {/* Precipitation probability bars at base */}
            {chartData.coords.map((c) => {
              const barH = (c.precipitationProbability / 100) * 26;
              if (barH <= 0.5) return null;
              return (
                <rect
                  key={`rain-${c.hour}`}
                  x={c.x - 4}
                  y={chartData.baselineY - barH}
                  width={8}
                  height={barH}
                  rx={3}
                  fill="#0EA5E9"
                  opacity="0.22"
                />
              );
            })}

            {/* Area under temperature line */}
            <path d={chartData.areaPath} fill="url(#tempAreaGrad)" />

            {/* Apparent temperature dashed curve */}
            <path
              d={chartData.appPath}
              fill="none"
              stroke="#F59E0B"
              strokeWidth="1.75"
              strokeDasharray="4 4"
              opacity="0.75"
            />

            {/* Main temperature curve */}
            <path
              d={chartData.tempPath}
              fill="none"
              stroke="#0284C7"
              strokeWidth="2.8"
              strokeLinecap="round"
            />

            {/* Interactive markers every 3 hours + active point */}
            {chartData.coords.map((c) => {
              const isKeyHour = c.hour % 3 === 0;
              const isActive = activePoint.hour === c.hour;
              return (
                <g key={c.hour}>
                  {isActive && (
                    <line
                      x1={c.x}
                      y1={20}
                      x2={c.x}
                      y2={chartData.baselineY}
                      stroke="#0284C7"
                      strokeWidth="1.2"
                      strokeDasharray="3 3"
                      opacity="0.5"
                    />
                  )}
                  {(isKeyHour || isActive) && (
                    <circle
                      cx={c.x}
                      cy={c.y}
                      r={isActive ? 5.5 : 3.2}
                      fill={isActive ? '#F59E0B' : '#FFFFFF'}
                      stroke={isActive ? '#FFFFFF' : '#0284C7'}
                      strokeWidth={isActive ? 2.2 : 2}
                    />
                  )}
                  {(isKeyHour || isActive) && (
                    <text
                      x={c.x}
                      y={c.y - 10}
                      textAnchor="middle"
                      className="text-[11px] font-semibold fill-slate-700 tabular-nums"
                    >
                      {c.temperature}°
                    </text>
                  )}
                  {isKeyHour && (
                    <text
                      x={c.x}
                      y={chartData.baselineY + 18}
                      textAnchor="middle"
                      className={`text-[11px] tabular-nums ${
                        isActive ? 'fill-sky-700 font-bold' : 'fill-slate-400'
                      }`}
                    >
                      {c.hour}時
                    </text>
                  )}
                  {/* Wide transparent hit target for easy touch/click */}
                  <rect
                    x={c.x - 13}
                    y={12}
                    width={26}
                    height={chartData.height - 16}
                    fill="transparent"
                    className="cursor-pointer"
                    onClick={() => setSelectedHour(c.hour)}
                    onMouseEnter={() => setSelectedHour(c.hour)}
                  />
                </g>
              );
            })}
          </svg>
        </div>
      </div>

      {/* 3-hour quick scroll strip for rapid scanning */}
      <div className="mt-2 pt-3 border-t border-slate-100 grid grid-cols-4 sm:grid-cols-8 gap-1.5">
        {points
          .filter((p) => p.hour % 3 === 0)
          .map((p) => {
            const isSelected = activePoint.hour === p.hour;
            return (
              <button
                key={p.hour}
                type="button"
                onClick={() => setSelectedHour(p.hour)}
                className={`min-h-[44px] flex flex-col items-center justify-center py-1.5 px-1 rounded-xl text-xs transition-colors ${
                  isSelected
                    ? 'bg-sky-50 text-sky-900 border border-sky-200'
                    : 'hover:bg-slate-50 text-slate-600 border border-transparent'
                }`}
              >
                <span className="text-[11px] text-slate-500 tabular-nums">{p.hour}時</span>
                <span className="font-semibold text-slate-800 tabular-nums mt-0.5">{p.temperature}°</span>
                <span className="text-[10px] text-sky-600 tabular-nums">{p.precipitationProbability}%</span>
              </button>
            );
          })}
      </div>
    </section>
  );
};
