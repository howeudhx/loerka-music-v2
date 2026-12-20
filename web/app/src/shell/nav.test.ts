// @vitest-environment happy-dom
import { act, createElement } from 'react';
import { createRoot } from 'react-dom/client';
import { describe, expect, it, vi } from 'vitest';
import { matchPath } from 'react-router';
import {
  BETA_DESIGN_NOTICE_PARAGRAPHS,
  BETA_DESIGN_NOTICE_TITLE,
  BetaDesignNotice,
} from '@/components/BetaDesignNotice';
import { LIBRARY_SECTIONS } from '@/data/music/library';
import { TrackShelf } from '@/components/music/ShelfView';
import { pages } from '@/pageRegistry';
import { useUi } from '@/state/ui';
import { chromePaths, libraryPath } from './nav';

const registered = (path: string) => pages.some((page) => matchPath(page.path, path) !== null);

describe('shell destinations', () => {
  it.each(chromePaths)('%s has a registered page', (path) => {
    expect(registered(path), `no route for ${path}`).toBe(true);
  });

  it.each(Object.keys(LIBRARY_SECTIONS))('library section %s has a registered page', (section) => {
    const path = libraryPath(section);
    expect(registered(path), `no route for ${path}`).toBe(true);
  });
});

describe('Beta Design', () => {
  it('stores the setting so the restarted app comes back in Nebula mode', () => {
    localStorage.clear();
    useUi.getState().setBetaDesign(true);
    expect(useUi.getState().betaDesign).toBe(true);
    expect(localStorage.getItem('bitchord:beta-design')).toBe('1');
    useUi.getState().setBetaDesign(false);
    expect(useUi.getState().betaDesign).toBe(false);
    expect(localStorage.getItem('bitchord:beta-design')).toBeNull();
  });

  it('shows the full Thai notice before turning on and honours confirm, cancel and Escape', () => {
    (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
    const host = document.createElement('div');
    document.body.append(host);
    const root = createRoot(host);
    const onConfirm = vi.fn();
    const onDismiss = vi.fn();

    act(() => {
      root.render(createElement(BetaDesignNotice, { onConfirm, onDismiss }));
    });

    const dialog = host.querySelector('[role="dialog"]');
    expect(dialog?.getAttribute('aria-modal')).toBe('true');
    expect(dialog?.textContent).toContain(BETA_DESIGN_NOTICE_TITLE);
    for (const paragraph of BETA_DESIGN_NOTICE_PARAGRAPHS) {
      expect(dialog?.textContent).toContain(paragraph);
    }

    const buttons = [...host.querySelectorAll('button')];
    const cancel = buttons.find((b) => b.textContent === 'ยกเลิก')!;
    const confirm = buttons.find((b) => b.textContent === 'ยอมรับและเปิดใช้งาน')!;
    expect(document.activeElement).toBe(confirm);

    act(() => cancel.click());
    expect(onDismiss).toHaveBeenCalledTimes(1);

    act(() => confirm.click());
    expect(onConfirm).toHaveBeenCalledTimes(1);

    act(() => {
      document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    });
    expect(onDismiss).toHaveBeenCalledTimes(2);

    act(() => root.unmount());
    host.remove();
  });
});

describe('Recently Played shelf', () => {
  it('keeps the desktop heading and an empty-state note when there is no history', () => {
    const host = document.createElement('div');
    document.body.append(host);
    const root = createRoot(host);
    act(() => {
      root.render(
        createElement(TrackShelf, {
          title: 'Recently Played',
          tracks: [],
          source: { title: 'Recently Played', type: 'home' },
          empty: 'Tracks you play will show up here.',
        }),
      );
    });
    expect(host.textContent).toContain('Recently Played');
    expect(host.textContent).toContain('Tracks you play will show up here.');
    act(() => root.unmount());
    host.remove();
  });
});
