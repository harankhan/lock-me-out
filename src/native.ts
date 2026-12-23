import { Capacitor } from '@capacitor/core';
import { InstalledApp, LockConfig } from './types';

const isAndroid = Capacitor.getPlatform() === 'android';

// Lazily resolve the native plugin (set up by the bridge at runtime).
function plugin(): any {
  if (!isAndroid) return undefined;
  // @ts-ignore
  return (Capacitor as any).Plugins?.AppBlocker;
}

function letterIcon(letter: string): string {
  const svg =
    `<svg xmlns='http://www.w3.org/2000/svg' width='64' height='64'>` +
    `<rect width='64' height='64' rx='14' fill='#57646C'/>` +
    `<text x='50%' y='50%' dy='.35em' font-family='sans-serif' font-size='30' ` +
    `fill='#E6ECF0' text-anchor='middle'>${letter}</text></svg>`;
  return 'data:image/svg+xml;utf8,' + encodeURIComponent(svg);
}

const MOCK_APPS: InstalledApp[] = [
  { packageName: 'com.instagram.android', appName: 'Instagram', icon: letterIcon('I') },
  { packageName: 'com.google.android.youtube', appName: 'YouTube', icon: letterIcon('Y') },
  { packageName: 'com.whatsapp', appName: 'WhatsApp', icon: letterIcon('W') },
  { packageName: 'com.facebook.katana', appName: 'Facebook', icon: letterIcon('F') },
  { packageName: 'com.twitter.android', appName: 'X', icon: letterIcon('X') },
  { packageName: 'com.reddit.frontpage', appName: 'Reddit', icon: letterIcon('R') },
  { packageName: 'com.zhiliaoapp.musically', appName: 'TikTok', icon: letterIcon('T') },
  { packageName: 'com.netflix.mediaclient', appName: 'Netflix', icon: letterIcon('N') },
  { packageName: 'com.spotify.music', appName: 'Spotify', icon: letterIcon('S') },
  { packageName: 'com.discord', appName: 'Discord', icon: letterIcon('D') },
  { packageName: 'com.snapchat.android', appName: 'Snapchat', icon: letterIcon('C') },
  { packageName: 'com.pinterest', appName: 'Pinterest', icon: letterIcon('P') },
];

export const native = {
  isAndroid,

  async getInstalledApps(): Promise<InstalledApp[]> {
    const p = plugin();
    if (!p) return MOCK_APPS;
    try {
      const r = await p.getInstalledApps();
      return (r?.apps ?? []) as InstalledApp[];
    } catch {
      return MOCK_APPS;
    }
  },

  async setConfigs(configs: LockConfig[]): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.setConfigs({ configs: JSON.stringify(configs) });
    } catch {
      /* ignore */
    }
  },

  async startMonitor(): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.startMonitor();
    } catch {
      /* ignore */
    }
  },

  async stopMonitor(): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.stopMonitor();
    } catch {
      /* ignore */
    }
  },

  async hasUsagePermission(): Promise<boolean> {
    const p = plugin();
    if (!p) return true;
    try {
      const r = await p.hasUsagePermission();
      return !!r?.value;
    } catch {
      return false;
    }
  },

  async hasOverlayPermission(): Promise<boolean> {
    const p = plugin();
    if (!p) return true;
    try {
      const r = await p.hasOverlayPermission();
      return !!r?.value;
    } catch {
      return false;
    }
  },

  async openUsageSettings(): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.openUsageSettings();
    } catch {
      /* ignore */
    }
  },

  async openOverlaySettings(): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.openOverlaySettings();
    } catch {
      /* ignore */
    }
  },

  async requestIgnoreBattery(): Promise<void> {
    const p = plugin();
    if (!p) return;
    try {
      await p.requestIgnoreBattery();
    } catch {
      /* ignore */
    }
  },
};
