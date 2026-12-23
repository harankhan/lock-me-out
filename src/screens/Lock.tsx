import { useState } from 'react'
import { ActiveLock, Settings } from '../types'
import { formatDuration } from '../lib'
import Ring from '../components/Ring'

const PRESETS = [15, 30, 45, 60, 90]

export default function LockPage({
  settings,
  streak,
  onStart,
  onToast,
}: {
  settings: Settings
  streak: number
  onStart: (lock: ActiveLock) => void
  onToast: (m: string) => void
}) {
  const [minutes, setMinutes] = useState(30)
  const [custom, setCustom] = useState('')
  const [strict, setStrict] = useState(settings.strictModeDefault)
  const [blocklist, setBlocklist] = useState<string[]>(settings.distractions)
  const [allowBreaks, setAllowBreaks] = useState(settings.allowBreaks)
  const [breakEvery, setBreakEvery] = useState(settings.breakEveryMin)
  const [breakLen, setBreakLen] = useState(settings.breakLenMin)
  const [pinGate, setPinGate] = useState('')

  const chosen = custom ? parseInt(custom, 10) : minutes
  const valid = Number.isFinite(chosen) && chosen > 0 && chosen <= 1440

  function toggle(item: string) {
    setBlocklist((b) =>
      b.includes(item) ? b.filter((x) => x !== item) : [...b, item],
    )
  }

  function start() {
    if (!valid) {
      onToast('Pick a duration between 1 and 1440 min.')
      return
    }
    if (settings.pin && pinGate !== settings.pin) {
      onToast('Wrong PIN.')
      return
    }
    const plannedMs = chosen * 60000
    const now = Date.now()
    onStart({
      startedAt: now,
      plannedMs,
      endsAt: now + plannedMs,
      mode: strict ? 'strict' : 'blocklist',
      blocklist,
      allowBreaks,
      breakEveryMin: breakEvery,
      breakLenMin: breakLen,
      lastBreakAt: null,
      breakUntil: null,
      showQuotes: settings.showQuotes,
    })
  }

  return (
    <div className="screen">
      <div className="homehead">
        <div>
          <div className="eyebrow">SET A LOCK</div>
          <h1 className="apptitle">Lock</h1>
        </div>
        <div className="streakpill">
          🔥 {streak} <span>day{streak === 1 ? '' : 's'}</span>
        </div>
      </div>

      <div className="ringwrap">
        <Ring
          size={250}
          stroke={12}
          progress={0}
          label={valid ? formatDuration(chosen * 60000) : '0:00'}
          sub={strict ? 'Strict' : 'Block list'}
        />
      </div>

      <div className="chips center">
        {PRESETS.map((p) => (
          <button
            key={p}
            className={!custom && minutes === p ? 'chip active' : 'chip'}
            onClick={() => {
              setMinutes(p)
              setCustom('')
            }}
          >
            {p}m
          </button>
        ))}
      </div>
      <input
        className="input center"
        type="number"
        inputMode="numeric"
        placeholder="Custom minutes (1–1440)"
        value={custom}
        onChange={(e) => setCustom(e.target.value)}
      />

      <div className="seg">
        <button className={strict ? 'segbtn active' : 'segbtn'} onClick={() => setStrict(true)}>
          Strict
        </button>
        <button className={!strict ? 'segbtn active' : 'segbtn'} onClick={() => setStrict(false)}>
          Block list
        </button>
      </div>

      {!strict && (
        <div className="card">
          <label className="label">Distractions to avoid</label>
          <div className="chips wrap">
            {settings.distractions.map((d) => (
              <button
                key={d}
                className={blocklist.includes(d) ? 'chip danger active' : 'chip'}
                onClick={() => toggle(d)}
              >
                {d}
              </button>
            ))}
          </div>
        </div>
      )}

      <div className="card">
        <div className="row">
          <span>Breaks (Pomodoro)</span>
          <button
            className={allowBreaks ? 'toggle on' : 'toggle'}
            onClick={() => setAllowBreaks((v) => !v)}
          >
            {allowBreaks ? 'On' : 'Off'}
          </button>
        </div>
        {allowBreaks && (
          <div className="row two">
            <div>
              <label className="label sm">Focus (min)</label>
              <input
                className="input"
                type="number"
                value={breakEvery}
                onChange={(e) => setBreakEvery(Math.max(1, +e.target.value))}
              />
            </div>
            <div>
              <label className="label sm">Break (min)</label>
              <input
                className="input"
                type="number"
                value={breakLen}
                onChange={(e) => setBreakLen(Math.max(1, +e.target.value))}
              />
            </div>
          </div>
        )}
      </div>

      {settings.pin && (
        <div className="card">
          <label className="label">PIN to start</label>
          <input
            className="input"
            type="password"
            inputMode="numeric"
            placeholder="Enter PIN"
            value={pinGate}
            onChange={(e) => setPinGate(e.target.value)}
          />
        </div>
      )}

      <button className="primary" disabled={!valid} onClick={start}>
        Lock me in · {valid ? chosen : 0} min
      </button>
    </div>
  )
}
