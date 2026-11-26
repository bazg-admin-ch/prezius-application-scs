import { Component, inject, OnInit } from '@angular/core';
import { Store } from '@ngrx/store';
import { AppState } from '../../shared/store/reducers/app.reducer';
import { loadFeatureFlags } from '../../shared/store/actions/feature-flag.action';
import { RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-layout',
  templateUrl: './layout.html',
  styleUrls: ['./layout.scss'],
  standalone: true,
  imports: [RouterOutlet],
})
export class Layout implements OnInit {
  private readonly store = inject<Store<AppState>>(Store);

  ngOnInit(): void {
    this.store.dispatch(loadFeatureFlags());
  }
}
