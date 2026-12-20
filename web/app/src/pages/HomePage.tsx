import { useEffect, useRef, type ReactNode } from 'react';
import { PageHeader } from '@/components/PageHeader';
import { BetaHome } from '@/components/music/BetaHome';
import { HomeHero } from '@/components/music/HomeHero';
import { Shelves, TrackShelf } from '@/components/music/ShelfView';
import { LoadError, LoadMoreError, NeedsExtension } from '@/components/music/States';
import { HomeSkeleton } from '@/skeletons/PageSkeletons';
import { ShelfSkeleton } from '@/skeletons/ShelfSkeleton';
import { useHome, useLibrary, useYouTubeReady } from '@/data/music/queries';
import type { Track } from '@/data/music/types';
import { useUi } from '@/state/ui';

/** Recently Played (the phone's home puts it first): the last few tracks the listener played. */
const RECENT_TITLE = 'Recently Played';
const RECENT_LIMIT = 10;
const RECENT_SOURCE = { title: RECENT_TITLE, type: 'home' as const };

function useRecentlyPlayed(): Track[] {
  const history = useLibrary('recent');
  const first = history.data?.pages[0]?.data.tracks ?? [];
  const seen = new Set<string>();
  return first.filter((t) => !seen.has(t.videoId) && seen.add(t.videoId)).slice(0, RECENT_LIMIT);
}

/** YouTube Music's home feed, as Apple's Home: shelf after shelf, more as you scroll. */
export default function HomePage() {
  const { missing } = useYouTubeReady();
  const home = useHome();
  const recent = useRecentlyPlayed();
  const betaDesign = useUi((s) => s.betaDesign);
  const sentinel = useRef<HTMLDivElement>(null);
  const betaSentinel = useRef<HTMLDivElement>(null);

  // Loads the next shelves before the bottom comes into view; after a failed
  // page it waits for Try Again rather than retrying on every scroll.
  useEffect(() => {
    const targets = [sentinel.current, betaSentinel.current].filter((el): el is HTMLDivElement => el !== null);
    if (!targets.length || !home.hasNextPage || home.isFetchNextPageError) return;
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry?.isIntersecting && !home.isFetchingNextPage) void home.fetchNextPage();
      },
      { root: document.getElementById('scrollable-page'), rootMargin: '600px' },
    );
    for (const target of targets) observer.observe(target);
    return () => observer.disconnect();
  }, [home.hasNextPage, home.isFetchingNextPage, home.isFetchNextPageError, home.fetchNextPage, betaDesign]);

  // YouTube's feed can carry its own, older Recently Played; the history wins, as on the phone.
  const shelves = home.data
    ? home.data.pages
        .flatMap((page) => page.data)
        .filter((shelf) => !(recent.length > 0 && shelf.title.trim().toLowerCase() === RECENT_TITLE.toLowerCase()))
    : [];

  let feed: ReactNode;
  if (missing) {
    feed = (
      <>
        <PageHeader title="Home" className="md:hidden" />
        <div className="hidden md:block">
          <HomeHero recent={recent} shelves={[]} loading={false} missing />
        </div>
        <NeedsExtension />
        <div className="hidden md:block">
          <TrackShelf
            title={RECENT_TITLE}
            tracks={[]}
            source={RECENT_SOURCE}
            empty="Install the BitChord extension to fill this from your YouTube Music history."
          />
        </div>
      </>
    );
  } else if (home.isError && !home.data) {
    // Only a failed first page replaces the feed; a later one is shown under it.
    feed = (
      <>
        <PageHeader title="Home" className="md:hidden" />
        <div className="hidden md:block">
          <HomeHero recent={recent} shelves={[]} loading={false} missing={false} />
        </div>
        <LoadError error={home.error} onRetry={() => void home.refetch()} />
      </>
    );
  } else if (!home.data) {
    feed = (
      <>
        <div className="hidden md:block">
          <HomeHero recent={recent} shelves={[]} loading missing={false} />
        </div>
        <HomeSkeleton />
      </>
    );
  } else {
    feed = (
      <>
        <PageHeader title="Home" className="md:hidden" />
        <div className="hidden md:block">
          <HomeHero recent={recent} shelves={shelves} loading={false} missing={false} />
        </div>
        {/* Below 768px Recently Played leads, as on the phone. On large screens the
            card shelves (the mixes) come first and Recently Played sits under them
            as a compact strip, as in the desktop reference layout. */}
        <div className="flex flex-col">
          {recent.length > 0 ? (
            <div className="md:order-2">
              <TrackShelf title={RECENT_TITLE} to="/library/recent" tracks={recent} source={RECENT_SOURCE} />
            </div>
          ) : (
            <div className="hidden md:order-2 md:block">
              <TrackShelf
                title={RECENT_TITLE}
                tracks={[]}
                source={RECENT_SOURCE}
                empty="Tracks you play will show up here."
              />
            </div>
          )}
          <div className="md:order-1">
            <Shelves shelves={shelves} />
          </div>
        </div>
        <div ref={sentinel} />
        {home.isFetchingNextPage && <ShelfSkeleton kind="square" />}
        {home.isFetchNextPageError && <LoadMoreError onRetry={() => void home.fetchNextPage()} />}
      </>
    );
  }

  if (!betaDesign) return feed;

  // Beta Design replaces the phone home with the Nebula screen; large screens keep the desktop home.
  return (
    <>
      <div className="md:hidden">
        <BetaHome
          missing={missing}
          loading={!home.data}
          error={home.isError && !home.data ? home.error : null}
          onRetry={() => void home.refetch()}
          shelves={shelves}
          recent={recent}
        />
        <div ref={betaSentinel} />
      </div>
      <div className="hidden md:block">{feed}</div>
    </>
  );
}
