import { Maximize2 } from 'lucide-react';
import {
  BackwardIcon,
  ForwardIcon,
  LyricsActiveIcon,
  LyricsIcon,
  PauseIcon,
  PlayIcon,
  RepeatIcon,
  RepeatOneIcon,
  ShuffleIcon,
  UpNextIcon,
  VolumeIcon,
} from '@/components/icons/Transport';
import { LogoMark } from '@/components/icons/LogoMark';
import { ExplicitBadge } from '@/components/music/ExplicitBadge';
import { FavoriteButton } from '@/components/music/FavoriteButton';
import { TrackMenu } from '@/components/music/TrackMenu';
import { albumHref } from '@/components/music/links';
import { sizedArtwork } from '@/lib/artwork';
import { usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';
import { Credits, PageLink, pageLink } from './Lcd';
import { MixWindowHighlight } from './NerdStats';
import { albumPageFor } from './nowPlayingLinks';
import { useScrubber } from './useScrubber';

const iconButton =
  'grid size-9 place-items-center rounded-[10px] text-secondary transition-colors hover:bg-nav-selected hover:text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key disabled:opacity-35 aria-pressed:text-key';
const transportButton =
  'grid size-9 place-items-center rounded-full text-primary transition-colors hover:bg-nav-selected focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key disabled:opacity-35';

const titleClass = 'min-w-0 max-w-full truncate type-body-emphasized';

/**
 * The large-screen bottom player (768px and up): one full-width bar with the
 * track at the start, transport and seek line in the middle, and the panel and
 * volume controls at the end. Below 768px the floating PlayerBar pill stands in.
 */
export function DesktopPlayerBar() {
  const sidePanel = useUi((s) => s.sidePanel);
  const toggleSidePanel = useUi((s) => s.toggleSidePanel);
  const setFullScreen = useUi((s) => s.setFullScreen);
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const status = usePlayer((s) => s.status);
  const error = usePlayer((s) => s.error);
  const videoId = nowPlaying?.videoId ?? null;
  const track = usePlayer((s) => {
    const entry = s.queue[s.index]?.track;
    return entry && entry.videoId === s.nowPlaying?.videoId ? entry : null;
  });
  const playing = usePlayer((s) => s.status === 'playing' || s.status === 'buffering');
  const hasTrack = nowPlaying !== null;
  const hasNext = usePlayer((s) => s.index + 1 < s.queue.length || s.repeat !== 'off' || (s.autoplay && s.index >= 0));
  const shuffle = usePlayer((s) => s.shuffle);
  const repeat = usePlayer((s) => s.repeat);
  const { togglePlay, next, previous, toggleShuffle, cycleRepeat } = usePlayer.getState();

  const album = track?.album ?? null;

  return (
    <footer
      className="hidden h-(--desktop-player-height) grid-cols-[minmax(180px,1fr)_minmax(320px,2fr)_minmax(180px,1fr)] items-center gap-6 glass-material px-5 shadow-desktop-bar md:grid"
      role="region"
      aria-label="Player"
    >
      {/* Track */}
      <div className="flex min-w-0 items-center gap-3">
        <button
          type="button"
          className="group/art relative size-12 flex-none overflow-hidden rounded-artwork-sm bg-quinary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key"
          aria-label="Open full screen player"
          onClick={() => setFullScreen(true)}
        >
          {nowPlaying?.artworkUrl ? (
            <img
              key={nowPlaying.artworkUrl}
              src={sizedArtwork(nowPlaying.artworkUrl, 96)}
              alt=""
              referrerPolicy="no-referrer"
              decoding="async"
              className="size-full object-cover opacity-0 transition-opacity duration-200 ease-in data-loaded:opacity-100"
              onLoad={(e) => e.currentTarget.setAttribute('data-loaded', '')}
            />
          ) : (
            <span className="grid size-full place-items-center text-tertiary">
              <LogoMark size={22} />
            </span>
          )}
          <span
            className="absolute inset-0 grid place-items-center bg-[rgb(0_0_0/0.5)] text-white opacity-0 transition-opacity duration-200 group-hover/art:opacity-100 group-focus-visible/art:opacity-100"
            aria-hidden="true"
          >
            <Maximize2 size={15} strokeWidth={2.25} />
          </span>
        </button>
        {nowPlaying ? (
          <>
            <div className="min-w-0 flex-1">
              <div className="flex min-w-0 items-center">
                <PageLink
                  className={`${titleClass} ${pageLink}`}
                  href={albumHref(album?.id ?? null)}
                  resolve={() => albumPageFor(nowPlaying.videoId, album, [nowPlaying.title, nowPlaying.artist].filter(Boolean).join(' '))}
                >
                  {nowPlaying.title}
                </PageLink>
                {track?.explicit && <ExplicitBadge size={11} />}
              </div>
              {status === 'error' ? (
                <span className="block truncate type-callout-medium text-key">{error}</span>
              ) : (
                <span className="block truncate type-callout-medium text-secondary">
                  {nowPlaying.artist ? (
                    <Credits videoId={nowPlaying.videoId} line={nowPlaying.artist} artists={track?.artists ?? []} />
                  ) : (
                    ''
                  )}
                </span>
              )}
            </div>
            <FavoriteButton videoId={videoId} className={`${iconButton} flex-none`} />
          </>
        ) : (
          <div className="min-w-0 flex-1">
            <p className="truncate type-body-emphasized text-primary">
              {status === 'loading' ? 'Loading…' : 'Nothing playing'}
            </p>
            <p className="truncate type-callout-medium text-secondary">Pick a song or a mix to start listening</p>
          </div>
        )}
      </div>

      {/* Transport and seek */}
      <div className="flex min-w-0 flex-col items-center gap-1.5">
        <div className="flex items-center gap-1.5">
          <button className={iconButton} aria-label="Shuffle" aria-pressed={shuffle} onClick={toggleShuffle}>
            <ShuffleIcon size={22} />
          </button>
          <button className={transportButton} disabled={!hasTrack} aria-label="Previous" onClick={previous}>
            <BackwardIcon size={24} />
          </button>
          <button
            className="grid size-11 place-items-center rounded-full bg-key text-white transition-[filter,transform] hover:brightness-[1.08] active:scale-95 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key disabled:opacity-35"
            disabled={!hasTrack}
            aria-label={playing ? 'Pause' : 'Play'}
            onClick={togglePlay}
          >
            {playing ? <PauseIcon size={22} /> : <PlayIcon size={22} />}
          </button>
          <button className={transportButton} disabled={!hasTrack || !hasNext} aria-label="Next" onClick={next}>
            <ForwardIcon size={24} />
          </button>
          <button className={iconButton} aria-label={repeat === 'one' ? 'Repeat one' : 'Repeat'} aria-pressed={repeat !== 'off'} onClick={cycleRepeat}>
            {repeat === 'one' ? <RepeatOneIcon size={22} /> : <RepeatIcon size={22} />}
          </button>
        </div>
        <SeekLine />
      </div>

      {/* Panels and volume */}
      <div className="flex items-center justify-end gap-1">
        {track && <TrackMenu track={track} className={iconButton} placement="above-end" />}
        <button
          className={iconButton}
          aria-label="Lyrics"
          aria-pressed={sidePanel === 'lyrics'}
          onClick={() => toggleSidePanel('lyrics')}
        >
          {sidePanel === 'lyrics' ? <LyricsActiveIcon size={19} /> : <LyricsIcon size={19} />}
        </button>
        <button
          className={iconButton}
          aria-label="Up Next"
          aria-pressed={sidePanel === 'up-next'}
          onClick={() => toggleSidePanel('up-next')}
        >
          <UpNextIcon size={19} />
        </button>
        <InlineVolume />
        <button
          className={iconButton}
          aria-label="Open full screen player"
          onClick={() => setFullScreen(true)}
        >
          <Maximize2 size={18} strokeWidth={1.9} />
        </button>
      </div>
    </footer>
  );
}

/** Elapsed, the seek line, and remaining time, on one row under the transport. */
function SeekLine() {
  const { bar, elapsed, remaining, dragging, handlers } = useScrubber();
  return (
    <div className="flex w-full max-w-[560px] items-center gap-2.5">
      <span ref={elapsed} className="w-9 flex-none text-end type-caption-1 tabular-nums text-secondary">
        0:00
      </span>
      <div
        className="group/scrub relative h-4 min-w-0 flex-1 cursor-pointer touch-none"
        data-scrubber
        data-dragging={dragging || undefined}
        {...handlers}
      >
        <div
          className="absolute inset-x-0 top-1/2 h-1 -translate-y-1/2 overflow-hidden rounded-full bg-quaternary transition-[height] group-hover/scrub:h-1.5 group-data-dragging/scrub:h-1.5"
          aria-hidden="true"
        >
          <MixWindowHighlight />
          <div ref={bar} className="relative size-full origin-left scale-x-(--progress) bg-primary [--progress:0]" />
        </div>
      </div>
      <span ref={remaining} className="w-9 flex-none type-caption-1 tabular-nums text-secondary">
        -0:00
      </span>
    </div>
  );
}

/** Speaker mute toggle and a level slider that is always visible on the desktop bar. */
function InlineVolume() {
  const volume = usePlayer((s) => s.volume);
  const muted = usePlayer((s) => s.muted);
  const setVolume = usePlayer((s) => s.setVolume);
  const toggleMute = usePlayer((s) => s.toggleMute);
  const level = muted ? 0 : volume;
  return (
    <div className="mx-1.5 flex items-center gap-1.5">
      <button
        className={iconButton}
        aria-label={muted ? 'Unmute' : 'Mute'}
        aria-pressed={muted}
        onClick={toggleMute}
      >
        <VolumeIcon level={level} size={18} />
      </button>
      <input
        type="range"
        min={0}
        max={1}
        step={0.01}
        value={level}
        aria-label="Volume"
        className="h-4 w-20 cursor-pointer appearance-none bg-transparent focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-key [&::-moz-range-thumb]:size-3 [&::-moz-range-thumb]:rounded-full [&::-moz-range-thumb]:border-0 [&::-moz-range-thumb]:bg-white [&::-moz-range-thumb]:shadow-[0_0_2px_#0006] [&::-moz-range-track]:h-1 [&::-moz-range-track]:rounded-[2px] [&::-moz-range-track]:bg-[linear-gradient(to_right,var(--systemPrimary)_var(--fill),var(--systemQuaternary)_var(--fill))] [&::-webkit-slider-runnable-track]:h-1 [&::-webkit-slider-runnable-track]:rounded-[2px] [&::-webkit-slider-runnable-track]:bg-[linear-gradient(to_right,var(--systemPrimary)_var(--fill),var(--systemQuaternary)_var(--fill))] [&::-webkit-slider-thumb]:-mt-1 [&::-webkit-slider-thumb]:size-3 [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:bg-white [&::-webkit-slider-thumb]:shadow-[0_0_2px_#0006]"
        style={{ '--fill': `${level * 100}%` } as React.CSSProperties}
        onChange={(e) => setVolume(Number(e.currentTarget.value))}
      />
    </div>
  );
}
