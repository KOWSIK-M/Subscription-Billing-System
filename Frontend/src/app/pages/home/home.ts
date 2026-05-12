import { Component } from '@angular/core';
import { HeaderComponent } from '../../components/Home/header/header';
import { HeroComponent } from '../../components/Home/hero/hero';
import { StatsComponent } from '../../components/Home/stats/stats';
import { PlansComponent } from '../../components/Home/plans/plans';
import { CtaBigComponent } from '../../components/Home/cta-big/cta-big';
import { FooterComponent } from '../../components/Home/footer/footer';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [
    HeaderComponent,
    HeroComponent,
    StatsComponent,
    PlansComponent,
    CtaBigComponent,
    FooterComponent
  ],
  templateUrl: './home.html',
  styleUrl: './home.css'
})
export class HomeComponent {}