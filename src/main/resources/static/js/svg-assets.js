/**
 * RideIQ Original Geometric SVG Assets
 * All vehicle silhouettes, gauges, tanks, and loaders are original geometric compositions
 * built from simple shapes and paths (zero copyrighted/branded vehicles, zero road markings).
 */
window.RideIQSvg = (() => {
  function geometricMotorcycle(width = 92, height = 44) {
    return `
      <svg viewBox="0 0 120 56" width="${width}" height="${height}" fill="none" aria-hidden="true">
        <!-- Rear Spoked Wheel -->
        <g class="wheel-spin">
          <circle cx="24" cy="40" r="12" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="24" cy="40" r="4" fill="#ff2a3c"/>
          <line x1="24" y1="28" x2="24" y2="52" stroke="#98a6c3" stroke-width="1.3"/>
          <line x1="12" y1="40" x2="36" y2="40" stroke="#98a6c3" stroke-width="1.3"/>
        </g>
        <!-- Front Spoked Wheel -->
        <g class="wheel-spin">
          <circle cx="94" cy="40" r="12" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="94" cy="40" r="4" fill="#ff2a3c"/>
          <line x1="94" y1="28" x2="94" y2="52" stroke="#98a6c3" stroke-width="1.3"/>
          <line x1="82" y1="40" x2="106" y2="40" stroke="#98a6c3" stroke-width="1.3"/>
        </g>
        <!-- Angular Frame & Swingarm -->
        <polygon points="24,40 48,26 70,26 56,40" stroke="#eef3ff" stroke-width="2.4" fill="rgba(0,212,255,0.1)"/>
        <!-- Front Fork & Handlebar -->
        <line x1="76" y1="14" x2="94" y2="40" stroke="#eef3ff" stroke-width="2.6" stroke-linecap="round"/>
        <line x1="68" y1="12" x2="82" y2="12" stroke="#ff2a3c" stroke-width="2.6" stroke-linecap="round"/>
        <!-- Prism Fuel Tank & Aero Fairing -->
        <polygon points="44,24 62,15 80,19 72,27" fill="#ff2a3c" stroke="#eef3ff" stroke-width="1.5"/>
        <!-- Tail Fin & Seat -->
        <polygon points="18,22 44,24 38,29 14,25" fill="#172033" stroke="#00d4ff" stroke-width="1.4"/>
        <!-- Headlight Beam Prism -->
        <polygon points="82,18 90,15 88,22" fill="#00d4ff"/>
      </svg>`;
  }

  function vehicleIllustration(type) {
    const t = String(type || 'MOTORCYCLE').toUpperCase();
    if (t === 'SCOOTER') {
      return `
        <svg viewBox="0 0 140 72" width="140" height="72" fill="none" aria-hidden="true">
          <circle cx="34" cy="52" r="13" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="34" cy="52" r="4" fill="#ff2a3c"/>
          <circle cx="106" cy="52" r="13" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="106" cy="52" r="4" fill="#ff2a3c"/>
          <path d="M26 36 L60 36 L68 48 L92 48 L96 20 L84 18" stroke="#eef3ff" stroke-width="2.5" stroke-linejoin="round"/>
          <polygon points="24,34 62,34 54,44 28,44" fill="rgba(255,42,60,0.28)" stroke="#ff2a3c" stroke-width="1.6"/>
          <polygon points="94,24 106,36 92,38" fill="rgba(0,212,255,0.22)" stroke="#00d4ff" stroke-width="1.5"/>
          <line x1="82" y1="14" x2="96" y2="14" stroke="#ff2a3c" stroke-width="3" stroke-linecap="round"/>
        </svg>`;
    }
    if (t === 'CAR') {
      return `
        <svg viewBox="0 0 160 72" width="160" height="72" fill="none" aria-hidden="true">
          <polygon points="18,46 28,28 52,18 104,18 132,32 144,46" fill="rgba(0,212,255,0.12)" stroke="#eef3ff" stroke-width="2.2" stroke-linejoin="round"/>
          <polygon points="48,22 98,22 114,32 42,32" fill="rgba(0,212,255,0.22)" stroke="#00d4ff" stroke-width="1.4"/>
          <line x1="22" y1="40" x2="138" y2="40" stroke="#ff2a3c" stroke-width="2"/>
          <circle cx="44" cy="50" r="12" fill="#090b10" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="44" cy="50" r="4" fill="#ff2a3c"/>
          <circle cx="116" cy="50" r="12" fill="#090b10" stroke="#00d4ff" stroke-width="3"/>
          <circle cx="116" cy="50" r="4" fill="#ff2a3c"/>
        </svg>`;
    }
    if (t === 'OTHER') {
      return `
        <svg viewBox="0 0 160 72" width="160" height="72" fill="none" aria-hidden="true">
          <polygon points="16,48 16,20 104,20 134,34 144,48" fill="rgba(255,42,60,0.12)" stroke="#eef3ff" stroke-width="2.2" stroke-linejoin="round"/>
          <rect x="26" y="26" width="54" height="12" rx="2" stroke="#00d4ff" stroke-width="1.5"/>
          <polygon points="90,25 112,25 124,35 90,35" fill="rgba(0,212,255,0.2)" stroke="#00d4ff" stroke-width="1.4"/>
          <circle cx="42" cy="52" r="11" fill="#090b10" stroke="#ff2a3c" stroke-width="3"/>
          <circle cx="118" cy="52" r="11" fill="#090b10" stroke="#ff2a3c" stroke-width="3"/>
        </svg>`;
    }
    return geometricMotorcycle(140, 68);
  }

  function wheelLoader(label = 'Loading telemetry...') {
    return `
      <span class="wheel-loader">
        <svg viewBox="0 0 36 36" fill="none" aria-hidden="true">
          <circle cx="18" cy="18" r="14" stroke="#00d4ff" stroke-width="2.8" stroke-dasharray="22 8"/>
          <circle cx="18" cy="18" r="5" fill="#ff2a3c"/>
          <line x1="18" y1="4" x2="18" y2="32" stroke="#eef3ff" stroke-width="1.4"/>
          <line x1="4" y1="18" x2="32" y2="18" stroke="#eef3ff" stroke-width="1.4"/>
        </svg>
        <span>${label}</span>
      </span>`;
  }

  function mileageGauge(value = 0, target = 45, unit = 'km/L') {
    const maxVal = Math.max(target * 1.5, value * 1.2, 60);
    const ratio = Math.max(0, Math.min(1, value / maxVal));
    const arcLen = 251.2; // semi-circle r=80 -> pi * 80
    const offset = arcLen * (1 - ratio);
    const angle = -90 + ratio * 180;
    return `
      <svg viewBox="0 0 240 142" width="100%" height="148" fill="none" aria-label="Mileage Gauge">
        <defs>
          <linearGradient id="gaugeGrad" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stop-color="#ff2a3c"/>
            <stop offset="50%" stop-color="#00d4ff"/>
            <stop offset="100%" stop-color="#16d99a"/>
          </linearGradient>
        </defs>
        <path d="M 40 118 A 80 80 0 0 1 200 118" stroke="rgba(255,255,255,0.1)" stroke-width="14" stroke-linecap="round"/>
        <path class="gauge-arc-fill" d="M 40 118 A 80 80 0 0 1 200 118" stroke="url(#gaugeGrad)" stroke-width="14"
              stroke-linecap="round" stroke-dasharray="${arcLen}" stroke-dashoffset="${offset.toFixed(1)}"/>
        <g class="gauge-needle" style="transform: rotate(${angle.toFixed(1)}deg)">
          <polygon points="117,118 120,48 123,118" fill="#ff2a3c"/>
          <circle cx="120" cy="118" r="7" fill="#eef3ff" stroke="#00d4ff" stroke-width="2.5"/>
        </g>
        <text x="120" y="96" text-anchor="middle" fill="#eef3ff" font-size="22" font-weight="800" class="mono">${Number(value || 0).toFixed(1)}</text>
        <text x="120" y="136" text-anchor="middle" fill="#98a6c3" font-size="11" font-weight="600">${unit} • Target ${Number(target || 0).toFixed(1)}</text>
      </svg>`;
  }

  function fuelTank(fillPct = 0, label = 'Tank Reserve') {
    const clamped = Math.max(0, Math.min(100, Number(fillPct) || 0));
    const maxH = 82;
    const h = (clamped / 100) * maxH;
    const y = 96 - h;
    return `
      <svg viewBox="0 0 120 116" width="120" height="116" fill="none" aria-label="Fuel Tank Level">
        <defs>
          <clipPath id="tankClip">
            <rect x="26" y="14" width="68" height="82" rx="14"/>
          </clipPath>
          <linearGradient id="fuelGrad" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stop-color="#00d4ff"/>
            <stop offset="100%" stop-color="#0066ff"/>
          </linearGradient>
        </defs>
        <rect x="46" y="5" width="28" height="9" rx="3" fill="#ff2a3c"/>
        <rect x="26" y="14" width="68" height="82" rx="14" fill="rgba(255,255,255,0.04)" stroke="#eef3ff" stroke-width="2.2"/>
        <g clip-path="url(#tankClip)">
          <rect class="fuel-tank-liquid" x="26" y="${y.toFixed(1)}" width="68" height="${h.toFixed(1)}" fill="url(#fuelGrad)" opacity="0.82"/>
          <line x1="26" y1="${y.toFixed(1)}" x2="94" y2="${y.toFixed(1)}" stroke="#9ef2ff" stroke-width="2"/>
        </g>
        <text x="60" y="58" text-anchor="middle" fill="#ffffff" font-size="16" font-weight="800" class="mono">${Math.round(clamped)}%</text>
        <text x="60" y="110" text-anchor="middle" fill="#98a6c3" font-size="10">${label}</text>
      </svg>`;
  }

  function iotSensorBoard() {
    return `
      <svg viewBox="0 0 180 76" width="180" height="76" fill="none" aria-label="ESP32 &amp; Sensors Graphic">
        <rect x="46" y="14" width="88" height="48" rx="8" fill="#0d1320" stroke="#00d4ff" stroke-width="2"/>
        <rect x="64" y="24" width="32" height="24" rx="4" fill="#172033" stroke="#eef3ff" stroke-width="1.4"/>
        <circle cx="114" cy="30" r="6" stroke="#ff2a3c" stroke-width="2"/>
        <circle cx="114" cy="30" r="2.2" fill="#00d4ff"/>
        <path d="M126 20 A16 16 0 0 1 126 42" stroke="#00d4ff" stroke-width="1.8" stroke-linecap="round"/>
        <line x1="20" y1="28" x2="46" y2="28" stroke="#ff2a3c" stroke-width="2"/>
        <circle cx="16" cy="28" r="6" stroke="#ff2a3c" stroke-width="2"/>
        <line x1="20" y1="48" x2="46" y2="48" stroke="#00d4ff" stroke-width="2"/>
        <rect x="10" y="42" width="12" height="12" rx="3" stroke="#00d4ff" stroke-width="2"/>
        <line x1="134" y1="38" x2="162" y2="38" stroke="#16d99a" stroke-width="2"/>
        <polygon points="162,32 174,38 162,44" fill="#16d99a"/>
      </svg>`;
  }

  return {
    geometricMotorcycle,
    vehicleIllustration,
    wheelLoader,
    mileageGauge,
    fuelTank,
    iotSensorBoard
  };
})();
