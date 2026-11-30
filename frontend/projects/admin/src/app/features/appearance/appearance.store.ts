import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AdminApi } from '../../api/generated/admin-api';
import { withIfMatch } from '../../core/api/if-match.interceptor';
import { fieldErrorsOf, problemOf } from '../../core/api/problem';
import type { WireFieldError } from '../../shared/forms/server-errors';
import { APPEARANCE_CAMPAIGN } from './appearance-campaign';
import type { Appearance, AppearanceInput } from './appearance-campaign';

export type AppearanceSaveResult =
  | { kind: 'saved'; value: Appearance }
  | { kind: 'invalid'; errors: readonly WireFieldError[] }
  | { kind: 'conflict' }
  | { kind: 'failed' };

@Injectable()
export class AppearanceStore {
  private readonly api = inject(AdminApi);
  private readonly campaign = inject(APPEARANCE_CAMPAIGN);
  readonly stored = signal<Appearance | null>(null);
  readonly loading = signal(false);
  readonly loadFailed = signal(false);

  async load(): Promise<Appearance | null> {
    this.loading.set(true);
    this.loadFailed.set(false);
    try {
      const value = await firstValueFrom(this.api.invoke(this.campaign.load));
      this.stored.set(value);
      return value;
    } catch {
      this.loadFailed.set(true);
      return null;
    } finally {
      this.loading.set(false);
    }
  }

  async save(body: AppearanceInput): Promise<AppearanceSaveResult> {
    const current = this.stored();
    if (current === null) return { kind: 'failed' };
    try {
      const value = await firstValueFrom(
        this.api.invoke(this.campaign.save, { body }, withIfMatch(`"${String(current.version)}"`)),
      );
      this.stored.set(value);
      return { kind: 'saved', value };
    } catch (error) {
      if (problemOf(error)?.code === 'APPEARANCE_VERSION_CONFLICT') return { kind: 'conflict' };
      const errors = fieldErrorsOf(error);
      return errors.length > 0 ? { kind: 'invalid', errors } : { kind: 'failed' };
    }
  }
}
