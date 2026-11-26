import { enableProdMode, importProvidersFrom, provideZoneChangeDetection } from '@angular/core';

import { createTranslateLoader } from './app/app.module';
import { appEnvironment, appSetup, authConfig, backendServiceEndpointWithoutTrailingSlash } from './environments/environment';
import { APP_ENVIRONMENT, QdFrameworkModule } from '@quadrel-enterprise-ui/framework';
import { BASE_PATH } from './app/modules/openapi';
import { HttpClient, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { bootstrapApplication, BrowserModule } from '@angular/platform-browser';
import { AppRoutingModule } from './app/app-routing.module';
import { provideAnimations } from '@angular/platform-browser/animations';
import { ReactiveFormsModule } from '@angular/forms';
import { provideState, provideStore, StoreModule } from '@ngrx/store';
import { QdAuthModule } from '@quadrel-enterprise-ui/auth';
import { TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { featureFlagsReducer } from './app/shared/store/reducers/feature-flags.reducer';
import { EffectsModule, provideEffects } from '@ngrx/effects';
import { FeatureFlagEffect } from './app/shared/store/effects/feature-flag.effect';
import { App } from './app/app';

if (appSetup.production) {
  enableProdMode();
}

bootstrapApplication(App, {
  providers: [
    importProvidersFrom(
      BrowserModule,
      AppRoutingModule,
      ReactiveFormsModule,
      StoreModule.forRoot({
        featureFlags: featureFlagsReducer,
      }),
      EffectsModule.forRoot([FeatureFlagEffect]),
      QdAuthModule.forRoot(appSetup, authConfig),
      QdFrameworkModule.forRoot(appEnvironment),
      TranslateModule.forRoot({
        loader: {
          provide: TranslateLoader,
          useFactory: createTranslateLoader,
          deps: [HttpClient],
        },
      }),
    ),
    {
      provide: APP_ENVIRONMENT,
      useValue: appEnvironment,
    },
    {
      provide: BASE_PATH,
      useValue: backendServiceEndpointWithoutTrailingSlash,
    },
    provideHttpClient(withInterceptorsFromDi()),
    provideZoneChangeDetection(),
    provideAnimations(),
  ],
}).catch((err) => console.error(err));
