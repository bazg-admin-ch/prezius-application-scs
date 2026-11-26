import { Component, Input, ViewEncapsulation } from '@angular/core';
import { QdIconModule, QdPageInfoBannerConfig } from '@quadrel-enterprise-ui/framework';

@Component({
  selector: 'app-info-banner',
  standalone: true,
  imports: [QdIconModule],
  templateUrl: './info-banner.html',
  styleUrl: './info-banner.scss',
  encapsulation: ViewEncapsulation.None,
  host: { '[class]': '"info-banner-" + state' },
})
export class InfoBanner {
  @Input() state: QdPageInfoBannerConfig['state'] = 'warning';
  @Input() title: string | null = null;
  @Input() text: string | null = null;
  @Input() linkText: string | null = null;
  @Input() linkHandler: () => void | null = () => null;

  protected hasInlineActionLink(): boolean {
    return /href=['"]#info-banner-action['"]/.test(this.linkText ?? '');
  }

  protected selectInlineAction(event: MouseEvent): void {
    const link: Element | null = event.target instanceof Element ? event.target.closest('a[href="#info-banner-action"]') : null;
    if (!link) {
      return;
    }
    event.preventDefault();
    this.linkHandler();
  }

  getIcon(): string {
    switch (this.state) {
      case 'positive':
      case 'info':
        return 'checkCircleSolid';
      case 'critical':
        return 'exclamationCircleSolid';
      case 'warning':
      default:
        return 'warningHexFilled';
    }
  }
}

export interface InfoBannerContent {
  title: string;
  text: string;
  linkText: string;
  linkHandler: () => void;
}
