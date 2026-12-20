import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { PrefetchLink } from '@/components/PrefetchLink';
import { shelfHeader, shelfKinds, shelfList, shelfSection, type ShelfKind } from '@/components/shelf';
import type { MusicItem, Shelf, Track } from '@/data/music/types';
import type { QueueSource } from '@/playback/queue/timeline';
import { PlayIcon } from '@/components/icons/Transport';
import { Artwork } from './Artwork';
import { browseHref, formatDuration } from './links';
import { CircleLockup, SquareLockup, TrackLockup, VideoLockup } from './Lockups';
import { playList } from './play';
import { TrackMenu } from './TrackMenu';

// Arrow buttons (report §2): 28×52 glass pills, only ≥1000px, shown on shelf hover.
const arrow =
  'absolute top-1/2 z-3 hidden h-13 w-7 -translate-y-1/2 place-items-center rounded-pill bg-thin-material text-secondary opacity-0 transition-[opacity,background-color,color] duration-(--duration-arrow) ease-linear [backdrop-filter:saturate(180%)_blur(60px)] hover:text-primary disabled:pointer-events-none lg:grid lg:enabled:group-hover/shelf:opacity-100';

function renderItem(shelf: Shelf, item: MusicItem): ReactNode {
  switch (shelf.layout) {
    case 'tracks':
      return <TrackLockup item={item} />;
    case 'video':
      return <VideoLockup item={item} />;
    case 'circle':
      return <CircleLockup item={item} />;
    default:
      return <SquareLockup item={item} />;
  }
}

/**
 * A shelf's scrolling row with Apple's hover arrows (report §2), around any
 * list items: the shelves below, and the artist page's Top Songs.
 */
export function ShelfScroller({ kind, children }: { kind: ShelfKind; children: ReactNode }) {
  const list = useRef<HTMLUListElement>(null);
  const [edges, setEdges] = useState({ start: true, end: true });

  const measure = useCallback(() => {
    const el = list.current;
    if (!el) return;
    setEdges({ start: el.scrollLeft <= 2, end: el.scrollLeft + el.clientWidth >= el.scrollWidth - 2 });
  }, []);

  useEffect(() => {
    measure();
    const el = list.current;
    if (!el) return;
    const observer = new ResizeObserver(measure);
    observer.observe(el);
    return () => observer.disconnect();
  }, [measure]);

  /** Pages by one viewport of columns, as Apple's arrows do. */
  const page = (direction: 1 | -1) => {
    const el = list.current;
    if (!el) return;
    const gutter = Number.parseFloat(getComputedStyle(el).paddingInlineStart) || 0;
    el.scrollBy({ left: direction * (el.clientWidth - gutter * 2), behavior: 'smooth' });
  };

  return (
    <div className="group/shelf relative">
      <button
        className={`${arrow} left-1.5`}
        aria-label="Previous Page"
        disabled={edges.start}
        onClick={() => page(-1)}
      >
        <ChevronLeft size={20} strokeWidth={2.4} />
      </button>
      <ul ref={list} className={`${shelfList} ${shelfKinds[kind]}`} onScroll={measure}>
        {children}
      </ul>
      <button
        className={`${arrow} right-1.5`}
        aria-label="Next Page"
        disabled={edges.end}
        onClick={() => page(1)}
      >
        <ChevronRight size={20} strokeWidth={2.4} />
      </button>
    </div>
  );
}

/** A shelf's title, a link with a chevron when there's a page behind it. */
function ShelfTitle({ title, to }: { title: string; to?: string | null }) {
  return (
    <div className={shelfHeader}>
      <h2 className="type-title-2-emphasized">
        {to ? (
          <PrefetchLink to={to} className="group/title inline-flex items-center gap-0.5">
            {title}
            <ChevronRight size={18} strokeWidth={2.6} className="text-secondary group-hover/title:text-primary" />
          </PrefetchLink>
        ) : (
          title
        )}
      </h2>
    </div>
  );
}

export const trackItem = (track: Track): MusicItem => ({
  kind: 'song',
  id: track.videoId,
  title: track.title,
  subtitle: track.album?.name ?? '',
  artists: track.artists,
  album: track.album,
  thumbnail: track.thumbnail,
  wide: false,
  durationSec: track.durationSec,
  explicit: track.explicit,
});

const STRIP_LIMIT = 6;

/** A song in the large-screen compact strip: 56px cover, title and artist, length, menu. */
function TrackStripItem({ track, onPlay }: { track: Track; onPlay: () => void }) {
  const byline = track.artists.map((a) => a.name).join(', ') || track.album?.name || '';
  return (
    <div className="group/strip grid grid-cols-[56px_minmax(0,1fr)_auto_auto] items-center gap-x-4 py-1.5">
      <button className="group/art relative size-14 rounded-artwork-md" aria-label={`Play ${track.title}`} onClick={onPlay}>
        <Artwork src={track.thumbnail} displayWidth={56} radius="var(--radius-artwork-medium)" />
        <span
          className="absolute inset-0 grid place-items-center rounded-[inherit] bg-lockup-hover text-white opacity-0 transition-opacity duration-100 ease-in group-hover/strip:opacity-100 group-focus-visible/art:opacity-100"
          aria-hidden="true"
        >
          <PlayIcon size={18} />
        </span>
      </button>
      <div className="flex min-w-0 flex-col gap-0.5">
        <button className="min-w-0 truncate text-left type-body-emphasized hover:underline" onClick={onPlay}>
          {track.title}
        </button>
        <span className="truncate type-callout text-secondary">{byline}</span>
      </div>
      <span className="type-callout tabular-nums text-secondary">{formatDuration(track.durationSec)}</span>
      <TrackMenu
        track={track}
        className="grid size-9 place-items-center rounded-full text-secondary transition-colors hover:bg-quinary hover:text-primary focus-visible:opacity-100 data-open:bg-quinary data-open:text-primary"
      />
    </div>
  );
}

/**
 * Songs as a shelf: four rows on phones (the phone's Top Songs and Recently
 * Played), and from 768px a three-column strip of compact rows. Any one plays
 * the whole shelf from there.
 */
export function TrackShelf({
  title,
  to,
  tracks,
  source,
  empty,
}: {
  title: string;
  to?: string | null;
  tracks: Track[];
  source: QueueSource;
  empty?: string;
}) {
  const strip = tracks.slice(0, STRIP_LIMIT);
  if (tracks.length === 0 && empty) {
    return (
      <section className={`${shelfSection} hidden md:block`} aria-label={title}>
        <ShelfTitle title={title} to={null} />
        <p className="mx-(--body-gutter) type-callout text-secondary">{empty}</p>
      </section>
    );
  }
  return (
    <section className={shelfSection} aria-label={title}>
      <ShelfTitle title={title} to={to} />
      <div className="md:hidden">
        <ShelfScroller key={tracks.length} kind="tracks">
          {tracks.map((track, i) => (
            <li key={track.videoId}>
              <TrackLockup item={trackItem(track)} onPlay={() => playList(tracks, i, { source })} />
            </li>
          ))}
        </ShelfScroller>
      </div>
      <ul className="mx-(--body-gutter) hidden md:grid md:grid-cols-3 md:gap-x-8 md:gap-y-1">
        {strip.map((track, i) => (
          <li key={track.videoId}>
            <TrackStripItem track={track} onPlay={() => playList(tracks, i, { source })} />
          </li>
        ))}
      </ul>
    </section>
  );
}

/** A titled horizontal shelf (report §2): grid columns per breakpoint, scroll-snap, hover arrows. */
export function ShelfView({ shelf }: { shelf: Shelf }) {
  return (
    <section className={shelfSection} aria-label={shelf.title}>
      <ShelfTitle title={shelf.title} to={shelf.seeAll ? browseHref(shelf.seeAll) : null} />
      <ShelfScroller key={shelf.items.length} kind={shelf.layout}>
        {shelf.items.map((item, i) => (
          <li key={`${item.id}-${i}`}>{renderItem(shelf, item)}</li>
        ))}
      </ShelfScroller>
    </section>
  );
}

/** Shelves in order, each its own section. */
export function Shelves({ shelves }: { shelves: Shelf[] }) {
  return (
    <>
      {shelves.map((shelf, i) => (
        <ShelfView key={`${shelf.title}-${i}`} shelf={shelf} />
      ))}
    </>
  );
}
