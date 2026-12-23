import { useEffect, useState } from 'react'
import { ActiveLock, Settings, SessionRecord } from './types'
import { loadState, saveState, PersistedState, streakInfo } from './lib'
import Home from './screens/Home'
import LockPage from './screens/Lock'
import Timer from './screens/Timer'
import Stats from './screens/Stats'
import SettingsScreen from './screens/Settings'
import LockScreen from './screens/LockScreen'
import { TopBar, Drawer } from './components/Menu'
import { GearIcon, CloseIcon } from './components/Icons'

type Page = 'home' | 'lock' | 'timer' | 'stats'

export default function App() {
  const [state, setState] = useState<PersistedState>(() => loadState())
  const [page, setPage] = useState<Page>('home')
  const [menuOpen, setMenuOpen] = useState(false)
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [activeLock, setActiveLock] = useState<ActiveLock | null>(null)
  const [toast, setToast] = useState<string | null>(null)

  useEffect(() => {
    saveState(state)
  }, [state])

  function showToast(msg: string) {
    setToast(msg)
    setTimeout(() => setToast(null), 2600)
  }

  function updateSettings(patch: Partial<Settings>) {
    setState((s) => ({ ...s, settings: { ...s.settings, ...patch } }))
  }

  function startLock(lock: ActiveLock) {
    setActiveLock(lock)
    setMenuOpen(false)
    setSettingsOpen(false)
  }

  function finalizeLock(completed: boolean) {
    if (!activeLock) return
    const record: SessionRecord = {
      id: Math.random().toString(36).slice(2),
      startedAt: activeLock.startedAt,
      endedAt: Date.now(),
      plannedMs: activeLock.plannedMs,
      completed,
      mode: activeLock.mode,
    }
    setState((s) => ({ ...s, history: [record, ...s.history].slice(0, 500) }))
    setActiveLock(null)
    setPage(completed ? 'stats' : 'home')
    showToast(completed ? 'Session complete. Well done.' : 'Lock ended early.')
  }

  const streak = streakInfo(state.history).current
  const title = settingsOpen
    ? 'Settings'
    : page === 'home'
      ? 'Lock Me Out'
      : page === 'lock'
        ? 'Lock'
        : page === 'timer'
          ? 'Timer'
          : 'Stats'

  if (activeLock) {
    return (
      <div className="app">
        <LockScreen
          lock={activeLock}
          settings={state.settings}
          onComplete={() => finalizeLock(true)}
          onExit={() => finalizeLock(false)}
        />
        {toast && <div className="toast">{toast}</div>}
      </div>
    )
  }

  return (
    <div className="app">
      <TopBar
        title={title}
        onMenu={() => setMenuOpen(true)}
        right={
          settingsOpen ? (
            <button className="iconbtn" onClick={() => setSettingsOpen(false)}>
              <CloseIcon />
            </button>
          ) : (
            <button className="iconbtn" onClick={() => setSettingsOpen(true)}>
              <GearIcon />
            </button>
          )
        }
      />
      <main className="page">
        {settingsOpen ? (
          <SettingsScreen settings={state.settings} onChange={updateSettings} />
        ) : page === 'home' ? (
          <Home
            settings={state.settings}
            streak={streak}
            onStart={startLock}
            onGo={(p) => {
              setPage(p)
              setSettingsOpen(false)
            }}
          />
        ) : page === 'lock' ? (
          <LockPage
            settings={state.settings}
            streak={streak}
            onStart={startLock}
            onToast={showToast}
          />
        ) : page === 'timer' ? (
          <Timer />
        ) : (
          <Stats history={state.history} />
        )}
      </main>
      <Drawer
        open={menuOpen}
        onClose={() => setMenuOpen(false)}
        active={page}
        onSelect={(p) => {
          setPage(p as Page)
          setMenuOpen(false)
          setSettingsOpen(false)
        }}
      />
      {toast && <div className="toast">{toast}</div>}
    </div>
  )
}
