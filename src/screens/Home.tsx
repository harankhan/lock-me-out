import React, { useEffect, useState } from 'react';
import { useApp } from '../App';
import {
  getActiveConfigs,
  remainingMsFor,
  scheduleLabel,
  timeRangeLabel,
  formatDuration,
  appName,
} from '../lib';
import { LockConfig } from '../types';
import { LockIcon, ClockIcon, AppsIcon, ShieldIcon } from '../components/Icons';

export default function Home() {
  const { navigate, apps, monitorOn, requestPermissions } = useApp();
  const [now, setNow] = useState(Date.now());

  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(t);
  }, []);

  const active = getActiveConfigs(new Date(now));
  const blockingOff = active.length > 0 && !monitorOn;

  return (
    <div className="screen">
      <header className="topbar">
        <ShieldIcon size={20} className="brand-mark" />
        <span className="brand">Lock Me Out</span>
        <span className={'status-dot ' + (monitorOn ? 'on' : 'off')} title={monitorOn ? 'Blocking active' : 'Idle'} />
      </header>

      <button className="lock-shortcut" onClick={() => navigate({ name: 'lock' })}>
        <LockIcon size={30} />
        <span>Lock</span>
      </button>

      {blockingOff && (
        <div className="banner">
          <p>Blocking is off because permissions are missing.</p>
          <button className="btn-ghost" onClick={() => requestPermissions()}>
            Enable blocking
          </button>
        </div>
      )}

      <section className="section">
        <h2 className="section-title">Running locks</h2>
        {active.length === 0 ? (
          <p className="empty">No active locks. Tap <b>Lock</b> to set one up.</p>
        ) : (
          <div className="card-list">
            {active.map((c: LockConfig) => (
              <button
                key={c.id}
                className="running-card"
                onClick={() => navigate({ name: 'running', id: c.id })}
              >
                <div className="rc-head">
                  <span className="rc-label">{c.label || 'Lock'}</span>
                  <span className="rc-remain">{formatDuration(remainingMsFor(c, new Date(now)))}</span>
                </div>
                <div className="rc-meta">
                  <span><ClockIcon size={14} /> {timeRangeLabel(c)}</span>
                  <span><AppsIcon size={14} /> {c.apps.length} app{c.apps.length === 1 ? '' : 's'}</span>
                </div>
                <div className="rc-sub">{scheduleLabel(c)}</div>
                {c.apps.slice(0, 3).map((p) => (
                  <span key={p} className="chip">{appName(p, apps)}</span>
                ))}
                {c.apps.length > 3 && <span className="chip more">+{c.apps.length - 3}</span>}
              </button>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
