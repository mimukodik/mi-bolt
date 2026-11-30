import { InjectionToken, inject } from '@angular/core';
import type { CatalogItem } from '@mi-bolt/api/models/catalog-item';
import { ActiveOffers } from './active-offers';
import { ShopAppearanceFacade } from './shop-appearance.facade';

interface ChristmasCampaign {
  active(): boolean;
  offers(): readonly CatalogItem[];
}

export const CHRISTMAS_CAMPAIGN = new InjectionToken<ChristmasCampaign>('Christmas campaign', {
  factory: () => ({ active: () => false, offers: () => [] }),
});

export function christmasCampaign(): ChristmasCampaign {
  return {
    active: inject(ShopAppearanceFacade).christmasActive,
    offers: inject(ActiveOffers).items,
  };
}
