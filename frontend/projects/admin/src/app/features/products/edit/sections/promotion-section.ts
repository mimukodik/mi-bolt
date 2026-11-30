import { Component, computed, input } from '@angular/core';
import { FormField } from '@angular/forms/signals';
import type { FieldTree } from '@angular/forms/signals';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { utcTimestampKey } from '../../../../core/utc-timestamp';
import { ControlError } from '../../../../shared/forms/control-error';
import type { PromotionModel } from '../product-form.model';
import { SectionCard } from '../section-card';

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

function budapestTime(value: string): string | null {
  if (utcTimestampKey(value) === null) return null;

  // Date retains milliseconds only. Keep the original precision in the readback.
  const fraction = value.slice(19).replace('.', ',');
  return BUDAPEST_TIME.formatToParts(new Date(`${value}Z`))
    .map((part) => (part.type === 'second' ? part.value + fraction : part.value))
    .join('');
}

@Component({
  selector: 'adm-promotion-section',
  imports: [
    FormField,
    MatFormFieldModule,
    MatInputModule,
    MatSlideToggleModule,
    ControlError,
    SectionCard,
  ],
  templateUrl: './promotion-section.html',
})
export class PromotionSection {
  readonly field = input.required<FieldTree<PromotionModel>>();
  readonly attempted = input.required<boolean>();
  protected readonly budapestStart = computed(() => budapestTime(this.field().startsAt().value()));
  protected readonly budapestEnd = computed(() => budapestTime(this.field().endsAt().value()));
  protected readonly errorCount = computed(() =>
    this.attempted() ? this.field()().errorSummary().length : 0,
  );
}
