/**
 * RideIQ Phase 4 Module:
 * Trip Calculator, Fuel Range Estimator, Maintenance & Schedules, Monthly Budgets, Historical Fuel Prices.
 */
window.RideIQPhase4 = (() => {
  let initialized = false;
  let getVehiclesFn = () => [];
  let refreshDashboardFn = async () => { };

  function esc(val) {
    return String(val ?? '').replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[ch]));
  }

  function init(opts) {
    if (opts && opts.getVehicles) getVehiclesFn = opts.getVehicles;
    if (opts && opts.refreshAll) refreshDashboardFn = opts.refreshAll;
    syncVehicleSelects();
    if (initialized) return;
    initialized = true;

    const today = new Date().toISOString().slice(0, 10);
    const now = new Date();
    document.getElementById('maint-date').value = today;
    document.getElementById('budget-month').value = now.getMonth() + 1;
    document.getElementById('budget-year').value = now.getFullYear();

    document.getElementById('trip-form').addEventListener('submit', onTripSubmit);
    document.getElementById('range-form').addEventListener('submit', onRangeSubmit);
    document.getElementById('maint-form').addEventListener('submit', onMaintSubmit);
    document.getElementById('sched-form').addEventListener('submit', onScheduleSubmit);
    document.getElementById('maint-filter-vehicle').addEventListener('change', loadMaintenance);
    document.getElementById('budget-form').addEventListener('submit', onBudgetSubmit);
    document.getElementById('price-apply-btn').addEventListener('click', loadFuelPrices);
  }

  function syncVehicleSelects() {
    const vehicles = getVehiclesFn() || [];
    const vehOpts = vehicles.map(v =>
      `<option value="${v.vehicleId}">${esc(v.vehicleName)} (${esc(v.fuelType)})</option>`
    ).join('');

    ['trip-vehicle', 'range-vehicle', 'maint-vehicle', 'sched-vehicle'].forEach(id => {
      const sel = document.getElementById(id);
      if (!sel) return;
      const prev = sel.value;
      sel.innerHTML = vehicles.length ? vehOpts : '<option value="">Add a vehicle first</option>', '<option value="">First Vehicle</option>';
      if (prev && vehicles.some(v => String(v.vehicleId) === prev)) sel.value = prev;
    });

    const maintFilter = document.getElementById('maint-filter-vehicle');
    if (maintFilter) {
      const prev = maintFilter.value;
      maintFilter.innerHTML = `<option value="">All Vehicles</option>${vehOpts}`;
      if (prev) maintFilter.value = prev;
    }

    const budgetVeh = document.getElementById('budget-vehicle');
    if (budgetVeh) {
      const prev = budgetVeh.value;
      budgetVeh.innerHTML = `<option value="">Overall Fleet Budget</option>${vehOpts}`;
      if (prev) budgetVeh.value = prev;
    }
  }

  async function onViewEnter(viewName) {
    syncVehicleSelects();
    if (viewName === 'trip') await loadTripHistory();
    if (viewName === 'maintenance') await loadMaintenance();
    if (viewName === 'budgets') await loadBudgets();
    if (viewName === 'prices') await loadFuelPrices();
  }

  // --- 1. Trip Calculator ---
  async function onTripSubmit(e) {
    e.preventDefault();
    const vehicleId = document.getElementById('trip-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');

    const payload = {
      vehicleId: Number(vehicleId),
      tripName: document.getElementById('trip-name').value.trim() || null,
      distance: Number(document.getElementById('trip-distance').value),
      roundTrip: document.getElementById('trip-round').checked,
      fuelPrice: Number(document.getElementById('trip-price').value),
      overrideMileage: document.getElementById('trip-mileage').value ? Number(document.getElementById('trip-mileage').value) : null,
      passengerCount: Number(document.getElementById('trip-passengers').value || 1),
      tollCost: Number(document.getElementById('trip-toll').value || 0),
      parkingCost: Number(document.getElementById('trip-parking').value || 0),
      saveEstimate: document.getElementById('trip-save').checked
    };

    try {
      const res = await window.RideIQApi.post('/api/trips/calculate', payload);
      const d = res.data;
      document.getElementById('trip-source-badge').textContent = d.mileageSource;
      document.getElementById('trip-result-box').classList.remove('empty-state');
      document.getElementById('trip-result-box').innerHTML = `
        <div class="vehicle-metrics" style="margin-bottom:14px;">
          <div class="metric-box"><span>Total Distance</span><strong class="mono">${Number(d.totalDistance).toFixed(1)} km</strong></div>
          <div class="metric-box"><span>Fuel Required</span><strong class="mono text-blue">${Number(d.fuelRequired).toFixed(2)} ${esc(d.fuelUnit)}</strong></div>
          <div class="metric-box"><span>Total Trip Cost</span><strong class="mono text-red">₹${Number(d.totalTripCost).toFixed(2)}</strong></div>
          <div class="metric-box"><span>Fuel Cost</span><strong class="mono">₹${Number(d.fuelCost).toFixed(2)}</strong></div>
          <div class="metric-box"><span>Mileage Used</span><strong class="mono">${Number(d.mileageUsed).toFixed(2)} ${esc(d.mileageUnit)}</strong></div>
          <div class="metric-box"><span>Cost / Person (${d.passengerCount})</span><strong class="mono text-success">₹${Number(d.costPerPerson).toFixed(2)}</strong></div>
        </div>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Garage Vehicle</th><th>Fuel Type</th><th>Mileage</th><th>Fuel Needed</th><th>Est. Total</th></tr></thead>
            <tbody>
              ${(d.vehicleComparisons || []).map(c => `
                <tr>
                  <td><strong>${esc(c.vehicleName)}</strong></td>
                  <td>${esc(c.fuelType)}</td>
                  <td class="mono">${Number(c.mileageUsed).toFixed(2)}</td>
                  <td class="mono">${Number(c.fuelRequired).toFixed(2)}</td>
                  <td class="mono"><strong>₹${Number(c.totalTripCost).toFixed(2)}</strong></td>
                </tr>`).join('')}
            </tbody>
          </table>
        </div>`;
      if (payload.saveEstimate) await loadTripHistory();
      window.RideIQAnim.toast('Trip cost calculated.', 'success');
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function loadTripHistory() {
    const res = await window.RideIQApi.get('/api/trips');
    const list = res.data || [];
    const el = document.getElementById('trip-history-list');
    if (!list.length) {
      el.innerHTML = '<div class="text-dim" style="font-size:0.84rem;">No saved trip estimates yet.</div>';
      return;
    }
    el.innerHTML = list.map(t => `
      <div style="display:flex;justify-content:space-between;align-items:center;gap:10px;padding:10px 12px;border-radius:10px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.07);">
        <div>
          <div style="font-weight:600;font-size:0.88rem;">${esc(t.tripName)}</div>
          <div class="text-dim" style="font-size:0.78rem;">${Number(t.totalDistance).toFixed(1)} km · ${Number(t.fuelRequired).toFixed(2)} units · ₹${Number(t.estimatedCost).toFixed(2)} (₹${Number(t.costPerPerson).toFixed(2)}/person)</div>
        </div>
        <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQPhase4.deleteTrip(${t.tripId})">Del</button>
      </div>`).join('');
  }

  async function deleteTrip(tripId) {
    try {
      await window.RideIQApi.del(`/api/trips/${tripId}`);
      await loadTripHistory();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  // --- 2. Fuel Range Estimator ---
  async function onRangeSubmit(e) {
    e.preventDefault();
    const vehicleId = document.getElementById('range-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');

    const payload = {
      vehicleId: Number(vehicleId),
      remainingFuel: Number(document.getElementById('range-fuel').value),
      reserveFuel: document.getElementById('range-reserve').value ? Number(document.getElementById('range-reserve').value) : null,
      overrideMileage: document.getElementById('range-mileage').value ? Number(document.getElementById('range-mileage').value) : null
    };

    try {
      const res = await window.RideIQApi.post('/api/range/estimate', payload);
      const r = res.data;
      const badge = document.getElementById('range-warning-badge');
      badge.textContent = r.lowFuelWarning ? 'LOW FUEL RESERVE' : 'RANGE SAFE';
      badge.className = `badge ${r.lowFuelWarning ? 'badge-red' : 'badge-green'}`;

      const box = document.getElementById('range-result-box');
      box.classList.remove('empty-state');
      box.innerHTML = `
        <div style="display:flex;align-items:center;gap:22px;flex-wrap:wrap;">
          <div id="range-tank-anim"></div>
          <div style="flex:1;min-width:220px;">
            <div class="vehicle-metrics">
              <div class="metric-box"><span>Usable Range</span><strong class="mono text-blue">${Number(r.estimatedUsableRangeKm).toFixed(1)} km</strong></div>
              <div class="metric-box"><span>Total Range</span><strong class="mono">${Number(r.estimatedTotalRangeKm).toFixed(1)} km</strong></div>
              <div class="metric-box"><span>Mileage Basis</span><strong class="mono">${Number(r.mileageUsed).toFixed(1)} ${esc(r.mileageUnit)}</strong></div>
            </div>
            <div class="text-dim" style="font-size:0.78rem;margin-top:12px;">
              Usable above reserve (${Number(r.reserveFuel).toFixed(2)} ${esc(r.fuelUnit)}): <strong class="mono">${Number(r.usableFuelAfterReserve).toFixed(2)} ${esc(r.fuelUnit)}</strong><br>
              ${esc(r.disclaimer)}
            </div>
          </div>
        </div>`;
      window.RideIQAnim.animateFuelTank(document.getElementById('range-tank-anim'), Number(r.fuelPercentage || 0), `${Number(r.remainingFuel).toFixed(1)} ${r.fuelUnit}`);
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  // --- 3. Maintenance Reminders & Schedules ---
  async function loadMaintenance() {
    const vehId = document.getElementById('maint-filter-vehicle').value;
    const url = vehId ? `/api/maintenance?vehicleId=${vehId}` : '/api/maintenance';
    const res = await window.RideIQApi.get(url);
    const data = res.data || {};
    window.RideIQAnim.animateCounter(document.getElementById('maint-kpi-upcoming'), data.upcomingCount || 0, 0);
    window.RideIQAnim.animateCounter(document.getElementById('maint-kpi-overdue'), data.overdueCount || 0, 0);
    window.RideIQAnim.animateCounter(document.getElementById('maint-kpi-cost'), data.totalMaintenanceCost || 0, 2, '₹');

    const recList = document.getElementById('maint-records-list');
    const records = data.records || [];
    if (!records.length) {
      recList.innerHTML = '<div class="empty-state"><p>No maintenance records yet. Add a service log or upcoming reminder.</p></div>';
    } else {
      recList.innerHTML = records.map(m => {
        const badgeCls = m.status === 'COMPLETED' ? 'badge-green' : m.status === 'OVERDUE' ? 'badge-red' : 'badge-amber';
        return `
          <div id="maint-row-${m.maintenanceId}" style="display:flex;justify-content:space-between;align-items:center;gap:12px;padding:12px;border-radius:10px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.07);flex-wrap:wrap;">
            <div>
              <div style="display:flex;align-items:center;gap:8px;">
                <strong>${esc(m.maintenanceType)}</strong>
                <span class="badge ${badgeCls}">${esc(m.status)}</span>
              </div>
              <div class="text-dim" style="font-size:0.78rem;margin-top:3px;">
                ${esc(m.vehicleName)} · Service ${esc(m.serviceDate)} · Next: ${esc(m.nextServiceDate || '—')} ${m.nextServiceOdometer ? '@ ' + m.nextServiceOdometer + ' km' : ''} · ₹${Number(m.maintenanceCost || 0).toFixed(2)}
              </div>
            </div>
            <div style="display:flex;gap:6px;align-items:center;">
              <span id="maint-anim-${m.maintenanceId}"></span>
              ${m.status !== 'COMPLETED' ? `<button class="btn btn-primary btn-sm" type="button" data-ride-anim="true" onclick="window.RideIQPhase4.completeMaintenance(${m.maintenanceId})">Mark Done</button>` : ''}
              <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQPhase4.deleteMaintenance(${m.maintenanceId})">Del</button>
            </div>
          </div>`;
      }).join('');
    }

    const schedList = document.getElementById('maint-schedules-list');
    const scheds = data.schedules || [];
    schedList.innerHTML = scheds.length ? scheds.map(s => `
      <div style="display:flex;justify-content:space-between;align-items:center;padding:8px 12px;border-radius:8px;background:rgba(255,255,255,0.02);border:1px solid rgba(255,255,255,0.06);font-size:0.84rem;">
        <span><strong>${esc(s.maintenanceType)}</strong> — Every ${s.intervalDays || '—'} days / ${s.intervalKm || '—'} km</span>
        <button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQPhase4.deleteSchedule(${s.scheduleId})">Remove</button>
      </div>`).join('') : '<div class="text-dim" style="font-size:0.84rem;">No recurring schedules configured.</div>';
  }

  async function onMaintSubmit(e) {
    e.preventDefault();
    const vehicleId = document.getElementById('maint-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');
    try {
      await window.RideIQApi.post('/api/maintenance', {
        vehicleId: Number(vehicleId),
        maintenanceType: document.getElementById('maint-type').value.trim(),
        serviceDate: document.getElementById('maint-date').value,
        serviceOdometer: document.getElementById('maint-odo').value ? Number(document.getElementById('maint-odo').value) : null,
        nextServiceDate: document.getElementById('maint-next-date').value || null,
        nextServiceOdometer: document.getElementById('maint-next-odo').value ? Number(document.getElementById('maint-next-odo').value) : null,
        maintenanceCost: Number(document.getElementById('maint-cost').value || 0),
        status: document.getElementById('maint-status').value,
        serviceCentre: document.getElementById('maint-centre').value.trim() || null
      });
      e.target.reset();
      document.getElementById('maint-date').value = new Date().toISOString().slice(0, 10);
      window.RideIQAnim.toast('Maintenance record saved.', 'success');
      await loadMaintenance();
      await refreshDashboardFn();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function onScheduleSubmit(e) {
    e.preventDefault();
    const vehicleId = document.getElementById('sched-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');
    try {
      await window.RideIQApi.post('/api/maintenance/schedules', {
        vehicleId: Number(vehicleId),
        maintenanceType: document.getElementById('sched-type').value.trim(),
        intervalDays: document.getElementById('sched-days').value ? Number(document.getElementById('sched-days').value) : null,
        intervalKm: document.getElementById('sched-km').value ? Number(document.getElementById('sched-km').value) : null,
        enabled: true
      });
      window.RideIQAnim.toast('Recurring service schedule saved.', 'success');
      await loadMaintenance();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function completeMaintenance(id) {
    try {
      await window.RideIQApi.post(`/api/maintenance/${id}/complete`, {});
      const animSlot = document.getElementById(`maint-anim-${id}`);
      if (animSlot) window.RideIQAnim.triggerMaintenanceComplete(animSlot, 'Completed');
      window.RideIQAnim.toast('Maintenance marked completed!', 'success');
      setTimeout(async () => {
        await loadMaintenance();
        await refreshDashboardFn();
      }, window.RideIQAnim.shouldReduceMotion() ? 60 : 620);
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function deleteMaintenance(id) {
    try {
      await window.RideIQApi.del(`/api/maintenance/${id}`);
      await loadMaintenance();
      await refreshDashboardFn();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function deleteSchedule(id) {
    try {
      await window.RideIQApi.del(`/api/maintenance/schedules/${id}`);
      await loadMaintenance();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  // --- 4. Monthly Fuel Budget Tracker ---
  async function loadBudgets() {
    const res = await window.RideIQApi.get('/api/budgets');
    const data = res.data || {};
    document.getElementById('budget-total-spent-badge').textContent = `Month Spend: ₹${Number(data.totalMonthSpent || 0).toFixed(2)}`;

    const activeList = document.getElementById('budgets-active-list');
    const active = data.activeBudgets || [];
    if (!active.length) {
      activeList.innerHTML = '<div class="empty-state"><p>No active budgets configured for this month yet. Set an overall or per-vehicle budget on the left.</p></div>';
    } else {
      activeList.innerHTML = active.map(b => {
        const badgeCls = b.alertLevel === 'EXCEEDED' || b.alertLevel === 'REACHED' ? 'badge-red'
          : b.alertLevel === 'WARNING' ? 'badge-amber' : 'badge-green';
        return `
          <div style="padding:14px;border-radius:12px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.07);">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;gap:8px;">
              <div><strong>${esc(b.label)}</strong> <span class="badge ${badgeCls}">${esc(b.alertLevel)}</span></div>
              <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQPhase4.deleteBudget(${b.budgetId})">Del</button>
            </div>
            <div style="display:flex;justify-content:space-between;font-size:0.84rem;margin-bottom:6px;">
              <span>Spent: <strong class="mono">₹${Number(b.amountSpent).toFixed(2)}</strong> / ₹${Number(b.budgetAmount).toFixed(2)}</span>
              <span class="mono">${Number(b.percentageConsumed).toFixed(1)}%</span>
            </div>
            <div class="budget-track"><div id="bud-bar-${b.budgetId}" class="budget-fill"></div></div>
            <div class="text-dim" style="display:flex;justify-content:space-between;font-size:0.78rem;margin-top:8px;">
              <span>Remaining: ₹${Number(b.remainingBudget).toFixed(2)}</span>
              <span>Projected month-end: ₹${Number(b.estimatedMonthEndSpending).toFixed(2)}</span>
            </div>
          </div>`;
      }).join('');
      active.forEach(b => window.RideIQAnim.animateBudgetBar(document.getElementById(`bud-bar-${b.budgetId}`), Number(b.percentageConsumed || 0)));
    }

    const hist = data.history || [];
    document.getElementById('budgets-history-table').innerHTML = hist.length ? `
      <table>
        <thead><tr><th>Period</th><th>Scope</th><th>Budget</th><th>Actual Spent</th></tr></thead>
        <tbody>
          ${hist.map(h => `
            <tr>
              <td class="mono">${esc(h.period)}</td>
              <td>${esc(h.label)}</td>
              <td class="mono">₹${Number(h.budgetAmount).toFixed(2)}</td>
              <td class="mono">₹${Number(h.actualSpent).toFixed(2)}</td>
            </tr>`).join('')}
        </tbody>
      </table>` : '<div class="text-dim" style="font-size:0.84rem;">No budget history recorded yet.</div>';
  }

  async function onBudgetSubmit(e) {
    e.preventDefault();
    const vehVal = document.getElementById('budget-vehicle').value;
    try {
      await window.RideIQApi.post('/api/budgets', {
        vehicleId: vehVal ? Number(vehVal) : null,
        budgetMonth: Number(document.getElementById('budget-month').value),
        budgetYear: Number(document.getElementById('budget-year').value),
        budgetAmount: Number(document.getElementById('budget-amount').value)
      });
      window.RideIQAnim.toast('Monthly budget saved.', 'success');
      await loadBudgets();
      await refreshDashboardFn();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function deleteBudget(budgetId) {
    try {
      await window.RideIQApi.del(`/api/budgets/${budgetId}`);
      await loadBudgets();
      await refreshDashboardFn();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  // --- 5. Historical Fuel Price Comparison ---
  async function loadFuelPrices() {
    const params = new URLSearchParams();
    const ft = document.getElementById('price-fuel-type').value;
    const loc = document.getElementById('price-location').value.trim();
    const from = document.getElementById('price-from').value;
    const to = document.getElementById('price-to').value;
    if (ft && ft !== 'ALL') params.set('fuelType', ft);
    if (loc) params.set('location', loc);
    if (from) params.set('fromDate', from);
    if (to) params.set('toDate', to);

    const res = await window.RideIQApi.get('/api/fuel-prices?' + params.toString());
    const d = res.data || {};
    document.getElementById('price-disclaimer').textContent = d.disclaimer || '';

    const cheap = d.cheapestStation;
    const high = d.mostExpensiveStation;
    document.getElementById('price-cheapest').textContent = cheap ? `${cheap.stationName} (₹${Number(cheap.averagePrice).toFixed(2)})` : '—';
    document.getElementById('price-cheapest-sub').textContent = cheap ? `${cheap.location} · ${cheap.refillCount} refills` : 'No station logs yet';
    document.getElementById('price-highest').textContent = high ? `${high.stationName} (₹${Number(high.averagePrice).toFixed(2)})` : '—';
    document.getElementById('price-highest-sub').textContent = high ? `${high.location} · ${high.refillCount} refills` : '';
    document.getElementById('price-savings').textContent = d.potentialSavingsPer10Units != null ? `₹${Number(d.potentialSavingsPer10Units).toFixed(2)}` : '—';
    document.getElementById('price-avg-sub').textContent = d.averageRecordedPrice != null ? `Overall avg: ₹${Number(d.averageRecordedPrice).toFixed(2)}` : '';

    const stations = d.stations || [];
    document.getElementById('price-table-wrap').innerHTML = stations.length ? `
      <table>
        <thead><tr><th>Station</th><th>Location</th><th>Fuel</th><th>Avg Price</th><th>Min / Max</th><th>Latest</th><th>Refills</th></tr></thead>
        <tbody>
          ${stations.map(s => `
            <tr>
              <td><strong>${esc(s.stationName)}</strong></td>
              <td>${esc(s.location)}</td>
              <td>${esc(s.fuelType)}</td>
              <td class="mono text-blue">₹${Number(s.averagePrice).toFixed(2)}</td>
              <td class="mono">₹${Number(s.minPrice).toFixed(2)} – ₹${Number(s.maxPrice).toFixed(2)}</td>
              <td class="mono">₹${Number(s.latestRecordedPrice).toFixed(2)} (${esc(s.latestRecordedDate)})</td>
              <td class="mono">${s.refillCount}</td>
            </tr>`).join('')}
        </tbody>
      </table>` : '<div class="empty-state"><p>Log fuel refills with a Fuel Station name to compare historical station rates.</p></div>';
  }

  return {
    init,
    syncVehicleSelects,
    onViewEnter,
    deleteTrip,
    completeMaintenance,
    deleteMaintenance,
    deleteSchedule,
    deleteBudget
  };
})();
