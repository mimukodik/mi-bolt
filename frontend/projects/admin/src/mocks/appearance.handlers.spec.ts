import { describe, expect, it } from 'vitest';
import { appearanceHandlers } from './appearance.handlers';
import { createDb } from './db';
import { SEED_ADMIN } from './seed';
import { server, useMswServer } from '../testing/msw-server';
useMswServer();
const path = new URL('/api/v1/admin/halloween-appearance', document.baseURI).href;
const christmasPath = new URL('/api/v1/admin/christmas-appearance', document.baseURI).href;
function setup(): ReturnType<typeof createDb> {
  const db = createDb();
  db.sessionAdminId = SEED_ADMIN.id;
  db.xsrfToken = 'appearance-xsrf';
  server?.use(...appearanceHandlers(db));
  return db;
}
function write(body: unknown, version = '"0"', url = path): Promise<Response> {
  return fetch(url, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
      'If-Match': version,
      'X-XSRF-TOKEN': 'appearance-xsrf',
    },
    body: JSON.stringify(body),
  });
}
describe('appearance mock parity', () => {
  it('starts disabled, preserves state on invalid saves, and protects version', async () => {
    const db = setup();
    expect((await fetch(path)).status).toBe(200);
    expect((await write({ enabled: true })).status).toBe(422);
    expect(db.appearances.halloween).toEqual({ enabled: false, version: 0 });
    expect(
      (
        await write({
          enabled: true,
          startsAt: '2026-10-30T18:00:00Z',
          endsAt: '2026-10-30T18:00:00Z',
        })
      ).status,
    ).toBe(422);
    const valid = {
      enabled: true,
      startsAt: '2026-10-30T18:00:00Z',
      endsAt: '2026-11-02T06:00:00Z',
    };
    const response = await write(valid);
    expect(response.status).toBe(200);
    expect(response.headers.get('ETag')).toBe('"1"');
    expect(db.appearances.halloween).toEqual({ ...valid, version: 1 });
    expect((await write({ enabled: false })).status).toBe(412);
    expect(db.appearances.halloween.enabled).toBe(true);
    const same = await write(valid, '"1"');
    expect(same.status).toBe(200);
    expect(same.headers.get('ETag')).toBe('"1"');
  });
  it('keeps the saved Christmas schedule and its version separate from Halloween', async () => {
    setup();
    const christmas = {
      enabled: true,
      startsAt: '2026-12-01T18:00:00Z',
      endsAt: '2027-01-07T06:00:00Z',
    };
    const save = await write(christmas, '"0"', christmasPath);
    expect(save.status).toBe(200);
    expect(save.headers.get('ETag')).toBe('"1"');
    expect(await (await fetch(christmasPath)).json()).toEqual({ ...christmas, version: 1 });
    expect(await (await fetch(path)).json()).toEqual({ enabled: false, version: 0 });

    expect((await write({ ...christmas, enabled: false }, '"0"', christmasPath)).status).toBe(412);
    const disable = await write({ ...christmas, enabled: false }, '"1"', christmasPath);
    expect(disable.status).toBe(200);
    expect(await disable.json()).toEqual({ ...christmas, enabled: false, version: 2 });
    expect(await (await fetch(path)).json()).toEqual({ enabled: false, version: 0 });
  });

  it('advances the Christmas version on the first save of the disabled default', async () => {
    setup();

    const first = await write({ enabled: false }, '"0"', christmasPath);
    expect(first.status).toBe(200);
    expect(first.headers.get('ETag')).toBe('"1"');
    expect((await write({ enabled: false }, '"0"', christmasPath)).status).toBe(412);
    expect((await write({ enabled: false }, '"1"', christmasPath)).headers.get('ETag')).toBe('"1"');
  });

  it('applies only one of two Christmas writes using the same version', async () => {
    setup();
    const first = {
      enabled: true,
      startsAt: '2026-12-01T18:00:00Z',
      endsAt: '2027-01-07T06:00:00Z',
    };
    const second = { ...first, startsAt: '2026-12-02T18:00:00Z' };
    const responses = await Promise.all([
      write(first, '"0"', christmasPath),
      write(second, '"0"', christmasPath),
    ]);
    expect(
      responses.map((response) => response.status).sort((left, right) => left - right),
    ).toEqual([200, 412]);
    expect((await fetch(christmasPath)).headers.get('ETag')).toBe('"1"');
  });

  it('rejects malformed calendars and query keys, while preserving nanosecond ordering', async () => {
    setup();
    expect((await write({})).status).toBe(400);
    expect(
      (
        await write({
          enabled: true,
          startsAt: '2026-02-30T00:00:00Z',
          endsAt: '2026-11-02T06:00:00Z',
        })
      ).status,
    ).toBe(400);
    expect((await fetch(`${path}?unknown=1`)).status).toBe(400);
    expect(
      (
        await write({
          enabled: true,
          startsAt: '2026-10-30T18:00:00.000000001Z',
          endsAt: '2026-10-30T18:00:00.000000002Z',
        })
      ).status,
    ).toBe(422);
    expect(
      (
        await write({
          enabled: true,
          startsAt: '2026-10-30T18:00:00.000001Z',
          endsAt: '2026-10-30T18:00:00.000002Z',
        })
      ).status,
    ).toBe(200);
  });
});
