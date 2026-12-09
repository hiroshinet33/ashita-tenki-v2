import React from 'react';
import {getWeatherCodeInfo} from '../utils/weatherCodes';

interface WeatherIllustrationProps {
  weatherCode: number;
  size?: 'hero' | 'md' | 'sm';
  className?: string;
}

export const WeatherIllustration: React.FC<WeatherIllustrationProps> = ({
  weatherCode,
  size = 'hero',
  className = '',
}) => {
  const {category, label} = getWeatherCodeInfo(weatherCode);
  const dimensions =
    size === 'hero' ? 'w-32 h-32 sm:w-36 sm:h-36' : size === 'md' ? 'w-14 h-14' : 'w-8 h-8';

  const isHero = size === 'hero';

  return (
    <div
      className={`relative inline-flex items-center justify-center select-none ${dimensions} ${className}`}
      role="img"
      aria-label={label}
    >
      <svg viewBox="0 0 120 120" className="w-full h-full overflow-visible">
        <defs>
          <radialGradient id="heroSunGlow" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#FDE047" stopOpacity="0.45" />
            <stop offset="70%" stopColor="#FBBF24" stopOpacity="0.12" />
            <stop offset="100%" stopColor="#FBBF24" stopOpacity="0" />
          </radialGradient>
          <linearGradient id="sunCore" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="45%" stopColor="#FACC15" />
            <stop offset="100%" stopColor="#F59E0B" />
          </linearGradient>
          <linearGradient id="cloudWhite" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="100%" stopColor="#E0F2FE" />
          </linearGradient>
          <linearGradient id="cloudBack" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#F0F9FF" />
            <stop offset="100%" stopColor="#BAE6FD" />
          </linearGradient>
          <linearGradient id="cloudRain" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#E2E8F0" />
            <stop offset="100%" stopColor="#94A3B8" />
          </linearGradient>
          <filter id="softCloudShadow" x="-15%" y="-15%" width="130%" height="140%">
            <feDropShadow dx="0" dy="5" stdDeviation="4" floodColor="#0284C7" floodOpacity="0.14" />
          </filter>
        </defs>

        {category === 'clear' && (
          <g className={isHero ? 'animate-sun-pulse origin-center' : ''}>
            <circle cx="60" cy="60" r="46" fill="url(#heroSunGlow)" />
            {/* Sun rays */}
            {[0, 45, 90, 135, 180, 225, 270, 315].map((angle) => (
              <line
                key={angle}
                x1="60"
                y1="17"
                x2="60"
                y2="25"
                stroke="#FBBF24"
                strokeWidth="4"
                strokeLinecap="round"
                transform={`rotate(${angle} 60 60)`}
              />
            ))}
            <circle cx="60" cy="60" r="26" fill="url(#sunCore)" />
            <circle cx="52" cy="52" r="7" fill="#FEF9C3" opacity="0.65" />
          </g>
        )}

        {category === 'partly-cloudy' && (
          <g>
            {/* Sun peeking from top right */}
            <g className={isHero ? 'animate-sun-pulse origin-center' : ''}>
              <circle cx="75" cy="44" r="32" fill="url(#heroSunGlow)" />
              {[0, 45, 90, 135, 180, 225, 270, 315].map((angle) => (
                <line
                  key={angle}
                  x1="75"
                  y1="14"
                  x2="75"
                  y2="20"
                  stroke="#FBBF24"
                  strokeWidth="3.2"
                  strokeLinecap="round"
                  transform={`rotate(${angle} 75 44)`}
                />
              ))}
              <circle cx="75" cy="44" r="19" fill="url(#sunCore)" />
            </g>
            {/* Soft front cloud */}
            <g
              className={isHero ? 'animate-gentle-float' : ''}
              filter="url(#softCloudShadow)"
            >
              <path
                d="M32 88h56c11 0 20-8.9 20-20 0-10.1-7.5-18.5-17.2-19.8C87.9 35.6 76.6 26 63 26c-14.5 0-26.6 10.7-28.7 24.7-2.3-.7-4.7-1-7.3-1-13 0-23.5 10.5-23.5 23.5 0 8.2 6.6 14.8 14.8 14.8H32z"
                fill="url(#cloudWhite)"
                transform="translate(2, 6) scale(0.92)"
              />
            </g>
          </g>
        )}

        {category === 'cloudy' && (
          <g className={isHero ? 'animate-gentle-float' : ''}>
            {/* Background secondary cloud */}
            <path
              d="M44 64h48c8.8 0 16-7.2 16-16 0-8.1-6-14.8-13.8-15.8C91.9 22.1 82.9 14.5 72 14.5c-11.6 0-21.3 8.6-23 19.8-1.8-.5-3.8-.8-5.8-.8-10.4 0-18.8 8.4-18.8 18.8 0 6.5 5.3 11.7 11.8 11.7H44z"
              fill="url(#cloudBack)"
              transform="translate(8, 2)"
            />
            {/* Main foreground cloud */}
            <g filter="url(#softCloudShadow)">
              <path
                d="M32 88h56c11 0 20-8.9 20-20 0-10.1-7.5-18.5-17.2-19.8C87.9 35.6 76.6 26 63 26c-14.5 0-26.6 10.7-28.7 24.7-2.3-.7-4.7-1-7.3-1-13 0-23.5 10.5-23.5 23.5 0 8.2 6.6 14.8 14.8 14.8H32z"
                fill="url(#cloudWhite)"
                transform="translate(2, 8) scale(0.92)"
              />
            </g>
          </g>
        )}

        {category === 'fog' && (
          <g>
            <g filter="url(#softCloudShadow)">
              <path
                d="M32 76h56c10 0 18-8 18-18 0-9-6.8-16.6-15.6-17.8C87.6 28.8 77.4 20 65 20c-13.2 0-24.2 9.7-26.1 22.4-2.1-.6-4.3-.9-6.6-.9-11.8 0-21.3 9.5-21.3 21.3 0 7.3 5.9 13.2 13.2 13.2H32z"
                fill="url(#cloudBack)"
                transform="translate(2, 0) scale(0.94)"
              />
            </g>
            <line x1="22" y1="84" x2="96" y2="84" stroke="#94A3B8" strokeWidth="4.5" strokeLinecap="round" opacity="0.7" />
            <line x1="32" y1="95" x2="88" y2="95" stroke="#CBD5E1" strokeWidth="4.5" strokeLinecap="round" />
          </g>
        )}

        {(category === 'rain' || category === 'heavy-rain') && (
          <g>
            <g className={isHero ? 'animate-gentle-float' : ''} filter="url(#softCloudShadow)">
              <path
                d="M32 76h56c10.5 0 19-8.5 19-19 0-9.6-7.1-17.6-16.4-18.8C87.9 26.2 77.1 17 64 17c-13.8 0-25.3 10.2-27.3 23.5-2.2-.6-4.5-.9-7-.9-12.4 0-22.4 10-22.4 22.4 0 7.7 6.3 14 14 14H32z"
                fill={category === 'heavy-rain' ? 'url(#cloudRain)' : 'url(#cloudBack)'}
                transform="translate(2, 2) scale(0.94)"
              />
            </g>
            {/* Raindrops */}
            <g stroke="#0EA5E9" strokeWidth="4" strokeLinecap="round">
              <line x1="40" y1="84" x2="35" y2="98" />
              <line x1="58" y1="84" x2="53" y2="101" />
              <line x1="76" y1="84" x2="71" y2="98" />
              {category === 'heavy-rain' && (
                <>
                  <line x1="49" y1="92" x2="44" y2="106" stroke="#0284C7" />
                  <line x1="67" y1="92" x2="62" y2="106" stroke="#0284C7" />
                </>
              )}
            </g>
          </g>
        )}

        {category === 'snow' && (
          <g>
            <g className={isHero ? 'animate-gentle-float' : ''} filter="url(#softCloudShadow)">
              <path
                d="M32 76h56c10.5 0 19-8.5 19-19 0-9.6-7.1-17.6-16.4-18.8C87.9 26.2 77.1 17 64 17c-13.8 0-25.3 10.2-27.3 23.5-2.2-.6-4.5-.9-7-.9-12.4 0-22.4 10-22.4 22.4 0 7.7 6.3 14 14 14H32z"
                fill="url(#cloudWhite)"
                transform="translate(2, 2) scale(0.94)"
              />
            </g>
            {/* Snowflakes */}
            <g fill="#7DD3FC" stroke="#38BDF8" strokeWidth="1.5">
              <circle cx="40" cy="90" r="3.5" />
              <circle cx="60" cy="96" r="4" />
              <circle cx="80" cy="89" r="3.5" />
              <circle cx="50" cy="105" r="2.8" />
              <circle cx="72" cy="105" r="2.8" />
            </g>
          </g>
        )}

        {category === 'thunder' && (
          <g>
            <g filter="url(#softCloudShadow)">
              <path
                d="M32 74h56c10.5 0 19-8.5 19-19 0-9.6-7.1-17.6-16.4-18.8C87.9 24.2 77.1 15 64 15c-13.8 0-25.3 10.2-27.3 23.5-2.2-.6-4.5-.9-7-.9-12.4 0-22.4 10-22.4 22.4 0 7.7 6.3 14 14 14H32z"
                fill="url(#cloudRain)"
                transform="translate(2, 2) scale(0.94)"
              />
            </g>
            <polygon points="62,72 50,90 60,90 54,108 74,85 63,85" fill="#FACC15" stroke="#F59E0B" strokeWidth="1.5" strokeLinejoin="round" />
            <line x1="39" y1="83" x2="34" y2="96" stroke="#0EA5E9" strokeWidth="3.8" strokeLinecap="round" />
            <line x1="82" y1="83" x2="77" y2="96" stroke="#0EA5E9" strokeWidth="3.8" strokeLinecap="round" />
          </g>
        )}
      </svg>
    </div>
  );
};
