import React, {useEffect, useState} from 'react';
import {LocateFixed, MapPin, Search, Star, X} from 'lucide-react';
import {MAJOR_CITIES, searchCities} from '../services/weatherApi';
import {WeatherLocation} from '../types/weather';

interface LocationPickerModalProps {
  isOpen: boolean;
  onClose: () => void;
  currentLocation: WeatherLocation;
  favorites: WeatherLocation[];
  onSelectLocation: (loc: WeatherLocation) => void;
  onToggleFavorite: (loc: WeatherLocation) => void;
  onRequestGeolocation: () => void;
  isLocating: boolean;
}

export const LocationPickerModal: React.FC<LocationPickerModalProps> = ({
  isOpen,
  onClose,
  currentLocation,
  favorites,
  onSelectLocation,
  onToggleFavorite,
  onRequestGeolocation,
  isLocating,
}) => {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<WeatherLocation[]>([]);
  const [searching, setSearching] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    const trimmed = query.trim();
    if (!trimmed) {
      setResults([]);
      setSearchError(null);
      return;
    }

    const timer = window.setTimeout(async () => {
      setSearching(true);
      setSearchError(null);
      try {
        const items = await searchCities(trimmed);
        setResults(items);
      } catch {
        setSearchError('検索に失敗しました。通信環境をご確認ください。');
      } finally {
        setSearching(false);
      }
    }, 300);

    return () => window.clearTimeout(timer);
  }, [query, isOpen]);

  if (!isOpen) return null;

  const isFav = (loc: WeatherLocation) =>
    favorites.some(
      (f) =>
        f.id === loc.id ||
        (Math.abs(f.latitude - loc.latitude) < 0.02 && Math.abs(f.longitude - loc.longitude) < 0.02)
    );

  const handleChoose = (loc: WeatherLocation) => {
    onSelectLocation(loc);
    onClose();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-slate-900/40 backdrop-blur-xs p-0 sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="location-picker-title"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="w-full sm:max-w-lg max-h-[88vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-white shadow-2xl border border-sky-100 overflow-hidden">
        <div className="px-5 pt-4 pb-3 border-b border-slate-100">
          <div className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-3 sm:hidden" />
          <div className="flex items-center justify-between gap-3">
            <h2 id="location-picker-title" className="font-display text-lg font-bold text-slate-900">
              地域を選択・検索
            </h2>
            <button
              type="button"
              onClick={onClose}
              className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl text-slate-500 hover:bg-slate-100"
              aria-label="閉じる"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Search input */}
          <div className="mt-3 relative">
            <Search
              className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
              aria-hidden="true"
            />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="都市名を入力（例：横浜、金沢、札幌、軽井沢）"
              className="w-full min-h-[44px] rounded-2xl bg-slate-50 border border-slate-200 pl-10 pr-4 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:border-sky-400 focus:bg-white transition"
            />
          </div>
        </div>

        <div className="overflow-y-auto p-5 pb-safe space-y-6">
          {/* Current Location Action */}
          <button
            type="button"
            onClick={() => {
              onRequestGeolocation();
              onClose();
            }}
            disabled={isLocating}
            className="w-full min-h-[48px] flex items-center justify-between rounded-2xl bg-sky-50 border border-sky-200 px-4 py-3 text-left hover:bg-sky-100/80 transition disabled:opacity-60"
          >
            <div className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-xl bg-sky-600 text-white flex items-center justify-center shrink-0">
                <LocateFixed className="w-4 h-4" aria-hidden="true" />
              </div>
              <div>
                <div className="text-sm font-semibold text-sky-950">
                  {isLocating ? '現在地を取得しています…' : '現在地の天気を取得する'}
                </div>
                <div className="text-xs text-sky-700">GPS・位置情報を使って自動設定</div>
              </div>
            </div>
          </button>

          {/* Search Results */}
          {query.trim().length > 0 && (
            <div>
              <h3 className="text-xs font-semibold text-slate-500 mb-2">検索結果</h3>
              {searching && <p className="text-sm text-slate-500 py-3">検索しています…</p>}
              {searchError && <p className="text-sm text-rose-600 py-2">{searchError}</p>}
              {!searching && !searchError && results.length === 0 && (
                <p className="text-sm text-slate-500 py-3">
                  一致する都市が見つかりませんでした。別の地名をお試しください。
                </p>
              )}
              <div className="divide-y divide-slate-100 rounded-2xl border border-slate-100 overflow-hidden">
                {results.map((loc) => {
                  const starred = isFav(loc);
                  return (
                    <div
                      key={loc.id}
                      className="flex items-center justify-between gap-2 bg-white hover:bg-sky-50/50 transition"
                    >
                      <button
                        type="button"
                        onClick={() => handleChoose(loc)}
                        className="flex-1 min-h-[52px] flex items-center gap-3 px-4 py-2.5 text-left"
                      >
                        <MapPin className="w-4 h-4 text-sky-500 shrink-0" aria-hidden="true" />
                        <div className="min-w-0">
                          <div className="text-sm font-semibold text-slate-900 truncate">{loc.name}</div>
                          {loc.region && (
                            <div className="text-xs text-slate-500 truncate">{loc.region}</div>
                          )}
                        </div>
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleFavorite(loc)}
                        className="min-w-[44px] min-h-[44px] flex items-center justify-center text-slate-400 hover:text-amber-500 mr-1"
                        aria-label={starred ? `${loc.name}をお気に入りから削除` : `${loc.name}をお気に入りに追加`}
                      >
                        <Star
                          className={`w-4 h-4 ${starred ? 'fill-amber-400 text-amber-400' : ''}`}
                        />
                      </button>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* Saved Favorites */}
          <div>
            <h3 className="text-xs font-semibold text-slate-500 mb-2">
              お気に入り登録（{favorites.length}件）
            </h3>
            {favorites.length === 0 ? (
              <p className="text-xs text-slate-500 py-2">
                よく確認する都市の星マークを押してお気に入りに保存できます。
              </p>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                {favorites.map((loc) => {
                  const isCurrent =
                    !currentLocation.isCurrentLocation && currentLocation.id === loc.id;
                  return (
                    <div
                      key={loc.id}
                      className={`flex items-center justify-between rounded-2xl border px-3 py-1.5 transition ${
                        isCurrent
                          ? 'bg-sky-50 border-sky-300'
                          : 'bg-slate-50/70 border-slate-200/80 hover:border-sky-200'
                      }`}
                    >
                      <button
                        type="button"
                        onClick={() => handleChoose(loc)}
                        className="flex-1 min-h-[40px] flex flex-col justify-center text-left min-w-0 pr-2"
                      >
                        <span className="text-sm font-semibold text-slate-900 truncate">
                          {loc.name}
                        </span>
                        {loc.region && (
                          <span className="text-[11px] text-slate-500 truncate">{loc.region}</span>
                        )}
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleFavorite(loc)}
                        className="min-w-[40px] min-h-[40px] flex items-center justify-center rounded-xl text-amber-400 hover:bg-white"
                        aria-label={`${loc.name}をお気に入りから削除`}
                      >
                        <Star className="w-4 h-4 fill-amber-400" />
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Major Japanese Cities Quick Select */}
          <div>
            <h3 className="text-xs font-semibold text-slate-500 mb-2">主要都市クイック選択</h3>
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {MAJOR_CITIES.map((city) => {
                const isSelected =
                  !currentLocation.isCurrentLocation && currentLocation.id === city.id;
                return (
                  <button
                    key={city.id}
                    type="button"
                    onClick={() => handleChoose(city)}
                    className={`min-h-[44px] rounded-xl border px-2.5 py-2 text-[13px] sm:text-sm font-medium transition whitespace-nowrap ${
                      isSelected
                        ? 'bg-sky-600 text-white border-sky-600 shadow-xs'
                        : 'bg-white text-slate-700 border-slate-200 hover:border-sky-300 hover:bg-sky-50/60'
                    }`}
                  >
                    {city.name}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
