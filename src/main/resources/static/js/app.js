/**
 * RideIQ Core Application Controller (Phase 3)
 * Handles Session Auth, Dashboard, Vehicle Garage, Fuel Records, and Profile/Preferences.
 */
window.RideIQApp = (() => {
  const state = {
    user: null,
    preferences: null,
    dashboard: null,
    vehicles: [],
    fuelPage: 0,
    currentView: 'dashboard'
  };

  const UPCOMING_META = {};

  function esc(val) {
    return String(val ?? '').replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[ch]));
  }

  function showLoader(show, text = 'Syncing RideIQ telemetry...') {
    const el = document.getElementById('global-loader');
    if (!el) return;
    if (show) {
      el.innerHTML = window.RideIQSvg.wheelLoader(text);
      el.classList.remove('hidden');
    } else {
      el.classList.add('hidden');
    }
  }

  async function init() {
    window.RideIQAnim.bindGlobalButtonRides();
    bindShellEvents();
    showLoader(true, 'Verifying session...');

    try {
      await window.RideIQApi.ensureCsrf();
      const sessionRes = await window.RideIQApi.get('/api/auth/session', { allowUnauthorized: true });
      if (!sessionRes.data || !sessionRes.data.authenticated) {
        window.location.replace('/login.html');
        return;
      }
      state.user = sessionRes.data.user;
      renderUserBadge();

      const prefRes = await window.RideIQApi.get('/api/preferences');
      state.preferences = prefRes.data;
      window.RideIQAnim.applyPreferences(state.preferences);
      populateSettingsForms();

      await refreshAllData();
    } catch (err) {
      window.RideIQAnim.toast(err.message || 'Unable to load workspace.', 'error');
    } finally {
      showLoader(false);
    }
  }

  function renderUserBadge() {
    if (!state.user) return;
    document.getElementById('user-name-label').textContent = state.user.fullName;
    document.getElementById('user-email-label').textContent = state.user.email;
  }

  async function refreshAllData() {
    const [dashRes, vehRes] = await Promise.all([
      window.RideIQApi.get('/api/dashboard'),
      window.RideIQApi.get('/api/vehicles')
    ]);
    state.dashboard = dashRes.data;
    state.vehicles = vehRes.data || [];
    renderDashboard();
    renderVehicles();
    populateVehicleSelects();
    if (window.RideIQPhase4) {
      window.RideIQPhase4.init({
        getVehicles: () => state.vehicles,
        refreshAll: refreshAllData
      });
    }
    if (window.RideIQPhase5) {
      window.RideIQPhase5.init({
        getVehicles: () => state.vehicles,
        openFuelModal
      });
    }
    if (window.RideIQIotArrays) {
      window.RideIQIotArrays.init({
        getVehicles: () => state.vehicles
      });
    }
    if (state.currentView === 'fuel') {
      await loadFuelRecords(state.fuelPage);
    }
  }

  function switchView(viewName) {
    const sidebar = document.getElementById('sidebar');
    if (sidebar) sidebar.classList.remove('open');

    document.querySelectorAll('.nav-item').forEach(b => {
      b.classList.toggle('active', b.dataset.view === viewName);
    });
    document.querySelectorAll('.view-section').forEach(sec => sec.classList.remove('active'));

    const titles = {
      dashboard: ['Telemetry Dashboard', 'Live database metrics across your RideIQ garage'],
      vehicles: ['Vehicle Garage', 'Manage motorcycles, scooters, cars & efficiency targets'],
      fuel: ['Fuel Records', 'Full-tank & partial-refill mileage logs'],
      trip: ['Trip Cost Calculator', 'Estimate route fuel, tolls, parking & per-person splits'],
      range: ['Fuel Range Estimator', 'Usable range above reserve from live measured mileage'],
      maintenance: ['Maintenance & Reminders', 'Service records, overdue detection & recurring intervals'],
      budgets: ['Monthly Fuel Budgets', 'Track spend velocity & projected month-end totals'],
      prices: ['Historical Fuel Prices', 'Compare station rates recorded across your fuel history'],
      iot: ['IoT Live Monitoring & Simulation', 'Real-time ESP32 telemetry, Hall rotations, flow rate & simulator'],
      arrays: ['Array Operations Visualization', 'Live user-scoped arrays & interactive sorting/searching demos'],
      analytics: ['Smart Analytics & Emissions', 'Efficiency scores, drop detection, statistical forecast & CO₂ footprint'],
      assistant: ['RideIQ Vehicle Assistant', 'Deterministic Q&A grounded in your live vehicle and fuel logs'],
      receipts: ['Receipt OCR Scanner', 'Tesseract.js optical scanning with duplicate detection'],
      reports: ['Export Reports', 'Download CSV files or print formatted PDF telemetry reports'],
      notifications: ['Notification Centre', 'Mileage drop alerts, budget warnings & maintenance reminders'],
      settings: ['Profile & Settings', 'Account security, theme accents & motion preferences']
    };

    if (UPCOMING_META[viewName]) {
      state.currentView = viewName;
      const meta = UPCOMING_META[viewName];
      document.getElementById('view-title').textContent = meta.title;
      document.getElementById('view-subtitle').textContent = `${meta.phase} Module`;
      document.getElementById('upcoming-phase-badge').textContent = meta.phase;
      document.getElementById('upcoming-title').textContent = meta.title;
      document.getElementById('upcoming-desc').textContent = meta.desc;
      document.getElementById('view-upcoming').classList.add('active');
      return;
    }

    state.currentView = viewName;
    const t = titles[viewName] || ['RideIQ', 'Smart Vehicle & Fuel Analytics'];
    document.getElementById('view-title').textContent = t[0];
    document.getElementById('view-subtitle').textContent = t[1];

    const target = document.getElementById(`view-${viewName}`);
    if (target) target.classList.add('active');

    if (viewName === 'fuel') {
      loadFuelRecords(0);
    } else if (window.RideIQPhase4 && ['trip', 'range', 'maintenance', 'budgets', 'prices'].includes(viewName)) {
      window.RideIQPhase4.onViewEnter(viewName);
    } else if (window.RideIQPhase5 && ['analytics', 'assistant', 'receipts', 'reports', 'notifications'].includes(viewName)) {
      window.RideIQPhase5.onViewEnter(viewName);
    } else if (window.RideIQIotArrays && ['iot', 'arrays'].includes(viewName)) {
      window.RideIQIotArrays.onViewEnter(viewName);
    }
  }

  function renderDashboard() {
    const d = state.dashboard;
    if (!d) return;
    const s = d.stats || {};
    document.getElementById('nav-notif-badge').textContent = s.unreadNotifications ?? 0;

    const hasData = Boolean(d.hasData);
    document.getElementById('dash-empty').classList.toggle('hidden', hasData);
    document.getElementById('dash-content').classList.toggle('hidden', !hasData);
    if (!hasData) {
      document.getElementById('dash-empty-svg').innerHTML = window.RideIQSvg.geometricMotorcycle(140, 64);
      return;
    }

    window.RideIQAnim.animateCounter(document.getElementById('kpi-vehicles'), s.totalVehicles || 0, 0);
    document.getElementById('kpi-refills-sub').textContent = `${s.refillCount || 0} fuel refills logged`;

    if (s.averageMileage !== null && s.averageMileage !== undefined) {
      window.RideIQAnim.animateCounter(document.getElementById('kpi-mileage'), s.averageMileage, 2, '', ` ${s.averageMileageUnit || 'km/L'}`);
    } else {
      document.getElementById('kpi-mileage').textContent = '—';
    }

    window.RideIQAnim.animateCounter(document.getElementById('kpi-expense'), s.totalFuelExpenses || 0, 2, '₹');
    document.getElementById('kpi-distance-sub').textContent = `${Number(s.totalDistanceTravelled || 0).toFixed(1)} km measured`;

    if (s.efficiencyScore !== null && s.efficiencyScore !== undefined) {
      window.RideIQAnim.animateCounter(document.getElementById('kpi-score'), s.efficiencyScore, 0, '', '/100');
    } else {
      document.getElementById('kpi-score').textContent = '—';
    }
    document.getElementById('kpi-co2-sub').textContent = `${Number(s.estimatedCarbonKg || 0).toFixed(1)} kg estimated CO₂`;

    // Vehicle selector for Gauge + Tank
    const gaugeSel = document.getElementById('dash-gauge-vehicle');
    const prevVal = gaugeSel.value;
    gaugeSel.innerHTML = (d.vehicles || []).map(v =>
      `<option value="${v.vehicleId}">${esc(v.vehicleName)}</option>`
    ).join('');
    if (prevVal && (d.vehicles || []).some(v => String(v.vehicleId) === prevVal)) {
      gaugeSel.value = prevVal;
    }
    updateDashboardVehicleVisuals();

    // Budget pulse
    const b = d.activeBudget;
    const spent = Number(s.monthlySpent || 0);
    document.getElementById('dash-budget-spent').textContent = `₹${spent.toFixed(2)}`;
    if (b) {
      const pct = Number(b.utilizationPct || 0);
      document.getElementById('dash-budget-badge').textContent = b.alertLevel || 'ON_TRACK';
      document.getElementById('dash-budget-limit').textContent = `Budget: ₹${Number(b.budgetAmount).toFixed(0)}`;
      document.getElementById('dash-budget-rem').textContent = `Remaining: ₹${Number(b.remainingBudget).toFixed(0)}`;
      window.RideIQAnim.animateBudgetBar(document.getElementById('dash-budget-fill'), pct);
    } else {
      document.getElementById('dash-budget-badge').textContent = 'Not Set';
      document.getElementById('dash-budget-limit').textContent = 'Budget: Not configured';
      document.getElementById('dash-budget-rem').textContent = 'Set in Phase 4 Budgets';
      window.RideIQAnim.animateBudgetBar(document.getElementById('dash-budget-fill'), 0);
    }

    const pred = d.prediction;
    document.getElementById('dash-predicted-spend').textContent = pred && pred.predictedExpense
      ? `₹${Number(pred.predictedExpense).toFixed(2)}`
      : 'Needs more months';

    // Charts
    window.RideIQAnim.renderExpenseBarChart(document.getElementById('dash-expense-chart'), d.monthlyExpenses || []);
    window.RideIQAnim.renderMileageTrendChart(document.getElementById('dash-mileage-chart'), d.mileageTrend || []);

    // Recommendations
    const recEl = document.getElementById('dash-recommendations');
    recEl.innerHTML = (d.recommendations || []).map(tip => `<li>${esc(tip)}</li>`).join('');

    // Recent Activity
    const actEl = document.getElementById('dash-recent-activity');
    const activity = d.recentActivity || [];
    if (activity.length === 0) {
      actEl.innerHTML = '<div class="text-dim" style="font-size:0.86rem;">No recent fuel refills recorded yet.</div>';
    } else {
      actEl.innerHTML = activity.map(a => `
        <div style="display:flex;justify-content:space-between;align-items:center;padding:10px 12px;border-radius:10px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.06);">
          <div>
            <div style="font-weight:600;font-size:0.88rem;">${esc(a.title)}</div>
            <div class="text-dim" style="font-size:0.78rem;">${esc(a.detail)}</div>
          </div>
          <span class="mono text-muted" style="font-size:0.78rem;">${esc(a.date)}</span>
        </div>`).join('');
    }
  }

  function updateDashboardVehicleVisuals() {
    const vehicles = (state.dashboard && state.dashboard.vehicles) || state.vehicles || [];
    const selId = document.getElementById('dash-gauge-vehicle').value;
    const v = vehicles.find(item => String(item.vehicleId) === String(selId)) || vehicles[0];
    if (!v) return;

    const val = v.latestMileage ?? v.averageMileage ?? 0;
    window.RideIQAnim.animateMileageGauge(
      document.getElementById('dash-mileage-gauge'),
      Number(val),
      Number(v.targetMileage || 45),
      v.mileageUnit || 'km/L'
    );

    const cap = Number(v.tankCapacity || 12);
    const reserve = Number(v.reserveFuelLevel || 1.5);
    const fillPct = v.refillCount > 0 ? Math.min(100, Math.max(12, Math.round(((cap - reserve * 0.5) / cap) * 100))) : 0;
    window.RideIQAnim.animateFuelTank(
      document.getElementById('dash-fuel-tank'),
      fillPct,
      v.refillCount > 0 ? 'Estimated Fill' : 'No Refills'
    );
    document.getElementById('dash-tank-cap').textContent = `${cap.toFixed(1)} ${v.fuelUnit || 'L'}`;
    document.getElementById('dash-tank-reserve').textContent = `${reserve.toFixed(1)} ${v.fuelUnit || 'L'}`;
    document.getElementById('dash-range-badge').textContent = v.estimatedRangeKm
      ? `Full Range: ${Number(v.estimatedRangeKm).toFixed(0)} km`
      : 'Range: —';
  }

  function renderVehicles() {
    const grid = document.getElementById('vehicles-grid');
    if (!grid) return;
    if (!state.vehicles || state.vehicles.length === 0) {
      grid.innerHTML = `
        <div class="glass-card empty-state" style="grid-column:1/-1;">
          <h3>No Vehicles Found</h3>
          <p>Add your motorcycle, scooter, car, or utility vehicle to start tracking exact mileage and expenses.</p>
          <button class="btn btn-primary" type="button" data-ride-anim="true" onclick="window.RideIQApp.openVehicleModal()">+ Add Vehicle</button>
        </div>`;
      return;
    }

    grid.innerHTML = state.vehicles.map(v => `
      <article class="glass-card vehicle-card">
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:10px;">
          <div>
            <h3 style="font-size:1.06rem;">${esc(v.vehicleName)}</h3>
            <div class="text-muted" style="font-size:0.82rem;">${esc(v.brand)} ${esc(v.model)} · <span class="mono">${esc(v.registrationNumber)}</span></div>
          </div>
          <span class="badge ${v.fuelType === 'CNG' ? 'badge-green' : v.fuelType === 'DIESEL' ? 'badge-amber' : 'badge-blue'}">${esc(v.fuelType)}</span>
        </div>

        <div class="vehicle-svg-stage">${window.RideIQSvg.vehicleIllustration(v.vehicleType)}</div>

        <div class="vehicle-metrics">
          <div class="metric-box">
            <span>Avg Mileage</span>
            <strong class="mono text-blue">${v.averageMileage != null ? Number(v.averageMileage).toFixed(1) + ' ' + esc(v.mileageUnit) : '—'}</strong>
          </div>
          <div class="metric-box">
            <span>Odometer</span>
            <strong class="mono">${Number(v.latestOdometer || 0).toFixed(0)} km</strong>
          </div>
          <div class="metric-box">
            <span>Total Spend</span>
            <strong class="mono">₹${Number(v.totalFuelExpenses || 0).toFixed(0)}</strong>
          </div>
        </div>

        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
          <span class="text-dim" style="font-size:0.78rem;">${v.refillCount} refills · Target ${Number(v.targetMileage).toFixed(1)} ${esc(v.mileageUnit)}</span>
          <div style="display:flex;gap:6px;">
            <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQApp.openFuelModal(null, ${v.vehicleId})">+ Fuel</button>
            <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQApp.openVehicleModal(${v.vehicleId})">Edit</button>
            <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQApp.deleteVehicle(${v.vehicleId})">Delete</button>
          </div>
        </div>
      </article>
    `).join('');
  }

  async function fetchFilteredVehicles() {
    const search = document.getElementById('veh-search').value.trim();
    const vehicleType = document.getElementById('veh-filter-type').value;
    const fuelType = document.getElementById('veh-filter-fuel').value;
    const params = new URLSearchParams();
    if (search) params.set('search', search);
    if (vehicleType && vehicleType !== 'ALL') params.set('vehicleType', vehicleType);
    if (fuelType && fuelType !== 'ALL') params.set('fuelType', fuelType);
    const res = await window.RideIQApi.get('/api/vehicles?' + params.toString());
    state.vehicles = res.data || [];
    renderVehicles();
  }

  function populateVehicleSelects() {
    const fuelFilter = document.getElementById('fuel-filter-vehicle');
    if (fuelFilter) {
      const current = fuelFilter.value;
      fuelFilter.innerHTML = `<option value="">All Vehicles</option>` + state.vehicles.map(v =>
        `<option value="${v.vehicleId}">${esc(v.vehicleName)} (${esc(v.registrationNumber)})</option>`
      ).join('');
      if (current) fuelFilter.value = current;
    }
  }

  async function loadFuelRecords(page = 0) {
    state.fuelPage = page;
    const params = new URLSearchParams({ page: String(page), size: '12' });
    const vehId = document.getElementById('fuel-filter-vehicle').value;
    const fromDate = document.getElementById('fuel-from-date').value;
    const toDate = document.getElementById('fuel-to-date').value;
    const search = document.getElementById('fuel-search').value.trim();
    const sortBy = document.getElementById('fuel-sort-by').value;
    if (vehId) params.set('vehicleId', vehId);
    if (fromDate) params.set('fromDate', fromDate);
    if (toDate) params.set('toDate', toDate);
    if (search) params.set('search', search);
    if (sortBy) params.set('sortBy', sortBy);

    const res = await window.RideIQApi.get('/api/fuel?' + params.toString());
    const paged = res.data;
    const tbody = document.getElementById('fuel-table-body');
    const items = (paged && paged.items) || [];

    if (items.length === 0) {
      tbody.innerHTML = `<tr><td colspan="10" style="text-align:center;padding:28px;" class="text-muted">No fuel records match your current filters.</td></tr>`;
    } else {
      tbody.innerHTML = items.map(r => {
        const badgeClass = r.intervalStatus === 'MEASURED' ? 'badge-green'
          : r.intervalStatus === 'PARTIAL_ACCUMULATING' ? 'badge-amber' : 'badge-blue';
        return `
          <tr>
            <td class="mono">${esc(r.refillDate)}</td>
            <td><strong>${esc(r.vehicleName)}</strong></td>
            <td class="mono">${Number(r.odometerReading).toFixed(1)} km</td>
            <td class="mono">${Number(r.fuelQuantity).toFixed(2)} ${esc(r.fuelUnit)}</td>
            <td class="mono">₹${Number(r.pricePerUnit).toFixed(2)}</td>
            <td class="mono"><strong>₹${Number(r.totalCost).toFixed(2)}</strong></td>
            <td>${r.fullTank ? '<span class="badge badge-blue">Full</span>' : '<span class="badge">Partial</span>'}</td>
            <td class="mono text-blue">${r.calculatedMileage != null ? Number(r.calculatedMileage).toFixed(2) + ' ' + esc(r.mileageUnit) : '—'}</td>
            <td><span class="badge ${badgeClass}">${esc(r.intervalStatus || 'LOGGED')}</span></td>
            <td>
              <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQApp.openFuelModal(${r.recordId})">Edit</button>
              <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQApp.deleteFuelRecord(${r.recordId})">Del</button>
            </td>
          </tr>`;
      }).join('');
    }

    const pag = document.getElementById('fuel-pagination');
    const totalPages = Math.max(1, paged.totalPages || 1);
    pag.innerHTML = `
      <span class="text-dim" style="font-size:0.82rem;">Showing ${items.length} of ${paged.totalItems || 0} records (Page ${page + 1} / ${totalPages})</span>
      <div style="display:flex;gap:8px;">
        <button class="btn btn-ghost btn-sm" type="button" ${page <= 0 ? 'disabled' : ''} onclick="window.RideIQApp.loadFuelRecords(${page - 1})">Prev</button>
        <button class="btn btn-ghost btn-sm" type="button" ${page + 1 >= totalPages ? 'disabled' : ''} onclick="window.RideIQApp.loadFuelRecords(${page + 1})">Next</button>
      </div>`;
  }

  function openModal(html) {
    document.getElementById('modal-card').innerHTML = html;
    document.getElementById('modal-backdrop').classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modal-backdrop').classList.add('hidden');
    document.getElementById('modal-card').innerHTML = '';
  }

  function openVehicleModal(vehicleId = null) {
    const v = vehicleId ? state.vehicles.find(item => item.vehicleId === vehicleId) : null;
    openModal(`
      <div class="card-head">
        <h3>${v ? 'Edit Vehicle' : 'Add Vehicle to Garage'}</h3>
        <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQApp.closeModal()">✕</button>
      </div>
      <form id="vehicle-modal-form" class="form-grid">
        <div class="form-group">
          <label>Vehicle Name</label>
          <input name="vehicleName" required maxlength="100" value="${esc(v?.vehicleName || '')}" placeholder="e.g. Interceptor Daily">
        </div>
        <div class="form-group">
          <label>Registration Number</label>
          <input name="registrationNumber" required maxlength="40" value="${esc(v?.registrationNumber || '')}" placeholder="KA01AB1234">
        </div>
        <div class="form-group">
          <label>Brand</label>
          <input name="brand" required maxlength="80" value="${esc(v?.brand || '')}" placeholder="NovaMoto">
        </div>
        <div class="form-group">
          <label>Model</label>
          <input name="model" required maxlength="80" value="${esc(v?.model || '')}" placeholder="Apex 200">
        </div>
        <div class="form-group">
          <label>Vehicle Type</label>
          <select name="vehicleType">
            ${['MOTORCYCLE', 'SCOOTER', 'CAR', 'OTHER'].map(t => `<option value="${t}" ${v?.vehicleType === t ? 'selected' : ''}>${t}</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label>Fuel Type</label>
          <select name="fuelType">
            ${['PETROL', 'DIESEL', 'CNG'].map(f => `<option value="${f}" ${v?.fuelType === f ? 'selected' : ''}>${f}</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label>Initial Odometer (km)</label>
          <input name="initialOdometer" type="number" step="0.1" min="0" required value="${v?.initialOdometer ?? 0}">
        </div>
        <div class="form-group">
          <label>Tank Capacity (L or kg)</label>
          <input name="tankCapacity" type="number" step="0.1" min="1" required value="${v?.tankCapacity ?? 12}">
        </div>
        <div class="form-group">
          <label>Target Mileage (km/L or km/kg)</label>
          <input name="targetMileage" type="number" step="0.1" min="1" required value="${v?.targetMileage ?? 40}">
        </div>
        <div class="form-group">
          <label>Reserve Fuel Level</label>
          <input name="reserveFuelLevel" type="number" step="0.1" min="0" value="${v?.reserveFuelLevel ?? 1.5}">
        </div>
        <div class="form-group full" style="display:flex;justify-content:flex-end;gap:10px;margin-top:8px;">
          <button class="btn btn-ghost" type="button" onclick="window.RideIQApp.closeModal()">Cancel</button>
          <button class="btn btn-primary" type="submit" data-ride-anim="true">${v ? 'Save Changes' : 'Create Vehicle'}</button>
        </div>
      </form>
    `);

    document.getElementById('vehicle-modal-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const payload = {
        vehicleName: fd.get('vehicleName'),
        registrationNumber: fd.get('registrationNumber'),
        brand: fd.get('brand'),
        model: fd.get('model'),
        vehicleType: fd.get('vehicleType'),
        fuelType: fd.get('fuelType'),
        initialOdometer: Number(fd.get('initialOdometer')),
        tankCapacity: Number(fd.get('tankCapacity')),
        targetMileage: Number(fd.get('targetMileage')),
        reserveFuelLevel: Number(fd.get('reserveFuelLevel'))
      };
      try {
        if (v) {
          await window.RideIQApi.put(`/api/vehicles/${v.vehicleId}`, payload);
          window.RideIQAnim.toast('Vehicle updated.', 'success');
        } else {
          await window.RideIQApi.post('/api/vehicles', payload);
          window.RideIQAnim.toast('Vehicle added to garage.', 'success');
        }
        closeModal();
        await refreshAllData();
      } catch (err) {
        window.RideIQAnim.toast(err.message, 'error');
      }
    });
  }

  async function deleteVehicle(vehicleId) {
    if (!window.confirm('Delete this vehicle and all of its fuel/maintenance history?')) return;
    try {
      await window.RideIQApi.del(`/api/vehicles/${vehicleId}`);
      window.RideIQAnim.toast('Vehicle removed.', 'info');
      await refreshAllData();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function openFuelModal(recordId = null, preselectedVehicleId = null) {
    if (!state.vehicles || state.vehicles.length === 0) {
      window.RideIQAnim.toast('Add a vehicle first before logging fuel.', 'error');
      openVehicleModal();
      return;
    }

    let existing = null;
    if (recordId) {
      const res = await window.RideIQApi.get(`/api/fuel/${recordId}`);
      existing = res.data;
    }
    const today = new Date().toISOString().slice(0, 10);
    const defaultVehId = existing?.vehicleId || preselectedVehicleId || state.vehicles[0].vehicleId;

    openModal(`
      <div class="card-head">
        <h3>${existing ? 'Edit Fuel Refill' : 'Log Fuel Refill'}</h3>
        <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQApp.closeModal()">✕</button>
      </div>
      <form id="fuel-modal-form" class="form-grid">
        <div class="form-group">
          <label>Vehicle</label>
          <select name="vehicleId" required>
            ${state.vehicles.map(v => `<option value="${v.vehicleId}" ${String(v.vehicleId) === String(defaultVehId) ? 'selected' : ''}>${esc(v.vehicleName)} (${esc(v.fuelUnit)})</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label>Refill Date</label>
          <input name="refillDate" type="date" required value="${esc(existing?.refillDate || today)}">
        </div>
        <div class="form-group">
          <label>Odometer Reading (km)</label>
          <input name="odometerReading" type="number" step="0.1" min="0" required value="${existing?.odometerReading ?? ''}" placeholder="e.g. 1420.5">
        </div>
        <div class="form-group">
          <label>Fuel Quantity (L / kg)</label>
          <input id="fm-qty" name="fuelQuantity" type="number" step="0.001" min="0.01" required value="${existing?.fuelQuantity ?? ''}" placeholder="e.g. 8.50">
        </div>
        <div class="form-group">
          <label>Price per Unit (₹)</label>
          <input id="fm-price" name="pricePerUnit" type="number" step="0.01" min="0.01" required value="${existing?.pricePerUnit ?? ''}" placeholder="e.g. 102.50">
        </div>
        <div class="form-group">
          <label>Total Cost (₹)</label>
          <input id="fm-total" name="totalCost" type="number" step="0.01" min="0" value="${existing?.totalCost ?? ''}" placeholder="Auto-computed if blank">
        </div>
        <div class="form-group full">
          <label class="checkbox-row">
            <input name="fullTank" type="checkbox" ${existing ? (existing.fullTank ? 'checked' : '') : 'checked'}>
            <span>Full-tank refill (uncheck for partial top-up; partial fuel accumulates until the next full tank)</span>
          </label>
        </div>
        <div class="form-group">
          <label>Fuel Station (Optional)</label>
          <input name="fuelStation" maxlength="120" value="${esc(existing?.fuelStation || '')}" placeholder="e.g. Horizon Fuel Hub">
        </div>
        <div class="form-group">
          <label>Station Location (Optional)</label>
          <input name="stationLocation" maxlength="120" value="${esc(existing?.stationLocation || '')}" placeholder="e.g. Indiranagar">
        </div>
        <div class="form-group full">
          <label>Notes (Optional)</label>
          <input name="notes" maxlength="500" value="${esc(existing?.notes || '')}">
        </div>
        <div class="form-group full" style="display:flex;justify-content:flex-end;gap:10px;margin-top:8px;">
          <button class="btn btn-ghost" type="button" onclick="window.RideIQApp.closeModal()">Cancel</button>
          <button class="btn btn-primary" type="submit" data-ride-anim="true">${existing ? 'Update Refill' : 'Save Refill'}</button>
        </div>
      </form>
    `);

    const qtyInput = document.getElementById('fm-qty');
    const priceInput = document.getElementById('fm-price');
    const totalInput = document.getElementById('fm-total');
    const autoTotal = () => {
      const q = parseFloat(qtyInput.value);
      const p = parseFloat(priceInput.value);
      if (q > 0 && p > 0) totalInput.value = (q * p).toFixed(2);
    };
    qtyInput.addEventListener('input', autoTotal);
    priceInput.addEventListener('input', autoTotal);

    document.getElementById('fuel-modal-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const payload = {
        vehicleId: Number(fd.get('vehicleId')),
        refillDate: fd.get('refillDate'),
        odometerReading: Number(fd.get('odometerReading')),
        fuelQuantity: Number(fd.get('fuelQuantity')),
        pricePerUnit: Number(fd.get('pricePerUnit')),
        totalCost: fd.get('totalCost') ? Number(fd.get('totalCost')) : null,
        fullTank: fd.get('fullTank') === 'on',
        fuelStation: fd.get('fuelStation'),
        stationLocation: fd.get('stationLocation'),
        notes: fd.get('notes')
      };
      try {
        if (existing) {
          await window.RideIQApi.put(`/api/fuel/${existing.recordId}`, payload);
          window.RideIQAnim.toast('Fuel record updated.', 'success');
        } else {
          await window.RideIQApi.post('/api/fuel', payload);
          window.RideIQAnim.toast('Fuel record saved & mileage updated.', 'success');
        }
        closeModal();
        await refreshAllData();
      } catch (err) {
        window.RideIQAnim.toast(err.message, 'error');
      }
    });
  }

  async function deleteFuelRecord(recordId) {
    if (!window.confirm('Delete this fuel refill record?')) return;
    try {
      await window.RideIQApi.del(`/api/fuel/${recordId}`);
      window.RideIQAnim.toast('Fuel record deleted.', 'info');
      await refreshAllData();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  function populateSettingsForms() {
    if (state.user) {
      document.getElementById('prof-name').value = state.user.fullName || '';
      document.getElementById('prof-email').value = state.user.email || '';
      document.getElementById('prof-phone').value = state.user.phone || '';
      document.getElementById('prof-city').value = state.user.city || '';
    }
    if (state.preferences) {
      document.getElementById('pref-accent').value = state.preferences.accentColor || 'BLUE';
      document.getElementById('pref-datefmt').value = state.preferences.dateFormat || 'dd-MM-yyyy';
      document.getElementById('pref-anim').checked = state.preferences.animationEnabled !== false;
      document.getElementById('pref-neon').checked = state.preferences.neonEnabled !== false;
      document.getElementById('pref-drop-mod').value = state.preferences.mileageDropModeratePct ?? 10;
      document.getElementById('pref-drop-sig').value = state.preferences.mileageDropSignificantPct ?? 20;
    }
  }

  function bindShellEvents() {
    document.querySelectorAll('.nav-item[data-view]').forEach(btn => {
      btn.addEventListener('click', () => switchView(btn.dataset.view));
    });
    document.getElementById('open-sidebar-btn').addEventListener('click', () => {
      document.getElementById('sidebar').classList.add('open');
    });
    document.getElementById('close-sidebar-btn').addEventListener('click', () => {
      document.getElementById('sidebar').classList.remove('open');
    });
    document.getElementById('quick-vehicle-btn').addEventListener('click', () => openVehicleModal());
    document.getElementById('quick-fuel-btn').addEventListener('click', () => openFuelModal());
    document.getElementById('refresh-btn').addEventListener('click', () => refreshAllData());
    document.getElementById('dash-gauge-vehicle').addEventListener('change', updateDashboardVehicleVisuals);

    document.getElementById('veh-search').addEventListener('input', fetchFilteredVehicles);
    document.getElementById('veh-filter-type').addEventListener('change', fetchFilteredVehicles);
    document.getElementById('veh-filter-fuel').addEventListener('change', fetchFilteredVehicles);

    ['fuel-filter-vehicle', 'fuel-from-date', 'fuel-to-date', 'fuel-sort-by'].forEach(id => {
      document.getElementById(id).addEventListener('change', () => loadFuelRecords(0));
    });
    document.getElementById('fuel-search').addEventListener('input', () => loadFuelRecords(0));

    document.getElementById('modal-backdrop').addEventListener('click', (e) => {
      if (e.target.id === 'modal-backdrop') closeModal();
    });

    document.getElementById('logout-btn').addEventListener('click', async () => {
      await window.RideIQApi.post('/api/auth/logout', {}).catch(() => {});
      window.location.href = '/login.html';
    });

    document.getElementById('profile-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await window.RideIQApi.put('/api/profile', {
          fullName: document.getElementById('prof-name').value.trim(),
          phone: document.getElementById('prof-phone').value.trim(),
          city: document.getElementById('prof-city').value.trim()
        });
        state.user = res.data;
        renderUserBadge();
        window.RideIQAnim.toast('Profile saved.', 'success');
      } catch (err) {
        window.RideIQAnim.toast(err.message, 'error');
      }
    });

    document.getElementById('pref-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        const res = await window.RideIQApi.put('/api/preferences', {
          accentColor: document.getElementById('pref-accent').value,
          dateFormat: document.getElementById('pref-datefmt').value,
          animationEnabled: document.getElementById('pref-anim').checked,
          neonEnabled: document.getElementById('pref-neon').checked,
          notificationEnabled: true,
          browserNotificationsEnabled: false,
          mileageDropModeratePct: Number(document.getElementById('pref-drop-mod').value),
          mileageDropSignificantPct: Number(document.getElementById('pref-drop-sig').value),
          reserveFuelDefault: state.preferences?.reserveFuelDefault ?? 1.5
        });
        state.preferences = res.data;
        window.RideIQAnim.applyPreferences(state.preferences);
        window.RideIQAnim.toast('Preferences applied.', 'success');
      } catch (err) {
        window.RideIQAnim.toast(err.message, 'error');
      }
    });

    document.getElementById('password-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.RideIQApi.put('/api/profile/password', {
          currentPassword: document.getElementById('pw-current').value,
          newPassword: document.getElementById('pw-new').value
        });
        e.target.reset();
        window.RideIQAnim.toast('Password updated successfully.', 'success');
      } catch (err) {
        window.RideIQAnim.toast(err.message, 'error');
      }
    });

    document.getElementById('demo-maint-btn').addEventListener('click', () => {
      window.RideIQAnim.triggerMaintenanceComplete(document.getElementById('demo-maint-slot'), 'Service Logged');
    });
    document.getElementById('demo-scan-btn').addEventListener('click', () => {
      document.getElementById('demo-scan-stage').classList.toggle('scanning');
    });
  }

  document.addEventListener('DOMContentLoaded', init);

  return {
    switchView,
    openVehicleModal,
    deleteVehicle,
    openFuelModal,
    deleteFuelRecord,
    loadFuelRecords,
    closeModal
  };
})();
