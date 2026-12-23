import { Capacitor } from '@capacitor/core';
import { InstalledApp, LockConfig } from './types';

const isAndroid = Capacitor.getPlatform() === 'android';

// Lazily resolve the native plugin (set up by the bridge at runtime).
function plugin(): any {
  if (!isAndroid) return undefined;
  // @ts-ignore
  return (Capacitor as any).Plugins?.AppBlocker;
}

const MOCK_APPS: InstalledApp[] = [
  { packageName: 'com.instagram.android', appName: 'Instagram' },
  { packageName: 'com.google.android.youtube', appName: 'YouTube' },
  { packageName: 'com.whatsapp', appName: 'WhatsApp' },
  { packageName: 'com.facebook.katana', appName: 'Facebook' },
  { packageName: 'com.twitter.android', appName: 'X' },
  { packageName: 'com.reddit.frontpage', appName: 'Reddit' },
  { packageName: 'com.zhiliaoapp.musically', appName: 'TikTok' },
  { packageName: 'com.netflix.mediaclient', appName: 'Netflix' },
  { packageName: 'com.spotify.music', appName: 'Spotify' },
  { packageName: 'com.discord', appName: 'Discord' },
  { packageName: 'com.snapchat.android', appName: 'Snapchat' },
  { packageName: 'com.pinterest', appName: 'Pinterest' },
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
};
