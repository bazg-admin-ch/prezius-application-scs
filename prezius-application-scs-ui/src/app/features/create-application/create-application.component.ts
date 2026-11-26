import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { DialogRef } from '@angular/cdk/dialog';
import { QdDialogConfig, QdDialogService, QdDialogSize } from '@quadrel-enterprise-ui/framework';
import { TranslateService } from '@ngx-translate/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, first, map, switchMap } from 'rxjs/operators';
import { ApplicationStartFormDialogComponent } from '../overview/application-start-form-dialog/application-start-form-dialog.component';
import { DeletionConfirmationDialogComponent } from '../overview/deletion-confirmation-dialog/deletion-confirmation-dialog.component';
import { ErrorDialogComponent } from '../../shared/components/error-dialog/error-dialog.component';
import { AppPaths } from '../../app-routing-paths';
import { ApplicationType, GetRegistrationReferenceService, RegistrationReferenceDto } from '../../modules/openapi';
import { OverviewStore } from '../overview/overview-store';

@Component({
  selector: 'app-create-application',
  standalone: true,
  template: '',
})
export class CreateApplicationComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly dialogService = inject(QdDialogService);
  private readonly overviewStore = inject(OverviewStore);
  private readonly translateService = inject(TranslateService);
  private readonly getRegistrationReferenceService = inject(GetRegistrationReferenceService);
  private createdApplicationIdBeforeDialog: string | undefined;

  ngOnInit(): void {
    this.createdApplicationIdBeforeDialog = this.overviewStore.createdApplication()?.id;

    const registrationDetailType: string | null = this.route.snapshot.queryParamMap.get('registrationDetailType');
    const applicationType: string | null = this.route.snapshot.queryParamMap.get('applicationType');
    const subjectRegistrationId: string | null = this.route.snapshot.queryParamMap.get('subjectRegistrationId');

    if (applicationType === ApplicationType.Deletion && subjectRegistrationId) {
      this.loadRegistrationReferenceAndOpenDeletionDialog(subjectRegistrationId);
      return;
    }

    if (applicationType === ApplicationType.Renewal && subjectRegistrationId) {
      this.loadRegistrationReferenceAndOpenRenewalDialog(subjectRegistrationId);
      return;
    }

    if (!registrationDetailType) {
      this.router.navigate([AppPaths.Overview]);
      return;
    }

    this.openNewRegistrationFormDialog(registrationDetailType);
  }

  private loadRegistrationReferenceAndOpenDeletionDialog(subjectRegistrationId: string): void {
    this.getRegistrationReferenceService
      .getRegistrationReference(subjectRegistrationId)
      .pipe(
        switchMap((ref: RegistrationReferenceDto) => this.resolveDialogContext$('i18n.deletion.confirmation.dialog.title', ref)),
        catchError((error: HttpErrorResponse) => {
          this.openErrorDialog(error);
          return of(null);
        }),
      )
      .subscribe((result: { title: string; descriptionParams: Record<string, string> } | null) => {
        if (result) {
          this.openDeletionConfirmationDialog(subjectRegistrationId, result.title, result.descriptionParams);
        }
      });
  }

  private loadRegistrationReferenceAndOpenRenewalDialog(subjectRegistrationId: string): void {
    this.getRegistrationReferenceService
      .getRegistrationReference(subjectRegistrationId)
      .pipe(
        switchMap((ref: RegistrationReferenceDto) => this.resolveDialogContext$('i18n.renewal.start.form.title', ref)),
        catchError((error: HttpErrorResponse) => {
          this.openErrorDialog(error);
          return of(null);
        }),
      )
      .subscribe((result: { title: string; descriptionParams: Record<string, string> } | null) => {
        if (result) {
          this.openRenewalFormDialog(subjectRegistrationId, result.title);
        }
      });
  }

  private openDeletionConfirmationDialog(subjectRegistrationId: string, title: string, descriptionParams: Record<string, string>): void {
    const config: QdDialogConfig = {
      title: {
        i18n: title,
      },
      dialogSize: QdDialogSize.Default,
      data: {
        subjectRegistrationId,
        descriptionParams,
      },
    };

    const dialogRef: DialogRef<unknown, DeletionConfirmationDialogComponent> = this.dialogService.open(DeletionConfirmationDialogComponent, config);
    dialogRef.closed.subscribe(() => {
      this.navigateToOverviewIfNotCreated();
    });
  }

  private openRenewalFormDialog(subjectRegistrationId: string, title: string): void {
    const config: QdDialogConfig = {
      title: {
        i18n: title,
      },
      dialogSize: QdDialogSize.Default,
      data: {
        applicationType: ApplicationType.Renewal,
        subjectRegistrationId,
      },
    };

    const dialogRef: DialogRef<unknown, ApplicationStartFormDialogComponent> = this.dialogService.open(ApplicationStartFormDialogComponent, config);
    dialogRef.closed.subscribe(() => {
      this.navigateToOverviewIfNotCreated();
    });
  }

  private openNewRegistrationFormDialog(registrationDetailType: string): void {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.application.start.form.title',
      },
      dialogSize: QdDialogSize.Default,
      data: {
        registrationDetailType,
        applicationType: ApplicationType.NewRegistration,
      },
    };

    const dialogRef: DialogRef<unknown, ApplicationStartFormDialogComponent> = this.dialogService.open(ApplicationStartFormDialogComponent, config);
    dialogRef.closed.subscribe(() => {
      this.navigateToOverviewIfNotCreated();
    });
  }

  private resolveDialogContext$(i18nKey: string, ref: RegistrationReferenceDto): Observable<{ title: string; descriptionParams: Record<string, string> }> {
    const registrationTypeKey: string = `i18n.applications.registrationDetailType.${ref.registrationDetailType}`;
    return this.waitForTranslationsReady$().pipe(
      switchMap(() => this.translateService.get(registrationTypeKey)),
      switchMap((registrationTypeLabel: string) => {
        const descriptionParams: Record<string, string> = {
          registrationType: registrationTypeLabel,
          businessId: ref.businessId,
        };
        return this.translateService.get(i18nKey, descriptionParams).pipe(map((title: string) => ({ title, descriptionParams })));
      }),
    );
  }

  private waitForTranslationsReady$(): Observable<void> {
    const lang: string | undefined = this.translateService.getCurrentLang();
    if (lang && this.translateService.getLangs().includes(lang)) {
      return of(undefined);
    }
    return this.translateService.onLangChange.pipe(
      first(),
      map(() => undefined),
    );
  }

  private openErrorDialog(error: HttpErrorResponse): void {
    const messageKey: string = error.status === 404 ? 'i18n.error.registration.not.found' : 'i18n.error.generic';
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.error.dialog.title',
      },
      dialogSize: QdDialogSize.Small,
      data: {
        message: messageKey,
      },
    };

    const dialogRef: DialogRef<unknown, ErrorDialogComponent> = this.dialogService.open(ErrorDialogComponent, config);
    dialogRef.closed.subscribe(() => {
      this.router.navigate([AppPaths.Overview]);
    });
  }

  private navigateToOverviewIfNotCreated(): void {
    const currentCreatedId: string | undefined = this.overviewStore.createdApplication()?.id;
    if (currentCreatedId === this.createdApplicationIdBeforeDialog) {
      this.router.navigate([AppPaths.Overview]);
    }
  }
}
