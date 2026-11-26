import { Component, computed, inject, Signal } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { QdDialogModule, QdTextSectionModule } from '@quadrel-enterprise-ui/framework';
import { DetailStore } from '../../detail-store';
import { RegistrationDetailType } from '../../../../modules/openapi';

@Component({
  selector: 'app-further-info-dialog',
  standalone: true,
  imports: [TranslateModule, QdDialogModule, QdTextSectionModule],
  providers: [],
  templateUrl: './further-info-dialog.component.html',
})
export class FurtherInfoDialogComponent {
  private readonly detailStore = inject(DetailStore);
  private readonly assayerOrMeltersTypes: ReadonlySet<RegistrationDetailType> = new Set<RegistrationDetailType>([
    RegistrationDetailType.MeltersLicence,
    RegistrationDetailType.MeltersMark,
    RegistrationDetailType.AssayerLicence,
    RegistrationDetailType.AssayersMark,
  ]);

  protected readonly isAssayerOrMelters: Signal<boolean> = computed(() => {
    const registrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
    return this.assayerOrMeltersTypes.has(registrationDetailType);
  });
}
