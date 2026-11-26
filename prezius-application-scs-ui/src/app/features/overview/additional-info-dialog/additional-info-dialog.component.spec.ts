import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AdditionalInfoDialogComponent } from './additional-info-dialog.component';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { createFakeDialogRef, fakeDialogService } from '../../../shared/test/service-mocks';
import { DialogRef } from '@angular/cdk/dialog';

describe('AdditionalInfoDialogComponent', (): void => {
  let component: AdditionalInfoDialogComponent;
  let fixture: ComponentFixture<AdditionalInfoDialogComponent>;
  let dialogService: QdDialogService;
  let translateService: TranslateService;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), AdditionalInfoDialogComponent],
      providers: [
        { provide: QdDialogService, useValue: fakeDialogService },
        { provide: DialogRef, useValue: createFakeDialogRef({ type: 'PURCHASE_LICENCE_OR_REGISTRATION' }) },
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
  });

  beforeEach((): void => {
    translateService = TestBed.inject(TranslateService);
    translateService.use('de');
    fixture = TestBed.createComponent(AdditionalInfoDialogComponent);
    component = fixture.componentInstance;
    dialogService = TestBed.inject(QdDialogService);
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should return the correct links to the website', (): void => {
    const links = component.getAdditionalTextByType();
    expect(links).not.toBe(null);
    expect(links.website).toBe('<a href="null">null</a>');
    expect(links.link).toBe('<a href="https://www.bazg.admin.ch/bazg/de/home/themen/edelmetallkontrolle/ankauf_von_altedelmetallen.html">Link</a>');
  });
});
