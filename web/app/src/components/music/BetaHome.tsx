import { Compass, Library, Pause, Play, RefreshCw, Search, Settings } from 'lucide-react';
import type { ReactNode } from 'react';
import { PrefetchLink } from '@/components/PrefetchLink';
import type { MusicItem, Shelf, Track } from '@/data/music/types';
import { usePlayer } from '@/state/player';
import { Artwork } from './Artwork';
import { hrefFor } from './links';
import { playTrack } from './play';
import { trackItem } from './ShelfView';

export interface BetaHomeProps {
  missing: boolean;
  loading: boolean;
  error: unknown;
  onRetry: () => void;
  shelves: Shelf[];
  recent: Track[];
}

const CARD =
  'flex w-[148px] flex-none snap-start flex-col gap-2 rounded-(--nebula-radius-sm) border border-(--nebula-border) bg-(--nebula-surface) p-2 text-left transition-[transform,background-color] duration-200 hover:bg-(--nebula-surface-2) focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--nebula-accent) active:scale-[0.97]';

const SHELF_ROW =
  'flex snap-x snap-mandatory gap-3 overflow-x-auto px-5 pb-2 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden';

function ShelfCard({ item }: { item: MusicItem }) {
  const href = hrefFor(item);
  const cover = (
    <span className="relative block aspect-square w-full overflow-hidden rounded-[16px] bg-(--nebula-cover)">
      {item.thumbnail && <Artwork src={item.thumbnail} displayWidth={148} radius="16px" className="size-full" />}
    </span>
  );
  const text = (
    <>
      <span className="line-clamp-1 text-[14px] leading-[1.3] font-semibold text-(--nebula-heading)">{item.title}</span>
      <span className="line-clamp-1 text-[12px] leading-[1.3] text-(--nebula-subtle)">{item.subtitle}</span>
    </>
  );
  if (href) {
    return (
      <PrefetchLink to={href} className={CARD} aria-label={item.title}>
        {cover}
        <span className="flex flex-col gap-0.5">{text}</span>
      </PrefetchLink>
    );
  }
  return (
    <button type="button" className={CARD} aria-label={`Play ${item.title}`} onClick={() => playTrack(item)}>
      {cover}
      <span className="flex flex-col gap-0.5">{text}</span>
    </button>
  );
}

function LoadingState() {
  return (
    <div className="space-y-7 px-5 pt-7" aria-busy="true" aria-label="Loading your mixes">
      <div className="space-y-3">
        <div className="motion-safe:animate-pulse h-5 w-36 rounded-full bg-(--nebula-surface-2)" />
        <div className="flex gap-3 overflow-hidden">
          {[0, 1, 2].map((i) => (
            <div key={i} className="motion-safe:animate-pulse h-[198px] w-[148px] flex-none rounded-(--nebula-radius-sm) bg-(--nebula-surface)" />
          ))}
        </div>
      </div>
      <div className="space-y-3">
        <div className="motion-safe:animate-pulse h-5 w-44 rounded-full bg-(--nebula-surface-2)" />
        <div className="flex gap-3 overflow-hidden">
          {[0, 1, 2].map((i) => (
            <div key={i} className="motion-safe:animate-pulse h-[198px] w-[148px] flex-none rounded-(--nebula-radius-sm) bg-(--nebula-surface)" />
          ))}
        </div>
      </div>
      <span className="sr-only">Loading your mixes…</span>
    </div>
  );
}

function MessageCard({ title, body, action }: { title: string; body: string; action: ReactNode }) {
  return (
    <div className="mx-5 mt-7 rounded-(--nebula-radius-md) border border-(--nebula-border) bg-(--nebula-surface) p-5 shadow-(--nebula-shadow-1)">
      <h2 className="text-[18px] leading-tight font-bold text-(--nebula-heading)">{title}</h2>
      <p className="mt-1.5 text-[14px] leading-[1.55] text-(--nebula-muted)">{body}</p>
      <div className="mt-4">{action}</div>
    </div>
  );
}

const ACTION_BUTTON =
  'inline-flex min-h-11 items-center justify-center gap-2 rounded-[14px] bg-(--nebula-accent) px-4 text-[15px] font-bold text-[#140c2e] transition-[transform,filter] duration-150 hover:brightness-110 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white active:scale-[0.98]';

/** Beta Design: the Nebula home screen for phones. */
export function BetaHome({ missing, loading, error, onRetry, shelves, recent }: BetaHomeProps) {
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const status = usePlayer((s) => s.status);
  const togglePlay = usePlayer((s) => s.togglePlay);

  const allShelves: Shelf[] = [
    ...(recent.length > 0
      ? [
          {
            title: 'Recently Played',
            strapline: null,
            layout: 'tracks' as const,
            items: recent.map(trackItem),
            seeAll: null,
          },
        ]
      : []),
    ...shelves,
  ];
  const featured = allShelves.flatMap((s) => s.items).find((item) => item.kind === 'song') ?? null;
  const playing = status === 'playing' || status === 'buffering';
  const heroTitle = nowPlaying?.title ?? featured?.title ?? 'Your next mix';
  const heroSubtitle = nowPlaying?.artist ?? featured?.subtitle ?? 'Mixes picked from what you listen to';
  const heroEyebrow = nowPlaying ? 'Now playing' : 'Featured for you';
  const onHeroAction = () => {
    if (nowPlaying) togglePlay();
    else if (featured) playTrack(featured);
  };

  const tiles: { to: string; label: string; Icon: typeof Search }[] = [
    { to: '/search', label: 'Search', Icon: Search },
    { to: '/new', label: 'Explore', Icon: Compass },
    { to: '/library/recent', label: 'Library', Icon: Library },
  ];

  return (
    <div className="nebula relative isolate min-h-full overflow-hidden bg-(--nebula-bg) bg-[image:var(--nebula-gradient)] pb-8 text-(--nebula-text)">
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 -z-10 h-[320px] bg-[image:var(--nebula-glow)]"
      />
      <header className="flex items-start justify-between gap-3 px-5 pt-5">
        <div>
          <p className="text-[11px] leading-none font-bold tracking-[0.24em] text-(--nebula-accent) uppercase">Nebula</p>
          <h1 className="mt-1.5 text-[28px] leading-[1.1] font-bold tracking-[-0.02em] text-(--nebula-heading)">Good evening</h1>
          <p className="mt-1 text-[15px] leading-[1.4] text-(--nebula-muted)">What do you want to hear?</p>
        </div>
        <PrefetchLink
          to="/settings"
          aria-label="Settings"
          className="grid size-11 flex-none place-items-center rounded-full border border-(--nebula-border) bg-(--nebula-surface-3) text-(--nebula-text) transition-[transform,background-color] duration-150 hover:bg-(--nebula-surface-2) focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--nebula-accent) active:scale-[0.95]"
        >
          <Settings size={20} aria-hidden="true" />
        </PrefetchLink>
      </header>

      <PrefetchLink
        to="/search"
        className="mx-5 mt-5 flex min-h-12 items-center gap-3 rounded-(--nebula-radius-lg) border border-(--nebula-border) bg-(--nebula-surface-2) px-4 text-[15px] text-(--nebula-subtle) transition-colors duration-150 hover:bg-(--nebula-surface-3) focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--nebula-accent)"
      >
        <Search size={18} aria-hidden="true" />
        <span>Search songs, artists, albums</span>
      </PrefetchLink>

      <nav aria-label="Quick actions" className="mx-5 mt-4 grid grid-cols-3 gap-3">
        {tiles.map(({ to, label, Icon }) => (
          <PrefetchLink
            key={to}
            to={to}
            className="flex min-h-[72px] flex-col items-center justify-center gap-2 rounded-(--nebula-radius-sm) border border-(--nebula-border) bg-(--nebula-surface) text-[13px] font-semibold text-(--nebula-text) transition-[transform,background-color] duration-150 hover:bg-(--nebula-surface-2) focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--nebula-accent) active:scale-[0.97]"
          >
            <span className="grid size-9 place-items-center rounded-full bg-(--nebula-surface-3) text-(--nebula-accent)" aria-hidden="true">
              <Icon size={18} />
            </span>
            {label}
          </PrefetchLink>
        ))}
      </nav>

      {missing ? (
        <MessageCard
          title="Your mixes need the extension"
          body="BitChord loads YouTube Music through the browser extension. Add it, then come back for your Nebula mixes."
          action={
            <PrefetchLink to="/extension" className={ACTION_BUTTON}>
              Get the extension
            </PrefetchLink>
          }
        />
      ) : error ? (
        <MessageCard
          title="Couldn’t load your mixes"
          body={error instanceof Error ? error.message : String(error)}
          action={
            <button type="button" className={ACTION_BUTTON} onClick={onRetry}>
              <RefreshCw size={16} aria-hidden="true" />
              Try again
            </button>
          }
        />
      ) : loading ? (
        <LoadingState />
      ) : (
        <>
          {featured || nowPlaying ? (
            <section aria-label={heroEyebrow} className="mx-5 mt-5">
              <div className="relative overflow-hidden rounded-(--nebula-radius-md) bg-[image:var(--nebula-hero)] p-5 shadow-(--nebula-shadow-2)">
                <div className="flex items-center gap-4">
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] leading-none font-bold tracking-[0.16em] text-white/85 uppercase">{heroEyebrow}</p>
                    <h2 className="mt-2 line-clamp-2 text-[22px] leading-[1.15] font-bold tracking-[-0.01em] text-white">{heroTitle}</h2>
                    <p className="mt-1 line-clamp-1 text-[14px] text-white/90">{heroSubtitle}</p>
                  </div>
                  <button
                    type="button"
                    aria-label={nowPlaying && playing ? 'Pause' : `Play ${heroTitle}`}
                    onClick={onHeroAction}
                    className="grid size-14 flex-none place-items-center rounded-full bg-white text-[#3b169e] shadow-(--nebula-shadow-1) transition-transform duration-150 hover:scale-105 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white active:scale-95"
                  >
                    {nowPlaying && playing ? <Pause size={24} fill="currentColor" aria-hidden="true" /> : <Play size={24} fill="currentColor" className="translate-x-0.5" aria-hidden="true" />}
                  </button>
                </div>
              </div>
            </section>
          ) : null}

          {allShelves.length === 0 ? (
            <MessageCard
              title="Nothing here yet"
              body="Listen to a few songs or search for something you love, and your Nebula shelves will fill in."
              action={
                <PrefetchLink to="/search" className={ACTION_BUTTON}>
                  Search for music
                </PrefetchLink>
              }
            />
          ) : (
            <div className="mt-7 space-y-7">
              {allShelves.map((shelf, index) => (
                <section key={`${shelf.title}-${index}`} aria-labelledby={`nebula-shelf-${index}`}>
                  <h2 id={`nebula-shelf-${index}`} className="px-5 text-[20px] leading-tight font-bold tracking-[-0.01em] text-(--nebula-heading)">
                    {shelf.title}
                  </h2>
                  <div className={`${SHELF_ROW} mt-3`}>
                    {shelf.items.map((item, itemIndex) => (
                      <ShelfCard key={`${item.kind}-${item.id}-${itemIndex}`} item={item} />
                    ))}
                  </div>
                </section>
              ))}
            </div>
          )}
        </>
      )}
    </div>
  );
}
