import { inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withHooks, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { tapResponse } from '@ngrx/operators';
import { EMPTY, forkJoin, merge, pipe, switchMap } from 'rxjs';
import { GetMarkImageService, MarkAttributesService, TranslatedItemDto } from '../../../../modules/openapi';

export const MarkAttributeResourcesStore = signalStore(
  withState({
    frames: [] as TranslatedItemDto[],
    descriptors: [] as TranslatedItemDto[],
    optionsLoading: false,
    optionsError: false,
    imageUrl: null as string | null,
    imageLoading: false,
    imageError: false,
    imageMissing: false,
  }),
  withMethods((store, attributes = inject(MarkAttributesService), images = inject(GetMarkImageService)) => ({
    load: rxMethod<string | null>(
      pipe(
        switchMap((applicationId: string | null) => {
          const previousUrl = store.imageUrl();
          if (previousUrl) URL.revokeObjectURL(previousUrl);
          patchState(store, {
            frames: [],
            descriptors: [],
            optionsLoading: !!applicationId,
            optionsError: false,
            imageUrl: null,
            imageLoading: !!applicationId,
            imageError: false,
            imageMissing: false,
          });
          if (!applicationId) return EMPTY;
          return merge(
            forkJoin({ frames: attributes.getMarkFrames(), descriptors: attributes.getMarkDescriptors() }).pipe(
              tapResponse({
                next: ({ frames, descriptors }) => patchState(store, { frames, descriptors, optionsLoading: false }),
                error: () => patchState(store, { optionsLoading: false, optionsError: true }),
              }),
            ),
            images.getMarkImage(applicationId).pipe(
              tapResponse({
                next: (image: Blob) => patchState(store, { imageUrl: URL.createObjectURL(image), imageLoading: false }),
                error: (error: HttpErrorResponse) => patchState(store, { imageLoading: false, imageMissing: error.status === 404, imageError: error.status !== 404 }),
              }),
            ),
          );
        }),
      ),
    ),
  })),
  withHooks({
    onDestroy(store): void {
      const url = store.imageUrl();
      if (url) URL.revokeObjectURL(url);
    },
  }),
);
