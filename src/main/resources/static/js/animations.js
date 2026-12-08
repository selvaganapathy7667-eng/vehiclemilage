/**
 * RideIQ Interactive Animation & SVG Chart Engine
 * Respects both OS prefers-reduced-motion and user preference animationEnabled.
 */
window.RideIQAnim = (() => {
  const mediaReduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)');

  function shouldReduceMotion() {
    if (document.documentElement.dataset.reducedMotion === 'true') {
      return true;
    }
    return Boolean(mediaReduce && mediaReduce.matches);
  }

  function applyPreferences(pref) {
    if (!pref) return;
    document.documentElement.dataset.accent = pref.accentColor === 'RED' ? 'RED' : 'BLUE';
    document.documentElement.dataset.neon = pref.neonEnabled === false ? 'false' : 'true';
    document.documentElement.dataset.reducedMotion = pref.animationEnabled === false ? 'true' : 'false';
  }

  /**
   * Animates the original geometric motorcycle SVG from left to right above a clicked button
   * with rotating wheels and a glowing motion trail.
   */
  function launchMotorcycleAboveButton(buttonEl) {
    if (!buttonEl || shouldReduceMotion()) return;
    const rect = buttonEl.getBoundingClientRect();
    if (rect.width <= 0 || rect.height <= 0) return;

    const overlay = document.createElement('div');
    overlay.className = 'ride-moto-overlay';
    overlay.innerHTML = `<div class="moto-trail"></div>${window.RideIQSvg.geometricMotorcycle(86, 40)}`;

    const startX = rect.left - 34;
    const endX = rect.right + 14;
    const topY = Math.max(8, rect.top - 38);

    overlay.style.left = `${startX}px`;
    overlay.style.top = `${topY}px`;
    document.body.appendChild(overlay);

    const travelX = Math.max(88, endX - startX);
    const anim = overlay.animate(
      [
        { transform: 'translate3d(0px, 4px, 0) scale(0.9)', opacity: 0 },
        { transform: `translate3d(${travelX * 0.25}px, 0px, 0) scale(1)`, opacity: 1, offset: 0.2 },
        { transform: `translate3d(${travelX * 0.85}px, 0px, 0) scale(1)`, opacity: 1, offset: 0.8 },
        { transform: `translate3d(${travelX}px, -2px, 0) scale(0.92)`, opacity: 0 }
      ],
      { duration: 680, easing: 'cubic-bezier(0.22, 1, 0.36, 1)', fill: 'forwards' }
    );
    anim.onfinish = () => overlay.remove();
    setTimeout(() => { if (overlay.parentNode) overlay.remove(); }, 800);
  }

  function bindGlobalButtonRides() {
    document.addEventListener('click', (e) => {
      const btn = e.target.closest('button[data-ride-anim], .btn-primary, .btn-ride');
      if (btn && !btn.disabled) {
        launchMotorcycleAboveButton(btn);
      }
    });
  }

  function animateCounter(el, targetValue, decimals = 0, prefix = '', suffix = '') {
    if (!el) return;
    if (targetValue === null || targetValue === undefined || Number.isNaN(Number(targetValue))) {
      el.textContent = '—';
      return;
    }
    const target = Number(targetValue);
    if (shouldReduceMotion()) {
      el.textContent = `${prefix}${target.toLocaleString(undefined, { minimumFractionDigits: decimals, maximumFractionDigits: decimals })}${suffix}`;
      return;
    }
    const duration = 640;
    const startTime = performance.now();
    function tick(now) {
      const p = Math.min(1, (now - startTime) / duration);
      const eased = 1 - Math.pow(1 - p, 3);
      const val = target * eased;
      el.textContent = `${prefix}${val.toLocaleString(undefined, { minimumFractionDigits: decimals, maximumFractionDigits: decimals })}${suffix}`;
      if (p < 1) {
        requestAnimationFrame(tick);
      }
    }
    requestAnimationFrame(tick);
  }

  function animateFuelTank(containerEl, pct, label) {
    if (!containerEl) return;
    if (shouldReduceMotion()) {
      containerEl.innerHTML = window.RideIQSvg.fuelTank(pct, label);
      return;
    }
    containerEl.innerHTML = window.RideIQSvg.fuelTank(0, label);
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        containerEl.innerHTML = window.RideIQSvg.fuelTank(pct, label);
      });
    });
  }

  function animateMileageGauge(containerEl, value, target, unit) {
    if (!containerEl) return;
    if (shouldReduceMotion()) {
      containerEl.innerHTML = window.RideIQSvg.mileageGauge(value, target, unit);
      return;
    }
    containerEl.innerHTML = window.RideIQSvg.mileageGauge(0, target, unit);
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        containerEl.innerHTML = window.RideIQSvg.mileageGauge(value, target, unit);
      });
    });
  }

  function animateBudgetBar(barEl, pct) {
    if (!barEl) return;
    const clamped = Math.max(0, Math.min(100, Number(pct) || 0));
    barEl.classList.remove('warn', 'over');
    if (pct >= 100) barEl.classList.add('over');
    else if (pct >= 80) barEl.classList.add('warn');

    if (shouldReduceMotion()) {
      barEl.style.width = `${clamped}%`;
      return;
    }
    barEl.style.width = '0%';
    requestAnimationFrame(() => {
      barEl.style.width = `${clamped}%`;
    });
  }

  function triggerMaintenanceComplete(containerEl, text = 'Completed') {
    if (!containerEl) return;
    containerEl.innerHTML = `<span class="badge badge-green maint-complete-burst">✓ ${text}</span>`;
  }

  function renderExpenseBarChart(containerEl, series) {
    if (!containerEl) return;
    if (!series || series.length === 0) {
      containerEl.innerHTML = `<div class="empty-state"><p>No monthly fuel expense data yet. Log a refill to generate real expense bars.</p></div>`;
      return;
    }
    const items = series.slice(-8);
    const maxVal = Math.max(...items.map(i => Number(i.expense) || 0), 1);
    const w = 540;
    const h = 210;
    const padX = 36;
    const padBottom = 34;
    const usableH = h - padBottom - 20;
    const barW = Math.min(42, (w - padX * 2) / items.length - 12);
    const step = (w - padX * 2) / items.length;

    const bars = items.map((item, idx) => {
      const val = Number(item.expense) || 0;
      const barH = Math.max(4, (val / maxVal) * usableH);
      const x = padX + idx * step + (step - barW) / 2;
      const y = h - padBottom - barH;
      const label = String(item.month || '').slice(2);
      return `
        <g>
          <rect x="${x.toFixed(1)}" y="${y.toFixed(1)}" width="${barW.toFixed(1)}" height="${barH.toFixed(1)}"
                rx="6" fill="url(#barGrad)" opacity="0.92">
            <title>${item.month}: ₹${val.toFixed(2)}</title>
          </rect>
          <text x="${(x + barW / 2).toFixed(1)}" y="${(y - 6).toFixed(1)}" text-anchor="middle" fill="#eef3ff" font-size="10" class="mono">₹${Math.round(val)}</text>
          <text x="${(x + barW / 2).toFixed(1)}" y="${h - 12}" text-anchor="middle" fill="#98a6c3" font-size="10">${label}</text>
        </g>`;
    }).join('');

    containerEl.innerHTML = `
      <svg viewBox="0 0 ${w} ${h}" width="100%" height="215" role="img" aria-label="Monthly Fuel Expenses Chart">
        <defs>
          <linearGradient id="barGrad" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stop-color="#00d4ff"/>
            <stop offset="100%" stop-color="#ff2a3c"/>
          </linearGradient>
        </defs>
        <line x1="${padX}" y1="${h - padBottom}" x2="${w - padX}" y2="${h - padBottom}" stroke="rgba(255,255,255,0.14)" stroke-width="1"/>
        ${bars}
      </svg>`;
  }

  function renderMileageTrendChart(containerEl, points) {
    if (!containerEl) return;
    if (!points || points.length === 0) {
      containerEl.innerHTML = `<div class="empty-state"><p>Log at least two full-tank refills to plot your measured mileage trend curve.</p></div>`;
      return;
    }
    const pts = points.slice(-10);
    const values = pts.map(p => Number(p.mileage) || 0);
    const minVal = Math.max(0, Math.min(...values) * 0.85);
    const maxVal = Math.max(...values) * 1.12 || 10;
    const range = Math.max(1, maxVal - minVal);
    const w = 540;
    const h = 210;
    const padX = 40;
    const padY = 24;
    const padBottom = 34;
    const usableW = w - padX * 2;
    const usableH = h - padY - padBottom;

    const coords = pts.map((p, i) => {
      const x = pts.length === 1 ? padX + usableW / 2 : padX + (i / (pts.length - 1)) * usableW;
      const y = padY + usableH - (((Number(p.mileage) || 0) - minVal) / range) * usableH;
      return { x, y, p };
    });

    const polyPoints = coords.map(c => `${c.x.toFixed(1)},${c.y.toFixed(1)}`).join(' ');
    const circles = coords.map(c => `
      <g>
        <circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="5" fill="#080a0f" stroke="#00d4ff" stroke-width="2.6">
          <title>${c.p.date} (${c.p.vehicleName}): ${c.p.mileage} ${c.p.unit}</title>
        </circle>
        <text x="${c.x.toFixed(1)}" y="${(c.y - 10).toFixed(1)}" text-anchor="middle" fill="#eef3ff" font-size="10" class="mono">${Number(c.p.mileage).toFixed(1)}</text>
        <text x="${c.x.toFixed(1)}" y="${h - 12}" text-anchor="middle" fill="#98a6c3" font-size="9.5">${String(c.p.date).slice(5)}</text>
      </g>`).join('');

    containerEl.innerHTML = `
      <svg viewBox="0 0 ${w} ${h}" width="100%" height="215" role="img" aria-label="Measured Mileage Trend Chart">
        <line x1="${padX}" y1="${h - padBottom}" x2="${w - padX}" y2="${h - padBottom}" stroke="rgba(255,255,255,0.14)" stroke-width="1"/>
        ${coords.length > 1 ? `<polyline fill="none" stroke="#ff2a3c" stroke-width="2.6" stroke-linejoin="round" points="${polyPoints}"/>` : ''}
        ${circles}
      </svg>`;
  }

  function toast(message, type = 'info') {
    let rack = document.getElementById('toast-rack');
    if (!rack) {
      rack = document.createElement('div');
      rack.id = 'toast-rack';
      rack.className = 'toast-rack';
      document.body.appendChild(rack);
    }
    const item = document.createElement('div');
    item.className = `toast ${type}`;
    item.textContent = message;
    rack.appendChild(item);
    setTimeout(() => {
      item.style.opacity = '0';
      setTimeout(() => item.remove(), 220);
    }, 3600);
  }

  return {
    shouldReduceMotion,
    applyPreferences,
    launchMotorcycleAboveButton,
    bindGlobalButtonRides,
    animateCounter,
    animateFuelTank,
    animateMileageGauge,
    animateBudgetBar,
    triggerMaintenanceComplete,
    renderExpenseBarChart,
    renderMileageTrendChart,
    toast
  };
})();
