import { Component, inject } from '@angular/core';
import {
  QdButtonModule,
  QdDialogConfig,
  QdDialogModule,
  QdDialogService,
  QdDialogSize,
  QdPageConfig,
  QdPageModule,
  QdSectionConfig,
  QdSectionModule,
  QdTilesModule,
  QdTileConfig,
} from '@quadrel-enterprise-ui/framework';
import { OverviewStore } from '../overview-store';
import { TranslateModule } from '@ngx-translate/core';
import { DatePipe } from '@angular/common';
import { ApplicationStartTypes } from './application-start-types';
import { AdditionalInfoDialogComponent } from '../additional-info-dialog/additional-info-dialog.component';
import { ApplicationStartOptionDto, UserInputOptionApplicationStartDto, UserInputRequiredBlockerDto } from '../../../modules/openapi';
import { DialogRef } from '@angular/cdk/dialog';
import { RequireUserInfoDialogComponent } from '../require-user-input-dialog/require-user-info-dialog.component';
import { ApplicationStartFormDialogComponent } from '../application-start-form-dialog/application-start-form-dialog.component';

@Component({
  selector: 'app-application-start-dialog',
  standalone: true,
  imports: [QdDialogModule, QdSectionModule, QdTilesModule, TranslateModule, QdButtonModule, DatePipe, QdPageModule],
  providers: [OverviewStore, QdDialogService],
  templateUrl: './application-start-dialog.component.html',
  styleUrl: './application-start-dialog.component.scss',
})
export class ApplicationStartDialogComponent {
  readonly store = inject(OverviewStore);
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly dialogService: QdDialogService = inject(QdDialogService);
  protected readonly types = ApplicationStartTypes;

  protected readonly tileConfigMark: QdTileConfig = {
    illustration: {
      url: 'assets/images/mark.svg',
      orientation: 'row',
    },
  };

  protected readonly tileConfigLicence: QdTileConfig = {
    illustration: {
      url: 'assets/images/licence.svg',
      orientation: 'row',
    },
  };

  protected readonly tileConfigAgreement: QdTileConfig = {
    illustration: {
      url: 'assets/images/agreement.svg',
      orientation: 'row',
    },
  };

  protected readonly tileConfigCollectiveResponsibilityMarks: QdTileConfig = {
    illustration: {
      url: 'assets/images/responsibility-mark.svg',
      orientation: 'row',
    },
  };

  protected readonly sectionConfigLicences: QdSectionConfig = {
    title: {
      i18n: 'i18n.startoption.licences.section.title',
    },
  };

  protected readonly sectionConfigMark: QdSectionConfig = {
    title: {
      i18n: 'i18n.startoption.marks.section.title',
    },
  };

  protected readonly sectionConfigAgreement: QdSectionConfig = {
    title: {
      i18n: 'i18n.startoption.agreements.section.title',
    },
  };

  protected readonly sectionConfigOthers: QdSectionConfig = {
    title: {
      i18n: 'i18n.startoption.others.section.title',
    },
  };

  protected isAdditionalTextAvailable = (type: string): boolean => {
    return type in ApplicationStartTypes;
  };

  pageConfig: QdPageConfig = {
    pageType: 'custom',
    title: {
      i18n: 'i18n.startoptions.dialog.title',
    },
    hideContexts: true,
  };

  protected openAdditionalInfoDialog(type: string): void {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.additional.information.title',
      },
      dialogSize: QdDialogSize.Small,
      data: {
        type: type,
      },
    };

    this.dialogService.open(AdditionalInfoDialogComponent, config);
  }

  createApplication(option: ApplicationStartOptionDto): void {
    if (option.blocker?.type === 'USER_INPUT_REQUIRED') {
      this.requestUserInfo(option.blocker);
      return;
    }
    this.openApplicationStartFormDialog(option.uniqueRegistrationDetailType!);
  }

  requestUserInfo(blocker: UserInputRequiredBlockerDto) {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.request.user.input.dialog.title',
      },
      dialogSize: QdDialogSize.Small,
      data: {
        blocker: blocker,
      },
    };
    const dialogRef = this.dialogService.open(RequireUserInfoDialogComponent, config);

    dialogRef.closed.subscribe((result) => {
      if (result) {
        const registrationDetailType = (result as UserInputOptionApplicationStartDto).registrationDetailType;
        this.openApplicationStartFormDialog(registrationDetailType);
      }
    });
  }

  private openApplicationStartFormDialog(registrationDetailType: string): void {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.application.start.form.title',
      },
      dialogSize: QdDialogSize.Default,
      data: {
        registrationDetailType,
      },
    };
    this.dialogService.open(ApplicationStartFormDialogComponent, config);
  }

  redirectToRegistration(id: string): void {
    window.location.href = `${window.location.origin}/prezius-register/views/licence-registrations/${id}`;
  }
}
