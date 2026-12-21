import { useMemo } from 'react';
import { PlayIcon, ShuffleIcon } from '@/components/icons/Transport';
import type { MusicItem, Shelf, Track } from '@/data/music/types';
import { DotGlobe } from './DotGlobe';
import { playList, shuffleList, toTrack } from './play';

const HERO_TITLE = 'My Mix';
const HERO_SOURCE = { title: HERO_TITLE, type: 'home' as const };
const MAX_TRACKS = 50;

const primaryButton =
  'inline-flex h-11 items-center gap-2 rounded-full bg-key px-7 type-body-emphasized text-white transition-[filter,transform] hover:brightness-[1.08] active:scale-[0.98] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key disabled:pointer-events-none disabled:opacity-40';
const shuffleButton =
  'grid size-11 place-items-center rounded-desktop-tile bg-quinary text-primary transition-colors hover:bg-nav-selected focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key disabled:pointer-events-none disabled:opacity-40';

const isPlayable = (item: MusicItem) => item.kind === 'song' || item.kind === 'video';

interface HomeHeroProps {
  recent: Track[];
  shelves: Shelf[];
  loading: boolean;
  missing: boolean;
}

/**
 * Large-screen Home hero (768px and up): the oversized two-line title over a
 * soft colour wash, Play and Shuffle for one queue built from the listener's
 * recent history (or the songs on today's home feed), and the halftone globe.
 * Below 768px the page keeps the plain "Home" header.
 */
export function HomeHero({ recent, shelves, loading, missing }: HomeHeroProps) {
  const tracks = useMemo<Track[]>(() => {
    if (recent.length > 0) return recent.slice(0, MAX_TRACKS);
    const seen = new Set<string>();
    const picked: Track[] = [];
    for (const shelf of shelves) {
      for (const item of shelf.items) {
        if (!isPlayable(item) || seen.has(item.id)) continue;
        seen.add(item.id);
        picked.push(toTrack(item));
        if (picked.length >= MAX_TRACKS) return picked;
      }
    }
    return picked;
  }, [recent, shelves]);

  const context = { source: HERO_SOURCE };
  const canPlay = tracks.length > 0;

  return (
    <section
      className="relative isolate flex items-center justify-between gap-6 px-(--body-gutter) pt-10 pb-2 min-[1000px]:pt-14"
      aria-labelledby="home-hero-title"
    >
      {/* Soft wash across the top of the sheet, behind the title and the globe. */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 -top-20 -z-10 h-[460px] bg-[radial-gradient(55%_75%_at_16%_28%,color-mix(in_srgb,var(--keyColor)_30%,transparent),transparent_72%),radial-gradient(42%_60%_at_72%_8%,color-mix(in_srgb,var(--keyColor)_14%,transparent),transparent_70%)]"
      />
      <div className="min-w-0">
        <h1 id="home-hero-title" className="type-desktop-hero text-primary">
          My <span className="block text-key">Mix</span>
        </h1>
        <div className="mt-6 flex flex-wrap items-center gap-3">
          <button
            type="button"
            className={primaryButton}
            disabled={!canPlay}
            onClick={() => playList(tracks, 0, context)}
          >
            <PlayIcon size={18} />
            Play
          </button>
          <button
            type="button"
            className={shuffleButton}
            disabled={!canPlay}
            title="Shuffle"
            onClick={() => shuffleList(tracks, context)}
          >
            <ShuffleIcon size={20} />
            <span className="sr-only">Shuffle</span>
          </button>
        </div>
        {!loading && !canPlay && (
          <p className="mt-3 type-footnote text-secondary">
            {missing
              ? 'Install the BitChord extension to fill this mix from YouTube Music.'
              : 'Nothing to queue yet — play a song or follow a mix and it will show up here.'}
          </p>
        )}
      </div>
      <DotGlobe className="size-[168px] opacity-90 min-[1000px]:size-[280px] min-[1260px]:size-[320px]" />
    </section>
  );
}
