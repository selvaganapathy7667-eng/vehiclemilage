/**
 * RideIQ Phase 5 Module:
 * Smart Analytics, Efficiency Score, Mileage Drops, Expense Prediction, CO2 Emissions,
 * Rule-Based Vehicle Assistant, Tesseract.js Receipt Scanner, Notifications, and Reports.
 */
window.RideIQPhase5 = (() => {
  let initialized = false;
  let getVehiclesFn = () => [];
  let openFuelModalWithDataFn = null;

  function esc(val) {
    return String(val ?? '').replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[ch]));
  }

  function init(opts) {
    if (opts && opts.getVehicles) getVehiclesFn = opts.getVehicles;
    if (opts && opts.openFuelModal) openFuelModalWithDataFn = opts.openFuelModal;
    syncVehicleSelects();
    if (initialized) return;
    initialized = true;

    document.getElementById('ana-refresh-btn').addEventListener('click', loadAnalytics);
    document.getElementById('ana-vehicle').addEventListener('change', loadAnalytics);

    document.getElementById('asst-form').addEventListener('submit', onAssistantSubmit);
    document.getElementById('asst-clear-btn').addEventListener('click', clearAssistantHistory);

    document.getElementById('rcpt-form').addEventListener('submit', onReceiptSubmit);
    document.getElementById('rcpt-file').addEventListener('change', onReceiptFilePicked);

    document.getElementById('rep-preview-btn').addEventListener('click', loadReportPreview);
    document.getElementById('rep-csv-btn').addEventListener('click', downloadCsvReport);
    document.getElementById('rep-print-btn').addEventListener('click', () => window.print());

    document.getElementById('notif-read-all-btn').addEventListener('click', markAllNotificationsRead);
  }

  function syncVehicleSelects() {
    const vehicles = getVehiclesFn() || [];
    const opts = vehicles.map(v => `<option value="${v.vehicleId}">${esc(v.vehicleName)}</option>`).join('');
    ['ana-vehicle', 'rep-vehicle'].forEach(id => {
      const sel = document.getElementById(id);
      if (!sel) return;
      const prev = sel.value;
      sel.innerHTML = `<option value="">All Fleet Vehicles</option>${opts}`;
      if (prev) sel.value = prev;
    });
    const rcptVeh = document.getElementById('rcpt-vehicle');
    if (rcptVeh) {
      const prev = rcptVeh.value;
      rcptVeh.innerHTML = `<option value="">Select Vehicle (Optional)</option>${opts}`;
      if (prev) rcptVeh.value = prev;
    }
  }

  async function onViewEnter(viewName) {
    syncVehicleSelects();
    if (viewName === 'analytics') await loadAnalytics();
    if (viewName === 'assistant') await loadAssistantHistory();
    if (viewName === 'receipts') await loadRecentReceipts();
    if (viewName === 'reports') await loadReportPreview();
    if (viewName === 'notifications') await loadNotifications();
  }

  // --- 1. Smart Analytics (Efficiency, Drops, Prediction, Emissions) ---
  async function loadAnalytics() {
    const vehId = document.getElementById('ana-vehicle').value;
    const qs = vehId ? `?vehicleId=${vehId}` : '';

    const [effRes, predRes, emRes, dropRes] = await Promise.all([
      window.RideIQApi.get('/api/analytics/efficiency' + qs),
      window.RideIQApi.get('/api/analytics/prediction' + qs),
      window.RideIQApi.get('/api/analytics/emissions' + qs),
      window.RideIQApi.get('/api/analytics/mileage-drops' + qs)
    ]);

    const eff = effRes.data || {};
    const pred = predRes.data || {};
    const em = emRes.data || {};
    const drops = dropRes.data || {};

    if (eff.fleetAverageScore != null) {
      window.RideIQAnim.animateCounter(document.getElementById('ana-fleet-score'), eff.fleetAverageScore, 0, '', '/100');
    } else {
      document.getElementById('ana-fleet-score').textContent = '—';
    }

    if (pred.predictedExpense != null) {
      window.RideIQAnim.animateCounter(document.getElementById('ana-pred-spend'), pred.predictedExpense, 2, '₹');
      document.getElementById('ana-pred-meta').textContent = `${pred.method || 'Statistical'} · ${pred.trendDirection || ''}`;
    } else {
      document.getElementById('ana-pred-spend').textContent = '—';
      document.getElementById('ana-pred-meta').textContent = 'Needs 2+ months of logs';
    }
    document.getElementById('ana-pred-conf').textContent = pred.confidence || 'INSUFFICIENT_DATA';

    window.RideIQAnim.animateCounter(document.getElementById('ana-co2-total'), em.totalEstimatedCo2Kg || 0, 1, '', ' kg');
    document.getElementById('ana-co2-month').textContent = `This month: ${Number(em.monthlyEstimatedCo2Kg || 0).toFixed(1)} kg`;
    window.RideIQAnim.animateCounter(document.getElementById('ana-co2-save'), em.potential10PctAnnualSavingKg || 0, 1, '', ' kg');

    // Efficiency & Drop cards
    const scores = eff.vehicles || [];
    const dropMap = new Map();
    (drops.vehicles || []).forEach(v => {
      if (v.summary && v.summary.vehicleId != null) {
        dropMap.set(v.summary.vehicleId, v.dropAssessment);
      }
    });

    const scoresList = document.getElementById('ana-scores-list');
    if (!scores.length) {
      scoresList.innerHTML = '<div class="empty-state"><p>Add a vehicle and fuel intervals to evaluate efficiency scores and mileage drops.</p></div>';
    } else {
      scoresList.innerHTML = scores.map(s => {
        const drop = dropMap.get(s.vehicleId);
        const dropCls = drop && (drop.severity === 'SIGNIFICANT_DROP' || drop.severity === 'MODERATE_DROP') ? 'badge-red' : 'badge-green';
        return `
          <div style="padding:12px;border-radius:10px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.07);">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
              <strong>${esc(s.vehicleName)}</strong>
              <span class="badge badge-blue">${s.sufficientData ? `${s.overallScore}/100 (${esc(s.classification)})` : 'Needs Intervals'}</span>
            </div>
            <div class="text-dim" style="font-size:0.8rem;margin-top:6px;">
              ${drop ? `<span class="badge ${dropCls}" style="margin-right:6px;">${esc(drop.severity)}</span> ${esc(drop.summary)}` : 'No mileage drop diagnostics yet.'}
            </div>
          </div>`;
      }).join('');
    }

    // Prediction Details
    const predEl = document.getElementById('ana-prediction-detail');
    predEl.innerHTML = `
      <p class="text-muted" style="font-size:0.86rem;margin-top:0;">${esc(pred.explanation || 'Log fuel refills across multiple months to generate weighted statistical forecasts.')}</p>
      <div class="vehicle-metrics">
        <div class="metric-box"><span>Predicted Next Month</span><strong class="mono text-blue">${pred.predictedExpense != null ? '₹' + Number(pred.predictedExpense).toFixed(2) : '—'}</strong></div>
        <div class="metric-box"><span>Range (Low – High)</span><strong class="mono">${pred.rangeLow != null ? '₹' + Number(pred.rangeLow).toFixed(0) + '–₹' + Number(pred.rangeHigh).toFixed(0) : '—'}</strong></div>
        <div class="metric-box"><span>vs Active Budget</span><strong class="mono">${pred.budgetDelta != null ? (Number(pred.budgetDelta) > 0 ? '+' : '') + '₹' + Number(pred.budgetDelta).toFixed(0) : 'No Budget'}</strong></div>
      </div>`;

    // Emissions Table
    const vc = em.vehicleComparison || [];
    document.getElementById('ana-emissions-body').innerHTML = vc.length ? `
      <p class="text-dim" style="font-size:0.8rem;margin-top:0;">${esc(em.disclaimer || '')}</p>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Vehicle</th><th>Fuel</th><th>Consumed</th><th>Factor</th><th>Estimated CO₂</th><th>10% Cut Potential</th></tr></thead>
          <tbody>
            ${vc.map(row => `
              <tr>
                <td><strong>${esc(row.vehicleName)}</strong></td>
                <td>${esc(row.fuelType)}</td>
                <td class="mono">${Number(row.fuelConsumed).toFixed(2)} ${esc(row.fuelUnit)}</td>
                <td class="mono">${Number(row.emissionFactor).toFixed(2)} ${esc(row.factorUnit)}</td>
                <td class="mono text-red"><strong>${Number(row.estimatedCo2Kg).toFixed(2)} kg</strong></td>
                <td class="mono text-success">-${Number(row.potential10PctReductionKg).toFixed(2)} kg</td>
              </tr>`).join('')}
          </tbody>
        </table>
      </div>` : '<div class="empty-state"><p>No fuel consumption logged yet for CO₂ estimation.</p></div>';
  }

  // --- 2. Rule-Based Vehicle Assistant ---
  async function loadAssistantHistory() {
    const res = await window.RideIQApi.get('/api/assistant/history');
    const items = (res.data || []).slice().reverse();
    const box = document.getElementById('asst-messages');
    if (!items.length) {
      box.innerHTML = '<div class="empty-state"><p>Ask me anything about your vehicles, mileage, budgets, maintenance, or CO₂ emissions.</p></div>';
      return;
    }
    box.innerHTML = items.map(m => `
      <div style="display:flex;flex-direction:column;gap:6px;">
        <div style="align-self:flex-end;max-width:85%;padding:10px 14px;border-radius:12px;background:rgba(0,212,255,0.16);border:1px solid rgba(0,212,255,0.32);font-size:0.88rem;">
          ${esc(m.userMessage)}
        </div>
        <div style="align-self:flex-start;max-width:90%;padding:12px 14px;border-radius:12px;background:rgba(255,255,255,0.04);border:1px solid rgba(255,255,255,0.08);font-size:0.88rem;white-space:pre-line;">
          <div style="margin-bottom:4px;"><span class="badge badge-red">${esc(m.detectedIntent)}</span></div>
          ${esc(m.assistantResponse)}
        </div>
      </div>`).join('');
    box.scrollTop = box.scrollHeight;
  }

  async function onAssistantSubmit(e) {
    e.preventDefault();
    const input = document.getElementById('asst-input');
    const msg = input.value.trim();
    if (!msg) return;
    input.value = '';
    try {
      await window.RideIQApi.post('/api/assistant/ask', { message: msg });
      await loadAssistantHistory();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  function askPreset(text) {
    document.getElementById('asst-input').value = text;
    document.getElementById('asst-form').dispatchEvent(new Event('submit', { cancelable: true, bubbles: true }));
  }

  async function clearAssistantHistory() {
    await window.RideIQApi.del('/api/assistant/history');
    await loadAssistantHistory();
    window.RideIQAnim.toast('Assistant conversation cleared.', 'info');
  }

  // --- 3. Receipt OCR Scanner (Tesseract.js) ---
  function onReceiptFilePicked(e) {
    const file = e.target.files && e.target.files[0];
    const preview = document.getElementById('rcpt-preview-wrap');
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      preview.innerHTML = `
        <img src="${reader.result}" alt="Receipt preview" style="max-height:160px;max-width:100%;border-radius:8px;border:1px solid rgba(255,255,255,0.14);">
        <div id="rcpt-ocr-status" class="text-muted" style="font-size:0.78rem;margin-top:6px;">Ready to scan ${esc(file.name)}</div>`;
    };
    reader.readAsDataURL(file);
  }

  async function onReceiptSubmit(e) {
    e.preventDefault();
    const fileInput = document.getElementById('rcpt-file');
    const file = fileInput.files && fileInput.files[0];
    if (!file) return window.RideIQAnim.toast('Choose a JPG or PNG receipt image first.', 'error');

    const stage = document.getElementById('rcpt-scan-stage');
    const statusEl = document.getElementById('rcpt-ocr-status');
    const textEl = document.getElementById('rcpt-text');
    const btn = document.getElementById('rcpt-scan-btn');

    stage.classList.add('scanning');
    btn.disabled = true;

    let extractedText = textEl.value.trim();
    if (!extractedText && window.Tesseract && typeof window.Tesseract.recognize === 'function') {
      try {
        if (statusEl) statusEl.textContent = 'Running Tesseract.js optical recognition...';
        const res = await window.Tesseract.recognize(file, 'eng');
        extractedText = (res && res.data && res.data.text ? res.data.text : '').trim();
        textEl.value = extractedText;
      } catch (ocrErr) {
        if (statusEl) statusEl.textContent = 'Offline OCR fallback: uploading image to server parser...';
      }
    }

    try {
      const fd = new FormData();
      fd.append('file', file);
      const vehId = document.getElementById('rcpt-vehicle').value;
      if (vehId) fd.append('vehicleId', vehId);
      if (extractedText) fd.append('extractedText', extractedText);

      const uploadRes = await window.RideIQApi.post('/api/receipts/scan', fd);
      const data = uploadRes.data || {};
      const r = data.receipt || {};

      document.getElementById('rcpt-result-box').classList.remove('empty-state');
      document.getElementById('rcpt-result-box').innerHTML = `
        ${data.duplicateReceiptWarning ? `<div class="alert-banner alert-error">${esc(data.duplicateReason)}</div>` : ''}
        <div class="vehicle-metrics" style="margin-bottom:12px;">
          <div class="metric-box"><span>Station</span><strong>${esc(r.extractedStation || '—')}</strong></div>
          <div class="metric-box"><span>Date</span><strong class="mono">${esc(r.extractedDate || '—')}</strong></div>
          <div class="metric-box"><span>Quantity</span><strong class="mono">${r.extractedQuantity ?? '—'}</strong></div>
          <div class="metric-box"><span>Rate / Unit</span><strong class="mono">${r.extractedPrice != null ? '₹' + r.extractedPrice : '—'}</strong></div>
          <div class="metric-box"><span>Total</span><strong class="mono text-blue">${r.extractedTotal != null ? '₹' + r.extractedTotal : '—'}</strong></div>
          <div class="metric-box"><span>Status</span><strong>${esc(r.scanStatus || 'SCANNED')}</strong></div>
        </div>
        <button class="btn btn-primary btn-sm" type="button" data-ride-anim="true" onclick="window.RideIQApp.openFuelModal(null, ${vehId || 'null'})">Log Fuel Refill from Receipt</button>`;

      if (statusEl) statusEl.textContent = 'Scan complete.';
      window.RideIQAnim.toast('Receipt scanned and saved.', 'success');
      await loadRecentReceipts();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    } finally {
      stage.classList.remove('scanning');
      btn.disabled = false;
    }
  }

  async function loadRecentReceipts() {
    const res = await window.RideIQApi.get('/api/receipts');
    const list = res.data || [];
    const el = document.getElementById('rcpt-history-list');
    el.innerHTML = list.length ? list.map(r => `
      <div style="display:flex;justify-content:space-between;align-items:center;padding:8px 12px;border-radius:8px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.06);font-size:0.82rem;">
        <div><strong>${esc(r.fileName)}</strong> · ${esc(r.extractedStation || 'Station Unparsed')} · ${r.extractedTotal != null ? '₹' + r.extractedTotal : 'No total'}</div>
        <span class="badge badge-blue">${esc(r.scanStatus)}</span>
      </div>`).join('') : '<div class="text-dim" style="font-size:0.84rem;">No scanned receipts yet.</div>';
  }

  // --- 4. Export Reports & Printable PDF ---
  function buildReportQuery() {
    const params = new URLSearchParams({ type: document.getElementById('rep-type').value });
    const veh = document.getElementById('rep-vehicle').value;
    const from = document.getElementById('rep-from').value;
    const to = document.getElementById('rep-to').value;
    if (veh) params.set('vehicleId', veh);
    if (from) params.set('fromDate', from);
    if (to) params.set('toDate', to);
    return params.toString();
  }

  async function loadReportPreview() {
    const res = await window.RideIQApi.get('/api/reports?' + buildReportQuery());
    const rep = res.data || {};
    const headers = rep.headers || [];
    const rows = rep.rows || [];
    const summaryEntries = Object.entries(rep.summary || {});

    const body = document.getElementById('rep-preview-body');
    body.classList.remove('empty-state');
    body.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:flex-start;flex-wrap:wrap;gap:12px;margin-bottom:16px;">
        <div>
          <div class="text-dim" style="font-size:0.78rem;">${esc(rep.brand)} · ${esc(rep.tagline)}</div>
          <h3 style="margin-top:4px;">${esc(rep.title)}</h3>
          <div class="text-muted" style="font-size:0.8rem;">Period: ${esc(rep.fromDate)} to ${esc(rep.toDate)} · Generated ${esc(rep.generatedDate)}</div>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;">
          ${summaryEntries.map(([k, v]) => `<span class="badge badge-blue">${esc(k)}: ${esc(v)}</span>`).join('')}
        </div>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr>${headers.map(h => `<th>${esc(h)}</th>`).join('')}</tr></thead>
          <tbody>
            ${rows.length ? rows.map(r => `<tr>${r.map(c => `<td>${esc(c)}</td>`).join('')}</tr>`).join('')
              : `<tr><td colspan="${Math.max(1, headers.length)}" style="text-align:center;padding:22px;" class="text-muted">No records available for this report selection.</td></tr>`}
          </tbody>
        </table>
      </div>`;
  }

  function downloadCsvReport() {
    window.location.href = '/api/reports/csv?' + buildReportQuery();
  }

  // --- 5. Notification Centre ---
  async function loadNotifications() {
    const res = await window.RideIQApi.get('/api/notifications');
    const data = res.data || {};
    const items = data.items || [];
    const unread = data.unreadCount || 0;

    document.getElementById('nav-notif-badge').textContent = unread;
    document.getElementById('notif-unread-badge').textContent = `${unread} Unread`;

    const listEl = document.getElementById('notif-list');
    if (!items.length) {
      listEl.innerHTML = '<div class="empty-state"><p>You are all caught up. Alerts for mileage drops, budget warnings, and maintenance appear here.</p></div>';
      return;
    }
    listEl.innerHTML = items.map(n => `
      <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px;padding:12px 14px;border-radius:10px;background:${n.read ? 'rgba(255,255,255,0.02)' : 'rgba(0,212,255,0.08)'};border:1px solid ${n.read ? 'rgba(255,255,255,0.06)' : 'rgba(0,212,255,0.28)'};">
        <div>
          <div style="display:flex;align-items:center;gap:8px;">
            <strong>${esc(n.title)}</strong>
            <span class="badge ${n.read ? '' : 'badge-blue'}">${esc(n.notificationType)}</span>
          </div>
          <div class="text-muted" style="font-size:0.85rem;margin-top:4px;">${esc(n.message)}</div>
        </div>
        <div style="display:flex;gap:6px;flex-shrink:0;">
          ${!n.read ? `<button class="btn btn-ghost btn-sm" type="button" onclick="window.RideIQPhase5.markRead(${n.notificationId})">Read</button>` : ''}
          <button class="btn btn-danger btn-sm" type="button" onclick="window.RideIQPhase5.deleteNotif(${n.notificationId})">Del</button>
        </div>
      </div>`).join('');
  }

  async function markRead(id) {
    await window.RideIQApi.post(`/api/notifications/${id}/read`, {});
    await loadNotifications();
  }

  async function markAllNotificationsRead() {
    await window.RideIQApi.post('/api/notifications/read-all', {});
    await loadNotifications();
    window.RideIQAnim.toast('All notifications marked as read.', 'info');
  }

  async function deleteNotif(id) {
    await window.RideIQApi.del(`/api/notifications/${id}`);
    await loadNotifications();
  }

  return {
    init,
    onViewEnter,
    askPreset,
    markRead,
    deleteNotif
  };
})();
