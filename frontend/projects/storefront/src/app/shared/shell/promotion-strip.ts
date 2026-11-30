import { Component, computed, effect, inject, viewChild } from '@angular/core';
import type { ElementRef } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ShopAppearanceFacade } from './shop-appearance.facade';
import { promotionMotion } from '../halloween/promotion-motion';
import { ActiveOffers } from './active-offers';

@Component({
  selector: 'app-promotion-strip',
  imports: [RouterLink],
  templateUrl: './promotion-strip.html',
  host: { class: 'sm sm--deco sm--desktop' },
  styles: `
    .promotion-strip {
      display: flex;
      justify-content: center;
      align-items: center;
      flex-wrap: nowrap;
      gap: 8px;
      background: var(--color-primary);
      color: var(--color-surface);
      padding: 14px 16px;
      font-size: 15px;
      font-weight: 700;
      text-align: center;
      text-decoration: none;
      border-bottom: 3px solid var(--color-highlight);
    }
    .promotion-strip > span {
      flex: none;
    }
    .promotion-strip > .promotion-message {
      flex: 0 1 auto;
      min-width: 0;
    }
    .sm-bar__icon {
      width: 28px;
      height: 28px;
    }
    .sm-pumpkin {
      width: 100%;
      height: 100%;
      fill: var(--color-highlight);
    }
    .promotion-strip:hover {
      background: var(--color-primary-hover);
    }
  `,
})
export class PromotionStrip {
  private readonly offers = inject(ActiveOffers);
  private readonly appearance = inject(ShopAppearanceFacade);
  protected readonly active = computed(() => this.offers.items().length > 0);
  protected readonly christmas = this.appearance.christmasActive;
  protected readonly halloween = computed(
    () => this.appearance.halloweenActive() && !this.christmas(),
  );
  private readonly promotionLink = viewChild<ElementRef<HTMLAnchorElement>>('promotionLink');

  constructor() {
    effect((onCleanup) => {
      const bar = this.promotionLink()?.nativeElement;
      const themed = this.halloween();
      if (bar === undefined || !themed || typeof bar.animate !== 'function') return;
      const preference = window.matchMedia('(prefers-reduced-motion: reduce)');
      if (preference.matches) return;
      const stop = promotionMotion(bar);
      const changed = (): void => {
        if (preference.matches) stop();
      };
      preference.addEventListener('change', changed);
      onCleanup(() => {
        stop();
        preference.removeEventListener('change', changed);
      });
    });
  }
}
