import { computed, inject, InjectionToken, signal, type Signal } from '@angular/core';
import { ShopAppearanceFacade } from './shop-appearance.facade';

interface PromotionLabels {
  readonly badge: string;
  readonly filter: string;
}

const STANDARD_LABELS: PromotionLabels = {
  badge: 'Akciós ajánlat',
  filter: 'Aktív ajánlatok',
};

const HALLOWEEN_LABELS: PromotionLabels = {
  badge: '🎃 Halloweeni ajánlat',
  filter: 'Aktív halloweeni ajánlatok',
};

const CHRISTMAS_LABELS: PromotionLabels = {
  badge: 'Karácsonyi ajánlat',
  filter: 'Karácsonyi ajánlatok',
};

export const SHOP_PROMOTION_LABELS = new InjectionToken<Signal<PromotionLabels>>(
  'Shop promotion labels',
  { factory: () => signal(STANDARD_LABELS).asReadonly() },
);

export function seasonalPromotionLabels(): Signal<PromotionLabels> {
  const appearance = inject(ShopAppearanceFacade);
  return computed(() => {
    if (appearance.christmasActive()) return CHRISTMAS_LABELS;
    if (appearance.halloweenActive()) return HALLOWEEN_LABELS;
    return STANDARD_LABELS;
  });
}
