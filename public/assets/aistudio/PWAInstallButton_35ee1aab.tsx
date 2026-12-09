import React, {useEffect, useMemo, useState} from 'react';
import {createPortal} from 'react-dom';
import {
  Check,
  Code2,
  Copy,
  Download,
  ExternalLink,
  Info,
  LayoutGrid,
  MoreHorizontal,
  PlusSquare,
  Share,
  Smartphone,
  X,
} from 'lucide-react';
import {usePWAInstall} from '../hooks/usePWAInstall';
import {WeatherLocation} from '../types/weather';

interface PWAInstallButtonProps {
  location?: WeatherLocation;
  externalGuideOpen?: boolean;
  onCloseExternalGuide?: () => void;
}

type GuideTab = 'home' | 'widget';

function buildScriptableCode(location: WeatherLocation, targetUrl: string): string {
  const safeName = location.name.replace(/'/g, "\\'");
  const lat = location.latitude.toFixed(4);
  const lon = location.longitude.toFixed(4);
  const safeUrl = targetUrl.replace(/'/g, "\\'");

  return `// 何着る天気 ライブウィジェット (Scriptable用)
const CITY = '${safeName}';
const LAT = ${lat};
const LON = ${lon};
const APP_URL = '${safeUrl}';

const apiUrl = \`https://api.open-meteo.com/v1/forecast?latitude=\${LAT}&longitude=\${LON}&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,precipitation_probability_max&timezone=auto&past_days=1&forecast_days=2\`;
const data = await new Request(apiUrl).loadJSON();
const d = data.daily;

// 0: 昨日, 1: 今日, 2: 明日
const todayMax = Math.round(d.temperature_2m_max[1]);
const tmrMax = Math.round(d.temperature_2m_max[2]);
const tmrMin = Math.round(d.temperature_2m_min[2]);
const tmrApp = Math.round(d.apparent_temperature_max[2]);
const rainProb = Math.round(d.precipitation_probability_max[2]);
const code = d.weather_code[2];
const diff = tmrMax - todayMax;

function weatherLabel(c) {
  if (c <= 1) return '☀️ 晴れ';
  if (c === 2) return '⛅️ 晴時々曇';
  if (c === 3) return '☁️ くもり';
  if (c >= 71 && c <= 86) return '❄️ 雪';
  if (c >= 51) return '☔️ 雨';
  return '🌤 晴れ';
}

function outfitTip(maxT, minT, prob) {
  let item = '🧥 ジャケット';
  if (minT < 8 || maxT < 12) item = '🧥 冬コート必須';
  else if (maxT < 17) item = '🧥 上着・トレンチ';
  else if (maxT < 22) item = '👔 長袖シャツ';
  else item = '👕 半袖・薄手';
  return prob >= 40 ? item + ' ☂️傘' : item;
}

const diffText = diff <= -2 ? \`今日より \${diff}℃（寒い）\` : diff >= 2 ? \`今日より +\${diff}℃（暖かい）\` : '今日と同じくらい';

const w = new ListWidget();
const grad = new LinearGradient();
grad.colors = [new Color('#38BDF8'), new Color('#0284C7')];
grad.locations = [0, 1];
w.backgroundGradient = grad;
w.setPadding(12, 14, 12, 14);
w.url = APP_URL;

const head = w.addText(\`何着る天気 · \${CITY}\`);
head.font = Font.semiboldSystemFont(11);
head.textColor = new Color('#E0F2FE');
w.addSpacer(4);

const main = w.addText(\`\${weatherLabel(code)} \${tmrMax}°/\${tmrMin}°\`);
main.font = Font.boldSystemFont(16);
main.textColor = Color.white();
main.minimumScaleFactor = 0.8;
w.addSpacer(4);

const cmp = w.addText(diffText);
cmp.font = Font.mediumSystemFont(11);
cmp.textColor = new Color('#FEF08A');
w.addSpacer(4);

const cloth = w.addText(\`\${outfitTip(tmrMax, tmrMin, rainProb)} (降水\${rainProb}%)\`);
cloth.font = Font.semiboldSystemFont(11);
cloth.textColor = Color.white();
cloth.lineLimit = 2;

if (config.runsInWidget) {
  Script.setWidget(w);
} else {
  await w.presentSmall();
}
Script.complete();`;
}

export const PWAInstallButton: React.FC<PWAInstallButtonProps> = ({
  location = {id: 'tokyo', name: '東京', latitude: 35.6762, longitude: 139.6503},
  externalGuideOpen = false,
  onCloseExternalGuide,
}) => {
  const {isInstallable, isInstalled, isIOS, install} = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);
  const [guideTab, setGuideTab] = useState<GuideTab>('home');
  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const [isEmbeddedFrame, setIsEmbeddedFrame] = useState(false);
  const [showScriptPreview, setShowScriptPreview] = useState(false);

  useEffect(() => {
    try {
      setIsEmbeddedFrame(window.self !== window.top);
    } catch {
      setIsEmbeddedFrame(true);
    }
  }, []);

  const isModalOpen = showGuide || externalGuideOpen;

  const closeModal = () => {
    setShowGuide(false);
    onCloseExternalGuide?.();
  };

  const getCleanBaseUrl = () => {
    if (typeof window === 'undefined') return '';
    const url = new URL(window.location.href);
    url.search = '';
    url.hash = '';
    return url.toString();
  };

  const tomorrowDeepUrl = useMemo(() => {
    const base = getCleanBaseUrl();
    const cityParam = !location.isCurrentLocation && location.id ? `&city=${encodeURIComponent(location.id)}` : '';
    return `${base}?day=tomorrow${cityParam}`;
  }, [location.id, location.isCurrentLocation]);

  const scriptableCode = useMemo(
    () => buildScriptableCode(location, tomorrowDeepUrl),
    [location, tomorrowDeepUrl]
  );

  const handleCopy = async (key: string, text: string) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(key);
      window.setTimeout(() => setCopiedKey(null), 2400);
    } catch {
      // Clipboard blocked fallback
    }
  };

  const modalNode =
    isModalOpen && typeof document !== 'undefined'
      ? createPortal(
          <div
            className="fixed inset-0 z-[100] flex items-end sm:items-center justify-center bg-slate-900/50 backdrop-blur-xs p-0 sm:p-4"
            role="dialog"
            aria-modal="true"
            aria-labelledby="ios-install-title"
            onClick={(e) => {
              if (e.target === e.currentTarget) closeModal();
            }}
          >
            <div className="w-full sm:max-w-md max-h-[90vh] flex flex-col rounded-t-3xl sm:rounded-3xl bg-white shadow-2xl border border-sky-100 overflow-hidden">
              <div className="px-5 pt-4 pb-3 border-b border-slate-100">
                <div className="w-10 h-1 bg-slate-200 rounded-full mx-auto mb-3 sm:hidden" />
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h3 id="ios-install-title" className="font-display text-lg font-bold text-slate-900">
                      iPhoneホーム画面・ウィジェット設定
                    </h3>
                    <p className="text-xs text-slate-500 mt-0.5">
                      アプリアイコン追加＆情報表示ウィジェットの作り方
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={closeModal}
                    className="min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl text-slate-400 hover:text-slate-600 hover:bg-slate-100"
                    aria-label="閉じる"
                  >
                    <X className="w-5 h-5" />
                  </button>
                </div>

                {/* Guide Tab Switcher */}
                <div className="mt-3 grid grid-cols-2 gap-1 p-1 rounded-2xl bg-sky-50 border border-sky-100">
                  <button
                    type="button"
                    onClick={() => setGuideTab('home')}
                    className={`min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl text-xs font-semibold transition ${
                      guideTab === 'home'
                        ? 'bg-white text-sky-900 shadow-xs'
                        : 'text-slate-600 hover:text-slate-900'
                    }`}
                  >
                    <Smartphone className="w-3.5 h-3.5" aria-hidden="true" />
                    <span>ホーム画面に追加</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setGuideTab('widget')}
                    className={`min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl text-xs font-semibold transition ${
                      guideTab === 'widget'
                        ? 'bg-white text-sky-900 shadow-xs'
                        : 'text-slate-600 hover:text-slate-900'
                    }`}
                  >
                    <LayoutGrid className="w-3.5 h-3.5" aria-hidden="true" />
                    <span>情報表示ウィジェット</span>
                  </button>
                </div>
              </div>

              <div className="overflow-y-auto p-5 pb-safe space-y-4">
                {isEmbeddedFrame && (
                  <div className="rounded-2xl bg-amber-50 border border-amber-200 p-3.5 text-xs text-amber-950 space-y-2">
                    <div className="font-bold flex items-center gap-1.5">
                      <ExternalLink className="w-4 h-4 text-amber-600 shrink-0" aria-hidden="true" />
                      <span>プレビュー枠（ai.studio）の中で開かれています</span>
                    </div>
                    <p className="leading-relaxed text-amber-900">
                      この状態のまま追加するとAI Studioの画面が保存され、ホーム画面から正しく開けないことがあります。<strong>Publish（公開）した専用URL</strong>をSafariで直接開いてから追加してください。
                    </p>
                  </div>
                )}

                {guideTab === 'home' ? (
                  <>
                    <ol className="space-y-3 text-sm text-slate-700">
                      <li className="flex items-start gap-3 rounded-2xl bg-sky-50/70 border border-sky-100 p-3.5">
                        <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-sky-600 text-xs font-bold text-white">
                          1
                        </span>
                        <div className="leading-relaxed text-xs sm:text-sm">
                          必ず <strong>Safari</strong> で直接このページを開きます（LINEやInstagram内のブラウザでは追加できません）。
                        </div>
                      </li>
                      <li className="flex items-start gap-3 rounded-2xl bg-sky-50/70 border border-sky-100 p-3.5">
                        <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-sky-600 text-xs font-bold text-white">
                          2
                        </span>
                        <div className="leading-relaxed text-xs sm:text-sm">
                          画面下のツールバーにある
                          <span className="inline-flex items-center gap-1 mx-1 font-semibold text-sky-800">
                            <MoreHorizontal className="w-4 h-4 text-sky-600" aria-hidden="true" />
                            メニュー（≡ / ⋯）
                          </span>
                          または
                          <span className="inline-flex items-center gap-1 mx-1 font-semibold text-sky-800">
                            <Share className="w-4 h-4 text-sky-600" aria-hidden="true" />
                            共有
                          </span>
                          をタップします。
                        </div>
                      </li>
                      <li className="flex items-start gap-3 rounded-2xl bg-sky-50/70 border border-sky-100 p-3.5">
                        <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-sky-600 text-xs font-bold text-white">
                          3
                        </span>
                        <div className="leading-relaxed text-xs sm:text-sm">
                          「共有」内の
                          <span className="inline-flex items-center gap-1 mx-1 font-semibold text-sky-800">
                            <PlusSquare className="w-4 h-4 text-sky-600" aria-hidden="true" />
                            ホーム画面に追加
                          </span>
                          を選び、右上の<strong>「追加」</strong>を押すと1マスのアプリアイコンとして置けます。
                        </div>
                      </li>
                    </ol>

                    <div className="rounded-2xl bg-slate-50 border border-slate-200/80 p-3.5 text-xs text-slate-600 space-y-2">
                      <div className="font-semibold text-slate-800">URLをコピーしてSafariで開く</div>
                      <button
                        type="button"
                        onClick={() => void handleCopy('base', getCleanBaseUrl())}
                        className="min-h-[40px] w-full inline-flex items-center justify-center gap-1.5 rounded-xl bg-white border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-800 hover:border-sky-300 transition"
                      >
                        {copiedKey === 'base' ? (
                          <>
                            <Check className="w-3.5 h-3.5 text-emerald-600" aria-hidden="true" />
                            <span>URLをコピーしました</span>
                          </>
                        ) : (
                          <>
                            <Copy className="w-3.5 h-3.5 text-sky-600" aria-hidden="true" />
                            <span>このアプリのURLをコピー</span>
                          </>
                        )}
                      </button>
                    </div>
                  </>
                ) : (
                  <div className="space-y-3.5">
                    <div className="rounded-2xl bg-sky-50/70 border border-sky-200/80 p-3 text-xs text-slate-700 leading-relaxed flex items-start gap-2.5">
                      <Info className="w-4 h-4 text-sky-600 shrink-0 mt-0.5" aria-hidden="true" />
                      <div>
                        iPhone標準の「ショートカット」ウィジェットは<strong>起動ボタンのみ（天気情報が出ない）</strong>仕様です。天気・昨日比・服装を表示するライブウィジェットを置くには、無料アプリ<strong>「Scriptable」</strong>に下のスクリプトを貼り付けます。
                      </div>
                    </div>

                    {/* Visual preview of what the Scriptable widget looks like */}
                    <div className="rounded-2xl bg-gradient-to-br from-sky-400 to-sky-600 p-3.5 text-white shadow-sm">
                      <div className="text-[10px] text-sky-100 font-semibold">
                        ウィジェット表示イメージ · {location.name}
                      </div>
                      <div className="text-base font-bold mt-1">☀️ 晴れ 16° / 7°</div>
                      <div className="text-[11px] text-amber-200 font-medium mt-0.5">
                        今日より -3℃（寒い）
                      </div>
                      <div className="text-[11px] font-semibold mt-1">
                        🧥 上着・トレンチ (降水10%)
                      </div>
                    </div>

                    <ol className="space-y-2 text-xs text-slate-700">
                      <li className="flex items-start gap-2.5">
                        <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-sky-600 text-[11px] font-bold text-white">
                          1
                        </span>
                        <span className="leading-relaxed">
                          App Storeから無料アプリ <strong>「Scriptable」</strong> を入れます。
                        </span>
                      </li>
                      <li className="flex items-start gap-2.5">
                        <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-sky-600 text-[11px] font-bold text-white">
                          2
                        </span>
                        <span className="leading-relaxed">
                          下のボタンで<strong>{location.name}用のスクリプト</strong>をコピーし、Scriptable右上の「＋」に貼り付けて保存します。
                        </span>
                      </li>
                      <li className="flex items-start gap-2.5">
                        <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-sky-600 text-[11px] font-bold text-white">
                          3
                        </span>
                        <span className="leading-relaxed">
                          ホーム画面に「Scriptable」ウィジェット（小・中）を追加 → 長押し「ウィジェットを編集」から保存したスクリプトを選ぶと完成。<strong>タップで「何着る天気」が開きます</strong>。
                        </span>
                      </li>
                    </ol>

                    <div className="space-y-2">
                      <button
                        type="button"
                        onClick={() => void handleCopy('scriptable', scriptableCode)}
                        className="w-full min-h-[44px] inline-flex items-center justify-center gap-2 rounded-2xl bg-sky-50 border border-sky-200 px-4 py-2.5 text-xs font-bold text-sky-900 hover:bg-sky-100 transition"
                      >
                        {copiedKey === 'scriptable' ? (
                          <>
                            <Check className="w-4 h-4 text-emerald-600" aria-hidden="true" />
                            <span>{location.name}用ウィジェットスクリプトをコピーしました</span>
                          </>
                        ) : (
                          <>
                            <Copy className="w-4 h-4 text-sky-600" aria-hidden="true" />
                            <span>{location.name}用ウィジェットスクリプトをコピー</span>
                          </>
                        )}
                      </button>

                      <button
                        type="button"
                        onClick={() => setShowScriptPreview((prev) => !prev)}
                        className="w-full inline-flex items-center justify-center gap-1.5 py-1.5 text-[11px] text-slate-500 hover:text-slate-700"
                      >
                        <Code2 className="w-3.5 h-3.5" aria-hidden="true" />
                        <span>{showScriptPreview ? 'コードを隠す' : 'スクリプト内容を確認する'}</span>
                      </button>

                      {showScriptPreview && (
                        <pre className="max-h-40 overflow-auto rounded-xl bg-slate-900 p-3 text-[10px] text-sky-100 leading-relaxed">
                          {scriptableCode}
                        </pre>
                      )}
                    </div>
                  </div>
                )}

                <button
                  type="button"
                  onClick={closeModal}
                  className="w-full min-h-[44px] rounded-2xl bg-sky-600 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 transition"
                >
                  わかりました
                </button>
              </div>
            </div>
          </div>,
          document.body
        )
      : null;

  if (isInstalled) {
    return modalNode;
  }

  if (isInstallable) {
    return (
      <>
        <button
          type="button"
          onClick={install}
          className="min-h-[40px] inline-flex items-center gap-1.5 rounded-xl bg-sky-600 px-3.5 py-2 text-xs font-semibold text-white shadow-sm hover:bg-sky-700 active:scale-[0.98] transition whitespace-nowrap shrink-0"
        >
          <Download className="w-3.5 h-3.5" aria-hidden="true" />
          <span>アプリを追加</span>
        </button>
        {modalNode}
      </>
    );
  }

  if (isIOS) {
    return (
      <>
        <button
          type="button"
          onClick={() => {
            setGuideTab('home');
            setShowGuide(true);
          }}
          className="min-h-[40px] inline-flex items-center gap-1.5 rounded-xl bg-sky-50 border border-sky-200 px-3 py-2 text-xs font-semibold text-sky-800 hover:bg-sky-100 active:scale-[0.98] transition whitespace-nowrap shrink-0"
        >
          <PlusSquare className="w-3.5 h-3.5 text-sky-600" aria-hidden="true" />
          <span>ホームに追加</span>
        </button>
        {modalNode}
      </>
    );
  }

  return modalNode;
};
