import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { StoreModule } from '@ngrx/store';
import { of } from 'rxjs';
import { ActionsDialogComponent } from './actions-dialog.component';
import { MarkAttributeResourcesStore } from './mark-attribute-resources-store';
import { DetailStore } from '../../detail-store';
import { ApplicationType, MarkImageSource, RegistrationDetailType, StatusChangeActionItemDto } from '../../../../modules/openapi';
import { AuthorizationService } from '../../../../shared/services/authorization.service';
import { createFakeDialogRef } from '../../../../shared/test/service-mocks';

describe('ActionsDialog mark attributes', () => {
  let fixture: ComponentFixture<ActionsDialogComponent>;
  const action = StatusChangeActionItemDto.KeyEnum;
  const initialDetails: { applicationType: ApplicationType; registrationDetailType: RegistrationDetailType; markImageSource: MarkImageSource; requiredDocuments: [] } = {
    applicationType: ApplicationType.NewRegistration,
    registrationDetailType: RegistrationDetailType.ResponsibilityMark,
    markImageSource: MarkImageSource.Upload,
    requiredDocuments: [],
  };
  const detail = {
    applicationId: signal('application-id'),
    applicationDetails: signal(initialDetails),
    statusChangeActions: signal([
      { key: action.Approve, enabled: true },
      { key: action.Cancel, enabled: true },
    ]),
    executeAction: jest.fn(),
  };
  const resources = {
    frames: signal([{ id: 'f1', de: 'Rund', en: 'Round', fr: 'Rond', it: 'Rotondo' }]),
    descriptors: signal([
      { id: 'd1', de: 'Baum', en: 'Tree', fr: 'Arbre', it: 'Albero' },
      { id: 'd2', de: 'Sonne', en: 'Sun', fr: 'Soleil', it: 'Sole' },
    ]),
    optionsLoading: signal(false),
    optionsError: signal(false),
    imageUrl: signal<string | null>('blob:mark'),
    imageLoading: signal(false),
    imageError: signal(false),
    imageMissing: signal(false),
    load: jest.fn(),
  };

  beforeEach(async () => {
    detail.applicationDetails.set(initialDetails);
    detail.executeAction.mockClear();
    resources.optionsError.set(false);
    resources.imageError.set(false);
    resources.load.mockClear();
    await TestBed.configureTestingModule({
      imports: [ActionsDialogComponent, TranslateModule.forRoot(), StoreModule.forRoot({})],
      providers: [
        { provide: DetailStore, useValue: detail },
        { provide: DialogRef, useValue: createFakeDialogRef() },
        { provide: AuthorizationService, useValue: { isAuthorizedAsEmployee: () => of(true) } },
      ],
    })
      .overrideComponent(ActionsDialogComponent, {
        remove: { providers: [MarkAttributeResourcesStore] },
        add: { providers: [{ provide: MarkAttributeResourcesStore, useValue: resources }] },
      })
      .compileComponents();
    fixture = TestBed.createComponent(ActionsDialogComponent);
    fixture.detectChanges();
  });

  function select(decision: StatusChangeActionItemDto.KeyEnum): void {
    const radio: HTMLInputElement = fixture.nativeElement.querySelector(`input[type="radio"][value="${decision}"]`);
    radio.click();
    fixture.detectChanges();
  }

  function confirmButton(): HTMLButtonElement {
    return fixture.nativeElement.querySelector('qd-dialog-action button[color="primary"]');
  }

  function enterText(control: string, value: string): void {
    const input: HTMLInputElement | HTMLTextAreaElement = fixture.nativeElement.querySelector(
      control === 'textArea' ? 'qd-textarea textarea' : `[formcontrolname="${control}"] input`,
    );
    input.value = value;
    input.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
  }

  it('should show the empty optional fields beside the uploaded image only on approval', () => {
    expect(fixture.nativeElement.querySelector('[data-testid="mark-attributes"]')).toBeNull();
    select(action.Approve);
    expect(fixture.nativeElement.querySelector('[data-testid="mark-attributes"]')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('[data-testid="mark-image"] img').getAttribute('src')).toBe('blob:mark');
    expect(fixture.componentInstance.form.get('charactersCombination')!.value).toBe('');
    expect(fixture.componentInstance.form.get('numbersCombination')!.value).toBe('');
    expect(fixture.componentInstance.form.get('markDescriptorIds')!.value).toEqual([]);
    expect(fixture.componentInstance.form.get('markFrameIds')!.value).toEqual([]);
    expect(resources.load).toHaveBeenLastCalledWith('application-id');
  });

  it('should send only the entered values on approval and keep numbers as text', () => {
    select(action.Approve);
    enterText('charactersCombination', 'AB');
    enterText('numbersCombination', '0012');
    fixture.componentInstance.form.patchValue({ markDescriptorIds: ['d1', 'd2'], markFrameIds: ['f1'] });
    fixture.detectChanges();
    confirmButton().click();
    expect(detail.executeAction).toHaveBeenCalledWith(action.Approve, [], '', '', {
      charactersCombination: 'AB',
      numbersCombination: '0012',
      markDescriptorIds: ['d1', 'd2'],
      markFrameIds: ['f1'],
    });
  });

  it('should allow empty approval even if the image and lookups fail', () => {
    resources.optionsError.set(true);
    resources.imageError.set(true);
    select(action.Approve);
    expect(fixture.nativeElement.querySelectorAll('[role="alert"]').length).toBe(2);
    expect(confirmButton().disabled).toBe(false);
    confirmButton().click();
    expect(detail.executeAction).toHaveBeenCalledWith(action.Approve, [], '', '');
  });

  it('should hide the section and exclude entered attributes after switching to rejection', () => {
    select(action.Approve);
    enterText('charactersCombination', 'AB');
    select(action.Cancel);
    enterText('textArea', 'reason');
    expect(fixture.nativeElement.querySelector('[data-testid="mark-attributes"]')).toBeNull();
    confirmButton().click();
    expect(detail.executeAction).toHaveBeenCalledWith(action.Cancel, [], 'reason', 'reason');
    expect(resources.load).toHaveBeenLastCalledWith(null);
  });

  it('should hide both the attributes and image for an existing-registration image source', () => {
    detail.applicationDetails.set({ ...initialDetails, markImageSource: MarkImageSource.FromExistingRegistration });
    select(action.Approve);
    expect(fixture.nativeElement.querySelector('[data-testid="mark-attributes"]')).toBeNull();
    expect(fixture.nativeElement.querySelector('[data-testid="mark-image"]')).toBeNull();
  });

  it('should translate options when language changes without clearing selected UUIDs', async () => {
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('fr', {});
    translate.use('fr');
    select(action.Approve);
    fixture.componentInstance.form.get('markDescriptorIds')!.setValue(['d1']);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    const dropdown: HTMLElement = fixture.nativeElement.querySelector('[data-testid="mark-descriptors"] [role="button"]');
    dropdown.click();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(document.querySelector('[role="listbox"]')?.textContent).toContain('Arbre');
    dropdown.click();
    fixture.detectChanges();
    translate.setTranslation('it', {});
    translate.use('it');
    fixture.detectChanges();
    dropdown.click();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(document.querySelector('[role="listbox"]')?.textContent).toContain('Albero');
    expect(fixture.componentInstance.form.get('markDescriptorIds')!.value).toEqual(['d1']);
  });
});
