import { DayIndex, InstalledApp, LockConfig } from './types';

const KEY = 'lockmeout_configs';

export const DAYS: { index: DayIndex; short: string; label: string }[] = [
  { index: 1, short: 'Sun', label: 'Sunday' },
  { index: 2, short: 'Mon', label: 'Monday' },
  { index: 3, short: 'Tue', label: 'Tuesday' },
  { index: 4, short: 'Wed', label: 'Wednesday' },
  { index: 5, short: 'Thu', label: 'Thursday' },
  { index: 6, short: 'Fri', label: 'Friday' },
  { index: 7, short: 'Sat', label: 'Saturday' },
];

export function pad(n: number): string {
  return n.toString().padStart(2, '0');
}

export interface H12 {
  hour: number;
  minute: number;
  period: 'AM' | 'PM';
}

export function to12h(min: number): H12 {
  let h = Math.floor(min / 60);
  const m = min % 60;
  const period: 'AM' | 'PM' = h >= 12 ? 'PM' : 'AM';
  let h12 = h % 12;
  if (h12 === 0) h12 = 12;
  return { hour: h12, minute: m, period };
}

export function from12h(hour12: number, minute: number, period: 'AM' | 'PM'): number {
  let h = hour12 % 12;
  if (period === 'PM') h += 12;
  return h * 60 + minute;
}

export function todayKey(d: Date = new Date()): string {
  return `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`;
}

export function loadConfigs(): LockConfig[] {
  try {
    const raw = localStorage.getItem(KEY);
    return raw ? (JSON.parse(raw) as LockConfig[]) : [];
  } catch {
    return [];
  }
}

export function saveConfigs(configs: LockConfig[]): void {
  localStorage.setItem(KEY, JSON.stringify(configs));
}

export function newId(): string {
  return 'cfg_' + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
}

// JS getDay(): 0=Sun..6=Sat -> Android 1=Sun..7=Sat
export function androidWeekday(d: Date = new Date()): DayIndex {
  return (d.getDay() + 1) as DayIndex;
}

export function isActiveNow(c: LockConfig, now: Date = new Date()): boolean {
  const nowMin = now.getHours() * 60 + now.getMinutes();
  if (c.mode === 'manual') {
    return c.createdDate === todayKey(now) && nowMin < c.endMin;
  }
  const wd = androidWeekday(now);
  return c.days.includes(wd) && c.startMin <= nowMin && nowMin < c.endMin;
}

export function getActiveConfigs(now: Date = new Date()): LockConfig[] {
  return loadConfigs().filter((c) => isActiveNow(c, now));
}

export function remainingMsFor(c: LockConfig, now: Date = new Date()): number {
  const nowMin = now.getHours() * 60 + now.getMinutes();
  const sec = now.getSeconds();
  const rem = (c.endMin - nowMin) * 60000 - sec * 1000;
  return Math.max(0, rem);
}

// Accurate to seconds/minutes — never shows milliseconds.
export function formatDuration(ms: number): string {
  const totalSec = Math.floor(Math.max(0, ms) / 1000);
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  const s = totalSec % 60;
  if (h > 0) return `${h}:${pad(m)}:${pad(s)}`;
  return `${pad(m)}:${pad(s)}`;
}

export function formatClockMin(min: number): string {
  const t = to12h(min);
  return `${t.hour}:${pad(t.minute)} ${t.period}`;
}

export function timeRangeLabel(c: LockConfig): string {
  return `${formatClockMin(c.startMin)} – ${formatClockMin(c.endMin)}`;
}

export function daysLabel(c: LockConfig): string {
  if (c.mode === 'manual') return 'One-time';
  const names = c.days
    .map((d) => DAYS.find((x) => x.index === d)?.short)
    .filter(Boolean);
  return names.length ? names.join(' ') : 'No days';
}

export function appName(pkg: string, apps: InstalledApp[]): string {
  return apps.find((a) => a.packageName === pkg)?.appName ?? pkg;
}

export function scheduleLabel(c: LockConfig): string {
  return c.mode === 'manual' ? 'One-time' : `Repeats ${daysLabel(c)}`;
}
