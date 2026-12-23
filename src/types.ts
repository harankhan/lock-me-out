export type View = 'setup' | 'locked' | 'stats' | 'settings'

export type LockMode = 'strict' | 'blocklist'

export interface SessionRecord {
  id: string
  startedAt: number
  endedAt: number
  plannedMs: number
  completed: boolean
  mode: LockMode
}

export interface Settings {
  pin: string | null
  strictModeDefault: boolean
  distractions: string[]
  allowBreaks: boolean
  breakEveryMin: number
  breakLenMin: number
  showQuotes: boolean
}

export interface ActiveLock {
  startedAt: number
  plannedMs: number
  endsAt: number
  mode: LockMode
  blocklist: string[]
  allowBreaks: boolean
  breakEveryMin: number
  breakLenMin: number
  lastBreakAt: number | null
  breakUntil: number | null
  showQuotes: boolean
}
