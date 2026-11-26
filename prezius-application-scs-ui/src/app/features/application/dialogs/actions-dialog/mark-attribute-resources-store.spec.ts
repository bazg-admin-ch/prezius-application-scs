import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { BASE_PATH } from '../../../../modules/openapi';
import { MarkAttributeResourcesStore } from './mark-attribute-resources-store';

describe('MarkAttributeResourcesStore', () => {
  let store: InstanceType<typeof MarkAttributeResourcesStore>;
  let http: HttpTestingController;
  const root = '/prezius-application/ui-api';
  const item = { id: 'frame-id', de: 'Rund', en: 'Round', fr: 'Rond', it: 'Rotondo' };

  beforeEach(() => {
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: jest.fn().mockReturnValue('blob:mark-image') });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: jest.fn() });
    TestBed.configureTestingModule({
      providers: [MarkAttributeResourcesStore, provideHttpClient(), provideHttpClientTesting(), { provide: BASE_PATH, useValue: '/prezius-application' }],
    });
    store = TestBed.inject(MarkAttributeResourcesStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should load both translated lists and an authenticated-client blob independently', () => {
    store.load('first');
    expect(store.optionsLoading()).toBe(true);
    const frames = http.expectOne(root + '/mark-frames');
    expect(frames.request.method).toBe('GET');
    frames.flush([item]);
    http.expectOne(root + '/mark-descriptors').flush([]);
    const image = http.expectOne(root + '/applications/first/mark-image');
    expect(image.request.responseType).toBe('blob');
    image.flush(new Blob(['image'], { type: 'image/png' }));
    expect(store.frames()).toEqual([item]);
    expect(store.descriptors()).toEqual([]);
    expect(store.imageUrl()).toBe('blob:mark-image');
    expect(store.optionsLoading()).toBe(false);
    expect(store.imageLoading()).toBe(false);
  });

  it('should expose retryable lookup failures without discarding a successful image', () => {
    store.load('first');
    const descriptors = http.expectOne(root + '/mark-descriptors');
    http.expectOne(root + '/mark-frames').flush({}, { status: 503, statusText: 'Unavailable' });
    expect(descriptors.cancelled).toBe(true);
    http.expectOne(root + '/applications/first/mark-image').flush(new Blob(['image']));
    expect(store.optionsError()).toBe(true);
    expect(store.optionsLoading()).toBe(false);
    expect(store.imageUrl()).toBe('blob:mark-image');
    store.load('first');
    http.expectOne(root + '/mark-frames').flush([item]);
    http.expectOne(root + '/mark-descriptors').flush([]);
    http.expectOne(root + '/applications/first/mark-image').flush(new Blob(['image']));
    expect(store.optionsError()).toBe(false);
  });

  it('should cancel obsolete requests when the application changes or the section hides', () => {
    store.load('first');
    const previous = http.match(() => true);
    store.load('second');
    expect(previous).toHaveLength(3);
    expect(previous.every((request) => request.cancelled)).toBe(true);
    const current = http.match(() => true);
    store.load(null);
    expect(current.every((request) => request.cancelled)).toBe(true);
    expect(store.imageUrl()).toBeNull();
    expect(store.imageLoading()).toBe(false);
  });

  it('should revoke old image URLs and distinguish a missing image from a server failure', () => {
    store.load('first');
    http.expectOne(root + '/mark-frames').flush([]);
    http.expectOne(root + '/mark-descriptors').flush([]);
    http.expectOne(root + '/applications/first/mark-image').flush(new Blob(['image']));
    store.load('second');
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:mark-image');
    http.expectOne(root + '/mark-frames').flush([]);
    http.expectOne(root + '/mark-descriptors').flush([]);
    http.expectOne(root + '/applications/second/mark-image').flush(null, { status: 404, statusText: 'Not found' });
    expect(store.imageMissing()).toBe(true);
    expect(store.imageError()).toBe(false);
    expect(store.imageUrl()).toBeNull();
  });

  it('should revoke the displayed image and cancel pending requests on destruction', () => {
    store.load('first');
    http.expectOne(root + '/mark-frames').flush([]);
    http.expectOne(root + '/mark-descriptors').flush([]);
    http.expectOne(root + '/applications/first/mark-image').flush(new Blob(['image']));
    TestBed.resetTestingModule();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:mark-image');
  });
});
