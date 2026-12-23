import { useEffect, useRef, useState } from 'react'
import Ring from '../components/Ring'
import { formatDuration } from '../lib'

export default function Timer() {
  const [minutes, setMinutes] = useState(25)
  const [remaining, setRemaining] = useState(25 * 60000)
  const [running, setRunning] = useState(false)
  const endRef = useRef<number | null>(null)

  useEffect(() => {
    if (!running) return
    endRef.current = Date.now() + remaining
    const t = setInterval(() => {
      const r = (endRef.current ?? 0) - Date.now()
      if (r <= 0) {
        setRemaining(0)
        setRunning(false)
      } else setRemaining(r)
    }, 200)
    return () => clearInterval(t)
  }, [running])

  function start() {
    if (remaining <= 0) setRemaining(minutes * 60000)
    setRunning(true)
  }
  function pause() {
    setRunning(false)
  }
  function reset() {
    setRunning(false)
    setRemaining(minutes * 60000)
  }

  const total = minutes * 60000
  const progress = total > 0 ? 1 - Math.min(1, remaining / total) : 0

  return (
    <div className="screen timer">
      <div className="ringwrap">
        <Ring
          size={260}
          stroke={12}
          progress={progress}
          label={formatDuration(remaining)}
          sub={running ? 'Running' : remaining <= 0 ? 'Done' : 'Paused'}
        />
      </div>

      <div className="chips center">
        {[5, 15, 25, 45, 60].map((m) => (
          <button
            key={m}
            className={!running && minutes === m ? 'chip active' : 'chip'}
            onClick={() => {
              setMinutes(m)
              setRemaining(m * 60000)
            }}
            disabled={running}
          >
            {m}m
          </button>
        ))}
      </div>

      <div className="row center gap">
        {!running ? (
          <button className="primary" onClick={start} disabled={minutes <= 0}>
            Start
          </button>
        ) : (
          <button className="primary" onClick={pause}>
            Pause
          </button>
        )}
        <button className="ghost" onClick={reset}>
          Reset
        </button>
      </div>
      <p className="hint center">A simple focus timer — no lock, no escape traps.</p>
    </div>
  )
}
