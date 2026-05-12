import { Component, ElementRef, ViewChild } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-cta-big',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './cta-big.html',
  styleUrl: './cta-big.css'
})
export class CtaBigComponent {
  @ViewChild('ctaBig') ctaBig!: ElementRef<HTMLDivElement>;

  onMouseMove(event: MouseEvent) {
    const el = this.ctaBig.nativeElement;
    const rect = el.getBoundingClientRect();
    const x = event.clientX - rect.left;
    const y = event.clientY - rect.top;
    const rotateX = ((y - rect.height / 2) / (rect.height / 2)) * -7;
    const rotateY = ((x - rect.width  / 2) / (rect.width  / 2)) *  7;
    el.style.transition = 'transform .1s ease';
    el.style.transform  = `perspective(1200px) rotateX(${rotateX}deg) rotateY(${rotateY}deg) scale(1.015)`;
  }

  onMouseLeave() {
    const el = this.ctaBig.nativeElement;
    el.style.transition = 'transform .6s cubic-bezier(.2,.8,.2,1)';
    el.style.transform  = 'perspective(1200px) rotateX(0deg) rotateY(0deg) scale(1)';
  }
}