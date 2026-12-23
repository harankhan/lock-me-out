import React, { useEffect, useState } from 'react';
import { useApp } from '../App';
import { remainingMsFor, formatDuration, timeRangeLabel, scheduleLabel, appName } from '../lib';
import { LockConfig } from '../types';
import { BackIcon, StopIcon, AppsIcon, ClockIcon } from '../components/Icons';

export default function LockScreen({ id }: { id: string }) {
  const { navigate, configs, setConfigs, apps } = useApp();
  const [now, setNow] = useState(Date.now());

  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(t);
  }, []);

  const cfg: LockConfig | undefined = configs.find((c) => c.id === id);

  if (!cfg) {
    navigate({ name: 'home' });
    return null;
  }

  const rem = remainingMsFor(cfg, new Date(now));

  const end = () => {
    if (window.confirm('End this lock now? Blocked apps will be available again.')) {
      setConfigs(configs.filter((c) => c.id !== cfg.id));
      navigate({ name: 'home' });
    }
  };

  return (
    <div className="screen">
      <header className="topbar">
        <button className="icon-btn" onClick={() => navigate({ name: 'home' })}>
          <BackIcon size={22} />
        </button>
        <span className="brand">Lock active</span>
      </header>

      <div className="running-view">
        <div className="rv-status">App is locked</div>
        <div className="rv-time">{formatDuration(rem)}</div>
        <div className="rv-sub">until {timeRangeLabel(cfg).split('–')[1]?.trim()}</div>

        <div className="rv-meta">
          <span><ClockIcon size={14} /> {timeRangeLabel(cfg)}</span>
          <span className="rv-sched">{scheduleLabel(cfg)}</span>
        </div>

        <div className="rv-apps">
          <div className="rv-apps-title"><AppsIcon size={14} /> Blocked apps</div>
          <div className="rv-apps-row">
            {cfg.apps.map((p) => (
              <span key={p} className="chip-with-icon" title={appName(p, apps)}>
                <img className="chip-icon" src={apps.find((a) => a.packageName === p)?.icon} alt="" />
                {appName(p, apps)}
              </span>
            ))}
          </div>
        </div>

        <p className="rv-note">
          While this lock is active, opening a blocked app shows a lock screen and sends you back home.
        </p>

        <button className="btn-danger" onClick={end}>
          <StopIcon size={18} /> End lock now
        </button>
      </div>
    </div>
  );
}
