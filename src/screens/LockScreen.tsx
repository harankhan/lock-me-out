import { useEffect, useRef, useState } from 'react'
import { ActiveLock, Settings } from '../types'
import { formatDuration, randomQuote } from '../lib'
import Ring from '../components/Ring'

export default function LockScreen({
  lock,
  onComplete,
  onExit,
  settings,
}: {
  lock: ActiveLock
  onComplete: () => void
  onExit: () => void
  settings: Settings
}) {
  const [now, setNow] = useState(Date.now())
  const [quote, setQuote] = useState(() => randomQuote())
  const [exitOpen, setExitOpen] = useState(false)
  const [pinInput, setPinInput] = useState('')
  const [pinError, setPinError] = useState('')
  const lockRef = useRef(lock)
  lockRef.current = lock
  const completedRef = useRef(false)

  useEffect(() => {
    const t = setInterval(() => setNow(Date.now()), 250)
    return () => clearInterval(t)
  }, [])

  useEffect(() => {
    const handler = (e: BeforeUnloadEvent) => {
      e.preventDefault()
      e.returnValue = ''
    }
    window.addEventListener('beforeunload', handler)
    const blockBack = () => window.history.pushState(null, '', window.location.href)
    blockBack()
    window.addEventListener('popstate', blockBack)
    const el = document.documentElement
    if (el.requestFullscreen) el.requestFullscreen().catch(() => {})
    return () => {
      window.removeEventListener('beforeunload', handler)
      window.removeEventListener('popstate', blockBack)
    }
  }, [])

  useEffect(() => {
    if (!settings.showQuotes) return
    const t = setInterval(() => setQuote(randomQuote()), 12000)
    return () => clearInterval(t)
  }, [settings.showQuotes])

  const cur = lockRef.current
  let inBreak = false
  let remaining = cur.endsAt - now
  if (cur.breakUntil && now < cur.breakUntil) {
    inBreak = true
    remaining = cur.breakUntil - now
  }

  useEffect(() => {
    if (!cur.allowBreaks || cur.breakUntil) return
    const elapsed = now - cur.startedAt
    const sinceBreak = cur.lastBreakAt == null ? elapsed : now - cur.lastBreakAt
    const interval = cur.breakEveryMin * 60000
    if (elapsed >= interval && sinceBreak >= interval) {
      lockRef.current = { ...cur, breakUntil: now + cur.breakLenMin * 60000 }
      setNow(Date.now())
    }
  }, [now, cur])

  useEffect(() => {
    if (cur.breakUntil && now >= cur.breakUntil) {
      lockRef.current = {
        ...cur,
        breakUntil: null,
        lastBreakAt: now,
        endsAt: cur.endsAt + cur.breakLenMin * 60000,
      }
    }
  }, [now, cur])

  useEffect(() => {
    if (!inBreak && remaining <= 0 && !completedRef.current) {
      completedRef.current = true
      onComplete()
    }
  }, [remaining, inBreak, onComplete])

  function manualBreak() {
    const c = lockRef.current
    if (c.breakUntil) return
    lockRef.current = { ...c, breakUntil: Date.now() + c.breakLenMin * 60000 }
    setNow(Date.now())
  }

  function endBreakEarly() {
    const c = lockRef.current
    lockRef.current = {
      ...c,
      breakUntil: null,
      lastBreakAt: Date.now(),
      endsAt: c.endsAt + c.breakLenMin * 60000,
    }
    setNow(Date.now())
  }

  function tryExit() {
    if (settings.pin) {
      if (pinInput === settings.pin) onExit()
      else setPinError('Wrong PIN.')
    } else {
      onExit()
    }
  }

  const total = cur.plannedMs
  const elapsed = total - Math.max(0, remaining)
  const progress = total > 0 ? Math.min(1, elapsed / total) : 0
  const display = Math.max(0, remaining)

  return (
    <div className={inBreak ? 'lock break' : cur.mode === 'strict' ? 'lock strict' : 'lock'}>
      <div className="lockinner">
        <div className="lockstatus">{inBreak ? 'BREAK' : 'LOCKED'}</div>
        <Ring
          size={300}
          stroke={12}
          progress={inBreak ? 0 : progress}
          label={formatDuration(display * 1000)}
          sub={cur.mode === 'strict' ? 'Strict' : 'Block list'}
        />
        <div className="lockmode">
          {cur.mode === 'strict'
            ? 'Only this screen is available.'
            : 'Avoid: ' + (cur.blocklist.join(', ') || 'nothing')}
        </div>

        {settings.showQuotes && !inBreak && <div className="quote">“{quote}”</div>}

        {inBreak ? (
          <div className="breakbox">
            <p>Step away. The lock resumes automatically.</p>
            <button className="ghost" onClick={endBreakEarly}>
              End break early
            </button>
          </div>
        ) : (
          <div className="lockactions">
            {cur.allowBreaks && (
              <button className="ghost" onClick={manualBreak}>
                Take a break
              </button>
            )}
            <button className="dangerbtn" onClick={() => setExitOpen(true)}>
              Emergency exit
            </button>
          </div>
        )}
      </div>

      {exitOpen && (
        <div className="modalwrap">
          <div className="modal">
            <h3>Give up?</h3>
            {settings.pin ? (
              <>
                <p>Enter your PIN to end early. This breaks your streak.</p>
                <input
                  className="input"
                  type="password"
                  inputMode="numeric"
                  autoFocus
                  value={pinInput}
                  onChange={(e) => setPinInput(e.target.value)}
                  placeholder="PIN"
                />
                {pinError && <p className="err">{pinError}</p>}
                <div className="modalbtns">
                  <button
                    className="ghost"
                    onClick={() => {
                      setExitOpen(false)
                      setPinInput('')
                      setPinError('')
                    }}
                  >
                    Cancel
                  </button>
                  <button className="dangerbtn" onClick={tryExit}>
                    End it
                  </button>
                </div>
              </>
            ) : (
              <>
                <p>This is the easy way out. Your session won't count.</p>
                <div className="modalbtns">
                  <button className="ghost" onClick={() => setExitOpen(false)}>
                    Keep going
                  </button>
                  <button className="dangerbtn" onClick={onExit}>
                    I give up
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
