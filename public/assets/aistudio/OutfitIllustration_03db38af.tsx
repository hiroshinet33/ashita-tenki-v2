import React from 'react';
import {ClothingTier, OutfitGender, OutfitStyleMode} from '../types/weather';

interface OutfitIllustrationProps {
  tier: ClothingTier;
  styleMode: OutfitStyleMode;
  gender: OutfitGender;
  rainy?: boolean;
  regionalFormal?: boolean;
}

export const OutfitIllustration: React.FC<OutfitIllustrationProps> = ({
  tier,
  styleMode,
  gender,
  rainy = false,
  regionalFormal = false,
}) => {
  const outerColor =
    styleMode === 'work'
      ? tier === 1
        ? '#334155'
        : tier === 2
          ? '#475569'
          : '#D6B88D'
      : tier === 1
        ? '#0284C7'
        : tier === 2
          ? '#0369A1'
          : '#38BDF8';

  const topColor = regionalFormal
    ? gender === 'female'
      ? '#FFF7ED'
      : '#F0F9FF'
    : styleMode === 'work'
      ? tier <= 2
        ? '#F1F5F9'
        : '#FFFFFF'
      : tier <= 2
        ? '#E0F2FE'
        : tier === 5 || tier === 6
          ? '#FEF3C7'
          : '#F8FAFC';

  const bottomColor =
    gender === 'female' && styleMode === 'work'
      ? '#334155'
      : styleMode === 'work'
        ? '#1E293B'
        : '#334155';

  return (
    <div
      className="relative flex items-center justify-center w-24 h-28 rounded-2xl bg-gradient-to-b from-sky-50 to-white border border-sky-100 shrink-0"
      aria-hidden="true"
    >
      <svg viewBox="0 0 96 112" className="w-20 h-24">
        {/* Bottoms: Skirt option for female work/warm casual, trousers for male */}
        {gender === 'female' && (styleMode === 'work' || tier >= 4) ? (
          // Flared midi skirt silhouette
          <path
            d="M35 61h26l8 34H27l8-34z"
            fill={bottomColor}
          />
        ) : (
          <path
            d={
              tier === 6 && styleMode === 'casual'
                ? 'M34 62h28l3 22H52l-4-12-4 12H31l3-22z'
                : 'M34 62h28l4 38H52l-4-22-4 22H30l4-38z'
            }
            fill={bottomColor}
          />
        )}

        {/* Inner Top (Shirt / Blouse / Knit / Tee) */}
        {tier <= 4 && !regionalFormal ? (
          // Long sleeve top
          <path
            d="M32 22l10-4h12l10 4 12 22-8 5-7-14v30H35V35l-7 14-8-5 12-22z"
            fill={topColor}
            stroke="#CBD5E1"
            strokeWidth="1.2"
            strokeLinejoin="round"
          />
        ) : (
          // Short sleeve top / Kariyushi / Barong / Batik
          <path
            d="M32 22l10-4h12l10 4 10 14-7 6-6-8v31H35V34l-6 8-7-6 10-14z"
            fill={topColor}
            stroke={regionalFormal ? '#7DD3FC' : '#CBD5E1'}
            strokeWidth="1.2"
            strokeLinejoin="round"
          />
        )}

        {/* Collar / Embroidery accent */}
        {regionalFormal ? (
          <g>
            <path d="M42 18l6 8 6-8" fill="none" stroke="#0284C7" strokeWidth="1.6" strokeLinecap="round" />
            <line x1="48" y1="27" x2="48" y2="54" stroke="#38BDF8" strokeWidth="1.6" strokeDasharray="2 3" />
          </g>
        ) : styleMode === 'work' && gender === 'male' ? (
          <path d="M42 18l6 7 6-7" fill="none" stroke="#64748B" strokeWidth="1.6" strokeLinecap="round" />
        ) : styleMode === 'work' && gender === 'female' ? (
          <path d="M40 19c4 5 12 5 16 0" fill="none" stroke="#64748B" strokeWidth="1.6" strokeLinecap="round" />
        ) : null}

        {/* Outerwear layer for tiers 1, 2, 3 (skipped when regional formal cool-biz shirt is primary) */}
        {tier <= 3 && !regionalFormal && (
          <g>
            {tier === 1 ? (
              <path
                d="M30 20l11-4h14l11 4 13 26-9 5-7-16v42H51V36h-6v41H33V35l-7 16-9-5 13-26z"
                fill={outerColor}
                opacity="0.95"
              />
            ) : tier === 2 ? (
              <path
                d="M30 20l11-4h14l11 4 13 24-9 5-7-14v34H51V34h-6v35H33V35l-7 14-9-5 13-24z"
                fill={outerColor}
                opacity="0.92"
              />
            ) : (
              <path
                d="M30 21l11-4h4v48H33V36l-7 13-8-5 12-23zm36 0l-11-4h-4v48h12V36l7 13 8-5-12-23z"
                fill={outerColor}
                opacity="0.92"
              />
            )}
          </g>
        )}

        {/* Scarf accent on tier 1 */}
        {tier === 1 && (
          <path
            d="M40 18c4 4 12 4 16 0v7c-4 3-12 3-16 0v-7zm10 5l5 16h-6l-4-16h5z"
            fill="#F59E0B"
          />
        )}

        {/* Small umbrella silhouette badge when rainy */}
        {rainy && (
          <g transform="translate(66, 70)">
            <circle cx="12" cy="12" r="12" fill="#0EA5E9" />
            <path
              d="M12 6c-4.5 0-8 3-8 6.5h16C20 9 16.5 6 12 6zm0 6.5v5.5c0 1.1-.9 2-2 2s-2-.9-2-2"
              fill="none"
              stroke="#FFFFFF"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </g>
        )}
      </svg>
    </div>
  );
};
