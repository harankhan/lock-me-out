import React, { createContext, useContext, useEffect, useState } from 'react';
import { LockConfig, InstalledApp } from './types';
import { loadConfigs, saveConfigs, getActiveConfigs } from './lib';
import { native } from './native';
import Home from './screens/Home';
import Lock from './screens/Lock';
import LockScreen from './screens/LockScreen';
import { HomeIcon, LockIcon } from './components/Icons';

export type Page =
  | { name: 'home' }
  | { name: 'lock' }
  | { name: 'running'; id: string };

interface Ctx {
  configs: LockConfig[];
  setConfigs: (c: LockConfig[]) => void;
  apps: InstalledApp[];
  page: Page;
  navigate: (p: Page) => void;
  monitorOn: boolean;
  requestPermissions: () => Promise<boolean>;
}

const AppCtx = createContext<Ctx | null>(null);
export const useApp = () => {
  const c = useContext(AppCtx);
  if (!c) throw new Error('useApp used outside provider');
  return c;
};

const wait = (ms: number) => new Promise((r) => setTimeout(r, ms));

function BottomNav() {
  const { page, navigate } = useApp();
  const is = (n: string) => (page.name === n ? 'active' : '');
  return (
    <nav className="bottom-nav">
      <button className={is('home')} onClick={() => navigate({ name: 'home' })}>
        <HomeIcon size={22} />
        <span>Home</span>
      </button>
      <button className={is('lock')} onClick={() => navigate({ name: 'lock' })}>
        <LockIcon size={22} />
        <span>Lock</span>
      </button>
    </nav>
  );
}

export default function App() {
  const [configs, setConfigsState] = useState<LockConfig[]>(() => loadConfigs());
  const [apps, setApps] = useState<InstalledApp[]>([]);
  const [page, setPage] = useState<Page>({ name: 'home' });
  const [monitorOn, setMonitorOn] = useState(false);

  const setConfigs = (c: LockConfig[]) => {
    setConfigsState(c);
    saveConfigs(c);
  };

  useEffect(() => {
    native.getInstalledApps().then(setApps);
  }, []);

  const syncMonitor = async () => {
    await native.setConfigs(configs);
    const active = getActiveConfigs();
    const [u, o] = await Promise.all([native.hasUsagePermission(), native.hasOverlayPermission()]);
    if (active.length > 0 && u && o) {
      await native.startMonitor();
      setMonitorOn(true);
    } else {
      await native.stopMonitor();
      setMonitorOn(false);
    }
  };

  useEffect(() => {
    syncMonitor();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [configs]);

  const requestPermissions = async (): Promise<boolean> => {
    if (!(await native.hasUsagePermission())) {
      native.openUsageSettings();
      window.alert('Allow "Usage Access" for Lock Me Out, then press OK.');
      await wait(700);
    }
    if (!(await native.hasUsagePermission())) return false;

    if (!(await native.hasOverlayPermission())) {
      native.openOverlaySettings();
      window.alert('Allow "Display over other apps" for Lock Me Out, then press OK.');
      await wait(700);
    }
    if (!(await native.hasOverlayPermission())) return false;

    await syncMonitor();
    return true;
  };

  const ctx: Ctx = {
    configs,
    setConfigs,
    apps,
    page,
    navigate: setPage,
    monitorOn,
    requestPermissions,
  };

  return (
    <AppCtx.Provider value={ctx}>
      <div className="app-root">
        {page.name === 'home' && <Home />}
        {page.name === 'lock' && <Lock />}
        {page.name === 'running' && <LockScreen id={page.id} />}
        <BottomNav />
      </div>
    </AppCtx.Provider>
  );
}
