import { Component, inject } from '@angular/core';
import { QdDialogModule } from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { ApplicationStartTypes } from '../application-start-dialog/application-start-types';
import { TranslateModule, TranslateService } from '@ngx-translate/core';

@Component({
  selector: 'app-additional-info-dialog',
  standalone: true,
  imports: [QdDialogModule, TranslateModule],
  templateUrl: './additional-info-dialog.component.html',
})
export class AdditionalInfoDialogComponent {
  getAdditionalTextByType = () => {
    const lang: string = this.translateService.getCurrentLang();
    const data = this.types[this.type][lang];
    return {
      website: '<a href="' + data.linkWebsite + '">' + data.textWebsite + '</a>',
      link: '<a href="' + data.link + '">' + data.textLink + '</a>',
    };
  };

  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly translateService: TranslateService = inject(TranslateService);
  protected readonly types: any = ApplicationStartTypes;
  protected readonly type: string = this.dialogRef.config.data.type;
  protected links = this.getAdditionalTextByType();
}
