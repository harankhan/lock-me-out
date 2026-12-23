import { ActiveLock, Settings } from '../types'
import { formatDuration } from '../lib'
import Ring from '../components/Ring'
import { LockIcon, TimerIcon } from '../components/Icons'

export default function Home({
  settings,
  streak,
  onStart,
  onGo,
}: {
  settings: Settings
  streak: number
  onStart: (lock: ActiveLock) => void
  onGo: (p: 'lock' | 'timer') => void
}) {
  const quickMin = 30

  function quickStart() {
    const plannedMs = quickMin * 60000
    const now = Date.now()
    onStart({
      startedAt: now,
      plannedMs,
      endsAt: now + plannedMs,
      mode: settings.strictModeDefault ? 'strict' : 'blocklist',
      blocklist: settings.distractions,
      allowBreaks: settings.allowBreaks,
      breakEveryMin: settings.breakEveryMin,
      breakLenMin: settings.breakLenMin,
      lastBreakAt: null,
      breakUntil: null,
      showQuotes: settings.showQuotes,
    })
  }

  return (
    <div className="screen home">
      <header className="homehead">
        <div>
          <div className="eyebrow">FOCUS LOCK</div>
          <h1 className="apptitle">Lock Me Out</h1>
        </div>
        <div className="streakpill">
          🔥 {streak} <span>day{streak === 1 ? '' : 's'}</span>
        </div>
      </header>

      <div className="hero">
        <Ring
          size={220}
          stroke={12}
          progress={0}
          label={formatDuration(quickMin * 60000)}
          sub="Quick lock"
        />
        <button className="primary" onClick={quickStart}>
          Lock me in · {quickMin} min
        </button>
        <p className="hint center">One tap to start a 30-min focus lock.</p>
      </div>

      <div className="statsrow">
        <div className="statmini">
          <div className="statnum">{streak}</div>
          <div className="statlabel">Streak</div>
        </div>
        <div className="statmini">
          <div className="statnum">{settings.distractions.length}</div>
          <div className="statlabel">Blocked</div>
        </div>
        <div className="statmini">
          <div className="statnum">{settings.allowBreaks ? 'On' : 'Off'}</div>
          <div className="statlabel">Breaks</div>
        </div>
      </div>

      <div className="shortcuts">
        <button className="shortcut" onClick={() => onGo('lock')}>
          <span className="sc-icon">
            <LockIcon size={24} />
          </span>
          <span>
            <div className="sc-title">Custom lock</div>
            <div className="sc-sub">Choose duration &amp; mode</div>
          </span>
        </button>
        <button className="shortcut" onClick={() => onGo('timer')}>
          <span className="sc-icon">
            <TimerIcon size={24} />
          </span>
          <span>
            <div className="sc-title">Focus timer</div>
            <div className="sc-sub">Pomodoro style</div>
          </span>
        </button>
      </div>
    </div>
  )
}
