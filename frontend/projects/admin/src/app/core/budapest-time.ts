import { utcTimestampKey } from './utc-timestamp';

const BUDAPEST_TIME = new Intl.DateTimeFormat('hu-HU', {
  timeZone: 'Europe/Budapest',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
  timeZoneName: 'shortOffset',
});

export function budapestTime(value: string): string | null {
  if (utcTimestampKey(value) === null) return null;

  // Date retains milliseconds only. Keep the original precision in the readback.
  const fraction = value.slice(19).replace('.', ',');
  return BUDAPEST_TIME.formatToParts(new Date(`${value}Z`))
    .map((part) => (part.type === 'second' ? part.value + fraction : part.value))
    .join('');
}
