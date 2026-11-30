import { HttpContext } from '@angular/common/http';
import { DestroyRef, Service, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Api } from '@mi-bolt/api/api';
import { listProducts } from '@mi-bolt/api/fn/catalog/list-products';
import type { CatalogItem } from '@mi-bolt/api/models/catalog-item';
import { Subject, catchError, of, switchMap } from 'rxjs';
import { PROMOTION_PROBE } from '../../core/price-cache.interceptor';
import { PriceRefresh } from '../utils/price-refresh';

@Service()
export class ActiveOffers {
  private readonly api = inject(Api);
  private readonly load = new Subject<void>();
  private readonly itemsState = signal<readonly CatalogItem[]>([]);
  private readonly refresh = new PriceRefresh(inject(DestroyRef), () => {
    this.load.next();
  });

  readonly items = this.itemsState.asReadonly();

  constructor() {
    this.load
      .pipe(
        switchMap(() =>
          this.api
            .invoke(
              listProducts,
              { activePromotion: true, pageSize: 12 },
              new HttpContext().set(PROMOTION_PROBE, true),
            )
            .pipe(catchError(() => of(null))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((page) => {
        this.itemsState.set(page?.items ?? []);
        if (page !== null) this.refresh.schedule(page.serverTime, page.nextPriceChangeAt);
      });
    this.load.next();
  }
}
