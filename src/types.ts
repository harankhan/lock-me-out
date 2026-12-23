export type DayIndex = 1 | 2 | 3 | 4 | 5 | 6 | 7; // 1=Sun .. 7=Sat (Android Calendar.DAY_OF_WEEK)

export type LockMode = 'schedule' | 'manual';

export interface LockConfig {
  id: string;
  mode: LockMode;
  label: string;
  days: DayIndex[]; // schedule only (1=Sun..7=Sat)
  startMin: number; // 0..1439 minutes since midnight
  endMin: number; // 0..1439 minutes since midnight
  apps: string[]; // package names to block
  createdDate: string; // "YYYY-M-D" used by manual mode to stay valid only today
}

export interface InstalledApp {
  packageName: string;
  appName: string;
  icon?: string; // data: URI (PNG) of the app's icon
}
