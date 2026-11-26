import { Component, inject } from '@angular/core';
import { QdButtonModule, QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { UserInputOptionDto, UserInputOptionInfoDto, UserInputOptionQuestionDto } from '../../../modules/openapi';
import { Router } from '@angular/router';

@Component({
  selector: 'app-require-user-info-dialog',
  standalone: true,
  imports: [QdDialogModule, TranslateModule, QdTextSectionModule, QdButtonModule],
  templateUrl: './require-user-info-dialog.component.html',
})
export class RequireUserInfoDialogComponent {
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly router = inject(Router);
  protected blockerQuestion: UserInputOptionQuestionDto | undefined = this.dialogRef.config.data.blocker;
  protected blockerInfo: UserInputOptionInfoDto | undefined = undefined;

  confirm(option: UserInputOptionDto): void {
    if (option.type == 'APPLICATION_START') {
      this.dialogRef.close(option);
    }
  }

  close(option?: UserInputOptionDto): void {
    if (!option) return this.dialogRef.close(null);
    if (option.type === 'APPLICATION_START') return this.dialogRef.close(option);
    this.blockerQuestion = option.type === 'QUESTION' ? (option as UserInputOptionQuestionDto) : undefined;
    this.blockerInfo = option.type === 'INFO' ? (option as UserInputOptionInfoDto) : undefined;
  }
}
