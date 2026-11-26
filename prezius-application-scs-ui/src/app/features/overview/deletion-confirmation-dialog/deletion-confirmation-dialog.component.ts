import { Component, computed, inject } from '@angular/core';
import { QdButtonModule, QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { ApplicationType, CreateDeletionApplicationRequestDto } from '../../../modules/openapi';
import { OverviewStore } from '../overview-store';

@Component({
  selector: 'app-deletion-confirmation-dialog',
  standalone: true,
  imports: [QdDialogModule, QdButtonModule, QdTextSectionModule, TranslateModule],
  templateUrl: './deletion-confirmation-dialog.component.html',
})
export class DeletionConfirmationDialogComponent {
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly overviewStore = inject(OverviewStore);
  protected readonly subjectRegistrationId: string = this.dialogRef.config.data?.subjectRegistrationId;
  protected readonly descriptionParams: Record<string, string> = this.dialogRef.config.data?.descriptionParams ?? {};
  protected readonly isLoading = computed(() => this.overviewStore.loading());

  protected onSubmit(): void {
    const request: CreateDeletionApplicationRequestDto = {
      applicationType: ApplicationType.Deletion,
      subjectRegistrationId: this.subjectRegistrationId,
    };
    this.overviewStore.createApplication(request);
  }

  protected onCancel(): void {
    this.dialogRef.close(null);
  }
}
