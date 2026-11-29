(() => {
  "use strict";

  const STORAGE_SEEN_UPDATE_VERSION_KEY = "sigmaog_seen_floating_update_version";
  const STORAGE_LAST_MIRROR_KEY = "sigmaog_selected_apk_mirror_v1";
  const STORAGE_RELEASE_META_KEY = "sigmaog_cached_release_meta_v1";
  const SITE_APP_VERSION = "OG1.1.4";
  const GITHUB_REPO = "sigmatrickspk-tech/SIGMAOG-WA-STICKERS";

  const PRIMARY_GITHUB_APK_URL = `https://github.com/${GITHUB_REPO}/releases/download/latest/SigmaOG-WA-Stickers.apk`;
  const CDN_MIRROR_APK_URL = `https://ghfast.top/${PRIMARY_GITHUB_APK_URL}`;
  const GITHUB_RELEASES_PAGE_URL = `https://github.com/${GITHUB_REPO}/releases/latest`;

  const MIRRORS = {
    "github-primary": {
      id: "github-primary",
      label: "GitHub Direct (Primary)",
      url: PRIMARY_GITHUB_APK_URL,
      probeUrl: `https://api.github.com/repos/${GITHUB_REPO}/releases/latest`,
      isDirectApk: true
    },
    "ghfast-cdn": {
      id: "ghfast-cdn",
      label: "Fast CDN Mirror (Failover)",
      url: CDN_MIRROR_APK_URL,
      probeUrl: CDN_MIRROR_APK_URL,
      isDirectApk: true
    },
    "github-releases-page": {
      id: "github-releases-page",
      label: "GitHub Releases Page",
      url: GITHUB_RELEASES_PAGE_URL,
      probeUrl: GITHUB_RELEASES_PAGE_URL,
      isDirectApk: false
    }
  };

  const CAROUSEL_SLIDES = [
    {
      badge: "LATEST APK RELEASE",
      title: `SigmaOG WA Stickers ${SITE_APP_VERSION} for Android`,
      subtitle: "All-Stickers Mega Pack, real online & installed-app sticker auto-sync, Photo-to-Cartoon AI Studio, borderless stickers & Light/Dark themes.",
      ctaText: "Get APK"
    },
    {
      badge: "ALL-IN-ONE MEGA PACK",
      title: "Every Sticker Automatically Synced Into One Pack",
      subtitle: "New online drops, avatar packs & imports automatically join the All-Stickers Mega Pack for 1-tap WhatsApp export inside the Android app.",
      ctaText: "Download APK"
    },
    {
      badge: "CARTOON AI STUDIO",
      title: "Turn Photos Into Borderless Cartoon Stickers",
      subtitle: "Pick from 8 cartoon & anime styles, customize text color, size & placement, and add directly to WhatsApp from the app.",
      ctaText: "Install App"
    }
  ];

  // =========================================================================
  // Hidden Admin-Only Performance Monitoring Utility (tracks success rates,
  // latency, P95, and bottlenecks across asset/mirror/metadata fetches)
  // =========================================================================
  const perfMonitor = {
    logs: [],
    maxLogs: 40,
    isAdminVisible: false,

    record(source, url, success, latencyMs, statusCode = 0, note = "") {
      const entry = {
        source,
        url,
        success: Boolean(success),
        latencyMs: Math.max(0, Math.round(latencyMs)),
        statusCode,
        note,
        time: new Date().toLocaleTimeString([], { hour12: false })
      };
      this.logs.unshift(entry);
      if (this.logs.length > this.maxLogs) this.logs.pop();
      if (this.isAdminVisible) this.render();
    },

    getSnapshot() {
      const total = this.logs.length;
      const successes = this.logs.filter((l) => l.success).length;
      const successRate = total ? Math.round((successes / total) * 100) : 100;
      const latencies = this.logs.map((l) => l.latencyMs).sort((a, b) => a - b);
      const avgMs = total ? Math.round(latencies.reduce((a, b) => a + b, 0) / total) : 0;
      const p95Ms = total ? latencies[Math.min(latencies.length - 1, Math.floor(latencies.length * 0.95))] : 0;

      // Identify slowest or failing source
      const bySource = {};
      for (const l of this.logs) {
        if (!bySource[l.source]) bySource[l.source] = { total: 0, fail: 0, sumMs: 0 };
        bySource[l.source].total += 1;
        if (!l.success) bySource[l.source].fail += 1;
        bySource[l.source].sumMs += l.latencyMs;
      }

      let bottleneck = "All fetches healthy — no bottlenecks detected.";
      let worstScore = -1;
      for (const [src, stat] of Object.entries(bySource)) {
        const failRate = stat.fail / stat.total;
        const avg = Math.round(stat.sumMs / stat.total);
        const score = failRate * 5000 + avg;
        if ((failRate > 0.25 || avg > 1200) && score > worstScore) {
          worstScore = score;
          bottleneck = `Bottleneck detected: ${src} (${Math.round((1 - failRate) * 100)}% ok, avg ${avg}ms)`;
        }
      }
      return { total, successes, successRate, avgMs, p95Ms, bottleneck };
    },

    reset() {
      this.logs = [];
      this.render();
    },

    openAdminView() {
      this.isAdminVisible = true;
      const drawer = document.getElementById("adminPerfDrawer");
      if (drawer) drawer.classList.remove("hidden");
      this.render();
    },

    closeAdminView() {
      this.isAdminVisible = false;
      const drawer = document.getElementById("adminPerfDrawer");
      if (drawer) drawer.classList.add("hidden");
    },

    render() {
      const kpis = document.getElementById("adminPerfKpis");
      const bottleneckEl = document.getElementById("adminPerfBottleneck");
      const logsEl = document.getElementById("adminPerfLogs");
      if (!kpis || !bottleneckEl || !logsEl) return;

      const snap = this.getSnapshot();
      kpis.innerHTML = `
        <div class="admin-kpi"><span>Success</span><strong>${snap.successRate}%</strong></div>
        <div class="admin-kpi"><span>Avg Latency</span><strong>${snap.avgMs} ms</strong></div>
        <div class="admin-kpi"><span>P95 Latency</span><strong>${snap.p95Ms} ms</strong></div>
        <div class="admin-kpi"><span>Attempts</span><strong>${snap.total}</strong></div>
      `;
      bottleneckEl.textContent = snap.bottleneck;

      if (!this.logs.length) {
        logsEl.innerHTML = `<div class="admin-log-empty">No download or mirror telemetry recorded yet.</div>`;
        return;
      }

      logsEl.innerHTML = this.logs
        .slice(0, 12)
        .map(
          (l) => `
          <div class="admin-log-row ${l.success ? "log-ok" : "log-fail"}">
            <span class="log-badge">${l.success ? "OK" : "FAIL"}</span>
            <span class="log-src">${l.source}</span>
            <span class="log-ms">${l.latencyMs}ms</span>
            <span class="log-time">${l.time}</span>
          </div>`
        )
        .join("");
    }
  };

  // Expose strictly for hidden admin inspection
  window.__sigmaPerf = perfMonitor;

  let activeSlideIndex = 0;
  let carouselTimer = null;
  let toastTimer = null;
  let activeMirrorId = "github-primary";
  let livePrimaryApkUrl = PRIMARY_GITHUB_APK_URL;

  function showToast(message) {
    const toast = document.getElementById("toast");
    if (!toast) return;
    toast.textContent = message;
    toast.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      toast.classList.add("hidden");
    }, 3400);
  }

  function applySelectedMirror(mirrorId, silent = false) {
    const mirror = MIRRORS[mirrorId] || MIRRORS["github-primary"];
    activeMirrorId = mirror.id;

    const targetUrl =
      mirror.id === "github-primary"
        ? livePrimaryApkUrl
        : mirror.id === "ghfast-cdn"
          ? `https://ghfast.top/${livePrimaryApkUrl}`
          : GITHUB_RELEASES_PAGE_URL;

    document.querySelectorAll("a.js-apk-download").forEach((el) => {
      el.setAttribute("href", targetUrl);
      if (mirror.isDirectApk) {
        el.setAttribute("download", "SigmaOG-WA-Stickers.apk");
        el.removeAttribute("target");
      } else {
        el.removeAttribute("download");
        el.setAttribute("target", "_blank");
      }
    });

    document.querySelectorAll(".mirror-btn").forEach((btn) => {
      const isSelected = btn.getAttribute("data-mirror-id") === mirror.id;
      btn.classList.toggle("active", isSelected);
      btn.setAttribute("aria-checked", isSelected ? "true" : "false");
    });

    try {
      localStorage.setItem(STORAGE_LAST_MIRROR_KEY, mirror.id);
    } catch (_) {}

    if (!silent) {
      showToast(`Download mirror set to ${mirror.label}`);
    }
  }

  function setMirrorStatusUI(mirrorId, state, metaText) {
    const dot = document.querySelector(`[data-dot-for="${mirrorId}"]`);
    const meta = document.querySelector(`[data-meta-for="${mirrorId}"]`);
    if (dot) {
      dot.classList.remove("status-checking", "status-ok", "status-fail");
      dot.classList.add(`status-${state}`);
    }
    if (meta && metaText) {
      meta.textContent = metaText;
    }
  }

  async function probeWithTimeout(url, options = {}, timeoutMs = 6000) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    const start = performance.now();
    try {
      const res = await fetch(url, { ...options, signal: controller.signal });
      const latency = performance.now() - start;
      clearTimeout(timer);
      return { ok: res.ok || res.type === "opaque", status: res.status || 200, latency, res };
    } catch (err) {
      const latency = performance.now() - start;
      clearTimeout(timer);
      return { ok: false, status: 0, latency, error: err };
    }
  }

  async function checkMirrorsAndAutoFailover(manualTrigger = false) {
    const summaryEl = document.getElementById("mirrorHealthSummary");
    const failoverAlert = document.getElementById("mirrorFailoverAlert");

    if (!navigator.onLine) {
      if (summaryEl) summaryEl.textContent = "Offline Mode — Showing cached mirror links.";
      setMirrorStatusUI("github-primary", "checking", "Cached link • Reconnect to download APK");
      setMirrorStatusUI("ghfast-cdn", "checking", "Cached failover mirror • Ready when online");
      return;
    }

    if (summaryEl) summaryEl.textContent = "Probing GitHub primary & failover mirrors...";
    setMirrorStatusUI("github-primary", "checking", "Official Release CDN • Checking...");
    setMirrorStatusUI("ghfast-cdn", "checking", "Accelerated APK Proxy • Checking...");

    // 1. Check Primary GitHub Releases API + resolve latest APK asset
    const primaryProbe = await probeWithTimeout(
      MIRRORS["github-primary"].probeUrl,
      { headers: { Accept: "application/vnd.github+json" } },
      6000
    );

    let primaryHealthy = false;
    if (primaryProbe.ok && primaryProbe.res && primaryProbe.res.ok) {
      try {
        const release = await primaryProbe.res.json();
        const apkAsset = Array.isArray(release.assets)
          ? release.assets.find((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"))
          : null;

        livePrimaryApkUrl = (apkAsset && apkAsset.browser_download_url) || PRIMARY_GITHUB_APK_URL;
        const versionTag = release.tag_name || SITE_APP_VERSION;
        const sizeMb = apkAsset && apkAsset.size ? (apkAsset.size / (1024 * 1024)).toFixed(1) : null;
        primaryHealthy = true;

        try {
          localStorage.setItem(
            STORAGE_RELEASE_META_KEY,
            JSON.stringify({ downloadUrl: livePrimaryApkUrl, versionTag, sizeMb, updatedAt: Date.now() })
          );
        } catch (_) {}

        updateReleaseCaption(versionTag, sizeMb);
      } catch (_) {
        primaryHealthy = false;
      }
    }

    perfMonitor.record(
      "GitHub Primary Mirror",
      MIRRORS["github-primary"].probeUrl,
      primaryHealthy,
      primaryProbe.latency,
      primaryProbe.status
    );

    if (primaryHealthy) {
      setMirrorStatusUI(
        "github-primary",
        "ok",
        `Healthy (${Math.round(primaryProbe.latency)}ms) • Official GitHub APK`
      );
      setMirrorStatusUI("ghfast-cdn", "ok", "Standby Fast CDN Mirror • Ready");
      if (failoverAlert) failoverAlert.classList.add("hidden");
      if (summaryEl) summaryEl.textContent = `Primary GitHub link healthy (${Math.round(primaryProbe.latency)}ms).`;
      applySelectedMirror(activeMirrorId, true);
      if (manualTrigger) showToast("Primary GitHub mirror is healthy.");
      return;
    }

    // 2. Primary failed -> probe Fast CDN Mirror and auto-failover!
    setMirrorStatusUI("github-primary", "fail", `Unreachable (${Math.round(primaryProbe.latency)}ms)`);

    const cdnProbe = await probeWithTimeout(
      `https://ghfast.top/${livePrimaryApkUrl}`,
      { method: "HEAD", mode: "no-cors" },
      6000
    );
    perfMonitor.record("Fast CDN Mirror", `https://ghfast.top/${livePrimaryApkUrl}`, cdnProbe.ok, cdnProbe.latency, cdnProbe.status);

    if (failoverAlert) failoverAlert.classList.remove("hidden");

    if (cdnProbe.ok) {
      setMirrorStatusUI("ghfast-cdn", "ok", `Active Failover (${Math.round(cdnProbe.latency)}ms) • Fast CDN`);
      if (summaryEl) summaryEl.textContent = "Primary GitHub unreachable — Auto-switched to Fast CDN Mirror.";
      applySelectedMirror("ghfast-cdn", true);
      showToast("Primary GitHub link failed — switched to Fast CDN Mirror.");
    } else {
      setMirrorStatusUI("ghfast-cdn", "fail", "CDN Mirror busy — Use Releases Page");
      if (summaryEl) summaryEl.textContent = "Direct links blocked — Switched to GitHub Releases Page.";
      applySelectedMirror("github-releases-page", true);
      showToast("Switched download button to GitHub Releases page.");
    }
  }

  function updateReleaseCaption(versionTag, sizeMb) {
    const caption = document.getElementById("apkLinkCaption");
    if (caption && sizeMb) {
      caption.textContent = `Verified signed Android APK (${sizeMb} MB • ${versionTag}) • Instant 1-tap download`;
    }
  }

  function restoreCachedReleaseMeta() {
    try {
      const raw = localStorage.getItem(STORAGE_RELEASE_META_KEY);
      if (raw) {
        const cached = JSON.parse(raw);
        if (cached && cached.downloadUrl) {
          livePrimaryApkUrl = cached.downloadUrl;
          updateReleaseCaption(cached.versionTag || SITE_APP_VERSION, cached.sizeMb || null);
        }
      }
      const savedMirror = localStorage.getItem(STORAGE_LAST_MIRROR_KEY);
      if (savedMirror && MIRRORS[savedMirror]) {
        activeMirrorId = savedMirror;
      }
    } catch (_) {}
    applySelectedMirror(activeMirrorId, true);
  }

  function setupMirrorSelector() {
    document.querySelectorAll(".mirror-btn").forEach((btn) => {
      btn.addEventListener("click", () => {
        const id = btn.getAttribute("data-mirror-id");
        if (id && MIRRORS[id]) {
          applySelectedMirror(id, false);
        }
      });
    });

    const recheckBtn = document.getElementById("recheckMirrorsBtn");
    if (recheckBtn) {
      recheckBtn.addEventListener("click", () => checkMirrorsAndAutoFailover(true));
    }
  }

  function setupImageFallbacksAndPerf() {
    document.querySelectorAll("img.js-asset-img").forEach((img) => {
      const start = performance.now();
      img.addEventListener("load", () => {
        perfMonitor.record("Sticker Gallery Asset", img.currentSrc || img.src, true, performance.now() - start, 200);
      });
      img.addEventListener("error", () => {
        perfMonitor.record("Sticker Gallery Asset", img.src, false, performance.now() - start, 0, "fallback triggered");
        const fallback = img.getAttribute("data-fallback");
        if (fallback && img.getAttribute("src") !== fallback) {
          img.setAttribute("src", fallback);
        }
      });
    });
  }

  function renderCarouselSlide(index) {
    const slide = CAROUSEL_SLIDES[index % CAROUSEL_SLIDES.length];
    const badge = document.getElementById("carouselBadge");
    const title = document.getElementById("carouselTitle");
    const subtitle = document.getElementById("carouselSubtitle");
    const cta = document.getElementById("carouselCta");
    const dotsWrap = document.getElementById("carouselDots");

    if (badge) badge.textContent = slide.badge;
    if (title) title.textContent = slide.title;
    if (subtitle) subtitle.textContent = slide.subtitle;
    if (cta) cta.textContent = slide.ctaText;

    if (dotsWrap) {
      dotsWrap.innerHTML = "";
      CAROUSEL_SLIDES.forEach((_, idx) => {
        const dot = document.createElement("button");
        dot.type = "button";
        dot.className = `carousel-dot${idx === activeSlideIndex ? " active" : ""}`;
        dot.setAttribute("aria-label", `Slide ${idx + 1}`);
        dot.addEventListener("click", () => {
          activeSlideIndex = idx;
          renderCarouselSlide(activeSlideIndex);
          restartCarouselTimer();
        });
        dotsWrap.appendChild(dot);
      });
    }
  }

  function restartCarouselTimer() {
    clearInterval(carouselTimer);
    carouselTimer = setInterval(() => {
      activeSlideIndex = (activeSlideIndex + 1) % CAROUSEL_SLIDES.length;
      renderCarouselSlide(activeSlideIndex);
    }, 5500);
  }

  function bindApkDownloadFeedback() {
    document.querySelectorAll("a.js-apk-download").forEach((link) => {
      link.addEventListener("click", () => {
        const activeMirror = MIRRORS[activeMirrorId] || MIRRORS["github-primary"];
        perfMonitor.record("APK Download Click", link.href, navigator.onLine, 0, navigator.onLine ? 200 : 0, activeMirror.label);
        if (!navigator.onLine) {
          showToast("You are offline — reconnect to download SigmaOG-WA-Stickers.apk.");
        } else {
          showToast(`Starting APK download via ${activeMirror.label}...`);
        }
      });
    });
  }

  function setupFloatingUpdateBanner() {
    const panel = document.getElementById("floatingUpdateNotif");
    const reopenPill = document.getElementById("floatingUpdateReopenPill");
    const closeBtn = document.getElementById("floatingUpdateCloseBtn");
    const laterBtn = document.getElementById("floatingUpdateLaterBtn");
    if (!panel || !reopenPill) return;

    const dismiss = () => {
      panel.classList.add("hidden");
      reopenPill.classList.remove("hidden");
      try {
        localStorage.setItem(STORAGE_SEEN_UPDATE_VERSION_KEY, SITE_APP_VERSION);
      } catch (_) {}
    };

    if (closeBtn) closeBtn.addEventListener("click", dismiss);
    if (laterBtn) laterBtn.addEventListener("click", dismiss);
    reopenPill.addEventListener("click", () => {
      reopenPill.classList.add("hidden");
      panel.classList.remove("hidden");
    });

    let seenVersion = "";
    try {
      seenVersion = localStorage.getItem(STORAGE_SEEN_UPDATE_VERSION_KEY) || "";
    } catch (_) {}

    if (seenVersion === SITE_APP_VERSION) {
      reopenPill.classList.remove("hidden");
    } else {
      setTimeout(() => {
        panel.classList.remove("hidden");
      }, 1100);
    }
  }

  function setupOfflineAndServiceWorker() {
    const banner = document.getElementById("offlineStatusBanner");
    const swPill = document.getElementById("swCacheStatusPill");

    const syncOnlineStatus = () => {
      const offline = !navigator.onLine;
      if (banner) banner.classList.toggle("hidden", !offline);
      if (!offline) {
        checkMirrorsAndAutoFailover(false);
      }
    };

    window.addEventListener("online", syncOnlineStatus);
    window.addEventListener("offline", syncOnlineStatus);
    syncOnlineStatus();

    if ("serviceWorker" in navigator) {
      navigator.serviceWorker
        .register("./sw.js")
        .then(() => {
          if (swPill) swPill.textContent = "Offline Ready • Gallery & Mirrors Cached";
        })
        .catch(() => {
          if (swPill) swPill.textContent = "Direct Download Ready";
        });
    } else if (swPill) {
      swPill.textContent = "Direct Download Ready";
    }
  }

  function setupHiddenAdminPerfTriggers() {
    const closeBtn = document.getElementById("adminPerfCloseBtn");
    const resetBtn = document.getElementById("adminPerfResetBtn");
    const footerBrand = document.getElementById("footerBrandTrigger");

    if (closeBtn) closeBtn.addEventListener("click", () => perfMonitor.closeAdminView());
    if (resetBtn) resetBtn.addEventListener("click", () => perfMonitor.reset());

    // 1. URL query trigger: ?adminPerf=1
    try {
      const params = new URLSearchParams(window.location.search);
      if (params.get("adminPerf") === "1") {
        perfMonitor.openAdminView();
      }
    } catch (_) {}

    // 2. Keyboard shortcut: Ctrl+Shift+P
    window.addEventListener("keydown", (e) => {
      if (e.ctrlKey && e.shiftKey && e.key.toLowerCase() === "p") {
        e.preventDefault();
        if (perfMonitor.isAdminVisible) perfMonitor.closeAdminView();
        else perfMonitor.openAdminView();
      }
    });

    // 3. 5 rapid taps on footer brand
    if (footerBrand) {
      let taps = 0;
      let tapTimer = null;
      footerBrand.addEventListener("click", () => {
        taps += 1;
        clearTimeout(tapTimer);
        if (taps >= 5) {
          taps = 0;
          perfMonitor.openAdminView();
          showToast("Hidden Admin Performance Monitor opened.");
        } else {
          tapTimer = setTimeout(() => {
            taps = 0;
          }, 1600);
        }
      });
    }
  }

  document.addEventListener("DOMContentLoaded", () => {
    restoreCachedReleaseMeta();
    setupImageFallbacksAndPerf();
    renderCarouselSlide(0);
    restartCarouselTimer();
    setupMirrorSelector();
    bindApkDownloadFeedback();
    setupFloatingUpdateBanner();
    setupHiddenAdminPerfTriggers();
    setupOfflineAndServiceWorker();
    checkMirrorsAndAutoFailover(false);
  });
})();
