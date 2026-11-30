import type { CatalogFixture } from './catalog-store';

/** Sample offers for the explicit rehearsal scenario. */
export function christmasFixture(fixture: CatalogFixture, now: string): CatalogFixture {
  const time = Date.parse(now);
  const practicePhone = fixture.products.find((product) => product.variants.length >= 3);
  if (practicePhone === undefined) return fixture;

  const phones = [
    practicePhone,
    ...fixture.products.filter((product) => product.id !== practicePhone.id).slice(0, 2),
  ];
  return {
    ...fixture,
    promotions: phones.map((phone, phoneIndex) => ({
      productId: phone.id,
      enabled: true,
      text: 'Ünnepi ár a kiválasztott változatokra',
      startsAt: new Date(time - 86_400_000).toISOString(),
      endsAt: new Date(time + 3_600_000).toISOString(),
      variants: phone.variants.slice(0, phoneIndex === 0 ? 2 : 1).map((variant, index) => ({
        variantId: variant.id,
        referencePriceHuf: variant.price.amount,
        salePriceHuf: Math.max(1, variant.price.amount - (index === 0 ? 15_000 : 22_000)),
      })),
    })),
  };
}
