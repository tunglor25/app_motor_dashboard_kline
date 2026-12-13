/**
 * AppShell — Shared theme manager (Night / Daylight Sun), native WebView/PWA router,
 * unified 5-tab navigation dock, and live BLE status pill helper.
 */
(function () {
  const THEME_KEY = 'moto_theme';
  const LEGACY_LIGHT_KEY = 'light_mode';
  const ORIENT_KEY = 'moto_orient';

  function resolveInitialTheme() {
    const saved = localStorage.getItem(THEME_KEY);
    if (saved === 'light' || saved === 'dark') return saved;
    if (localStorage.getItem(LEGACY_LIGHT_KEY) === 'true') return 'light';
    return 'dark';
  }

  function applyTheme(theme) {
    const norm = theme === 'light' ? 'light' : 'dark';
    document.documentElement.dataset.theme = norm;
    document.documentElement.classList.toggle('light-theme', norm === 'light');
    localStorage.setItem(THEME_KEY, norm);
    localStorage.setItem(LEGACY_LIGHT_KEY, norm === 'light' ? 'true' : 'false');

    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', norm === 'light' ? '#eef2f7' : '#07090d');
    }

    document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
      const label = btn.querySelector('[data-theme-label]');
      if (label) label.textContent = norm === 'light' ? 'Ngày' : 'Đêm';
      btn.setAttribute('aria-pressed', norm === 'light' ? 'true' : 'false');
      btn.setAttribute('title', norm === 'light' ? 'Chuyển sang giao diện Đêm' : 'Chuyển sang giao diện Ban ngày');
    });
  }

  // Apply synchronously on script load to avoid theme flash
  applyTheme(resolveInitialTheme());

  const DOCK_TABS = [
    {
      key: 'dash',
      label: 'Đồng hồ',
      href: () => (localStorage.getItem(ORIENT_KEY) === 'landscape' ? 'landscape.html' : 'portrait.html'),
      icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 14l4-4"/><path d="M3.34 19a10 10 0 1 1 17.32 0"/></svg>'
    },
    {
      key: 'diagnostics',
      label: 'Chẩn đoán',
      href: () => 'diagnostics.html',
      icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></svg>'
    },
    {
      key: 'drag',
      label: 'Drag',
      href: () => 'drag.html',
      icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2 2"/><path d="M9 3h6"/></svg>'
    },
    {
      key: 'trips',
      label: 'Hành trình',
      href: () => 'trip_history.html',
      icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3z"/><path d="M9 3v15"/><path d="M15 6v15"/></svg>'
    },
    {
      key: 'settings',
      label: 'ESP32',
      href: () => 'settings.html',
      icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.6.82 1 1.48 1.05H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>'
    }
  ];

  const AppShell = {
    getTheme() {
      return document.documentElement.dataset.theme === 'light' ? 'light' : 'dark';
    },

    setTheme(theme) {
      applyTheme(theme);
    },

    toggleTheme() {
      const next = this.getTheme() === 'light' ? 'dark' : 'light';
      applyTheme(next);
      return next;
    },

    goBack() {
      if (window.history.length > 1) {
        window.history.back();
      } else {
        this.navigate('dash');
      }
    },

    navigate(targetKey) {
      const bridge = window.AndroidDash;
      if (bridge) {
        if (targetKey === 'dash' && window.history.length > 1) {
          window.history.back();
          return;
        }
        if (targetKey === 'diagnostics' && bridge.openDiagnostics) { bridge.openDiagnostics(); return; }
        if (targetKey === 'drag' && bridge.openDrag) { bridge.openDrag(); return; }
        if (targetKey === 'trips' && bridge.openTripHistory) { bridge.openTripHistory(); return; }
        if (targetKey === 'settings' && bridge.openSettings) { bridge.openSettings(); return; }
      }
      const tab = DOCK_TABS.find((t) => t.key === targetKey);
      if (tab) {
        window.location.href = tab.href();
      }
    },

    renderDock(activeKey) {
      const existing = document.getElementById('appBottomDock');
      if (existing) existing.remove();

      const nav = document.createElement('nav');
      nav.id = 'appBottomDock';
      nav.className = 'app-dock';
      nav.setAttribute('aria-label', 'Điều hướng chính');

      DOCK_TABS.forEach((tab) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'dock-item' + (tab.key === activeKey ? ' active' : '');
        if (tab.key === activeKey) {
          btn.setAttribute('aria-current', 'page');
        }
        btn.innerHTML = `${tab.icon}<span>${tab.label}</span>`;
        btn.addEventListener('click', () => {
          if (tab.key !== activeKey) {
            this.navigate(tab.key);
          }
        });
        nav.appendChild(btn);
      });

      document.body.appendChild(nav);
    },

    initThemeButtons() {
      applyTheme(this.getTheme());
      document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
        if (btn.dataset.boundTheme) return;
        btn.dataset.boundTheme = '1';
        btn.addEventListener('click', () => {
          this.toggleTheme();
        });
      });
    },

    bindBlePill(pillId) {
      const pill = document.getElementById(pillId);
      if (!pill) return;

      const refresh = (status, extra) => {
        const d = window.ECUData;
        if (status === 'scanning') {
          pill.className = 'ble-pill warn';
          pill.textContent = 'Đang quét BLE...';
          return;
        }
        if (status === 'connecting') {
          pill.className = 'ble-pill warn';
          pill.textContent = 'Đang kết nối...';
          return;
        }
        if (d && d.isConnected) {
          const fwTxt = d.fwVersion ? ` · v${(d.fwVersion / 10).toFixed(1)}` : '';
          pill.className = 'ble-pill ok';
          pill.textContent = (d.ecuConnected ? 'ECU ONLINE' : 'BLE ONLINE') + fwTxt;
          return;
        }
        if (d && d.isMocking) {
          pill.className = 'ble-pill info';
          pill.textContent = 'DEMO MODE';
          return;
        }
        if (status === 'error') {
          pill.className = 'ble-pill err';
          pill.textContent = extra ? `Lỗi: ${extra}` : 'Lỗi BLE';
          return;
        }
        pill.className = 'ble-pill';
        pill.textContent = 'OFFLINE';
      };

      window.addEventListener('ble_status', (e) => {
        const det = e.detail || {};
        refresh(det.status, det.extra);
      });
      window.addEventListener('ecu_data', () => refresh());
      refresh();

      pill.addEventListener('click', async () => {
        if (window.AndroidDash && window.AndroidDash.connectBle) {
          window.AndroidDash.connectBle();
          return;
        }
        if (window.BLEManager && window.BLEManager.isAvailable()) {
          try {
            await window.BLEManager.scanAndConnect();
          } catch (err) {
            refresh('error', err && err.message ? err.message : '');
          }
        }
      });
    }
  };

  window.AppShell = AppShell;

  document.addEventListener('DOMContentLoaded', () => {
    AppShell.initThemeButtons();
  });
})();
