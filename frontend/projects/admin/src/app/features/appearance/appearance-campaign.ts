import { InjectionToken } from '@angular/core';
import { getChristmasAppearance } from '../../api/generated/fn/admin-campaign-settings/get-christmas-appearance';
import { getHalloweenAppearance } from '../../api/generated/fn/admin-campaign-settings/get-halloween-appearance';
import { updateChristmasAppearance } from '../../api/generated/fn/admin-campaign-settings/update-christmas-appearance';
import { updateHalloweenAppearance } from '../../api/generated/fn/admin-campaign-settings/update-halloween-appearance';
import type { ChristmasAppearance } from '../../api/generated/models/christmas-appearance';
import type { ChristmasAppearanceInput } from '../../api/generated/models/christmas-appearance-input';
import type { HalloweenAppearance } from '../../api/generated/models/halloween-appearance';
import type { HalloweenAppearanceInput } from '../../api/generated/models/halloween-appearance-input';

export type Appearance = HalloweenAppearance | ChristmasAppearance;
export type AppearanceInput = HalloweenAppearanceInput | ChristmasAppearanceInput;

export const APPEARANCE_CAMPAIGNS = {
  halloween: {
    title: 'Halloween megjelenés',
    decoration: 'Halloween-dekoráció',
    load: getHalloweenAppearance,
    save: updateHalloweenAppearance,
  },
  christmas: {
    title: 'Karácsonyi megjelenés',
    decoration: 'Karácsonyi dekoráció',
    load: getChristmasAppearance,
    save: updateChristmasAppearance,
  },
};

export type AppearanceCampaign = (typeof APPEARANCE_CAMPAIGNS)[keyof typeof APPEARANCE_CAMPAIGNS];

export const APPEARANCE_CAMPAIGN = new InjectionToken<AppearanceCampaign>('Appearance campaign');
