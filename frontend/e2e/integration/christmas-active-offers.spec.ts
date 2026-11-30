import { test, expect } from '../fixtures/coverage';

test(
  'Christmas offers keep their variant prices and leave normal variants available on the product page',
  { tag: '@integration' },
  async ({ page }) => {
    const banner = page.getByRole('link', {
      name: 'Válassz ünnepien jó karácsonyi ajánlataink közül!',
    });
    const featured = page.getByTestId('featured-grid').getByTestId('product-card');
    const phoneName = 'Apple iPhone 18 Pro Max';

    await page.goto('/');
    await expect(featured).toHaveCount(4);
    const featuredOrder = await featured.getByRole('heading').allTextContents();

    await page.goto('/?mi-scenario=christmas');
    await expect(banner).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Karácsonyi kirakatok' })).toBeVisible();
    await expect(featured.getByRole('heading')).toHaveText(featuredOrder);

    const pause = page.getByRole('button', { name: 'Karácsonyi mozgás szüneteltetése' });
    await pause.click();
    await expect(pause).toHaveAttribute('aria-pressed', 'true');
    await pause.click();
    await expect(pause).toHaveAttribute('aria-pressed', 'false');

    await banner.click();
    await expect(page).toHaveURL(/activePromotion=true/);
    const phoneCards = page
      .getByTestId('catalog-grid')
      .getByTestId('product-card')
      .filter({
        has: page.getByRole('heading', { name: phoneName }),
      });
    await expect(phoneCards).toHaveCount(2);
    const card = phoneCards.filter({ hasText: '256 GB' });
    await expect(card).toHaveClass(/card--promotion/);
    await expect(card.getByTestId('product-card-swatch')).toHaveCount(0);
    await expect(card.getByTestId('price-amount')).toHaveText('584 990');
    await expect(card.getByTestId('reference-price')).toHaveText('599 990 Ft');
    await expect(card.getByTestId('reference-price')).toHaveCSS(
      'text-decoration-line',
      'line-through',
    );

    await card.getByTestId('product-card-cta').click();
    await expect(page.getByTestId('product-name')).toHaveText(phoneName);
    const price = page.getByTestId('product-page').getByTestId('price-amount').first();
    const reference = page.getByTestId('product-page').getByTestId('reference-price').first();
    await expect(price).toHaveText('584 990');

    const storage = page.getByTestId('variant-storage-512');
    await storage.click();
    await expect(storage).toHaveAttribute('aria-pressed', 'true');
    await expect(price).toHaveText('677 990');
    await expect(reference).toHaveText('699 990 Ft');

    await page.getByTestId('variant-color-ezust').click();
    await expect(price).toHaveText('708 990');
    await expect(reference).toBeHidden();
    await page.goBack();
    await expect(price).toHaveText('677 990');
    await expect(reference).toHaveText('699 990 Ft');
    await page.goForward();
    await expect(price).toHaveText('708 990');
    await expect(reference).toBeHidden();
  },
);

test(
  'the Christmas storefront expires in an open tab',
  { tag: '@integration' },
  async ({ page }) => {
    await page.clock.install();
    await page.goto('/?mi-scenario=christmas');
    const banner = page.getByRole('link', {
      name: 'Válassz ünnepien jó karácsonyi ajánlataink közül!',
    });
    const displays = page.getByRole('heading', { name: 'Karácsonyi kirakatok' });
    await expect(banner).toBeVisible();
    await expect(displays).toBeVisible();

    // The Christmas mock appearance lasts two minutes.
    await page.clock.fastForward(121_000);
    await expect(banner).toBeHidden();
    await expect(displays).toBeHidden();
    await expect(page.getByTestId('hero')).toBeVisible();
    await expect(page.getByTestId('featured-grid').getByTestId('product-card')).toHaveCount(4);
  },
);
