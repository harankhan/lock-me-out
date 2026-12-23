import { SessionRecord } from '../types'
import { streakInfo, formatDuration } from '../lib'

export default function Stats({ history }: { history: SessionRecord[] }) {
  const { current, best, totalDays } = streakInfo(history)
  const completed = history.filter((h) => h.completed)
  const totalMs = completed.reduce((a, h) => a + h.plannedMs, 0)
  const totalSessions = completed.length

  return (
    <div className="screen">
      <h1 className="title">Your Focus</h1>
      <div className="statsgrid">
        <div className="stat">
          <div className="statnum">{current}</div>
          <div className="statlabel">Day streak</div>
        </div>
        <div className="stat">
          <div className="statnum">{totalSessions}</div>
          <div className="statlabel">Sessions</div>
        </div>
        <div className="stat">
          <div className="statnum" style={{ fontSize: 20 }}>
            {formatDuration(totalMs)}
          </div>
          <div className="statlabel">Total focus</div>
        </div>
        <div className="stat">
          <div className="statnum">{best}</div>
          <div className="statlabel">Best streak</div>
        </div>
      </div>

      <div className="card">
        <label className="label">Recent sessions</label>
        {history.length === 0 && (
          <p className="hint">No sessions yet. Lock in to start your streak.</p>
        )}
        <ul className="sessions">
          {history.slice(0, 20).map((h) => (
            <li key={h.id} className={h.completed ? 'sess ok' : 'sess fail'}>
              <span>
                {new Date(h.endedAt).toLocaleDateString()}{' '}
                {new Date(h.endedAt).toLocaleTimeString([], {
                  hour: '2-digit',
                  minute: '2-digit',
                })}
              </span>
              <span>
                {formatDuration(h.plannedMs)} · {h.completed ? 'completed' : 'left early'}
              </span>
            </li>
          ))}
        </ul>
      </div>

      <p className="hint" style={{ textAlign: 'center' }}>
        {totalDays} day{totalDays === 1 ? '' : 's'} with at least one focus session.
      </p>
    </div>
  )
}
