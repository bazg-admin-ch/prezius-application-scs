import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Layout } from './layout';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { provideMockStore } from '@ngrx/store/testing';
import { Store } from '@ngrx/store';
import { loadFeatureFlags } from '../../shared/store/actions/feature-flag.action';
import { provideHttpClientTesting } from '@angular/common/http/testing';

describe('Layout', (): void => {
  let component: Layout;
  let fixture: ComponentFixture<Layout>;
  let fakeStore: Store;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), Layout],
      providers: [provideMockStore({}), provideHttpClientTesting()],
      schemas: [NO_ERRORS_SCHEMA],
    });
    fixture = TestBed.createComponent(Layout);
    fakeStore = TestBed.inject(Store);
    component = fixture.componentInstance;
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should load feature flags', (): void => {
    const dispatchSpy = jest.spyOn(fakeStore, 'dispatch');
    fixture.detectChanges();

    expect(dispatchSpy).toHaveBeenCalledWith(loadFeatureFlags());
  });
});
