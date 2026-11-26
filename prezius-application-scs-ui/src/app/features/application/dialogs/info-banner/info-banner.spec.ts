import { ComponentFixture, TestBed } from '@angular/core/testing';

import { InfoBanner } from './info-banner';
import { DebugElement } from '@angular/core';
import { By } from '@angular/platform-browser';

describe('InfoBanner', (): void => {
  let component: InfoBanner;
  let fixture: ComponentFixture<InfoBanner>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [InfoBanner],
    }).compileComponents();

    fixture = TestBed.createComponent(InfoBanner);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should display title when provided', (): void => {
    component.title = 'Test Title';
    fixture.detectChanges();

    const titleElement: DebugElement = fixture.debugElement.query(By.css('#info-banner-title'));
    expect(titleElement.nativeElement.innerHTML).toBe('Test Title');
  });

  it('should display text when provided', (): void => {
    component.text = 'Test text content';
    fixture.detectChanges();

    const textElement: DebugElement = fixture.debugElement.query(By.css('#info-banner-text'));
    expect(textElement.nativeElement.innerHTML).toBe('Test text content');
  });

  it('should display linkText when provided', (): void => {
    component.linkText = 'Click here';
    fixture.detectChanges();

    const linkElement: DebugElement = fixture.debugElement.query(By.css('.info-banner-link'));
    expect(linkElement.nativeElement.textContent).toContain('Click here');
  });

  it('should call linkHandler when link is clicked', (): void => {
    const mockHandler = jest.fn();
    component.linkHandler = mockHandler;
    fixture.detectChanges();

    const linkElement: DebugElement = fixture.debugElement.query(By.css('.info-banner-link'));
    linkElement.nativeElement.click();

    expect(mockHandler).toHaveBeenCalledTimes(1);
  });

  it('should render HTML in title', (): void => {
    component.title = 'Title with <strong>bold</strong> text';
    fixture.detectChanges();

    const titleElement: DebugElement = fixture.debugElement.query(By.css('#info-banner-title'));
    expect(titleElement.nativeElement.innerHTML).toContain('<strong>bold</strong>');
  });

  it('should render HTML in text', (): void => {
    component.text = 'Text with <br> line break';
    fixture.detectChanges();

    const textElement: DebugElement = fixture.debugElement.query(By.css('#info-banner-text'));
    expect(textElement.nativeElement.innerHTML).toContain('<br>');
  });

  it('should display icon', (): void => {
    fixture.detectChanges();

    const iconElement: DebugElement = fixture.debugElement.query(By.css('#info-banner-icon'));
    expect(iconElement).toBeTruthy();
  });

  it('should default to warning state', (): void => {
    expect(component.state).toBe('warning');
  });

  it('should have default null values for text inputs', (): void => {
    expect(component.title).toBeNull();
    expect(component.text).toBeNull();
    expect(component.linkText).toBeNull();
    expect(component.linkHandler).toBeDefined();
  });

  it('should not throw error when linkHandler is called with default value', (): void => {
    expect((): void => {
      component.linkHandler();
    }).not.toThrow();
  });

  it.each([
    { state: 'warning' as const, expectedIcon: 'warningHexFilled' },
    { state: 'info' as const, expectedIcon: 'checkCircleSolid' },
    { state: 'critical' as const, expectedIcon: 'exclamationCircleSolid' },
    { state: 'positive' as const, expectedIcon: 'checkCircleSolid' },
  ])('should return $expectedIcon icon for $state state', ({ state, expectedIcon }): void => {
    component.state = state;
    expect(component.getIcon()).toBe(expectedIcon);
  });

  it.each([
    { state: 'warning' as const, expectedClass: 'info-banner-warning' },
    { state: 'info' as const, expectedClass: 'info-banner-info' },
    { state: 'critical' as const, expectedClass: 'info-banner-critical' },
    { state: 'positive' as const, expectedClass: 'info-banner-positive' },
  ])('should apply $expectedClass host class for $state state', ({ state, expectedClass }): void => {
    component.state = state;
    fixture.detectChanges();

    expect(fixture.debugElement.nativeElement.classList).toContain(expectedClass);
  });

  describe('inline action link', (): void => {
    const renderInlineLink = (): HTMLAnchorElement => {
      component.linkText = 'Further information <a href="#info-banner-action">here</a>.';
      fixture.detectChanges();
      return fixture.nativeElement.querySelector('.info-banner-inline-link a[href="#info-banner-action"]');
    };

    it('should render the action anchor inside the inline link paragraph instead of the link button', (): void => {
      const anchor: HTMLAnchorElement = renderInlineLink();

      expect(anchor.textContent).toBe('here');
      expect(fixture.debugElement.query(By.css('.info-banner-link'))).toBeNull();
    });

    it('should call linkHandler when the action anchor is clicked', (): void => {
      const mockHandler = jest.fn();
      component.linkHandler = mockHandler;
      const anchor: HTMLAnchorElement = renderInlineLink();

      anchor.click();

      expect(mockHandler).toHaveBeenCalledTimes(1);
    });

    it('should prevent navigation when the action anchor is clicked', (): void => {
      const anchor: HTMLAnchorElement = renderInlineLink();
      const event = new MouseEvent('click', { bubbles: true, cancelable: true });

      anchor.dispatchEvent(event);

      expect(event.defaultPrevented).toBe(true);
    });

    it('should not call linkHandler when text around the action anchor is clicked', (): void => {
      const mockHandler = jest.fn();
      component.linkHandler = mockHandler;
      renderInlineLink();
      const inlineLinkParagraph: HTMLElement = fixture.nativeElement.querySelector('.info-banner-inline-link');

      inlineLinkParagraph.click();

      expect(mockHandler).not.toHaveBeenCalled();
    });

    it('should keep rendering the link button when the link text has no action anchor', (): void => {
      component.linkText = 'Dokumente bearbeiten';
      fixture.detectChanges();

      expect(fixture.debugElement.query(By.css('.info-banner-inline-link'))).toBeNull();
      expect(fixture.debugElement.query(By.css('.info-banner-link')).nativeElement.textContent).toContain('Dokumente bearbeiten');
    });
  });
});
