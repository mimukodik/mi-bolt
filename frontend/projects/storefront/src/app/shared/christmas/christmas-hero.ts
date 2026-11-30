import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-christmas-hero',
  imports: [RouterLink],
  templateUrl: './christmas-hero.html',
})
export class ChristmasHero {
  readonly offersAvailable = input.required<boolean>();
}
