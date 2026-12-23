import React, { useEffect, useState } from 'react';
import { useApp } from '../App';
import {
  DAYS,
  to12h,
  from12h,
  todayKey,
  timeRangeLabel,
  scheduleLabel,
  appName,
  newId,
} from '../lib';
import { DayIndex, InstalledApp, LockConfig } from '../types';
import { BackIcon, PlusIcon, TrashIcon, CheckIcon, AppsIcon, ClockIcon, CalendarIcon } from '../components/Icons';
import { native } from '../native';

const DAY_ORDER: DayIndex[] = [2, 3, 4, 5, 6, 7, 1]; // Mon..Sun
const dayLabel = (i: DayIndex) => DAYS.find((d) => d.index === i)?.short ?? '';

function TimePicker({ value, onChange }: { value: number; onChange: (m: number) => void }) {
  const t = to12h(value);
  const hours = Array.from({ length: 12 }, (_, i) => i + 1);
  const mins = Array.from({ length: 60 }, (_, i) => i);
  return (
    <div className="time-picker">
      <select value={t.hour} onChange={(e) => onChange(from12h(Number(e.target.value), t.minute, t.period))}>
        {hours.map((h) => (
          <option key={h} value={h}>{h}</option>
        ))}
      </select>
      <span className="colon">:</span>
      <select value={t.minute} onChange={(e) => onChange(from12h(t.hour, Number(e.target.value), t.period))}>
        {mins.map((m) => (
          <option key={m} value={m}>{m.toString().padStart(2, '0')}</option>
        ))}
      </select>
      <select value={t.period} onChange={(e) => onChange(from12h(t.hour, t.minute, e.target.value as 'AM' | 'PM'))}>
        <option value="AM">AM</option>
        <option value="PM">PM</option>
      </select>
    </div>
  );
}

function AppPicker({
  selected,
  onToggle,
  onClose,
}: {
  selected: string[];
  onToggle: (pkg: string) => void;
  onClose: () => void;
}) {
  const { apps } = useApp();
  const [q, setQ] = useState('');
  const filtered = apps.filter((a) => a.appName.toLowerCase().includes(q.toLowerCase()));
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-head">
          <span>Select apps to block</span>
          <button className="btn-ghost sm" onClick={onClose}>Done ({selected.length})</button>
        </div>
        <input className="search" placeholder="Search apps…" value={q} onChange={(e) => setQ(e.target.value)} />
        <div className="app-list">
          {filtered.map((a) => {
            const sel = selected.includes(a.packageName);
            return (
              <button key={a.packageName} className={'app-row ' + (sel ? 'sel' : '')} onClick={() => onToggle(a.packageName)}>
                <img className="app-icon" src={a.icon} alt="" />
                <span className="app-name">{a.appName}</span>
                {sel && <CheckIcon size={18} className="tick" />}
              </button>
            );
          })}
          {filtered.length === 0 && <p className="empty">No apps match.</p>}
        </div>
      </div>
    </div>
  );
}

export default function Lock() {
  const { navigate, configs, setConfigs, apps, monitorOn, requestPermissions } = useApp();
  const [perm, setPerm] = useState({ usage: false, overlay: false });

  // form state
  const [mode, setMode] = useState<'schedule' | 'manual'>('schedule');
  const [label, setLabel] = useState('');
  const [days, setDays] = useState<DayIndex[]>([2, 3, 4, 5, 6]);
  const [fromMin, setFromMin] = useState(from12h(9, 0, 'AM'));
  const [toMin, setToMin] = useState(from12h(10, 0, 'PM'));
  const [selApps, setSelApps] = useState<string[]>([]);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [error, setError] = useState('');

  const refreshPerm = async () => {
    const [usage, overlay] = await Promise.all([native.hasUsagePermission(), native.hasOverlayPermission()]);
    setPerm({ usage, overlay });
  };
  useEffect(() => {
    refreshPerm();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const toggleDay = (d: DayIndex) =>
    setDays((prev) => (prev.includes(d) ? prev.filter((x) => x !== d) : [...prev, d]));

  const toggleApp = (pkg: string) =>
    setSelApps((prev) => (prev.includes(pkg) ? prev.filter((x) => x !== pkg) : [...prev, pkg]));

  const iconFor = (pkg: string): string | undefined =>
    apps.find((a: InstalledApp) => a.packageName === pkg)?.icon;

  const save = async () => {
    setError('');
    if (mode === 'schedule' && days.length === 0) return setError('Pick at least one day.');
    if (fromMin >= toMin) return setError('End time must be after start time.');
    if (selApps.length === 0) return setError('Select at least one app to block.');

    const cfg: LockConfig = {
      id: newId(),
      mode,
      label: label.trim() || (mode === 'manual' ? 'One-time lock' : 'Scheduled lock'),
      days: mode === 'schedule' ? [...days].sort((a, b) => a - b) : [],
      startMin: fromMin,
      endMin: toMin,
      apps: [...selApps],
      createdDate: mode === 'manual' ? todayKey() : '',
    };
    setConfigs([...configs, cfg]);
    setLabel('');
    setSelApps([]);
    setDays([2, 3, 4, 5, 6]);
    setMode('schedule');
    setError('');
    if (!monitorOn) requestPermissions();
    navigate({ name: 'home' });
  };

  const remove = (id: string) => setConfigs(configs.filter((c) => c.id !== id));

  return (
    <div className="screen">
      <header className="topbar">
        <button className="icon-btn" onClick={() => navigate({ name: 'home' })}>
          <BackIcon size={22} />
        </button>
        <span className="brand">Lock setup</span>
      </header>

      {/* Permissions */}
      <div className="perm-card">
        <h3>Required permissions</h3>
        <div className="perm-row">
          <div>
            <div className="perm-name">Usage Access</div>
            <div className="perm-desc">Lets the blocker see which app is in front.</div>
          </div>
          {perm.usage ? <span className="perm-ok"><CheckIcon size={16} /> Granted</span>
            : <button className="btn-ghost sm" onClick={() => { native.openUsageSettings(); setTimeout(refreshPerm, 800); }}>Grant</button>}
        </div>
        <div className="perm-row">
          <div>
            <div className="perm-name">Display over other apps</div>
            <div className="perm-desc">Shows the lock screen above a blocked app.</div>
          </div>
          {perm.overlay ? <span className="perm-ok"><CheckIcon size={16} /> Granted</span>
            : <button className="btn-ghost sm" onClick={() => { native.openOverlaySettings(); setTimeout(refreshPerm, 800); }}>Grant</button>}
        </div>
        <div className="perm-row">
          <div>
            <div className="perm-name">Battery optimization</div>
            <div className="perm-desc">Stops the OS from pausing the blocker.</div>
          </div>
          <button className="btn-ghost sm" onClick={() => native.requestIgnoreBattery()}>Allow</button>
        </div>
      </div>

      {/* Saved locks */}
      {configs.length > 0 && (
        <section className="section">
          <h2 className="section-title">Saved locks</h2>
          <div className="card-list">
            {configs.map((c) => (
              <div key={c.id} className="saved-card">
                <div className="sc-main">
                  <div className="sc-label">{c.label}</div>
                  <div className="sc-meta">
                    <span><ClockIcon size={14} /> {timeRangeLabel(c)}</span>
                    <span><AppsIcon size={14} /> {c.apps.length}</span>
                  </div>
                  <div className="rc-sub">{scheduleLabel(c)}</div>
                  <div className="rc-apps">
                    {c.apps.slice(0, 4).map((p) => (
                      <img key={p} className="mini-icon" src={iconFor(p)} alt="" title={appName(p, apps)} />
                    ))}
                  </div>
                </div>
                <button className="icon-btn danger" onClick={() => remove(c.id)} title="Delete">
                  <TrashIcon size={20} />
                </button>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* New lock form */}
      <section className="section">
        <h2 className="section-title">New lock</h2>
        <div className="form">
          <label className="field">
            <span>Name</span>
            <input placeholder="e.g. Study block" value={label} onChange={(e) => setLabel(e.target.value)} />
          </label>

          <div className="field">
            <span>Mode</span>
            <div className="segmented">
              <button className={mode === 'schedule' ? 'active' : ''} onClick={() => setMode('schedule')}>
                <CalendarIcon size={16} /> Scheduled
              </button>
              <button className={mode === 'manual' ? 'active' : ''} onClick={() => setMode('manual')}>
                <ClockIcon size={16} /> Manual
              </button>
            </div>
          </div>

          {mode === 'schedule' && (
            <div className="field">
              <span>Repeat on</span>
              <div className="day-chips">
                {DAY_ORDER.map((d) => (
                  <button
                    key={d}
                    className={'day ' + (days.includes(d) ? 'on' : '')}
                    onClick={() => toggleDay(d)}
                  >
                    {dayLabel(d)}
                  </button>
                ))}
              </div>
            </div>
          )}

          <div className="field row">
            <div className="time-col">
              <span>From</span>
              <TimePicker value={fromMin} onChange={setFromMin} />
            </div>
            <div className="time-col">
              <span>To</span>
              <TimePicker value={toMin} onChange={setToMin} />
            </div>
          </div>

          <div className="field">
            <span>Apps to block</span>
            <button className="btn-ghost block" onClick={() => setPickerOpen(true)}>
              <AppsIcon size={16} /> {selApps.length > 0 ? `${selApps.length} selected` : 'Choose apps'}
            </button>
            {selApps.length > 0 && (
              <div className="sel-chips">
                {selApps.map((p) => (
                  <span key={p} className="chip-with-icon">
                    <img className="chip-icon" src={iconFor(p)} alt="" />
                    {appName(p, apps)}
                  </span>
                ))}
              </div>
            )}
          </div>

          {error && <p className="error">{error}</p>}

          <button className="btn-primary" onClick={save}>
            <PlusIcon size={18} /> Save lock
          </button>
        </div>
      </section>

      {pickerOpen && (
        <AppPicker
          selected={selApps}
          onToggle={toggleApp}
          onClose={() => setPickerOpen(false)}
        />
      )}
    </div>
  );
}
