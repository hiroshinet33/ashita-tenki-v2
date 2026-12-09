import React, {useCallback, useEffect, useMemo, useState} from 'react';
import {
  ArrowDownRight,
  ArrowRight,
  ArrowUpRight,
  ChevronDown,
  Droplets,
  LocateFixed,
  MapPin,
  RefreshCw,
  Star,
  Thermometer,
  Wind,
} from 'lucide-react';
import {HourlyTempChart} from './components/HourlyTempChart';
import {LifeIndicesSection} from './components/LifeIndicesSection';
import {LocationPickerModal} from './components/LocationPickerModal';
import {OfflineIndicator} from './components/OfflineIndicator';
import {OutfitAdvisorCard} from './components/OutfitAdvisorCard';
import {PWAInstallButton} from './components/PWAInstallButton';
import {RainRadarCard} from './components/RainRadarCard';
import {SevenDayForecast, formatDayLabel} from './components/SevenDayForecast';
import {WeatherIllustration} from './components/WeatherIllustration';
import {
  DEFAULT_LOCATION,
  MAJOR_CITIES,
  fetchWeatherForecast,
  loadCachedForecast,
  loadFavorites,
  loadOutfitGender,
  loadStyleMode,
  loadTempSensitivity,
  reverseGeocodeJapanese,
  saveFavorites,
  saveOutfitGender,
  saveStyleMode,
  saveTempSensitivity,
} from './services/weatherApi';
import {
  OutfitGender,
  OutfitStyleMode,
  TempSensitivity,
  WeatherForecastData,
  WeatherLocation,
} from './types/weather';
import {
  buildDayComparison,
  buildOutfitRecommendation,
  computeLifeIndices,
} from './utils/outfitEngine';
import {getWeatherCodeInfo, isRainyOrSnowyCode} from './utils/weatherCodes';

type DayTabView = 'today' | 'tomorrow' | 'dayAfter' | 'weekly';

export default function App() {
  const [forecast, setForecast] = useState<WeatherForecastData | null>(() => loadCachedForecast());
  const [activeLocation, setActiveLocation] = useState<WeatherLocation>(
    () => loadCachedForecast()?.location ?? DEFAULT_LOCATION
  );
  // Default view is Tomorrow ("明日" = index 1)
  const [selectedDayIndex, setSelectedDayIndex] = useState<number>(1);
  const [activeTab, setActiveTab] = useState<DayTabView>('tomorrow');
  const [styleMode, setStyleMode] = useState<OutfitStyleMode>(() => loadStyleMode());
  const [gender, setGender] = useState<OutfitGender>(() => loadOutfitGender());
  const [sensitivity, setSensitivity] = useState<TempSensitivity>(() => loadTempSensitivity());
  const [favorites, setFavorites] = useState<WeatherLocation[]>(() => loadFavorites());

  const [loading, setLoading] = useState<boolean>(() => !loadCachedForecast());
  const [refreshing, setRefreshing] = useState<boolean>(false);
  const [isLocating, setIsLocating] = useState<boolean>(false);
  const [geoNotice, setGeoNotice] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [locationModalOpen, setLocationModalOpen] = useState<boolean>(false);
  const [guideModalOpen, setGuideModalOpen] = useState<boolean>(false);

  const loadForecastForLocation = useCallback(async (loc: WeatherLocation, silent = false) => {
    if (!silent) setLoading(true);
    setRefreshing(true);
    setErrorMsg(null);
    setActiveLocation(loc);
    try {
      const data = await fetchWeatherForecast(loc);
      setForecast(data);
    } catch (err) {
      const cached = loadCachedForecast();
      if (cached) {
        setForecast(cached);
        setErrorMsg('最新の予報を取得できなかったため、保存済みのデータを表示しています。');
      } else {
        setErrorMsg(
          err instanceof Error ? err.message : '天気データの取得中にエラーが発生しました。'
        );
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  const requestGeolocationAndLoad = useCallback(
    (isInitialBoot = false) => {
      if (typeof navigator === 'undefined' || !navigator.geolocation) {
        if (isInitialBoot) {
          setGeoNotice('お使いの環境では位置情報が利用できないため、東京の天気を表示しています。');
          void loadForecastForLocation(DEFAULT_LOCATION, Boolean(forecast));
        } else {
          setGeoNotice('このブラウザでは位置情報機能に対応していません。都市検索から選択してください。');
        }
        return;
      }

      setIsLocating(true);
      setGeoNotice(null);

      navigator.geolocation.getCurrentPosition(
        async (pos) => {
          const {latitude, longitude} = pos.coords;
          const place = await reverseGeocodeJapanese(latitude, longitude);
          const geoLoc: WeatherLocation = {
            id: `geo-${latitude.toFixed(2)}-${longitude.toFixed(2)}`,
            name: place.name,
            region: place.region,
            latitude,
            longitude,
            isCurrentLocation: true,
          };
          setIsLocating(false);
          setGeoNotice(null);
          await loadForecastForLocation(geoLoc, Boolean(forecast));
        },
        () => {
          setIsLocating(false);
          if (isInitialBoot) {
            setGeoNotice('位置情報の取得をスキップしたため、東京の天気を表示しています。');
            void loadForecastForLocation(DEFAULT_LOCATION, Boolean(forecast));
          } else {
            setGeoNotice('現在地を取得できませんでした。ブラウザの位置情報許可をご確認ください。');
          }
        },
        {
          enableHighAccuracy: false,
          timeout: 7000,
          maximumAge: 300000,
        }
      );
    },
    [forecast, loadForecastForLocation]
  );

  // Initial launch: apply deep-link parameters if opened from a shortcut/widget, otherwise auto-request geolocation
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const dayParam = params.get('day');
    if (dayParam === 'today') {
      setActiveTab('today');
      setSelectedDayIndex(0);
    } else if (dayParam === 'tomorrow') {
      setActiveTab('tomorrow');
      setSelectedDayIndex(1);
    } else if (dayParam === 'dayAfter') {
      setActiveTab('dayAfter');
      setSelectedDayIndex(2);
    } else if (dayParam === 'weekly') {
      setActiveTab('weekly');
    }

    const cityParam = params.get('city');
    const matchedCity = cityParam
      ? MAJOR_CITIES.find((c) => c.id === cityParam || c.name === cityParam)
      : undefined;

    if (matchedCity) {
      void loadForecastForLocation(matchedCity, Boolean(forecast));
    } else {
      requestGeolocationAndLoad(true);
    }
    // Run once on mount
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleSelectDayTab = (tab: DayTabView) => {
    setActiveTab(tab);
    if (tab === 'today') setSelectedDayIndex(0);
    else if (tab === 'tomorrow') setSelectedDayIndex(1);
    else if (tab === 'dayAfter') setSelectedDayIndex(2);
  };

  const handleSelectDayFromSevenDay = (index: number) => {
    setSelectedDayIndex(index);
    if (index === 0) setActiveTab('today');
    else if (index === 1) setActiveTab('tomorrow');
    else if (index === 2) setActiveTab('dayAfter');
    else setActiveTab('weekly');
  };

  const handleChangeStyleMode = (mode: OutfitStyleMode) => {
    setStyleMode(mode);
    saveStyleMode(mode);
  };

  const handleChangeGender = (next: OutfitGender) => {
    setGender(next);
    saveOutfitGender(next);
  };

  const handleChangeSensitivity = (next: TempSensitivity) => {
    setSensitivity(next);
    saveTempSensitivity(next);
  };

  const handleToggleFavorite = (loc: WeatherLocation) => {
    setFavorites((prev) => {
      const exists = prev.some(
        (f) =>
          f.id === loc.id ||
          (Math.abs(f.latitude - loc.latitude) < 0.02 &&
            Math.abs(f.longitude - loc.longitude) < 0.02)
      );
      const next = exists
        ? prev.filter(
            (f) =>
              f.id !== loc.id &&
              !(
                Math.abs(f.latitude - loc.latitude) < 0.02 &&
                Math.abs(f.longitude - loc.longitude) < 0.02
              )
          )
        : [{...loc, isCurrentLocation: false}, ...prev];
      saveFavorites(next);
      return next;
    });
  };

  const isCurrentFavorite = useMemo(() => {
    return favorites.some(
      (f) =>
        f.id === activeLocation.id ||
        (Math.abs(f.latitude - activeLocation.latitude) < 0.02 &&
          Math.abs(f.longitude - activeLocation.longitude) < 0.02)
    );
  }, [favorites, activeLocation]);

  const selectedDay = forecast?.days[selectedDayIndex] ?? forecast?.days[0];
  const dayLabelInfo = selectedDay
    ? formatDayLabel(selectedDay.date, selectedDayIndex)
    : {short: '明日', full: '明日', weekday: ''};
  const weatherInfo = selectedDay ? getWeatherCodeInfo(selectedDay.weatherCode) : null;

  const outfitAdvice = useMemo(() => {
    if (!selectedDay) return null;
    return buildOutfitRecommendation(selectedDay, styleMode, sensitivity, gender, activeLocation);
  }, [selectedDay, styleMode, sensitivity, gender, activeLocation]);

  const lifeIndices = useMemo(() => {
    if (!selectedDay) return null;
    return computeLifeIndices(selectedDay);
  }, [selectedDay]);

  const dayComparison = useMemo(() => {
    if (!selectedDay || !forecast?.days) return null;
    return buildDayComparison(
      selectedDay,
      selectedDayIndex,
      forecast.days,
      forecast.yesterday
    );
  }, [selectedDay, selectedDayIndex, forecast?.days, forecast?.yesterday]);

  const heroAtmosphereClass = useMemo(() => {
    if (!weatherInfo) return 'from-sky-100 via-white to-amber-50/70';
    switch (weatherInfo.atmosphere) {
      case 'sunny':
        return 'from-sky-100/95 via-[#F7FBFF] to-amber-50/90';
      case 'partly':
        return 'from-sky-100/90 via-white to-amber-50/60';
      case 'cloudy':
        return 'from-slate-100/90 via-sky-50/60 to-white';
      case 'rainy':
        return 'from-sky-100/80 via-slate-50 to-indigo-50/50';
      case 'snowy':
        return 'from-sky-50 via-white to-slate-100/80';
    }
  }, [weatherInfo]);

  const updatedTimeText = useMemo(() => {
    if (!forecast?.updatedAt) return '';
    const d = new Date(forecast.updatedAt);
    if (Number.isNaN(d.getTime())) return '';
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')} 更新`;
  }, [forecast?.updatedAt]);

  return (
    <div className="min-h-screen bg-[#F7FAFD] text-slate-900 flex flex-col">
      {/* Soft top sky ambiance */}
      <div
        className="pointer-events-none fixed inset-x-0 top-0 h-72 bg-gradient-to-b from-sky-100/70 via-sky-50/35 to-transparent -z-10"
        aria-hidden="true"
      />

      {/* Compact Sticky Top Header (< 15% mobile height) */}
      <header className="sticky top-0 z-30 pt-safe bg-white/85 backdrop-blur-md border-b border-sky-100/80">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-14 flex items-center justify-between gap-3">
          {/* Brand */}
          <div className="flex items-center gap-2 shrink-0">
            <img
              src="/icon.svg"
              alt=""
              className="w-7 h-7 rounded-lg shadow-xs"
              referrerPolicy="no-referrer"
            />
            <span className="font-display text-base sm:text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap">
              何着る天気
            </span>
          </div>

          {/* Interactive Location Selector & Actions */}
          <div className="flex items-center gap-1.5 sm:gap-2 min-w-0">
            <button
              type="button"
              onClick={() => setLocationModalOpen(true)}
              className="min-h-[40px] max-w-[190px] sm:max-w-[260px] inline-flex items-center gap-1.5 rounded-xl bg-sky-50/90 border border-sky-200/80 px-3 py-1.5 text-sm font-semibold text-sky-950 hover:bg-sky-100 transition"
            >
              {activeLocation.isCurrentLocation ? (
                <LocateFixed className="w-3.5 h-3.5 text-sky-600 shrink-0" aria-hidden="true" />
              ) : (
                <MapPin className="w-3.5 h-3.5 text-sky-600 shrink-0" aria-hidden="true" />
              )}
              <span className="truncate">{activeLocation.name}</span>
              <ChevronDown className="w-3.5 h-3.5 text-sky-600 shrink-0" aria-hidden="true" />
            </button>

            <button
              type="button"
              onClick={() => handleToggleFavorite(activeLocation)}
              className="min-w-[40px] min-h-[40px] hidden sm:inline-flex items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 hover:text-amber-500 hover:border-amber-200 transition"
              aria-label={isCurrentFavorite ? 'お気に入りから削除' : 'お気に入りに登録'}
              title={isCurrentFavorite ? 'お気に入り登録済み' : 'お気に入りに追加'}
            >
              <Star
                className={`w-4 h-4 ${isCurrentFavorite ? 'fill-amber-400 text-amber-400' : ''}`}
              />
            </button>

            <PWAInstallButton
              location={activeLocation}
              externalGuideOpen={guideModalOpen}
              onCloseExternalGuide={() => setGuideModalOpen(false)}
            />
          </div>
        </div>
      </header>

      <main className="flex-1 max-w-6xl w-full mx-auto px-4 sm:px-6 py-5 sm:py-7 pb-12 space-y-5">
        {/* Location Status / Error Notice */}
        {(geoNotice || errorMsg || isLocating) && (
          <div
            role="status"
            className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-white border border-sky-100 px-4 py-2.5 text-xs text-slate-700"
          >
            <span>
              {isLocating
                ? '現在地を確認しています…'
                : errorMsg || geoNotice}
            </span>
            <div className="flex items-center gap-3 shrink-0">
              {!isLocating && (
                <button
                  type="button"
                  onClick={() => requestGeolocationAndLoad(false)}
                  className="font-semibold text-sky-700 hover:underline whitespace-nowrap"
                >
                  現在地を再取得
                </button>
              )}
              <button
                type="button"
                onClick={() => setLocationModalOpen(true)}
                className="font-semibold text-slate-700 hover:underline whitespace-nowrap"
              >
                都市を選ぶ
              </button>
            </div>
          </div>
        )}

        {/* Day Switcher Bar + Quick Favorite Chips */}
        <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3">
          {/* Primary Segmented Day Selector */}
          <nav
            className="inline-flex items-center p-1 rounded-2xl bg-sky-100/70 border border-sky-200/60 self-start overflow-x-auto max-w-full"
            aria-label="予報日の切り替え"
          >
            {(
              [
                {key: 'today', label: '今日'},
                {key: 'tomorrow', label: '明日'},
                {key: 'dayAfter', label: '明後日'},
                {key: 'weekly', label: '7日間予報'},
              ] as const
            ).map((tab) => {
              const active = activeTab === tab.key;
              return (
                <button
                  key={tab.key}
                  type="button"
                  onClick={() => handleSelectDayTab(tab.key)}
                  aria-current={active ? 'page' : undefined}
                  className={`min-h-[40px] px-4 py-1.5 rounded-xl text-sm font-semibold transition whitespace-nowrap shrink-0 ${
                    active
                      ? 'bg-white text-sky-900 shadow-xs'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {tab.label}
                </button>
              );
            })}
          </nav>

          {/* Quick Favorite / Major City Switcher */}
          <div className="flex items-center gap-1.5 overflow-x-auto pb-0.5">
            {(favorites.length > 0 ? favorites : MAJOR_CITIES.slice(0, 4))
              .slice(0, 5)
              .map((city) => {
                const isSelected =
                  !activeLocation.isCurrentLocation && activeLocation.id === city.id;
                return (
                  <button
                    key={city.id}
                    type="button"
                    onClick={() => void loadForecastForLocation(city, Boolean(forecast))}
                    className={`min-h-[36px] px-3 py-1.5 rounded-xl text-xs font-medium border transition whitespace-nowrap shrink-0 ${
                      isSelected
                        ? 'bg-sky-600 text-white border-sky-600'
                        : 'bg-white text-slate-600 border-slate-200 hover:border-sky-300 hover:text-sky-800'
                    }`}
                  >
                    {city.name}
                  </button>
                );
              })}
            <button
              type="button"
              onClick={() => void loadForecastForLocation(activeLocation, true)}
              disabled={refreshing}
              className="min-w-[36px] min-h-[36px] inline-flex items-center justify-center rounded-xl bg-white border border-slate-200 text-slate-500 hover:text-sky-700 hover:border-sky-300 transition shrink-0"
              aria-label="予報を更新"
              title="最新の予報に更新"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin' : ''}`} />
            </button>
          </div>
        </div>

        {/* Loading Skeleton */}
        {loading && !forecast ? (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 animate-pulse">
            <div className="lg:col-span-6 space-y-5">
              <div className="h-64 rounded-3xl bg-white border border-sky-100" />
              <div className="h-80 rounded-3xl bg-white border border-sky-100" />
            </div>
            <div className="lg:col-span-6 space-y-5">
              <div className="h-64 rounded-3xl bg-white border border-sky-100" />
              <div className="h-44 rounded-3xl bg-white border border-sky-100" />
            </div>
          </div>
        ) : selectedDay && weatherInfo && outfitAdvice && lifeIndices ? (
          activeTab === 'weekly' ? (
            /* 7-Day Focused Overview + Selected Day Summary */
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
              <div className="lg:col-span-7">
                <SevenDayForecast
                  days={forecast!.days}
                  selectedDayIndex={selectedDayIndex}
                  onSelectDay={handleSelectDayFromSevenDay}
                  expanded
                />
              </div>
              <div className="lg:col-span-5 space-y-5">
                <OutfitAdvisorCard
                  recommendation={outfitAdvice}
                  styleMode={styleMode}
                  onChangeStyleMode={handleChangeStyleMode}
                  gender={gender}
                  onChangeGender={handleChangeGender}
                  sensitivity={sensitivity}
                  onChangeSensitivity={handleChangeSensitivity}
                  isRainy={
                    selectedDay.precipitationProbabilityMax >= 40 ||
                    isRainyOrSnowyCode(selectedDay.weatherCode)
                  }
                  dayLabel={dayLabelInfo.short}
                />
              </div>
            </div>
          ) : (
            /* Main Two-Column Responsive Layout (Tomorrow default / Today / Day After) */
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
              {/* Left Column: Hero Weather + Outfit Advisor */}
              <div className="lg:col-span-6 space-y-5">
                {/* Hero Weather Card */}
                <section
                  className={`rounded-3xl bg-gradient-to-br ${heroAtmosphereClass} border border-sky-100 shadow-sm shadow-sky-950/[0.04] p-5 sm:p-7`}
                  aria-label={`${dayLabelInfo.full}の天気概要`}
                >
                  {/* Unboxed quiet metadata header */}
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
                    <div className="flex items-center gap-2 font-medium">
                      <span className="font-bold text-sky-800">{dayLabelInfo.full}</span>
                      <span aria-hidden="true">·</span>
                      <span>
                        {activeLocation.name}
                        {activeLocation.region ? `（${activeLocation.region}）` : ''}
                      </span>
                    </div>
                    {updatedTimeText && (
                      <span className="text-slate-400 tabular-nums">{updatedTimeText}</span>
                    )}
                  </div>

                  {/* Hero Illustration + Temperature Readout */}
                  <div className="mt-4 flex items-center justify-between gap-4">
                    <div>
                      <div className="font-display text-2xl sm:text-3xl font-bold text-slate-900">
                        {weatherInfo.label}
                      </div>
                      <div className="mt-2 flex items-baseline gap-3 tabular-nums">
                        <div className="flex items-baseline gap-1">
                          <span className="text-xs font-medium text-slate-500">最高</span>
                          <span className="font-display text-4xl sm:text-5xl font-bold text-slate-900">
                            {selectedDay.tempMax}°
                          </span>
                        </div>
                        <span className="text-slate-300 text-2xl font-light">/</span>
                        <div className="flex items-baseline gap-1">
                          <span className="text-xs font-medium text-slate-500">最低</span>
                          <span className="font-display text-2xl sm:text-3xl font-bold text-sky-700">
                            {selectedDay.tempMin}°
                          </span>
                        </div>
                      </div>
                      {selectedDayIndex === 0 && forecast?.current && (
                        <p className="mt-2 text-xs text-slate-600 tabular-nums">
                          現在の気温 {forecast.current.temperature}°C · 体感 {forecast.current.apparentTemperature}°C
                        </p>
                      )}
                    </div>

                    <WeatherIllustration weatherCode={selectedDay.weatherCode} size="hero" />
                  </div>

                  {/* 4-Metric Weather Strip */}
                  <div className="mt-6 pt-4 border-t border-sky-200/60 grid grid-cols-2 sm:grid-cols-4 gap-3">
                    <div>
                      <div className="flex items-center gap-1 text-[11px] text-slate-500">
                        <Thermometer className="w-3.5 h-3.5 text-amber-500" aria-hidden="true" />
                        <span>体感温度</span>
                      </div>
                      <div className="text-sm font-bold text-slate-900 mt-0.5 tabular-nums">
                        {selectedDay.apparentTempMin}° 〜 {selectedDay.apparentTempMax}°
                      </div>
                    </div>
                    <div>
                      <div className="flex items-center gap-1 text-[11px] text-slate-500">
                        <Wind className="w-3.5 h-3.5 text-sky-500" aria-hidden="true" />
                        <span>最大風速</span>
                      </div>
                      <div className="text-sm font-bold text-slate-900 mt-0.5 tabular-nums">
                        {selectedDay.windSpeedMax} m/s
                      </div>
                    </div>
                    <div>
                      <div className="flex items-center gap-1 text-[11px] text-slate-500">
                        <span>寒暖差</span>
                      </div>
                      <div className="text-sm font-bold text-slate-900 mt-0.5 tabular-nums">
                        {outfitAdvice.tempRangeDiff}℃
                      </div>
                    </div>
                    <div>
                      <div className="flex items-center gap-1 text-[11px] text-slate-500">
                        <Droplets className="w-3.5 h-3.5 text-sky-600" aria-hidden="true" />
                        <span>降水確率</span>
                      </div>
                      <div className="text-sm font-bold text-slate-900 mt-0.5 tabular-nums">
                        {selectedDay.precipitationProbabilityMax}%
                      </div>
                    </div>
                  </div>

                  {/* Yesterday / Previous-Day Feeling Comparison */}
                  {dayComparison && (
                    <div className="mt-4 rounded-2xl bg-white/80 border border-sky-100/90 p-3.5 sm:p-4">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          {dayComparison.maxTempDiff <= -2 ? (
                            <ArrowDownRight
                              className="w-4 h-4 text-sky-600 shrink-0"
                              aria-hidden="true"
                            />
                          ) : dayComparison.maxTempDiff >= 2 ? (
                            <ArrowUpRight
                              className="w-4 h-4 text-amber-500 shrink-0"
                              aria-hidden="true"
                            />
                          ) : (
                            <ArrowRight
                              className="w-4 h-4 text-emerald-600 shrink-0"
                              aria-hidden="true"
                            />
                          )}
                          <span className="font-display text-sm sm:text-base font-bold text-slate-900">
                            {dayComparison.verdictLabel}
                          </span>
                        </div>

                        <div className="text-xs font-semibold text-slate-700 tabular-nums">
                          最高 {dayComparison.maxTempDiff > 0 ? `+${dayComparison.maxTempDiff}` : dayComparison.maxTempDiff}℃
                          <span aria-hidden="true" className="mx-1.5 text-slate-300">
                            ·
                          </span>
                          最低 {dayComparison.minTempDiff > 0 ? `+${dayComparison.minTempDiff}` : dayComparison.minTempDiff}℃
                        </div>
                      </div>

                      <p className="mt-1.5 text-xs text-slate-600 leading-relaxed">
                        {dayComparison.adviceText}
                      </p>

                      {dayComparison.yesterdayDiffSummary && (
                        <p className="mt-1 text-[11px] text-sky-800 font-medium tabular-nums">
                          ※ {dayComparison.yesterdayDiffSummary}
                        </p>
                      )}
                    </div>
                  )}
                </section>

                {/* Outfit Recommendation Card */}
                <OutfitAdvisorCard
                  recommendation={outfitAdvice}
                  styleMode={styleMode}
                  onChangeStyleMode={handleChangeStyleMode}
                  gender={gender}
                  onChangeGender={handleChangeGender}
                  sensitivity={sensitivity}
                  onChangeSensitivity={handleChangeSensitivity}
                  isRainy={
                    selectedDay.precipitationProbabilityMax >= 40 ||
                    isRainyOrSnowyCode(selectedDay.weatherCode)
                  }
                  dayLabel={dayLabelInfo.short}
                />
              </div>

              {/* Right Column: Hourly Temperature Chart + Life Indices + Rain Radar + 7-Day Forecast */}
              <div className="lg:col-span-6 space-y-5">
                <HourlyTempChart hourly={selectedDay.hourly} />

                <LifeIndicesSection indices={lifeIndices} dayLabel={dayLabelInfo.short} />

                {activeTab === 'today' && <RainRadarCard location={activeLocation} />}

                <SevenDayForecast
                  days={forecast!.days}
                  selectedDayIndex={selectedDayIndex}
                  onSelectDay={handleSelectDayFromSevenDay}
                />

                {activeTab !== 'today' && <RainRadarCard location={activeLocation} />}
              </div>
            </div>
          )
        ) : (
          <div className="rounded-3xl bg-white border border-sky-100 p-8 text-center">
            <p className="text-sm text-slate-600">
              天気データを取得できませんでした。通信環境をご確認のうえ再試行してください。
            </p>
            <button
              type="button"
              onClick={() => void loadForecastForLocation(activeLocation)}
              className="mt-4 min-h-[44px] px-5 py-2 rounded-2xl bg-sky-600 text-sm font-semibold text-white hover:bg-sky-700 transition"
            >
              再読み込み
            </button>
          </div>
        )}
      </main>

      <footer className="border-t border-sky-100/80 bg-white/60 py-5 px-4 text-center text-xs text-slate-500">
        <div className="max-w-6xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>何着る天気 · 気象データ提供: Open-Meteo</span>
          <button
            type="button"
            onClick={() => setGuideModalOpen(true)}
            className="text-sky-700 font-medium hover:underline py-1"
          >
            iPhoneホーム画面追加・ウィジェット設定方法を見る
          </button>
        </div>
      </footer>

      <LocationPickerModal
        isOpen={locationModalOpen}
        onClose={() => setLocationModalOpen(false)}
        currentLocation={activeLocation}
        favorites={favorites}
        onSelectLocation={(loc) => void loadForecastForLocation(loc, Boolean(forecast))}
        onToggleFavorite={handleToggleFavorite}
        onRequestGeolocation={() => requestGeolocationAndLoad(false)}
        isLocating={isLocating}
      />

      <OfflineIndicator />
    </div>
  );
}
