import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ErrorDialogComponent } from './error-dialog.component';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { QdButtonModule, QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { createFakeDialogRef } from '../../../shared/test/service-mocks';

describe('ErrorDialogComponent', () => {
  let component: ErrorDialogComponent;
  let fixture: ComponentFixture<ErrorDialogComponent>;
  let mockDialogRef: Partial<DialogRef>;

  beforeEach(async () => {
    mockDialogRef = createFakeDialogRef({ message: 'i18n.error.registration.not.found' });

    await TestBed.configureTestingModule({
      imports: [ErrorDialogComponent, TranslateModule.forRoot(), QdDialogModule, QdButtonModule, QdTextSectionModule],
      providers: [{ provide: DialogRef, useValue: mockDialogRef }],
    }).compileComponents();

    fixture = TestBed.createComponent(ErrorDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should display the message from dialog data', () => {
    expect(component['message']).toBe('i18n.error.registration.not.found');
  });

  it('should close dialog when onClose is called', () => {
    component['onClose']();
    expect(mockDialogRef.close).toHaveBeenCalled();
  });

  it('should default to empty string when no message in data', async () => {
    (mockDialogRef.config as any).data = {};

    const newFixture: ComponentFixture<ErrorDialogComponent> = TestBed.createComponent(ErrorDialogComponent);
    const newComponent: ErrorDialogComponent = newFixture.componentInstance;

    expect(newComponent['message']).toBe('');
  });
});
