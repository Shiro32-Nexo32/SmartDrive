(() => {
  const themeBtn = document.getElementById('theme-toggle');
  const applyTheme = (t) => {
    document.documentElement.setAttribute('data-theme', t);
    if (themeBtn) themeBtn.textContent = t === 'dark' ? 'Modo claro' : 'Modo oscuro';
  };
  applyTheme(localStorage.getItem('smartdrive_theme') || 'dark');
  if (themeBtn) {
    themeBtn.addEventListener('click', () => {
      const next = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
      localStorage.setItem('smartdrive_theme', next);
      applyTheme(next);
    });
  }

  const TRACKS = [
    { title: 'Blinding Lights', artist: 'The Weeknd', bg: 'linear-gradient(135deg, #123e2d 0%, #16242b 58%, #10161d 100%)', pct: 48 },
    { title: 'Tití Me Preguntó', artist: 'Bad Bunny', bg: 'linear-gradient(135deg, #4b1d3f 0%, #1f1b2e 58%, #10161d 100%)', pct: 66 },
    { title: 'Midnight City', artist: 'M83', bg: 'linear-gradient(135deg, #163554 0%, #132133 58%, #10161d 100%)', pct: 29 },
  ];

  let trackIndex = 0;
  let playing = true;
  let notifTimer = null;
  let voiceTimer = null;
  let activeCategory = 'smartdrive';

  const smartPane = document.getElementById('sim-smartdrive');
  const mapsPane = document.getElementById('sim-maps');
  const divider = document.getElementById('sim-divider');
  const restOverlay = document.getElementById('sim-rest-overlay');
  const settingsOverlay = document.getElementById('sim-settings-overlay');
  const notifToast = document.getElementById('sim-notif-toast');
  const notifTitle = document.getElementById('sim-notif-title');
  const notifBody = document.getElementById('sim-notif-body');
  const notifBadge = document.getElementById('sim-notif-badge');
  const voiceBanner = document.getElementById('sim-voice-banner');
  const micBtn = document.getElementById('sim-mic-btn');
  const spotifyCard = document.getElementById('sim-spotify-card');
  const trackTitle = document.getElementById('sim-track-title');
  const trackArtist = document.getElementById('sim-track-artist');
  const progressFill = document.getElementById('sim-progress-fill');
  const playBtn = document.getElementById('sim-play-btn');
  const settingsPane = document.getElementById('sim-settings-pane');

  function renderTrack() {
    const t = TRACKS[trackIndex];
    trackTitle.textContent = t.title;
    trackArtist.textContent = t.artist;
    spotifyCard.style.background = t.bg;
    progressFill.style.width = `${t.pct}%`;
    playBtn.textContent = playing ? '❚❚' : '▶';
  }

  function showVoiceBanner(text, listening = false) {
    clearTimeout(voiceTimer);
    voiceBanner.textContent = text;
    voiceBanner.classList.add('visible');
    micBtn.classList.toggle('listening', listening);
    if (!listening) {
      voiceTimer = setTimeout(() => {
        voiceBanner.classList.remove('visible');
      }, 2800);
    }
  }

  function showNotification(app, sender, body, badgeText, badgeColor) {
    clearTimeout(notifTimer);
    notifTitle.textContent = `${app} · ${sender}`;
    notifBody.textContent = body;
    notifBadge.textContent = badgeText;
    notifBadge.style.background = badgeColor;
    notifToast.classList.add('visible');
    showVoiceBanner(`🔊 "${app === 'WhatsApp' ? 'Mensaje de' : 'Notificación de'} ${sender}: ${body}"`);
    notifTimer = setTimeout(() => {
      notifToast.classList.remove('visible');
    }, 2000);
  }

  function setLayoutMode(mode) {
    restOverlay.classList.remove('visible');
    settingsOverlay.classList.remove('visible');
    smartPane.classList.remove('is-50', 'is-25', 'is-full');
    smartPane.style.width = '';

    if (mode === 'rest') {
      restOverlay.classList.add('visible');
      return;
    }
    if (mode === 'settings') {
      settingsOverlay.classList.add('visible');
      renderSettingsCategory(activeCategory);
      return;
    }

    if (mode === 'full') {
      smartPane.classList.add('is-full');
      mapsPane.classList.add('hidden');
      divider.style.display = 'none';
    } else {
      mapsPane.classList.remove('hidden');
      divider.style.display = 'flex';
      smartPane.classList.add(mode === '25' ? 'is-25' : 'is-50');
    }
  }

  function renderSettingsCategory(cat) {
    activeCategory = cat;
    document.querySelectorAll('.sd-cat-btn').forEach((b) => {
      b.classList.toggle('active', b.dataset.cat === cat);
    });

    const views = {
      smartdrive: `
        <div class="sd-s-card">
          <h4>Ruta rápida a Casa</h4>
          <p>Se usa al pulsar "Casa" arriba o al decir «Llévame a casa».</p>
          <div class="sd-s-row"><span>Calle Alcalá 50, Madrid</span><span class="mono" style="color:#8cd0ff">Guardada</span></div>
        </div>
        <div class="sd-s-card">
          <h4>Modo Descanso</h4>
          <p>Pantalla oscura con reloj grande tras inactividad sin ruta activa.</p>
          <div class="sd-s-row"><span>Modo descanso automático</span><button class="sd-switch on" type="button" onclick="this.classList.toggle('on')"></button></div>
          <div class="sd-s-row"><span>Tiempo de inactividad</span><span class="mono">2 min</span></div>
        </div>
      `,
      voice: `
        <div class="sd-s-card">
          <h4>Notificaciones en voz alta</h4>
          <p>Lectura solo en memoria, sin guardar historial ni usar IA.</p>
          <div class="sd-s-row"><span>Leer notificaciones en voz alta</span><button class="sd-switch on" type="button" onclick="this.classList.toggle('on')"></button></div>
          <div class="sd-s-row"><span>Incluir grupos de WhatsApp</span><button class="sd-switch" type="button" onclick="this.classList.toggle('on')"></button></div>
        </div>
        <div class="sd-s-card">
          <h4>Aplicaciones permitidas</h4>
          <p>Activa o silencia qué apps se leen en voz alta.</p>
          <div class="sd-s-row"><span>WhatsApp</span><button class="sd-switch on" type="button" onclick="this.classList.toggle('on')"></button></div>
          <div class="sd-s-row"><span>Telegram</span><button class="sd-switch on" type="button" onclick="this.classList.toggle('on')"></button></div>
          <div class="sd-s-row"><span>Gmail</span><button class="sd-switch" type="button" onclick="this.classList.toggle('on')"></button></div>
        </div>
      `,
      appearance: `
        <div class="sd-s-card">
          <h4>Tema y colores</h4>
          <p>Interfaz Material 3 adaptada a pantalla horizontal de coche.</p>
          <div class="sd-s-row"><span>Tema</span><span class="mono">Oscuro</span></div>
          <div class="sd-s-row"><span>Color de acento</span><span class="mono" style="color:#8cd0ff">Azul</span></div>
        </div>
      `,
      dock: `
        <div class="sd-s-card">
          <h4>Tarjetas y barra inferior</h4>
          <p>Adaptación automática desde pantalla completa hasta 25 % split.</p>
          <div class="sd-s-row"><span>Redondeo de tarjetas</span><span class="mono">22 dp</span></div>
          <div class="sd-s-row"><span>Avanzado (velocímetro, isla)</span><span class="mono">Oculto</span></div>
        </div>
      `,
    };
    settingsPane.innerHTML = views[cat] || views.smartdrive;
  }

  // Tab switcher
  document.querySelectorAll('.tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      setLayoutMode(btn.dataset.mode);
    });
  });

  // Spotify controls
  playBtn.addEventListener('click', () => {
    playing = !playing;
    renderTrack();
  });
  document.getElementById('sim-prev-btn').addEventListener('click', () => {
    trackIndex = (trackIndex - 1 + TRACKS.length) % TRACKS.length;
    playing = true;
    renderTrack();
  });
  document.getElementById('sim-next-btn').addEventListener('click', () => {
    trackIndex = (trackIndex + 1) % TRACKS.length;
    playing = true;
    renderTrack();
  });

  // Dock & quick buttons
  document.getElementById('sim-rest-btn').addEventListener('click', () => setLayoutMode('rest'));
  restOverlay.addEventListener('click', () => {
    restOverlay.classList.remove('visible');
    document.querySelector('.tab-btn.active')?.classList.remove('active');
    document.querySelector('.tab-btn[data-mode="50"]')?.classList.add('active');
  });

  document.getElementById('sim-settings-btn').addEventListener('click', () => setLayoutMode('settings'));
  document.getElementById('sim-settings-close').addEventListener('click', () => {
    settingsOverlay.classList.remove('visible');
  });

  document.querySelectorAll('.sd-cat-btn').forEach((b) => {
    b.addEventListener('click', () => renderSettingsCategory(b.dataset.cat));
  });

  // Voice mic simulation
  micBtn.addEventListener('click', () => {
    showVoiceBanner('🎙 Escuchando (es-ES)… di «Siguiente», «Pausa» o «Modo descanso»', true);
    setTimeout(() => {
      trackIndex = (trackIndex + 1) % TRACKS.length;
      playing = true;
      renderTrack();
      showVoiceBanner('✓ «Siguiente» → Siguiente canción', false);
    }, 1300);
  });

  // Trigger chips
  document.getElementById('trig-wa').addEventListener('click', () => {
    showNotification('WhatsApp', 'Laura', 'Llego en cinco minutos', 'W', '#1db954');
  });
  document.getElementById('trig-tg').addEventListener('click', () => {
    showNotification('Telegram', 'Carlos', '¿Dónde quedamos al final?', 'T', '#2aabee');
  });
  document.getElementById('trig-voice-home').addEventListener('click', () => {
    showVoiceBanner('🎙 «Llévame a casa» → Abriendo Google Maps', false);
  });

  // Draggable split divider
  let dragging = false;
  divider.addEventListener('mousedown', () => { dragging = true; });
  window.addEventListener('mouseup', () => { dragging = false; });
  window.addEventListener('mousemove', (e) => {
    if (!dragging) return;
    const screen = document.getElementById('sim-screen').getBoundingClientRect();
    const pct = Math.max(24, Math.min(72, ((e.clientX - screen.left) / screen.width) * 100));
    smartPane.classList.remove('is-50', 'is-25', 'is-full');
    if (pct < 36) smartPane.classList.add('is-25');
    smartPane.style.width = `${pct}%`;
  });

  // Ko-fi Monster download modal
  const dlBackdrop = document.getElementById('dl-modal-backdrop');
  const dlClose = document.getElementById('dl-modal-close');
  const dlKofi = document.getElementById('dl-modal-kofi');
  let pendingDownloadUrl = '';

  function triggerApkDownload(url) {
    if (!url) return;
    const a = document.createElement('a');
    a.href = url;
    a.rel = 'noopener';
    a.download = 'SmartDrive.apk';
    document.body.appendChild(a);
    a.click();
    a.remove();
  }

  function closeModalAndDownload() {
    dlBackdrop.classList.remove('open');
    triggerApkDownload(pendingDownloadUrl);
    pendingDownloadUrl = '';
  }

  document.addEventListener('click', (e) => {
    const link = e.target.closest('.js-apk-download');
    if (!link) return;
    e.preventDefault();
    pendingDownloadUrl = link.getAttribute('href') || '';
    dlBackdrop.classList.add('open');
  });

  dlKofi.addEventListener('click', () => {
    window.open('https://ko-fi.com/shiro32', '_blank', 'noopener');
    closeModalAndDownload();
  });

  dlClose.addEventListener('click', closeModalAndDownload);
  dlBackdrop.addEventListener('click', (e) => {
    if (e.target === dlBackdrop) closeModalAndDownload();
  });
  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && dlBackdrop.classList.contains('open')) {
      closeModalAndDownload();
    }
  });

  // Live GitHub Releases feed
  const releasesList = document.getElementById('releases-list');

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatInline(text) {
    return escapeHtml(text)
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.+?)\*/g, '<em>$1</em>')
      .replace(/`([^`]+)`/g, '<code>$1</code>');
  }

  function renderReleaseBody(md) {
    const lines = String(md || '').split(/\r?\n/);
    let html = '';
    let inList = false;
    for (const raw of lines) {
      const line = raw.trim();
      if (!line) {
        if (inList) { html += '</ul>'; inList = false; }
        continue;
      }
      if (line.startsWith('### ') || line.startsWith('## ')) {
        if (inList) { html += '</ul>'; inList = false; }
        html += `<h4>${formatInline(line.replace(/^#{2,3}\s+/, ''))}</h4>`;
      } else if (/^[-*•]\s+/.test(line)) {
        if (!inList) { html += '<ul>'; inList = true; }
        html += `<li>${formatInline(line.replace(/^[-*•]\s+/, ''))}</li>`;
      } else {
        if (inList) { html += '</ul>'; inList = false; }
        html += `<p>${formatInline(line)}</p>`;
      }
    }
    if (inList) html += '</ul>';
    return html || '<p>Mejoras y correcciones generales para que la app vaya más fluida.</p>';
  }

  function formatDateEs(iso) {
    try {
      return new Date(iso).toLocaleDateString('es-ES', {
        day: 'numeric',
        month: 'short',
        year: 'numeric',
      });
    } catch {
      return '';
    }
  }

  async function loadReleases() {
    if (!releasesList) return;
    try {
      const res = await fetch('https://api.github.com/repos/Shiro32-Nexo32/SmartDrive/releases?per_page=5', {
        headers: { Accept: 'application/vnd.github+json' },
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const releases = await res.json();
      if (!Array.isArray(releases) || releases.length === 0) {
        releasesList.innerHTML = '<div class="card release-loading">Todavía no hay lanzamientos publicados.</div>';
        return;
      }
      const latestStableIdx = releases.findIndex((r) => !r.prerelease);
      releasesList.innerHTML = releases.map((rel, idx) => {
        const apk = (rel.assets || []).find((a) => a.name && a.name.endsWith('.apk'));
        const isBeta = Boolean(rel.prerelease);
        const isLatestStable = idx === latestStableIdx;
        const downloadBtn = apk
          ? `<a class="btn ${isBeta ? 'btn-outline' : 'btn-primary'} js-apk-download" style="padding:8px 16px;font-size:13px;" href="${escapeHtml(apk.browser_download_url)}">${isBeta ? 'Probar Beta' : 'Descargar APK'}</a>`
          : `<a class="btn btn-outline" style="padding:8px 16px;font-size:13px;" href="${escapeHtml(rel.html_url)}" target="_blank" rel="noopener">Ver en GitHub</a>`;
        const badge = isBeta
          ? '<span class="release-badge-beta">PRUEBA (BETA)</span>'
          : isLatestStable
            ? '<span class="release-badge-latest">ESTABLE · ÚLTIMA</span>'
            : '';
        return `
          <article class="release-card${isLatestStable ? ' is-latest' : ''}${isBeta ? ' is-beta' : ''}">
            <div class="release-head">
              <div class="release-meta">
                <span class="release-tag">${escapeHtml(rel.tag_name)}</span>
                ${badge}
                <span class="release-date">${escapeHtml(formatDateEs(rel.published_at))}</span>
              </div>
              ${downloadBtn}
            </div>
            <div class="release-body">${renderReleaseBody(rel.body)}</div>
          </article>
        `;
      }).join('');
    } catch {
      releasesList.innerHTML = `
        <div class="card release-loading">
          No se pudieron cargar las notas en directo ahora mismo. Puedes consultarlas en
          <a href="https://github.com/Shiro32-Nexo32/SmartDrive/releases" target="_blank" rel="noopener" style="color:var(--accent);font-weight:700">GitHub Releases</a>.
        </div>
      `;
    }
  }

  renderTrack();
  loadReleases();
})();
