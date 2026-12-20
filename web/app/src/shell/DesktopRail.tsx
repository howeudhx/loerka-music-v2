import { ListMusic, Settings } from 'lucide-react';
import { MdOutlineExtension } from 'react-icons/md';
import { useLocation } from 'react-router';
import { PrefetchLink, PrefetchNavLink } from '@/components/PrefetchLink';
import { LogoMark } from '@/components/icons/LogoMark';
import { HomeIcon, NewIcon, SearchIcon, type NavIconProps } from '@/components/icons/NavIcons';
import { hrefFor } from '@/components/music/links';
import { useLibraryPlaylists, useSignedIn } from '@/data/music/queries';
import { useExtensionUpdate } from '@/extension/useExtensionUpdate';
import { sizedArtwork } from '@/lib/artwork';
import { AccountButton } from './AccountButton';
import { EXTENSION_PATH, HOME_PATH, NEW_PATH, PLAYLISTS_PATH, SEARCH_PATH, SETTINGS_PATH, libraryPath } from './nav';

const tile =
  'grid size-(--desktop-tile-size) place-items-center rounded-desktop-tile text-secondary transition-colors hover:bg-nav-selected hover:text-primary focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key aria-[current=page]:bg-key aria-[current=page]:text-white';

const NAV: { to: string; label: string; Icon: (props: NavIconProps) => React.ReactNode; end?: boolean }[] = [
  { to: HOME_PATH, label: 'Home', Icon: HomeIcon, end: true },
  { to: SEARCH_PATH, label: 'Search', Icon: SearchIcon },
  { to: NEW_PATH, label: 'New', Icon: NewIcon },
];

/**
 * The large-screen left rail (768px and up): brand, primary destinations and
 * the signed-in listener's playlists as small covers, with the account at the
 * foot. Below 768px the Sidebar and MobileTopBar are the navigation instead.
 */
export function DesktopRail() {
  const signedIn = useSignedIn();
  const playlists = useLibraryPlaylists();
  const location = useLocation();
  const update = useExtensionUpdate();
  const covers = (playlists.data ?? []).slice(0, 4);

  return (
    <aside
      className="absolute inset-y-0 left-0 z-(--z-web-chrome) hidden w-(--desktop-rail-width) flex-col items-center gap-1 py-3 md:flex"
      aria-label="Main"
    >
      <PrefetchLink
        to={HOME_PATH}
        className="mb-2 grid size-11 place-items-center rounded-desktop-tile text-key focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key"
        aria-label="BitChord, Home"
      >
        <LogoMark size={26} />
      </PrefetchLink>

      <nav className="flex flex-col items-center gap-1" aria-label="Primary">
        {NAV.map(({ to, label, Icon, end }) => (
          <PrefetchNavLink key={to} to={to} end={end} className={tile} aria-label={label} title={label}>
            <Icon size={22} />
          </PrefetchNavLink>
        ))}
        <PrefetchNavLink
          to={libraryPath('songs')}
          className={tile}
          aria-label="Library"
          title="Library"
        >
          <ListMusic size={21} strokeWidth={1.9} />
        </PrefetchNavLink>
        <PrefetchNavLink to={SETTINGS_PATH} className={tile} aria-label="Settings" title="Settings">
          <Settings size={20} strokeWidth={1.9} />
        </PrefetchNavLink>
      </nav>

      {signedIn && covers.length > 0 && (
        <>
          <span className="my-2 h-px w-7 flex-none bg-divider" aria-hidden="true" />
          <ul className="flex min-h-0 flex-col items-center gap-2 overflow-y-auto [scrollbar-width:none]" aria-label="Playlists">
            {covers.map((item) => {
              const to = hrefFor(item) ?? PLAYLISTS_PATH;
              const current = location.pathname === to;
              return (
                <li key={item.id} className="flex-none">
                  <PrefetchLink
                    to={to}
                    title={item.title}
                    aria-label={`Playlist: ${item.title}`}
                    aria-current={current ? 'page' : undefined}
                    className="block size-10 overflow-hidden rounded-[10px] bg-quinary ring-offset-2 ring-offset-page transition-[box-shadow] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-key aria-[current=page]:ring-2 aria-[current=page]:ring-key"
                  >
                    {item.thumbnail ? (
                      <img
                        src={sizedArtwork(item.thumbnail, 80)}
                        alt=""
                        referrerPolicy="no-referrer"
                        decoding="async"
                        className="size-full object-cover"
                      />
                    ) : (
                      <span className="grid size-full place-items-center text-secondary">
                        <ListMusic size={18} strokeWidth={1.9} aria-hidden="true" />
                      </span>
                    )}
                  </PrefetchLink>
                </li>
              );
            })}
          </ul>
        </>
      )}

      <div className="mt-auto flex flex-none flex-col items-center gap-1.5">
        <PrefetchNavLink
          to={EXTENSION_PATH}
          className={`${tile} relative`}
          aria-label={update.state === 'available' ? 'BitChord Extension, update available' : 'BitChord Extension'}
          title="BitChord Extension"
        >
          <MdOutlineExtension size={20} />
          {update.state === 'available' && (
            <span className="absolute top-2 right-2 size-2 rounded-full bg-key" aria-hidden="true" />
          )}
        </PrefetchNavLink>
        <div className="mt-1">
          <AccountButton compact />
        </div>
      </div>
    </aside>
  );
}
