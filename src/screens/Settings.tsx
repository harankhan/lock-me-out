import { useState } from 'react'
import { Settings } from '../types'

export default function SettingsScreen({
  settings,
  onChange,
}: {
  settings: Settings
  onChange: (p: Partial<Settings>) => void
}) {
  const [pin, setPin] = useState(settings.pin ?? '')
  const [distractionInput, setDistractionInput] = useState('')

  function savePin() {
    onChange({ pin: pin.trim() === '' ? null : pin.trim() })
  }
  function addDistraction() {
    const v = distractionInput.trim()
    if (!v) return
    if (!settings.distractions.includes(v))
      onChange({ distractions: [...settings.distractions, v] })
    setDistractionInput('')
  }
  function removeDistraction(d: string) {
    onChange({ distractions: settings.distractions.filter((x) => x !== d) })
  }

  return (
    <div className="screen">
      <h1 className="title">Settings</h1>

      <div className="card">
        <label className="label">Security PIN</label>
        <p className="hint">Required to start a lock and to exit early. Leave empty for none.</p>
        <div className="row">
          <input
            className="input"
            type="password"
            inputMode="numeric"
            placeholder="PIN (numbers)"
            value={pin}
            onChange={(e) => setPin(e.target.value)}
          />
          <button className="ghost" onClick={savePin}>
            Save
          </button>
        </div>
      </div>

      <div className="card">
        <label className="label">Distraction list</label>
        <p className="hint">Apps/sites you commit to avoiding during block-list locks.</p>
        <div className="chips wrap">
          {settings.distractions.map((d) => (
            <button key={d} className="chip danger" onClick={() => removeDistraction(d)}>
              {d} ✕
            </button>
          ))}
        </div>
        <div className="row">
          <input
            className="input"
            placeholder="Add app or site"
            value={distractionInput}
            onChange={(e) => setDistractionInput(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && addDistraction()}
          />
          <button className="ghost" onClick={addDistraction}>
            Add
          </button>
        </div>
      </div>

      <div className="card">
        <label className="label">Defaults</label>
        <div className="row">
          <span>Start in strict mode</span>
          <button
            className={settings.strictModeDefault ? 'toggle on' : 'toggle'}
            onClick={() => onChange({ strictModeDefault: !settings.strictModeDefault })}
          >
            {settings.strictModeDefault ? 'On' : 'Off'}
          </button>
        </div>
        <div className="row">
          <span>Show rotating quotes</span>
          <button
            className={settings.showQuotes ? 'toggle on' : 'toggle'}
            onClick={() => onChange({ showQuotes: !settings.showQuotes })}
          >
            {settings.showQuotes ? 'On' : 'Off'}
          </button>
        </div>
        <div className="row">
          <span>Allow breaks by default</span>
          <button
            className={settings.allowBreaks ? 'toggle on' : 'toggle'}
            onClick={() => onChange({ allowBreaks: !settings.allowBreaks })}
          >
            {settings.allowBreaks ? 'On' : 'Off'}
          </button>
        </div>
      </div>
    </div>
  )
}
