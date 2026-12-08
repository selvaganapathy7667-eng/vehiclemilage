/**
 * RideIQ Phase 5 & 6 Module:
 * IoT Live Monitoring Dashboard, Interactive IoT Simulation Mode,
 * and Educational Array Operations Visualization Page.
 */
window.RideIQIotArrays = (() => {
  let initialized = false;
  let getVehiclesFn = () => [];
  let pollTimer = null;
  let simTimer = null;
  let simFuelLevel = 72;
  let arraySnapshot = null;

  // Safe Demonstration Array (isolated from real database records)
  let demoData = [18, 42, 35, 51, 27, null, null, null];
  let demoSize = 5;
  let demoSorted = false;
  let demoBusy = false;

  function esc(val) {
    return String(val ?? '').replace(/[&<>"']/g, (ch) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[ch]));
  }

  function sleep(ms) {
    return new Promise(r => setTimeout(r, window.RideIQAnim.shouldReduceMotion() ? 20 : ms));
  }

  function init(opts) {
    if (opts && opts.getVehicles) getVehiclesFn = opts.getVehicles;
    syncVehicleSelects();
    if (initialized) return;
    initialized = true;

    const svgSlot = document.getElementById('iot-board-svg');
    if (svgSlot) svgSlot.innerHTML = window.RideIQSvg.iotSensorBoard();

    document.getElementById('iot-poll-btn').addEventListener('click', toggleLivePolling);
    document.getElementById('iot-include-sim').addEventListener('change', refreshIot);
    document.getElementById('iot-device-form').addEventListener('submit', registerDevice);

    document.getElementById('sim-speed').addEventListener('input', (e) => {
      const speed = Number(e.target.value);
      document.getElementById('sim-speed-val').textContent = `${speed} km/h`;
      // Proportional 5s interval rotations (~1.85m wheel) and fuel flow
      const rots = Math.round((speed * 1000 / 3600) * 5 / 1.85);
      const distKm = (rots * 1.85) / 1000;
      const fuel = speed === 0 ? 0.0002 : (distKm / 42.0);
      document.getElementById('sim-rotations').value = rots;
      document.getElementById('sim-fuel').value = fuel.toFixed(4);
    });

    document.getElementById('sim-engine-btn').addEventListener('click', toggleSimEngine);
    document.getElementById('sim-step-btn').addEventListener('click', sendSimTick);
    document.getElementById('sim-refill-btn').addEventListener('click', () => {
      simFuelLevel = 100;
      window.RideIQAnim.toast('Simulated tank refilled to 100%.', 'success');
      sendSimTick();
    });
    document.getElementById('sim-reset-btn').addEventListener('click', resetSimulation);

    // Array Operations Controls
    document.getElementById('arr-select').addEventListener('change', renderLiveArray);
    document.getElementById('arr-refresh-btn').addEventListener('click', loadArraysSnapshot);
    document.getElementById('demo-insert-btn').addEventListener('click', demoInsert);
    document.getElementById('demo-delete-btn').addEventListener('click', demoDelete);
    document.getElementById('demo-traverse-btn').addEventListener('click', demoTraverse);
    document.getElementById('demo-linear-btn').addEventListener('click', demoLinearSearch);
    document.getElementById('demo-sel-sort-btn').addEventListener('click', () => demoSort('selection'));
    document.getElementById('demo-ins-sort-btn').addEventListener('click', () => demoSort('insertion'));
    document.getElementById('demo-bin-btn').addEventListener('click', demoBinarySearch);
    document.getElementById('demo-resize-btn').addEventListener('click', demoResize);
    document.getElementById('demo-reset-btn').addEventListener('click', demoReset);

    renderDemoArray();
  }

  function syncVehicleSelects() {
    const vehicles = getVehiclesFn() || [];
    const opts = vehicles.map(v => `<option value="${v.vehicleId}">${esc(v.vehicleName)}</option>`).join('');
    ['sim-vehicle', 'dev-vehicle'].forEach(id => {
      const sel = document.getElementById(id);
      if (!sel) return;
      const prev = sel.value;
      sel.innerHTML = vehicles.length ? opts : '<option value="">Add a vehicle first</option>';
      if (prev && vehicles.some(v => String(v.vehicleId) === prev)) sel.value = prev;
    });
  }

  async function onViewEnter(viewName) {
    syncVehicleSelects();
    if (viewName === 'iot') await refreshIot();
    if (viewName === 'arrays') await loadArraysSnapshot();
  }

  // --- IoT Live Monitoring ---
  async function refreshIot() {
    const includeSim = document.getElementById('iot-include-sim').checked;
    const [latestRes, histRes, devRes] = await Promise.all([
      window.RideIQApi.get(`/api/iot/latest?includeSimulated=${includeSim}`),
      window.RideIQApi.get(`/api/iot/history?includeSimulated=${includeSim}`),
      window.RideIQApi.get('/api/iot/device-status')
    ]);

    const telemetry = latestRes.data || {};
    const latest = telemetry.latest;
    const devices = devRes.data || [];
    const anyOnline = devices.some(d => d.online);

    const dot = document.getElementById('iot-live-dot');
    const statusLbl = document.getElementById('iot-status-label');
    dot.classList.toggle('online', anyOnline);
    statusLbl.textContent = anyOnline ? 'Hardware Online (ESP32 Active)' : (devices.length ? 'Hardware Offline' : 'No Hardware Paired (Simulator Ready)');

    if (latest) {
      document.getElementById('iot-kpi-speed').textContent = `${Number(latest.speedKmph).toFixed(1)} km/h`;
      document.getElementById('iot-kpi-updated').textContent = `Updated: ${new Date(latest.receivedAt).toLocaleTimeString()}`;
      document.getElementById('iot-kpi-rotations').textContent = `${telemetry.totalWheelRotations ?? latest.wheelRotations}`;
      document.getElementById('iot-kpi-dist').textContent = `Total: ${Number(telemetry.totalDistanceKm || 0).toFixed(3)} km`;
      document.getElementById('iot-kpi-fuel').textContent = `${Number(telemetry.totalFuelConsumedLitres || 0).toFixed(4)} L`;
      document.getElementById('iot-kpi-flow').textContent = `Flow: ${Number(latest.flowRateLph || 0).toFixed(2)} L/h`;
      document.getElementById('iot-kpi-mileage').textContent = telemetry.averageMileageKmpl != null
        ? `${Number(telemetry.averageMileageKmpl).toFixed(2)} km/L`
        : 'Unavailable';
      document.getElementById('iot-source-badge').textContent = latest.simulated ? 'SIMULATED' : 'IOT';
      document.getElementById('iot-source-badge').className = `badge ${latest.simulated ? 'badge-red' : 'badge-green'}`;

      window.RideIQAnim.animateMileageGauge(document.getElementById('iot-speed-gauge'), Number(latest.speedKmph || 0), 100, 'km/h');
      if (latest.fuelLevelPercent != null) {
        window.RideIQAnim.animateFuelTank(document.getElementById('iot-tank-level'), Number(latest.fuelLevelPercent), 'Tank Level');
      } else {
        document.getElementById('iot-tank-level').innerHTML = '<span class="text-dim" style="font-size:0.82rem;">Fuel level sensor unavailable</span>';
      }
    } else {
      document.getElementById('iot-kpi-speed').textContent = '—';
      document.getElementById('iot-kpi-rotations').textContent = '—';
      document.getElementById('iot-kpi-fuel').textContent = '—';
      document.getElementById('iot-kpi-mileage').textContent = '—';
      document.getElementById('iot-source-badge').textContent = 'NO_DATA';
      window.RideIQAnim.animateMileageGauge(document.getElementById('iot-speed-gauge'), 0, 100, 'km/h');
      document.getElementById('iot-tank-level').innerHTML = '<span class="text-dim" style="font-size:0.82rem;">Awaiting sensor reading</span>';
    }

    const onlineDev = devices.find(d => d.lastRssi != null);
    document.getElementById('iot-kpi-signal').textContent = onlineDev ? `Wi-Fi RSSI: ${onlineDev.lastRssi} dBm` : 'Signal: Unavailable';

    document.getElementById('iot-devices-list').innerHTML = devices.length ? devices.map(d => `
      <div style="display:flex;justify-content:space-between;align-items:center;padding:8px 10px;border-radius:8px;background:rgba(255,255,255,0.03);border:1px solid rgba(255,255,255,0.06);font-size:0.8rem;">
        <div><strong>${esc(d.deviceName)}</strong><br><span class="mono text-dim">${esc(d.deviceId)}</span></div>
        <span class="badge ${d.online ? 'badge-green' : 'badge-amber'}">${esc(d.status)}</span>
      </div>`).join('') : '<div class="text-dim" style="font-size:0.82rem;">No ESP32 devices registered yet.</div>';

    const hist = histRes.data || [];
    document.getElementById('iot-history-table').innerHTML = hist.length ? `
      <table>
        <thead><tr><th>Source</th><th>Device</th><th>Speed</th><th>Rotations</th><th>Distance (km)</th><th>Flow (L)</th><th>Mileage</th><th>Time</th></tr></thead>
        <tbody>
          ${hist.slice(0, 20).map(r => `
            <tr>
              <td><span class="badge ${r.simulated ? 'badge-red' : 'badge-green'}">${esc(r.source)}</span></td>
              <td class="mono">${esc(r.deviceId)}</td>
              <td class="mono">${Number(r.speedKmph).toFixed(1)} km/h</td>
              <td class="mono">${r.wheelRotations}</td>
              <td class="mono">${Number(r.distanceKm).toFixed(4)}</td>
              <td class="mono">${Number(r.fuelConsumedLitres).toFixed(4)}</td>
              <td class="mono text-blue">${r.calculatedMileageKmpl != null ? Number(r.calculatedMileageKmpl).toFixed(2) + ' km/L' : '—'}</td>
              <td class="text-dim">${new Date(r.receivedAt).toLocaleTimeString()}</td>
            </tr>`).join('')}
        </tbody>
      </table>` : '<div class="empty-state"><p>No IoT readings yet. Connect an ESP32 or use Simulation Mode.</p></div>';
  }

  function toggleLivePolling() {
    const btn = document.getElementById('iot-poll-btn');
    if (pollTimer) {
      clearInterval(pollTimer);
      pollTimer = null;
      btn.textContent = 'Start 5s Live Poll';
      window.RideIQAnim.toast('Live IoT polling paused.', 'info');
    } else {
      refreshIot();
      pollTimer = setInterval(refreshIot, 5000);
      btn.textContent = 'Pause Live Poll';
      window.RideIQAnim.toast('Live IoT polling active (every 5s).', 'success');
    }
  }

  async function registerDevice(e) {
    e.preventDefault();
    const vehicleId = document.getElementById('dev-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');
    try {
      const res = await window.RideIQApi.post('/api/iot/devices', {
        vehicleId: Number(vehicleId),
        deviceName: document.getElementById('dev-name').value.trim()
      });
      const d = res.data;
      const box = document.getElementById('iot-device-secret-box');
      box.classList.remove('hidden');
      box.innerHTML = `<strong>Copy to config.h (shown once):</strong><br>DEVICE_ID = <code>${esc(d.deviceId)}</code><br>DEVICE_SECRET = <code>${esc(d.deviceSecret)}</code>`;
      e.target.reset();
      await refreshIot();
    } catch (err) {
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  // --- Simulation Mode ---
  function toggleSimEngine() {
    const btn = document.getElementById('sim-engine-btn');
    if (simTimer) {
      clearInterval(simTimer);
      simTimer = null;
      btn.textContent = 'Start Engine';
    } else {
      document.getElementById('iot-include-sim').checked = true;
      sendSimTick();
      simTimer = setInterval(sendSimTick, 3000);
      btn.textContent = 'Stop Engine';
    }
  }

  async function sendSimTick() {
    const vehicleId = document.getElementById('sim-vehicle').value;
    if (!vehicleId) return window.RideIQAnim.toast('Add a vehicle first.', 'error');
    const speed = Number(document.getElementById('sim-speed').value || 0);
    const rotations = Number(document.getElementById('sim-rotations').value || 0);
    const fuel = Number(document.getElementById('sim-fuel').value || 0);
    simFuelLevel = Math.max(5, Number((simFuelLevel - fuel * 8).toFixed(1)));

    try {
      await window.RideIQApi.post('/api/iot/simulate', {
        vehicleId: Number(vehicleId),
        wheelRotations: rotations,
        fuelConsumedLitres: fuel,
        speedKmph: speed,
        fuelLevelPercent: simFuelLevel
      });
      document.getElementById('iot-include-sim').checked = true;
      await refreshIot();
    } catch (err) {
      if (simTimer) toggleSimEngine();
      window.RideIQAnim.toast(err.message, 'error');
    }
  }

  async function resetSimulation() {
    if (simTimer) toggleSimEngine();
    simFuelLevel = 72;
    await window.RideIQApi.del('/api/iot/simulate');
    window.RideIQAnim.toast('Simulated telemetry cleared.', 'info');
    await refreshIot();
  }

  // --- Array Operations Visualization ---
  async function loadArraysSnapshot() {
    const res = await window.RideIQApi.get('/api/arrays/snapshot');
    arraySnapshot = res.data || {};
    renderLiveArray();
  }

  function renderLiveArray() {
    if (!arraySnapshot) return;
    const key = document.getElementById('arr-select').value;
    const info = arraySnapshot[key];
    if (!info) return;
    document.getElementById('arr-meta-size').textContent = info.size;
    document.getElementById('arr-meta-empty').textContent = info.emptySlots;
    document.getElementById('arr-meta-cap').textContent = info.capacity;
    document.getElementById('arr-meta-util').textContent = `${info.utilizationPercent}%`;

    document.getElementById('arr-live-grid').innerHTML = (info.slots || []).map(s => `
      <div class="array-cell ${s.occupied ? 'occupied' : ''}">
        <div class="array-index-tag mono">[${s.index}]</div>
        <div class="array-cell-val">${esc(s.label)}</div>
      </div>`).join('');
  }

  function renderDemoArray(activeIndices = [], foundIndex = -1) {
    const cap = demoData.length;
    const util = ((demoSize * 100) / cap).toFixed(1);
    document.getElementById('demo-arr-meta').textContent =
      `Occupied: ${demoSize} | Empty: ${cap - demoSize} | Capacity: ${cap} | Utilization: ${util}% | Sorted: ${demoSorted ? 'Yes' : 'No'}`;

    document.getElementById('demo-arr-grid').innerHTML = demoData.map((val, i) => {
      const occ = i < demoSize;
      const cls = foundIndex === i ? 'found' : (activeIndices.includes(i) ? 'active-step' : (occ ? 'occupied' : ''));
      return `
        <div class="array-cell ${cls}">
          <div class="array-index-tag mono">[${i}]</div>
          <div class="array-cell-val mono">${occ ? esc(val) : 'null'}</div>
        </div>`;
    }).join('');
  }

  function setDemoLog(complexity, message) {
    document.getElementById('demo-arr-complexity').textContent = complexity;
    document.getElementById('demo-arr-log').textContent = message;
  }

  async function demoInsert() {
    if (demoBusy) return;
    const rawVal = document.getElementById('demo-arr-val').value;
    const val = rawVal === '' ? Math.floor(Math.random() * 90) + 10 : Number(rawVal);
    const rawIdx = document.getElementById('demo-arr-idx').value;
    const idx = rawIdx === '' ? demoSize : Math.max(0, Math.min(demoSize, Number(rawIdx)));

    if (demoSize >= demoData.length) {
      const oldCap = demoData.length;
      const next = new Array(oldCap * 2).fill(null);
      for (let i = 0; i < demoSize; i++) next[i] = demoData[i];
      demoData = next;
      setDemoLog('O(n) Resize', `Capacity full (${oldCap}). Resized via Arrays.copyOf() to ${demoData.length}.`);
      renderDemoArray();
      await sleep(420);
    }

    for (let i = demoSize; i > idx; i--) {
      demoData[i] = demoData[i - 1];
      renderDemoArray([i, i - 1]);
      await sleep(160);
    }
    demoData[idx] = val;
    demoSize++;
    demoSorted = false;
    renderDemoArray([], idx);
    setDemoLog(idx === demoSize - 1 ? 'O(1) Amortized' : 'O(n) Shift', `Inserted ${val} at index [${idx}].`);
  }

  async function demoDelete() {
    if (demoBusy || demoSize === 0) return;
    const rawIdx = document.getElementById('demo-arr-idx').value;
    const idx = rawIdx === '' ? demoSize - 1 : Number(rawIdx);
    if (idx < 0 || idx >= demoSize) return setDemoLog('Error', `Index [${idx}] out of bounds for size ${demoSize}.`);

    const removed = demoData[idx];
    for (let i = idx; i < demoSize - 1; i++) {
      demoData[i] = demoData[i + 1];
      renderDemoArray([i, i + 1]);
      await sleep(160);
    }
    demoData[demoSize - 1] = null;
    demoSize--;
    renderDemoArray([idx]);
    setDemoLog('O(n) Left-Shift', `Deleted ${removed} at [${idx}] and shifted remaining elements left.`);
  }

  async function demoTraverse() {
    if (demoBusy) return;
    demoBusy = true;
    const visited = [];
    for (let i = 0; i < demoSize; i++) {
      visited.push(demoData[i]);
      renderDemoArray([i]);
      setDemoLog('O(n) Traversal', `Visiting index [${i}] = ${demoData[i]}`);
      await sleep(260);
    }
    renderDemoArray();
    setDemoLog('O(n) Complete', `Traversed ${demoSize} elements: [${visited.join(', ')}]`);
    demoBusy = false;
  }

  async function demoLinearSearch() {
    if (demoBusy) return;
    const target = Number(document.getElementById('demo-arr-val').value || demoData[Math.max(0, demoSize - 1)]);
    demoBusy = true;
    for (let i = 0; i < demoSize; i++) {
      renderDemoArray([i]);
      setDemoLog('O(n) Linear Search', `Comparing index [${i}] (${demoData[i]}) == ${target}`);
      await sleep(280);
      if (demoData[i] === target) {
        renderDemoArray([], i);
        setDemoLog('O(n) Found', `Linear Search found ${target} at index [${i}] in ${i + 1} comparison(s).`);
        demoBusy = false;
        return;
      }
    }
    renderDemoArray();
    setDemoLog('O(n) Not Found', `${target} was not found after scanning ${demoSize} slots.`);
    demoBusy = false;
  }

  async function demoSort(algo) {
    if (demoBusy) return;
    demoBusy = true;
    if (algo === 'selection') {
      for (let i = 0; i < demoSize - 1; i++) {
        let minIdx = i;
        for (let j = i + 1; j < demoSize; j++) {
          renderDemoArray([minIdx, j]);
          await sleep(160);
          if (demoData[j] < demoData[minIdx]) minIdx = j;
        }
        if (minIdx !== i) {
          const tmp = demoData[i];
          demoData[i] = demoData[minIdx];
          demoData[minIdx] = tmp;
        }
      }
      setDemoLog('O(n²) Selection Sort', 'Array sorted ascending via Selection Sort. Binary Search is now enabled.');
    } else {
      for (let i = 1; i < demoSize; i++) {
        const key = demoData[i];
        let j = i - 1;
        while (j >= 0 && demoData[j] > key) {
          demoData[j + 1] = demoData[j];
          renderDemoArray([j, j + 1]);
          await sleep(160);
          j--;
        }
        demoData[j + 1] = key;
      }
      setDemoLog('O(n²) Insertion Sort', 'Array sorted ascending via Insertion Sort. Binary Search is now enabled.');
    }
    demoSorted = true;
    renderDemoArray();
    demoBusy = false;
  }

  async function demoBinarySearch() {
    if (demoBusy) return;
    if (!demoSorted) {
      setDemoLog('Requires Sorted Array', 'Run Selection Sort or Insertion Sort first before Binary Search.');
      return;
    }
    const target = Number(document.getElementById('demo-arr-val').value || demoData[Math.floor(demoSize / 2)]);
    demoBusy = true;
    let low = 0;
    let high = demoSize - 1;
    let steps = 0;
    while (low <= high) {
      steps++;
      const mid = low + ((high - low) >> 1);
      renderDemoArray([low, mid, high]);
      setDemoLog('O(log n) Binary Search', `Step ${steps}: low=${low}, mid=${mid} (${demoData[mid]}), high=${high}`);
      await sleep(380);
      if (demoData[mid] === target) {
        renderDemoArray([], mid);
        setDemoLog('O(log n) Found', `Binary Search found ${target} at index [${mid}] in ${steps} step(s).`);
        demoBusy = false;
        return;
      }
      if (demoData[mid] < target) low = mid + 1;
      else high = mid - 1;
    }
    renderDemoArray();
    setDemoLog('O(log n) Not Found', `${target} not found in ${steps} step(s).`);
    demoBusy = false;
  }

  function demoResize() {
    const newCap = demoData.length * 2;
    const next = new Array(newCap).fill(null);
    for (let i = 0; i < demoSize; i++) next[i] = demoData[i];
    demoData = next;
    renderDemoArray();
    setDemoLog('O(n) Arrays.copyOf()', `Resized backing array capacity to ${newCap} slots.`);
  }

  function demoReset() {
    demoData = [18, 42, 35, 51, 27, null, null, null];
    demoSize = 5;
    demoSorted = false;
    renderDemoArray();
    setDemoLog('Reset', 'Demo array reset to [18, 42, 35, 51, 27] (capacity 8).');
  }

  return {
    init,
    onViewEnter,
    refreshIot
  };
})();
