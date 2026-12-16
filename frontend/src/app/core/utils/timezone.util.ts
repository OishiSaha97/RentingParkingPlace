const CITY_TIMEZONE_ALIASES: Record<string, string> = {
  dhaka: 'Asia/Dhaka',
  chittagong: 'Asia/Dhaka',
  chattogram: 'Asia/Dhaka',
  sylhet: 'Asia/Dhaka',
  rajshahi: 'Asia/Dhaka',
  khulna: 'Asia/Dhaka',
  bangladesh: 'Asia/Dhaka',
  berlin: 'Europe/Berlin',
  munich: 'Europe/Berlin',
  hamburg: 'Europe/Berlin',
  frankfurt: 'Europe/Berlin',
  cologne: 'Europe/Berlin',
  germany: 'Europe/Berlin',
  london: 'Europe/London',
  manchester: 'Europe/London',
  uk: 'Europe/London',
  paris: 'Europe/Paris',
  france: 'Europe/Paris',
  amsterdam: 'Europe/Amsterdam',
  rome: 'Europe/Rome',
  madrid: 'Europe/Madrid',
  zurich: 'Europe/Zurich',
  vienna: 'Europe/Vienna',
  dubai: 'Asia/Dubai',
  riyadh: 'Asia/Riyadh',
  singapore: 'Asia/Singapore',
  tokyo: 'Asia/Tokyo',
  seoul: 'Asia/Seoul',
  bangkok: 'Asia/Bangkok',
  jakarta: 'Asia/Jakarta',
  delhi: 'Asia/Kolkata',
  mumbai: 'Asia/Kolkata',
  kolkata: 'Asia/Kolkata',
  karachi: 'Asia/Karachi',
  lahore: 'Asia/Karachi',
  sydney: 'Australia/Sydney',
  melbourne: 'Australia/Melbourne',
  toronto: 'America/Toronto',
  'new york': 'America/New_York',
  nyc: 'America/New_York',
  chicago: 'America/Chicago',
  'los angeles': 'America/Los_Angeles',
  'san francisco': 'America/Los_Angeles'
};

const FALLBACK_TIMEZONES = [
  'Asia/Dhaka',
  'Europe/Berlin',
  'Europe/London',
  'Europe/Paris',
  'Europe/Amsterdam',
  'Europe/Rome',
  'Europe/Madrid',
  'America/New_York',
  'America/Chicago',
  'America/Los_Angeles',
  'America/Toronto',
  'Asia/Dubai',
  'Asia/Kolkata',
  'Asia/Karachi',
  'Asia/Singapore',
  'Asia/Tokyo',
  'Australia/Sydney',
  'UTC'
];

export function getAvailableTimezones(): string[] {
  try {
    const intlWithSupported = Intl as unknown as { supportedValuesOf?: (key: string) => string[] };
    const zones = intlWithSupported.supportedValuesOf?.('timeZone');
    if (zones && zones.length > 0) {
      return zones;
    }
  } catch {
    // Fallback below for environments without Intl.supportedValuesOf
  }
  return FALLBACK_TIMEZONES;
}

export function formatTimezoneLabel(tz: string | null | undefined): string {
  if (!tz) return 'UTC';
  const parts = tz.split('/');
  const place = parts[parts.length - 1].replace(/_/g, ' ');
  return parts.length > 1 ? `${place} (${tz})` : tz;
}

export function getBrowserTimezone(): string {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'Europe/Berlin';
  } catch {
    return 'Europe/Berlin';
  }
}

export function inferTimezoneFromCity(city: string | null | undefined, zones: string[] = getAvailableTimezones()): string | null {
  if (!city) return null;
  const normalized = city.trim().toLowerCase();
  if (!normalized) return null;

  if (CITY_TIMEZONE_ALIASES[normalized]) {
    return CITY_TIMEZONE_ALIASES[normalized];
  }

  const slug = normalized.replace(/\s+/g, '_');
  const match = zones.find((z) => z.toLowerCase().endsWith(`/${slug}`));
  return match ?? null;
}
