import { Component } from '@angular/core';

interface Stat {
  value: string;
  label: string;
}

@Component({
  selector: 'app-stats',
  standalone: true,
  imports: [],
  templateUrl: './stats.html',
  styleUrl: './stats.css'
})
export class StatsComponent {
  stats: Stat[] = [
    { value: 'Up to 1 Gbps', label: 'Symmetric fiber speeds' },
    { value: '99.98%', label: 'Uptime · last 12 months' },
    { value: '12 lakh+', label: 'Connected homes & offices' }
  ];
}