import { Component, effect, inject } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { QdButtonModule, QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { DetailStore } from '../../detail-store';
import { DialogRef } from '@angular/cdk/dialog';
import { Router } from '@angular/router';

@Component({
  selector: 'app-delete-confirmation-dialog',
  standalone: true,
  imports: [TranslateModule, QdDialogModule, QdTextSectionModule, QdButtonModule],
  providers: [],
  templateUrl: './delete-confirmation-dialog.component.html',
})
export class DeleteConfirmationDialogComponent {
  private readonly detailStore = inject(DetailStore);
  private readonly router = inject(Router);
  private readonly dialogRef = inject(DialogRef);

  constructor() {
    effect(() => {
      if (this.detailStore.deleted()) {
        this.dialogRef.close();
        this.router.navigate(['/']);
      }
    });
  }

  protected close(): void {
    this.dialogRef.close();
  }

  protected confirm(): void {
    this.detailStore.deleteDraftApplication();
  }
}
