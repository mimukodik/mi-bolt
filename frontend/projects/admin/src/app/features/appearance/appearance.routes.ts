import type { Routes } from '@angular/router';
import { APPEARANCE_CAMPAIGN, APPEARANCE_CAMPAIGNS } from './appearance-campaign';
import type { AppearanceCampaign } from './appearance-campaign';

function appearanceRoutes(campaign: AppearanceCampaign): Routes {
  return [
    {
      path: '',
      title: `${campaign.title} – MiBolt Admin`,
      providers: [{ provide: APPEARANCE_CAMPAIGN, useValue: campaign }],
      loadComponent: () => import('./appearance-page').then((m) => m.AppearancePage),
    },
  ];
}

export const HALLOWEEN_APPEARANCE_ROUTES = appearanceRoutes(APPEARANCE_CAMPAIGNS.halloween);
export const CHRISTMAS_APPEARANCE_ROUTES = appearanceRoutes(APPEARANCE_CAMPAIGNS.christmas);
