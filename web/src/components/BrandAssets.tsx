import React from 'react';
import { Cook, Meal } from '../types/kind';

/**
 * Exact KiND olive wordmark with orange 4-point star above lowercase 'i'
 */
export const KindWordmark: React.FC<{ className?: string; height?: number }> = ({
  className = '',
  height = 34,
}) => (
  <svg
    viewBox="0 0 132 46"
    height={height}
    className={className}
    role="img"
    aria-label="KiND — KitchenNextDoor"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
  >
    {/* K */}
    <path
      d="M6 10V38M6 25L21 10M12.5 21.5L22.5 38"
      stroke="#424B35"
      strokeWidth="4.6"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    {/* Orange 4-point star above lowercase i */}
    <path
      d="M36 2C37.1 7.2 38.8 8.9 44 10C38.8 11.1 37.1 12.8 36 18C34.9 12.8 33.2 11.1 28 10C33.2 8.9 34.9 7.2 36 2Z"
      fill="#FF914D"
    />
    {/* Lowercase i stem */}
    <path d="M36 21V38" stroke="#424B35" strokeWidth="4.6" strokeLinecap="round" />
    {/* N */}
    <path
      d="M52 38V10L72 38V10"
      stroke="#424B35"
      strokeWidth="4.6"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    {/* D */}
    <path
      d="M88 10H98C107.5 10 114 16 114 24C114 32 107.5 38 98 38H88V10Z"
      stroke="#424B35"
      strokeWidth="4.6"
      strokeLinecap="round"
      strokeLinejoin="round"
    />
  </svg>
);

export const KindStar: React.FC<{ size?: number; className?: string }> = ({
  size = 18,
  className = '',
}) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 24 24"
    fill="none"
    className={className}
    aria-hidden="true"
  >
    <path
      d="M12 2C13.4 8.2 15.8 10.6 22 12C15.8 13.4 13.4 15.8 12 22C10.6 15.8 8.2 13.4 2 12C8.2 10.6 10.6 8.2 12 2Z"
      fill="#FF914D"
    />
  </svg>
);

const MEAL_BG_COLORS: Record<Meal['illustrationKey'], string> = {
  varenyky: '#F5DF79',
  borscht: '#FF914D',
  peas: '#E7E1D5',
  pancakes: '#F5DF79',
  pink_soup: '#F7C9C9',
  lasagne: '#FF914D',
  pasta_fagioli: '#E7E1D5',
  khachapuri: '#F5DF79',
  lobio: '#E7E1D5',
  khinkali: '#E7E1D5',
  chana: '#FF914D',
  dal: '#F5DF79',
  paneer: '#FF914D',
  mercimek: '#F5DF79',
  imam: '#B4FF54',
};

export const MealIllustration: React.FC<{
  illustrationKey: Meal['illustrationKey'];
  title: string;
  className?: string;
}> = ({ illustrationKey, title, className = '' }) => {
  const bg = MEAL_BG_COLORS[illustrationKey] ?? '#F5DF79';
  return (
    <div
      className={`relative overflow-hidden flex items-center justify-center ${className}`}
      style={{ backgroundColor: bg }}
      aria-label={`${title} demo illustration`}
    >
      <svg viewBox="0 0 200 140" className="w-full h-full" aria-hidden="true">
        {/* Soft tablecloth / plate */}
        <circle cx="100" cy="74" r="52" fill="#FFFDF8" stroke="#424B35" strokeWidth="3" />
        <circle cx="100" cy="74" r="41" fill="#F0ECE4" stroke="#424B35" strokeWidth="1.5" strokeDasharray="4 4" />
        {/* Warm steam swirls */}
        <path d="M82 22C78 15 86 10 82 4" stroke="#424B35" strokeWidth="2.2" strokeLinecap="round" fill="none" />
        <path d="M100 18C96 11 104 6 100 1" stroke="#424B35" strokeWidth="2.2" strokeLinecap="round" fill="none" />
        <path d="M118 22C114 15 122 10 118 4" stroke="#424B35" strokeWidth="2.2" strokeLinecap="round" fill="none" />

        {illustrationKey === 'varenyky' || illustrationKey === 'khinkali' ? (
          <g>
            <path d="M68 78C68 62 92 58 96 74C86 84 74 84 68 78Z" fill="#FFFDF8" stroke="#424B35" strokeWidth="2.5" />
            <path d="M98 66C106 54 126 60 124 76C112 80 102 76 98 66Z" fill="#FFFDF8" stroke="#424B35" strokeWidth="2.5" />
            <path d="M84 92C92 78 114 80 116 94C104 100 90 100 84 92Z" fill="#FFFDF8" stroke="#424B35" strokeWidth="2.5" />
            <circle cx="96" cy="76" r="5" fill="#B4FF54" />
          </g>
        ) : illustrationKey === 'borscht' || illustrationKey === 'pink_soup' || illustrationKey === 'mercimek' || illustrationKey === 'pasta_fagioli' ? (
          <g>
            <circle
              cx="100"
              cy="74"
              r="30"
              fill={
                illustrationKey === 'borscht'
                  ? '#B93838'
                  : illustrationKey === 'pink_soup'
                  ? '#E87A90'
                  : illustrationKey === 'mercimek'
                  ? '#E8772F'
                  : '#C96F3B'
              }
              stroke="#424B35"
              strokeWidth="2.5"
            />
            <circle cx="94" cy="70" r="8" fill="#FFFDF8" />
            <path d="M107 65L114 59M110 76L118 74" stroke="#B4FF54" strokeWidth="3" strokeLinecap="round" />
          </g>
        ) : illustrationKey === 'lasagne' || illustrationKey === 'khachapuri' ? (
          <g>
            <rect x="70" y="54" width="60" height="40" rx="10" fill="#FF914D" stroke="#424B35" strokeWidth="2.5" />
            <path d="M74 68H126M74 80H126" stroke="#FFFDF8" strokeWidth="3" strokeLinecap="round" />
            <circle cx="100" cy="74" r="9" fill="#F5DF79" stroke="#424B35" strokeWidth="2" />
          </g>
        ) : (
          <g>
            <ellipse cx="94" cy="76" rx="28" ry="22" fill="#E8772F" stroke="#424B35" strokeWidth="2.5" />
            <ellipse cx="112" cy="72" rx="18" ry="15" fill="#FFFDF8" stroke="#424B35" strokeWidth="2.2" />
            <circle cx="88" cy="73" r="4" fill="#F5DF79" />
            <circle cx="98" cy="80" r="3.5" fill="#B4FF54" />
          </g>
        )}
      </svg>
      <span className="absolute bottom-2 left-2 rounded-full bg-[#FFFDF8]/90 px-2 py-0.5 text-[10px] font-semibold text-[#424B35] border border-[#424B35]/15">
        Demo illustration
      </span>
    </div>
  );
};

export const CookPortrait: React.FC<{
  cook: Pick<Cook, 'name' | 'illustrationKey'>;
  size?: number;
}> = ({ cook, size = 56 }) => {
  const palette: Record<Cook['illustrationKey'], { bg: string; apron: string }> = {
    olena: { bg: '#F5DF79', apron: '#FF914D' },
    ilze: { bg: '#E7E1D5', apron: '#5D6750' },
    giulia: { bg: '#FF914D', apron: '#424B35' },
    nino: { bg: '#B4FF54', apron: '#424B35' },
    priya: { bg: '#F5DF79', apron: '#E8772F' },
    kemal: { bg: '#E7E1D5', apron: '#FF914D' },
    default: { bg: '#F5DF79', apron: '#424B35' },
  };
  const c = palette[cook.illustrationKey] ?? palette.default;
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 64 64"
      className="rounded-full border-2 border-[#424B35]/20 shrink-0"
      role="img"
      aria-label={`${cook.name} illustrated portrait`}
    >
      <rect width="64" height="64" rx="32" fill={c.bg} />
      {/* Shoulders / apron */}
      <path d="M14 64C14 48 22 42 32 42C42 42 50 48 50 64H14Z" fill={c.apron} />
      {/* Head */}
      <circle cx="32" cy="28" r="12" fill="#FFFDF8" stroke="#424B35" strokeWidth="2.5" />
      {/* Warm smile */}
      <path d="M27 30C28.5 32.5 35.5 32.5 37 30" stroke="#424B35" strokeWidth="2" strokeLinecap="round" fill="none" />
      <circle cx="28" cy="26" r="1.4" fill="#424B35" />
      <circle cx="36" cy="26" r="1.4" fill="#424B35" />
    </svg>
  );
};
