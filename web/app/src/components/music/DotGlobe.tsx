/**
 * The halftone globe beside the large-screen Home hero: a sphere of dots whose
 * size and opacity follow a fixed land/sea pattern, drawn once in the key
 * colour. It turns slowly, and the global reduced-motion rule holds it still.
 */
const SIZE = 320;
const CENTER = SIZE / 2;
const RADIUS = 148;
const STEP = 11;

interface Dot {
  x: number;
  y: number;
  r: number;
  o: number;
}

function buildDots(): Dot[] {
  const dots: Dot[] = [];
  for (let y = STEP / 2; y < SIZE; y += STEP) {
    for (let x = STEP / 2; x < SIZE; x += STEP) {
      const dx = (x - CENTER) / RADIUS;
      const dy = (y - CENTER) / RADIUS;
      const d = Math.hypot(dx, dy);
      if (d > 1) continue;
      const z = Math.sqrt(1 - d * d);
      const lon = Math.atan2(dx, z);
      const lat = Math.asin(Math.max(-1, Math.min(1, dy)));
      const land =
        Math.sin(lon * 2.3 + Math.cos(lat * 3.1) * 1.6) +
        Math.cos(lat * 4.2 - lon * 1.4) +
        0.45 * Math.sin((lon + lat) * 5.3);
      const isLand = land > 0.35;
      const edge = Math.min(1, (1 - d) * 6);
      dots.push({
        x,
        y,
        r: (isLand ? 2.3 : 1.1) * (0.55 + 0.45 * z) * edge,
        o: (isLand ? 0.95 : 0.3) * (0.35 + 0.65 * z) * edge,
      });
    }
  }
  return dots;
}

const DOTS = buildDots();

export function DotGlobe({ className = '' }: { className?: string }) {
  return (
    <div className={`pointer-events-none flex-none select-none text-key ${className}`} aria-hidden="true">
      <svg
        viewBox={`0 0 ${SIZE} ${SIZE}`}
        className="size-full motion-safe:animate-[desktop-globe-turn_90s_linear_infinite]"
        fill="currentColor"
      >
        {DOTS.map((dot, i) => (
          <circle key={i} cx={dot.x} cy={dot.y} r={dot.r} opacity={dot.o} />
        ))}
      </svg>
    </div>
  );
}
