import type { ReactNode } from 'react'
import { HomeIcon, LockIcon, TimerIcon, ChartIcon, MenuIcon } from './Icons'

export function TopBar({
  title,
  onMenu,
  right,
}: {
  title: string
  onMenu: () => void
  right?: ReactNode
}) {
  return (
    <header className="topbar">
      <button className="iconbtn" onClick={onMenu} aria-label="Open menu">
        <MenuIcon />
      </button>
      <div className="topbar-title">{title}</div>
      <div className="topbar-right">{right}</div>
    </header>
  )
}

const ITEMS = [
  { id: 'home', label: 'Home', Icon: HomeIcon },
  { id: 'lock', label: 'Lock', Icon: LockIcon },
  { id: 'timer', label: 'Timer', Icon: TimerIcon },
  { id: 'stats', label: 'Stats', Icon: ChartIcon },
]

export function Drawer({
  open,
  onClose,
  active,
  onSelect,
}: {
  open: boolean
  onClose: () => void
  active: string
  onSelect: (id: string) => void
}) {
  return (
    <>
      <div className={'scrim' + (open ? ' show' : '')} onClick={onClose} />
      <aside className={'drawer' + (open ? ' open' : '')}>
        <div className="drawer-head">Lock Me Out</div>
        <nav className="drawer-nav">
          {ITEMS.map((it) => {
            const Ico = it.Icon
            return (
              <button
                key={it.id}
                className={'drawer-item' + (active === it.id ? ' active' : '')}
                onClick={() => onSelect(it.id)}
              >
                <span className="di-icon">
                  <Ico />
                </span>
                {it.label}
              </button>
            )
          })}
        </nav>
        <div className="drawer-foot">focus lock · v0.1</div>
      </aside>
    </>
  )
}
