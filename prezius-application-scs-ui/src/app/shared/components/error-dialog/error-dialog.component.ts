import { Component, inject } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { QdButtonModule, QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';

@Component({
  selector: 'app-error-dialog',
  standalone: true,
  imports: [QdDialogModule, QdButtonModule, QdTextSectionModule, TranslateModule],
  templateUrl: './error-dialog.component.html',
})
export class ErrorDialogComponent {
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly message: string = this.dialogRef.config.data?.message ?? '';

  protected onClose(): void {
    this.dialogRef.close();
  }
}
