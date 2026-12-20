import { useState } from 'react';
import { BetaDesignNotice } from '@/components/BetaDesignNotice';
import { Toggle } from '@/pages/IntegrationSettings';
import { useUi } from '@/state/ui';

/** Settings row for Beta Design. Turning it on asks first; either way the app restarts. */
export function BetaDesignSetting() {
  const betaDesign = useUi((s) => s.betaDesign);
  const setBetaDesign = useUi((s) => s.setBetaDesign);
  const [noticeOpen, setNoticeOpen] = useState(false);

  const restartWith = (on: boolean) => {
    setBetaDesign(on);
    window.setTimeout(() => window.location.reload(), 80);
  };

  return (
    <>
      <Toggle
        label="Beta Design"
        detail={
          betaDesign
            ? 'Nebula home is on for phones. Turn off to return to the standard home and restart.'
            : 'Nebula-style home screen for phones. Experimental — the notice appears before it turns on.'
        }
        checked={betaDesign}
        onChange={(on) => {
          if (on) setNoticeOpen(true);
          else restartWith(false);
        }}
      />
      {noticeOpen && (
        <BetaDesignNotice
          onConfirm={() => {
            setNoticeOpen(false);
            restartWith(true);
          }}
          onDismiss={() => setNoticeOpen(false)}
        />
      )}
    </>
  );
}
