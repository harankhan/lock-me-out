import { Settings, SessionRecord } from './types'

const STORAGE_KEY = 'lockmeout.state.v1'

export interface PersistedState {
  settings: Settings
  history: SessionRecord[]
}

export const DEFAULT_SETTINGS: Settings = {
  pin: null,
  strictModeDefault: true,
  distractions: ['Instagram', 'TikTok', 'YouTube', 'Twitter / X', 'Reddit', 'WhatsApp'],
  allowBreaks: false,
  breakEveryMin: 25,
  breakLenMin: 5,
  showQuotes: true,
}

export function loadState(): PersistedState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return { settings: DEFAULT_SETTINGS, history: [] }
    const parsed = JSON.parse(raw)
    return {
      settings: { ...DEFAULT_SETTINGS, ...(parsed.settings ?? {}) },
      history: Array.isArray(parsed.history) ? parsed.history : [],
    }
  } catch {
    return { settings: DEFAULT_SETTINGS, history: [] }
  }
}

export function saveState(state: PersistedState) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch {
    /* ignore */
  }
}

function dayKey(ts: number): string {
  const d = new Date(ts)
  return `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`
}

export function streakInfo(history: SessionRecord[]) {
  const completed = history.filter((h) => h.completed)
  const days = new Set(completed.map((h) => dayKey(h.endedAt)))
  const sorted = [...days].sort()
  let best = 0
  let cur = 0
  if (sorted.length) {
    best = 1
    cur = 1
    for (let i = 1; i < sorted.length; i++) {
      const prev = new Date(sorted[i - 1]).getTime()
      const c = new Date(sorted[i]).getTime()
      const diff = Math.round((c - prev) / 86400000)
      if (diff === 1) {
        cur++
        best = Math.max(best, cur)
      } else cur = 1
    }
  }
  const today = dayKey(Date.now())
  const yest = dayKey(Date.now() - 86400000)
  const lastDay = sorted[sorted.length - 1]
  const current = lastDay === today || lastDay === yest ? cur : 0
  return { best: sorted.length ? best : 0, current, totalDays: days.size }
}

export const QUOTES = [
  'Discomfort is the price of freedom.',
  'You are not your notifications.',
  'The urge will pass. Let it.',
  'Presence is a practice, not a mood.',
  'Boredom is the doorway to creativity.',
  'You chose this. Remember why.',
  'Attention is the rarest and purest form of generosity.',
  'Almost everything works again if you unplug for a few minutes — including you.',
  'The phone is a tool, not a home.',
  'Small focused hours beat distracted days.',
]

export function randomQuote(): string {
  return QUOTES[Math.floor(Math.random() * QUOTES.length)]
}

export function formatDuration(ms: number): string {
  const total = Math.max(0, Math.round(ms / 1000))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  if (h > 0)
    return `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
  return `${m}:${String(s).padStart(2, '0')}`
}
