import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DogAvatarComponent } from './dog-avatar.component';

describe('DogAvatarComponent', () => {
  let fixture: ComponentFixture<DogAvatarComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DogAvatarComponent]
    }).compileComponents();
    fixture = TestBed.createComponent(DogAvatarComponent);
    fixture.componentRef.setInput('dogName', 'Luna');
    fixture.componentRef.setInput('photoUrl', '/images/perros/missing.jpg');
    fixture.detectChanges();
  });

  it('shows the dog photo with its name as alternative text', () => {
    const image: HTMLImageElement | null = fixture.nativeElement.querySelector('img');

    expect(image).not.toBeNull();
    expect(image?.alt).toBe('Foto de Luna');
  });

  it('shows the generic avatar when no photo is available', () => {
    fixture.componentRef.setInput('photoUrl', null);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('img')).toBeNull();
    expect(fixture.nativeElement.querySelector('.fallback')?.textContent?.trim()).toBe('🐶');
  });

  it('shows the generic avatar when the image fails to load', () => {
    const image: HTMLImageElement | null = fixture.nativeElement.querySelector('img');
    expect(image).not.toBeNull();
    image?.dispatchEvent(new Event('error'));
    fixture.detectChanges();

    const fallback: HTMLElement | null = fixture.nativeElement.querySelector('.fallback');
    expect(fallback?.textContent?.trim()).toBe('🐶');
    expect(fallback?.getAttribute('aria-label')).toBe('Foto no disponible para Luna');
  });
});
