import { Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

interface Area {
  name: string;
  status: 'live' | 'soon' | 'coming';
  speed: string;
}

@Component({
  selector: 'app-coverage',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './coverage.html',
  styleUrl: './coverage.css'
})
export class CoveragePage {
  search = signal('');

  areas: Area[] = [
    { name: 'Velachery',          status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'Adyar',              status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'Tambaram',           status: 'live',  speed: 'Up to 500 Mbps' },
    { name: 'Perungudi',          status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'OMR (IT Corridor)',  status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'Anna Nagar',         status: 'live',  speed: 'Up to 500 Mbps' },
    { name: 'T. Nagar',           status: 'live',  speed: 'Up to 500 Mbps' },
    { name: 'Guindy',             status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'Porur',              status: 'live',  speed: 'Up to 500 Mbps' },
    { name: 'Sholinganallur',     status: 'live',  speed: 'Up to 1 Gbps' },
    { name: 'Chromepet',          status: 'soon',  speed: 'Up to 500 Mbps' },
    { name: 'Pallavaram',         status: 'soon',  speed: 'Up to 500 Mbps' },
    { name: 'Medavakkam',         status: 'soon',  speed: 'Up to 1 Gbps' },
    { name: 'Nungambakkam',       status: 'soon',  speed: 'Up to 500 Mbps' },
    { name: 'Mylapore',           status: 'soon',  speed: 'Up to 500 Mbps' },
    { name: 'Perambur',           status: 'coming', speed: 'Up to 300 Mbps' },
    { name: 'Villivakkam',        status: 'coming', speed: 'Up to 300 Mbps' },
    { name: 'Avadi',              status: 'coming', speed: 'Up to 300 Mbps' },
    { name: 'Ambattur',           status: 'coming', speed: 'Up to 500 Mbps' },
    { name: 'Poonamallee',        status: 'coming', speed: 'Up to 300 Mbps' },
  ];

  get filtered() {
    const q = this.search().toLowerCase().trim();
    return q ? this.areas.filter(a => a.name.toLowerCase().includes(q)) : this.areas;
  }

  get liveCount()   { return this.areas.filter(a => a.status === 'live').length; }
  get soonCount()   { return this.areas.filter(a => a.status === 'soon').length; }
  get comingCount() { return this.areas.filter(a => a.status === 'coming').length; }

  statusLabel(s: Area['status']) {
    return s === 'live' ? 'Live' : s === 'soon' ? 'Coming soon' : 'Planned';
  }
}
