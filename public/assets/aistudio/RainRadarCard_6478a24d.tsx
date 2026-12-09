import React, {useCallback, useEffect, useRef, useState} from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import {Pause, Play, Radar, RefreshCw} from 'lucide-react';
import {
  RadarMapsData,
  buildRainViewerTileUrl,
  fetchRainViewerRadar,
} from '../services/radarApi';
import {WeatherLocation} from '../types/weather';

interface RainRadarCardProps {
  location: WeatherLocation;
}

export const RainRadarCard: React.FC<RainRadarCardProps> = ({location}) => {
  const mapContainerRef = useRef<HTMLDivElement | null>(null);
  const mapInstanceRef = useRef<L.Map | null>(null);
  const markerGroupRef = useRef<L.LayerGroup | null>(null);
  const radarLayersRef = useRef<Map<string, L.TileLayer>>(new Map());

  const [radarData, setRadarData] = useState<RadarMapsData | null>(null);
  const [frameIndex, setFrameIndex] = useState<number>(0);
  const [isPlaying, setIsPlaying] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const loadRadar = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchRainViewerRadar();
      setRadarData(data);
      // Default to latest past observation frame
      const lastPastIndex = data.frames.reduce(
        (acc, f, idx) => (!f.isForecast ? idx : acc),
        Math.max(0, data.frames.length - 1)
      );
      setFrameIndex(lastPastIndex);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : '雨雲レーダーデータを取得できませんでした。'
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadRadar();
  }, [loadRadar]);

  // Initialize Leaflet map once
  useEffect(() => {
    const container = mapContainerRef.current;
    if (!container || mapInstanceRef.current) return;

    const map = L.map(container, {
      center: [location.latitude, location.longitude],
      zoom: 7,
      minZoom: 4,
      maxZoom: 11,
      scrollWheelZoom: false,
      attributionControl: true,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 18,
      attribution: '&copy; OpenStreetMap',
    }).addTo(map);

    const markerGroup = L.layerGroup().addTo(map);
    mapInstanceRef.current = map;
    markerGroupRef.current = markerGroup;

    return () => {
      radarLayersRef.current.clear();
      map.remove();
      mapInstanceRef.current = null;
      markerGroupRef.current = null;
    };
    // Intentionally initialize once; location updates handled below
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Recenter map and update location pin when activeLocation changes
  useEffect(() => {
    const map = mapInstanceRef.current;
    const markerGroup = markerGroupRef.current;
    if (!map || !markerGroup) return;

    map.setView([location.latitude, location.longitude], map.getZoom(), {animate: true});
    markerGroup.clearLayers();

    // Soft halo + crisp sky-blue center dot
    L.circleMarker([location.latitude, location.longitude], {
      radius: 14,
      fillColor: '#0EA5E9',
      fillOpacity: 0.22,
      stroke: false,
      interactive: false,
    }).addTo(markerGroup);

    L.circleMarker([location.latitude, location.longitude], {
      radius: 6.5,
      fillColor: '#0284C7',
      color: '#FFFFFF',
      weight: 2.5,
      fillOpacity: 1,
    })
      .bindTooltip(location.name, {direction: 'top', offset: [0, -6]})
      .addTo(markerGroup);
  }, [location.latitude, location.longitude, location.name]);

  // Rebuild cached tile layers when radarData updates
  useEffect(() => {
    const map = mapInstanceRef.current;
    if (!map || !radarData) return;

    radarLayersRef.current.forEach((layer) => {
      map.removeLayer(layer);
    });
    radarLayersRef.current.clear();

    radarData.frames.forEach((frame, idx) => {
      const layer = L.tileLayer(buildRainViewerTileUrl(radarData.host, frame.path), {
        tileSize: 256,
        opacity: idx === frameIndex ? 0.72 : 0,
        maxNativeZoom: 7,
        maxZoom: 11,
        zIndex: 100 + idx,
        attribution: '&copy; RainViewer',
      });
      layer.addTo(map);
      radarLayersRef.current.set(frame.path, layer);
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [radarData]);

  // Switch active frame opacity smoothly without reloading tiles
  useEffect(() => {
    if (!radarData) return;
    const activeFrame = radarData.frames[frameIndex];
    radarLayersRef.current.forEach((layer, path) => {
      layer.setOpacity(activeFrame && path === activeFrame.path ? 0.72 : 0);
    });
  }, [frameIndex, radarData]);

  // Animation playback loop
  useEffect(() => {
    if (!isPlaying || !radarData || radarData.frames.length <= 1) return;
    const timer = window.setInterval(() => {
      setFrameIndex((prev) => (prev + 1) % radarData.frames.length);
    }, 650);
    return () => window.clearInterval(timer);
  }, [isPlaying, radarData]);

  const activeFrame = radarData?.frames[frameIndex];
  const frameCount = radarData?.frames.length ?? 0;

  return (
    <section
      className="rounded-3xl bg-white border border-sky-100/90 shadow-sm shadow-sky-950/[0.03] p-5 sm:p-6"
      aria-label="雨雲レーダー"
    >
      <div className="flex flex-wrap items-center justify-between gap-2 mb-3.5">
        <div>
          <div className="flex items-center gap-2">
            <Radar className="w-4 h-4 text-sky-600" aria-hidden="true" />
            <h2 className="font-display text-base sm:text-lg font-bold text-slate-900">
              雨雲レーダー（直近の動き）
            </h2>
          </div>
          <p className="text-xs text-slate-500 mt-0.5">
            {location.name}周辺の現在〜直近の降水エコー · スライダーで時間を移動
          </p>
        </div>

        <div className="flex items-center gap-2">
          {activeFrame && (
            <span className="text-xs font-semibold text-sky-900 bg-sky-50 border border-sky-200/80 rounded-xl px-2.5 py-1 tabular-nums">
              {activeFrame.label} · {activeFrame.isForecast ? '予想' : '実況'}
            </span>
          )}
          <button
            type="button"
            onClick={() => void loadRadar()}
            disabled={loading}
            className="min-w-[40px] min-h-[40px] inline-flex items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-500 hover:text-sky-700 hover:border-sky-300 transition"
            aria-label="雨雲レーダーを更新"
            title="最新の雨雲を取得"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      {/* Map Viewport */}
      <div className="relative h-64 sm:h-72 w-full rounded-2xl overflow-hidden border border-sky-100 bg-sky-50/40">
        <div ref={mapContainerRef} className="w-full h-full z-0" />

        {loading && !radarData && (
          <div className="absolute inset-0 z-10 flex items-center justify-center bg-white/75 backdrop-blur-xs text-xs font-medium text-slate-600">
            雨雲レーダーを読み込んでいます…
          </div>
        )}

        {error && (
          <div className="absolute inset-0 z-10 flex flex-col items-center justify-center gap-2 bg-white/90 p-4 text-center">
            <p className="text-xs text-slate-600">{error}</p>
            <button
              type="button"
              onClick={() => void loadRadar()}
              className="min-h-[40px] px-4 py-1.5 rounded-xl bg-sky-600 text-xs font-semibold text-white hover:bg-sky-700 transition"
            >
              再読み込み
            </button>
          </div>
        )}
      </div>

      {/* Playback Controls & Legend */}
      <div className="mt-3.5 space-y-3">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => setIsPlaying((prev) => !prev)}
            disabled={frameCount <= 1}
            className="min-h-[44px] min-w-[84px] inline-flex items-center justify-center gap-1.5 rounded-xl bg-sky-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-sky-700 disabled:opacity-50 transition shrink-0"
            aria-label={isPlaying ? 'アニメーションを停止' : '雨雲の動きを再生'}
          >
            {isPlaying ? (
              <>
                <Pause className="w-3.5 h-3.5" aria-hidden="true" />
                <span>停止</span>
              </>
            ) : (
              <>
                <Play className="w-3.5 h-3.5" aria-hidden="true" />
                <span>再生</span>
              </>
            )}
          </button>

          <div className="flex-1 min-w-0">
            <input
              type="range"
              min={0}
              max={Math.max(0, frameCount - 1)}
              value={frameIndex}
              onChange={(e) => {
                setIsPlaying(false);
                setFrameIndex(Number(e.target.value));
              }}
              disabled={frameCount <= 1}
              aria-label="雨雲レーダーの時刻スライダー"
              className="w-full h-2 accent-sky-600 cursor-pointer"
            />
            {radarData && radarData.frames.length > 0 && (
              <div className="flex items-center justify-between text-[11px] text-slate-400 tabular-nums mt-1">
                <span>{radarData.frames[0].label}</span>
                <span>{radarData.frames[Math.floor(radarData.frames.length / 2)].label}</span>
                <span>{radarData.frames[radarData.frames.length - 1].label}</span>
              </div>
            )}
          </div>
        </div>

        {/* Intensity Legend & Source */}
        <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-100 text-[11px] text-slate-500">
          <div className="flex items-center gap-2">
            <span>強さ:</span>
            <div className="flex items-center gap-1">
              <span className="inline-block w-3.5 h-2 rounded-xs bg-[#88D8F7]" aria-hidden="true" />
              <span>弱</span>
              <span className="inline-block w-3.5 h-2 rounded-xs bg-[#2196F3] ml-1" aria-hidden="true" />
              <span>中</span>
              <span className="inline-block w-3.5 h-2 rounded-xs bg-[#FFEB3B] ml-1" aria-hidden="true" />
              <span>強</span>
              <span className="inline-block w-3.5 h-2 rounded-xs bg-[#F44336] ml-1" aria-hidden="true" />
              <span>激しい雨</span>
            </div>
          </div>
          <span>地図: OpenStreetMap · レーダー: RainViewer</span>
        </div>
      </div>
    </section>
  );
};
