(() => {
  "use strict";

  const STORAGE_FAVS_KEY = "sigmaog_web_favorites_v1";
  const STORAGE_RECENT_KEY = "sigmaog_web_recent_v1";

  const STICKERS = [
    {
      id: "stk_sigma_boss",
      packId: "pack_real_desi_memes",
      packName: "Real Desi Memes Vol. 1",
      captionTop: "SIGMA MODE",
      captionBottom: "NO REPLY ONLY ATTITUDE",
      category: "memes",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-pulse",
      animLabel: "Neon Pulse",
      sfxKey: "vine_boom",
      sfxLabel: "Vine Boom SFX",
      file: "meme_smug_sigma_1795778957265.jpg"
    },
    {
      id: "stk_shocked_bro",
      packId: "pack_real_desi_memes",
      packName: "Real Desi Memes Vol. 1",
      captionTop: "KYA BOLTI PUBLIC",
      captionBottom: "FULL SHOCK HO GAYA",
      category: "memes",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-shake",
      animLabel: "Glitch Shake",
      sfxKey: "bruh",
      sfxLabel: "Bruh Drop SFX",
      file: "meme_shocked_bro_1795778955452.jpg"
    },
    {
      id: "stk_laughing_roast",
      packId: "pack_sigmaog_roast",
      packName: "Sigma Roast Factory",
      captionTop: "BHAI ROAST HO GAYA",
      captionBottom: "EMOTIONAL DAMAGE",
      category: "memes",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-bounce",
      animLabel: "Pop Bounce",
      sfxKey: "rimshot",
      sfxLabel: "Ba-Dum-Tss SFX",
      file: "meme_laughing_roast_1795778959721.jpg"
    },
    {
      id: "stk_moye_moye",
      packId: "pack_real_desi_memes",
      packName: "Real Desi Memes Vol. 1",
      captionTop: "MOYE MOYE",
      captionBottom: "SEEN PE CHHOD DIYA",
      category: "trending",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-shake",
      animLabel: "Dramatic Shake",
      sfxKey: "sad_moye",
      sfxLabel: "Sad Moye SFX",
      file: "meme_sad_moye_1795778958472.jpg"
    },
    {
      id: "stk_chai_uncle",
      packId: "pack_scene_kya_hai",
      packName: "Chai Vibes & Desi Swag",
      captionTop: "CHAI PE CHARCHA",
      captionBottom: "SUBAH HO GAYI BRO",
      category: "memes",
      trending: false,
      animated: true,
      voiced: true,
      animClass: "anim-bounce",
      animLabel: "Chill Bounce",
      sfxKey: "airhorn",
      sfxLabel: "Airhorn Hype",
      file: "meme_chai_uncle_1795778960553.jpg"
    },
    {
      id: "stk_cricket_six",
      packId: "pack_kya_bolti_public",
      packName: "Street Hype & Cricket",
      captionTop: "OUT OF THE PARK",
      captionBottom: "SIXER MOMENT",
      category: "trending",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-pulse",
      animLabel: "Hype Pulse",
      sfxKey: "airhorn",
      sfxLabel: "Stadium Airhorn",
      file: "meme_cricket_hype_1795778964339.jpg"
    },
    {
      id: "stk_biryani_boss",
      packId: "pack_scene_kya_hai",
      packName: "Chai Vibes & Desi Swag",
      captionTop: "BIRYANI FIRST",
      captionBottom: "BAKI BAAD MEIN",
      category: "memes",
      trending: true,
      animated: false,
      voiced: true,
      animClass: "anim-bounce",
      animLabel: "Boss Bounce",
      sfxKey: "dun_dun",
      sfxLabel: "Dramatic Sting",
      file: "meme_biryani_boss_1795778997048.jpg"
    },
    {
      id: "stk_paisa_barbaad",
      packId: "pack_sigmaog_roast",
      packName: "Sigma Roast Factory",
      captionTop: "PAISA BARBAAD",
      captionBottom: "MONTH END VIBES",
      category: "memes",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-shake",
      animLabel: "Wallet Shake",
      sfxKey: "scratch",
      sfxLabel: "Record Scratch",
      file: "meme_paisa_barbaad_1795779026934.jpg"
    }
  ];

  const REPO_SLUG = "sigmatrickspk-tech/SIGMAOG-WA-STICKERS";
  const DIRECT_APK_URL = "https://github.com/" + REPO_SLUG + "/releases/download/latest/SigmaOG-WA-Stickers.apk";
  const RELEASES_LATEST_URL = "https://github.com/" + REPO_SLUG + "/releases/latest";

  const PROMO_SLIDES = [
    {
      badge: "ANDROID APK READY",
      title: "Download SigmaOG WA Stickers — 1-Click WhatsApp Export",
      subtitle: "Photorealistic Desi memes, real audio SFX, live internet memes, and offline sticker packs.",
      ctaText: "Download APK",
      href: DIRECT_APK_URL,
      isDirectApk: true
    },
    {
      badge: "NEW IN APP",
      title: "Email & Password + Quick CAPTCHA Login (Zero OTP)",
      subtitle: "Sign in with Google for cloud sync or create an instant Email & Password account with a fun math CAPTCHA.",
      ctaText: "Explore Features",
      href: "#features"
    },
    {
      badge: "OFFLINE READY",
      title: "Sigma Face Download Status Bar & Recently Used Strip",
      subtitle: "Try tapping any sticker below to preview the Sigma Face gliding to 100% as it saves!",
      ctaText: "Try Preview",
      href: "#stickers"
    }
  ];

  let activeFilter = "all";
  let searchQuery = "";
  let favorites = loadStringSet(STORAGE_FAVS_KEY);
  let recentIds = loadStringList(STORAGE_RECENT_KEY);
  let currentModalSticker = null;
  let editorScale = 1.0;
  let editorText = "";
  let editorColor = "#FFFFFF";
  let editorPos = "bottom";
  let slideIndex = 0;
  let carouselTimer = null;
  let progressAnimFrame = null;
  let audioCtx = null;

  // Helpers
  function loadStringSet(key) {
    try {
      const parsed = JSON.parse(localStorage.getItem(key) || "[]");
      return new Set(Array.isArray(parsed) ? parsed.filter((v) => typeof v === "string") : []);
    } catch {
      return new Set();
    }
  }

  function loadStringList(key) {
    try {
      const parsed = JSON.parse(localStorage.getItem(key) || "[]");
      return Array.isArray(parsed) ? parsed.filter((v) => typeof v === "string").slice(0, 5) : [];
    } catch {
      return [];
    }
  }

  function saveFavorites() {
    try {
      localStorage.setItem(STORAGE_FAVS_KEY, JSON.stringify([...favorites]));
    } catch {
      // Ignore storage quota errors
    }
  }

  function recordRecent(stickerId) {
    recentIds = [stickerId, ...recentIds.filter((id) => id !== stickerId)].slice(0, 5);
    try {
      localStorage.setItem(STORAGE_RECENT_KEY, JSON.stringify(recentIds));
    } catch {
      // Ignore storage quota errors
    }
    renderRecentlyUsed();
  }

  function isSafeHttpsUrl(raw) {
    try {
      const parsed = new URL(raw);
      return parsed.protocol === "https:";
    } catch {
      return false;
    }
  }

  function bindAssetFallback(imgEl, filename) {
    imgEl.src = "assets/" + filename;
    imgEl.onerror = () => {
      if (!imgEl.dataset.triedFallback) {
        imgEl.dataset.triedFallback = "1";
        imgEl.src = "../app/src/main/res/drawable/" + filename;
      }
    };
  }

  function initStaticAssetFallbacks() {
    document.querySelectorAll(".js-asset-img").forEach((img) => {
      const applyFallback = () => {
        const fb = img.getAttribute("data-fallback");
        if (fb && !img.dataset.triedFallback) {
          img.dataset.triedFallback = "1";
          img.src = fb;
        }
      };
      img.addEventListener("error", applyFallback);
      if (img.complete && img.naturalWidth === 0) {
        applyFallback();
      }
    });
  }

  function showToast(message) {
    const toast = document.getElementById("toast");
    toast.textContent = message;
    toast.classList.remove("hidden");
    clearTimeout(toast._hideTimer);
    toast._hideTimer = setTimeout(() => {
      toast.classList.add("hidden");
    }, 2600);
  }

  // Wire all Download APK buttons directly to the verified GitHub Releases APK so download starts immediately
  function setupApkDownloadLinks() {
    const caption = document.getElementById("apkLinkCaption");
    const mirrorLink = document.getElementById("releasesMirrorLink");
    const buttons = Array.from(document.querySelectorAll(".js-apk-download"));

    const applyDirectApkHref = (url) => {
      buttons.forEach((btn) => {
        btn.href = url;
        btn.setAttribute("download", "SigmaOG-WA-Stickers.apk");
        btn.removeAttribute("target");
        btn.rel = "noopener noreferrer";
      });
    };

    applyDirectApkHref(DIRECT_APK_URL);
    if (mirrorLink) mirrorLink.href = RELEASES_LATEST_URL;

    buttons.forEach((btn) => {
      btn.addEventListener("click", () => {
        showToast("Starting SigmaOG-WA-Stickers.apk download...");
      });
    });

    // Optional live metadata refresh (file size & asset URL). Never overwrite working APK link if API is rate-limited.
    fetch("https://api.github.com/repos/" + REPO_SLUG + "/releases/latest", {
      headers: { Accept: "application/vnd.github+json" }
    })
      .then((res) => (res.ok ? res.json() : null))
      .then((release) => {
        const apkAsset = release && Array.isArray(release.assets)
          ? release.assets.find((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"))
          : null;

        if (apkAsset && isSafeHttpsUrl(apkAsset.browser_download_url)) {
          applyDirectApkHref(apkAsset.browser_download_url);
          const mb = typeof apkAsset.size === "number" ? (apkAsset.size / (1024 * 1024)).toFixed(1) : "37.8";
          if (caption) {
            caption.textContent = "Verified signed Android APK (" + mb + " MB) • Instant 1-tap download";
          }
        }
      })
      .catch(() => {
        // Keep DIRECT_APK_URL intact on offline/rate-limited networks
      });
  }

  // Auto-sliding carousel banner
  function setupCarousel() {
    const badgeEl = document.getElementById("carouselBadge");
    const titleEl = document.getElementById("carouselTitle");
    const subEl = document.getElementById("carouselSubtitle");
    const ctaEl = document.getElementById("carouselCta");
    const dotsEl = document.getElementById("carouselDots");
    const cardEl = document.getElementById("promoCarousel");

    function renderSlide(idx) {
      slideIndex = (idx + PROMO_SLIDES.length) % PROMO_SLIDES.length;
      const slide = PROMO_SLIDES[slideIndex];
      badgeEl.textContent = slide.badge;
      titleEl.textContent = slide.title;
      subEl.textContent = slide.subtitle;
      ctaEl.textContent = slide.ctaText;
      ctaEl.href = slide.href;
      if (slide.isDirectApk) {
        ctaEl.setAttribute("download", "SigmaOG-WA-Stickers.apk");
      } else {
        ctaEl.removeAttribute("download");
      }

      dotsEl.textContent = "";
      PROMO_SLIDES.forEach((_, i) => {
        const dot = document.createElement("button");
        dot.type = "button";
        dot.className = "carousel-dot" + (i === slideIndex ? " active" : "");
        dot.setAttribute("aria-label", "Go to slide " + (i + 1));
        dot.addEventListener("click", () => {
          renderSlide(i);
          restartAutoSlide();
        });
        dotsEl.appendChild(dot);
      });
    }

    function restartAutoSlide() {
      clearInterval(carouselTimer);
      carouselTimer = setInterval(() => renderSlide(slideIndex + 1), 4500);
    }

    ctaEl.addEventListener("click", (e) => {
      const slide = PROMO_SLIDES[slideIndex];
      if (slide && slide.href === "#stickers") {
        e.preventDefault();
        openStickerModal(STICKERS[0], true);
      } else if (slide && slide.isDirectApk) {
        showToast("Starting SigmaOG-WA-Stickers.apk download...");
      }
    });

    cardEl.addEventListener("mouseenter", () => clearInterval(carouselTimer));
    cardEl.addEventListener("mouseleave", restartAutoSlide);

    renderSlide(0);
    restartAutoSlide();
  }

  // Real Web Audio Meme SFX Synthesizer
  function playMemeSfx(sfxKey) {
    try {
      const AudioContextClass = window.AudioContext || window.webkitAudioContext;
      if (!AudioContextClass) {
        showToast("Audio playback unavailable in this browser.");
        return;
      }
      if (!audioCtx) audioCtx = new AudioContextClass();
      if (audioCtx.state === "suspended") audioCtx.resume();

      const now = audioCtx.currentTime;
      const master = audioCtx.createGain();
      master.gain.value = 0.35;
      master.connect(audioCtx.destination);

      if (sfxKey === "vine_boom") {
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = "sine";
        osc.frequency.setValueAtTime(145, now);
        osc.frequency.exponentialRampToValueAtTime(34, now + 0.55);
        gain.gain.setValueAtTime(1.0, now);
        gain.gain.exponentialRampToValueAtTime(0.001, now + 0.65);
        osc.connect(gain).connect(master);
        osc.start(now);
        osc.stop(now + 0.66);
      } else if (sfxKey === "airhorn") {
        [440, 554, 659].forEach((freq) => {
          const osc = audioCtx.createOscillator();
          const gain = audioCtx.createGain();
          osc.type = "sawtooth";
          osc.frequency.setValueAtTime(freq, now);
          gain.gain.setValueAtTime(0.28, now);
          gain.gain.setValueAtTime(0.01, now + 0.14);
          gain.gain.setValueAtTime(0.32, now + 0.18);
          gain.gain.exponentialRampToValueAtTime(0.001, now + 0.6);
          osc.connect(gain).connect(master);
          osc.start(now);
          osc.stop(now + 0.62);
        });
      } else if (sfxKey === "sad_moye") {
        const notes = [392, 370, 349, 311];
        notes.forEach((freq, idx) => {
          const osc = audioCtx.createOscillator();
          const gain = audioCtx.createGain();
          osc.type = "triangle";
          const start = now + idx * 0.17;
          osc.frequency.setValueAtTime(freq, start);
          osc.frequency.linearRampToValueAtTime(freq - 14, start + 0.16);
          gain.gain.setValueAtTime(0.55, start);
          gain.gain.exponentialRampToValueAtTime(0.001, start + 0.22);
          osc.connect(gain).connect(master);
          osc.start(start);
          osc.stop(start + 0.23);
        });
      } else if (sfxKey === "rimshot") {
        [0, 0.14, 0.3].forEach((offset, idx) => {
          const osc = audioCtx.createOscillator();
          const gain = audioCtx.createGain();
          osc.type = idx === 2 ? "sawtooth" : "triangle";
          osc.frequency.setValueAtTime(idx === 0 ? 190 : idx === 1 ? 130 : 880, now + offset);
          gain.gain.setValueAtTime(idx === 2 ? 0.28 : 0.7, now + offset);
          gain.gain.exponentialRampToValueAtTime(0.001, now + offset + (idx === 2 ? 0.4 : 0.12));
          osc.connect(gain).connect(master);
          osc.start(now + offset);
          osc.stop(now + offset + 0.42);
        });
      } else if (sfxKey === "dun_dun") {
        [155, 146, 138].forEach((freq, idx) => {
          const osc = audioCtx.createOscillator();
          const gain = audioCtx.createGain();
          osc.type = "sawtooth";
          const start = now + idx * 0.18;
          osc.frequency.setValueAtTime(freq, start);
          gain.gain.setValueAtTime(0.45, start);
          gain.gain.exponentialRampToValueAtTime(0.001, start + (idx === 2 ? 0.48 : 0.15));
          osc.connect(gain).connect(master);
          osc.start(start);
          osc.stop(start + 0.5);
        });
      } else {
        // Bruh / Record scratch sweep
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = "sawtooth";
        osc.frequency.setValueAtTime(220, now);
        osc.frequency.exponentialRampToValueAtTime(75, now + 0.36);
        gain.gain.setValueAtTime(0.55, now);
        gain.gain.exponentialRampToValueAtTime(0.001, now + 0.38);
        osc.connect(gain).connect(master);
        osc.start(now);
        osc.stop(now + 0.4);
      }
    } catch {
      showToast("Could not play sound preview.");
    }
  }

  // Rendering Stickers
  function getFilteredStickers() {
    const q = searchQuery.trim().toLowerCase();
    return STICKERS.filter((stk) => {
      const matchesFilter =
        activeFilter === "all" ||
        (activeFilter === "trending" && stk.trending) ||
        (activeFilter === "animated" && stk.animated) ||
        (activeFilter === "memes" && stk.category === "memes") ||
        (activeFilter === "voiced" && stk.voiced) ||
        (activeFilter === "favorites" && favorites.has(stk.id));

      const matchesQuery =
        !q ||
        stk.captionTop.toLowerCase().includes(q) ||
        stk.captionBottom.toLowerCase().includes(q) ||
        stk.packName.toLowerCase().includes(q) ||
        stk.sfxLabel.toLowerCase().includes(q);

      return matchesFilter && matchesQuery;
    });
  }

  function updateFavCountUI() {
    document.getElementById("favCountLabel").textContent = String(favorites.size);
  }

  function toggleFavorite(stickerId) {
    if (favorites.has(stickerId)) {
      favorites.delete(stickerId);
      showToast("Removed from Favorites");
    } else {
      favorites.add(stickerId);
      showToast("Saved to Favorites");
    }
    recordRecent(stickerId);
    saveFavorites();
    updateFavCountUI();
    renderStickerGrid();
    if (currentModalSticker && currentModalSticker.id === stickerId) {
      updateModalFavButton(stickerId);
    }
  }

  function renderRecentlyUsed() {
    const section = document.getElementById("recentlyUsedSection");
    const row = document.getElementById("recentlyUsedRow");
    const pill = document.getElementById("recentCountPill");

    const resolved = recentIds
      .map((id) => STICKERS.find((s) => s.id === id))
      .filter(Boolean);

    if (resolved.length === 0) {
      section.classList.add("hidden");
      return;
    }

    section.classList.remove("hidden");
    pill.textContent = resolved.length + " / 5";
    row.textContent = "";

    resolved.forEach((stk) => {
      const card = document.createElement("button");
      card.type = "button";
      card.className = "recent-mini-card";
      card.addEventListener("click", () => openStickerModal(stk));

      const img = document.createElement("img");
      img.alt = stk.captionTop;
      bindAssetFallback(img, stk.file);

      const label = document.createElement("span");
      label.textContent = stk.captionTop;

      card.append(img, label);
      row.appendChild(card);
    });
  }

  function renderStickerGrid() {
    const grid = document.getElementById("stickerGrid");
    const emptyBox = document.getElementById("emptyStateBox");
    const list = getFilteredStickers();

    grid.textContent = "";
    if (list.length === 0) {
      emptyBox.classList.remove("hidden");
      return;
    }
    emptyBox.classList.add("hidden");

    list.forEach((stk) => {
      const card = document.createElement("article");
      card.className = "sticker-card";
      card.tabIndex = 0;
      card.setAttribute("role", "button");
      card.setAttribute("aria-label", "Preview " + stk.captionTop);
      card.addEventListener("click", () => openStickerModal(stk));
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          openStickerModal(stk);
        }
      });

      const thumbWrap = document.createElement("div");
      thumbWrap.className = "sticker-thumb-wrap";

      const img = document.createElement("img");
      img.alt = stk.captionTop + " meme sticker";
      img.loading = "lazy";
      bindAssetFallback(img, stk.file);

      const capTop = document.createElement("div");
      capTop.className = "sticker-caption-top";
      capTop.textContent = stk.captionTop;

      const capBottom = document.createElement("div");
      capBottom.className = "sticker-caption-bottom";
      capBottom.textContent = stk.captionBottom;

      const isFav = favorites.has(stk.id);
      const favBtn = document.createElement("button");
      favBtn.type = "button";
      favBtn.className = "fav-heart-btn" + (isFav ? " favorited" : "");
      favBtn.textContent = isFav ? "\u2665" : "\u2661";
      favBtn.setAttribute("aria-label", isFav ? "Remove from favorites" : "Add to favorites");
      favBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        toggleFavorite(stk.id);
      });

      thumbWrap.append(img, capTop, capBottom, favBtn);

      const footer = document.createElement("div");
      footer.className = "sticker-card-footer";

      const metaCol = document.createElement("div");
      metaCol.style.minWidth = "0";

      const title = document.createElement("div");
      title.className = "sticker-card-title";
      title.textContent = stk.captionTop;

      const sub = document.createElement("div");
      sub.className = "sticker-card-meta";
      sub.textContent = stk.packName;

      metaCol.append(title, sub);

      const badge = document.createElement("span");
      badge.className = "sfx-mini-badge";
      badge.textContent = stk.sfxLabel.replace(" SFX", "");

      footer.append(metaCol, badge);
      card.append(thumbWrap, footer);
      grid.appendChild(card);
    });
  }

  // Modal + Sigma Face Progress Animation
  function setSigmaProgress(percent) {
    const clamped = Math.max(0, Math.min(100, percent));
    document.getElementById("sigmaProgressFill").style.width = clamped + "%";
    document.getElementById("sigmaProgressPct").textContent = Math.round(clamped) + "%";
    const thumb = document.getElementById("sigmaFaceThumb");
    thumb.style.left = "calc(" + clamped + "% - " + (clamped * 0.36).toFixed(2) + "px)";
  }

  function updateModalFavButton(stickerId) {
    const btn = document.getElementById("modalFavBtn");
    const isFav = favorites.has(stickerId);
    btn.textContent = isFav ? "\u2665" : "\u2661";
    btn.classList.toggle("favorited", isFav);
  }

  function openStickerModal(stk, autoPlaySfx = false) {
    currentModalSticker = stk;
    if (!stk.isExternalMeme) {
      recordRecent(stk.id);
    }

    document.getElementById("modalStickerTitle").textContent = stk.captionTop;
    document.getElementById("modalPackName").textContent = stk.packName;
    document.getElementById("modalCaptionTop").textContent = stk.captionTop;
    document.getElementById("modalCaptionBottom").textContent = stk.captionBottom || "";
    document.getElementById("modalSfxBadge").textContent = stk.sfxLabel;
    document.getElementById("modalAnimBadge").textContent = stk.animLabel;
    document.getElementById("modalCategoryBadge").textContent = stk.category.toUpperCase();

    const frame = document.getElementById("modalStickerFrame");
    frame.className = "modal-sticker-frame " + stk.animClass;

    const img = document.getElementById("modalStickerImg");
    delete img.dataset.triedFallback;
    if (stk.externalUrl && isSafeHttpsUrl(stk.externalUrl)) {
      img.onerror = () => {
        if (!img.dataset.triedFallback) {
          img.dataset.triedFallback = "1";
          bindAssetFallback(img, "meme_shocked_bro_1795778955452.jpg");
        }
      };
      img.src = stk.externalUrl;
    } else {
      bindAssetFallback(img, stk.file);
    }

    const favBtn = document.getElementById("modalFavBtn");
    favBtn.classList.toggle("hidden", Boolean(stk.isExternalMeme));
    if (!stk.isExternalMeme) {
      updateModalFavButton(stk.id);
    }

    cancelAnimationFrame(progressAnimFrame);
    setSigmaProgress(0);
    document.getElementById("sigmaProgressLabel").textContent = "Save Sticker Image (Offline Ready)";

    // Reset to Preview pane whenever opening a sticker
    document.getElementById("modalPreviewPane").classList.remove("hidden");
    document.getElementById("modalEditorPane").classList.add("hidden");

    const modalEl = document.getElementById("stickerModal");
    clearTimeout(modalEl._closeTimer);
    modalEl.classList.remove("hidden");
    requestAnimationFrame(() => modalEl.classList.add("modal-visible"));
    document.body.classList.add("modal-open");

    if (autoPlaySfx) {
      playMemeSfx(stk.sfxKey);
    }
  }

  function closeStickerModal() {
    cancelAnimationFrame(progressAnimFrame);
    const modalEl = document.getElementById("stickerModal");
    modalEl.classList.remove("modal-visible");
    document.body.classList.remove("modal-open");
    currentModalSticker = null;
    clearTimeout(modalEl._closeTimer);
    modalEl._closeTimer = setTimeout(() => {
      modalEl.classList.add("hidden");
    }, 220);
  }

  function runSigmaFaceDownload(stk) {
    cancelAnimationFrame(progressAnimFrame);
    const label = document.getElementById("sigmaProgressLabel");
    label.textContent = "Downloading with Sigma speed...";
    const start = performance.now();
    const durationMs = 1150;

    function tick(now) {
      const elapsed = now - start;
      const pct = Math.min(100, (elapsed / durationMs) * 100);
      setSigmaProgress(pct);
      if (pct < 100) {
        progressAnimFrame = requestAnimationFrame(tick);
      } else {
        label.textContent = "Saved 100% — Ready Offline!";
        playMemeSfx(stk.sfxKey);
        triggerBrowserImageDownload(stk);
        showToast("Saved '" + stk.captionTop + "' sticker!");
      }
    }
    progressAnimFrame = requestAnimationFrame(tick);
  }

  function triggerBrowserImageDownload(stk) {
    const imgEl = document.getElementById("modalStickerImg");
    const link = document.createElement("a");
    link.href = imgEl.currentSrc || imgEl.src;
    link.download = stk.id + ".jpg";
    document.body.appendChild(link);
    link.click();
    link.remove();
  }

  function renderEditorCanvas() {
    const canvas = document.getElementById("stickerEditorCanvas");
    const ctx = canvas.getContext("2d");
    const imgEl = document.getElementById("modalStickerImg");
    const size = canvas.width;

    ctx.clearRect(0, 0, size, size);
    const drawSide = Math.round(size * 0.9 * editorScale);
    const offset = Math.round((size - drawSide) / 2);

    ctx.save();
    const radius = Math.round(drawSide * 0.14);
    ctx.beginPath();
    ctx.roundRect(offset, offset, drawSide, drawSide, radius);
    ctx.clip();
    if (imgEl && imgEl.complete && imgEl.naturalWidth > 0) {
      ctx.drawImage(imgEl, offset, offset, drawSide, drawSide);
    } else {
      ctx.fillStyle = "#18212c";
      ctx.fillRect(offset, offset, drawSide, drawSide);
    }
    ctx.restore();

    const cleanText = editorText.trim().toUpperCase();
    if (cleanText) {
      ctx.font = "900 44px 'Outfit', system-ui, sans-serif";
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      const y = editorPos === "top" ? 62 : editorPos === "center" ? size / 2 : size - 64;
      ctx.lineWidth = 10;
      ctx.lineJoin = "round";
      ctx.strokeStyle = "#0B0E14";
      ctx.strokeText(cleanText, size / 2, y, size - 48);
      ctx.fillStyle = editorColor;
      ctx.fillText(cleanText, size / 2, y, size - 48);
    }
  }

  function renderStickerPreviewBlob(stk) {
    return new Promise((resolve) => {
      const imgEl = document.getElementById("modalStickerImg");
      if (!imgEl || !imgEl.complete || imgEl.naturalWidth === 0) {
        resolve(null);
        return;
      }
      try {
        const size = 512;
        const canvas = document.createElement("canvas");
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext("2d");
        const pad = 20;
        const drawSide = size - pad * 2;
        const radius = Math.round(drawSide * 0.14);

        ctx.save();
        ctx.beginPath();
        ctx.roundRect(pad, pad, drawSide, drawSide, radius);
        ctx.clip();
        ctx.drawImage(imgEl, pad, pad, drawSide, drawSide);
        ctx.restore();

        const drawCaption = (text, y, fill) => {
          const clean = (text || "").trim().toUpperCase();
          if (!clean) return;
          ctx.font = "900 38px 'Outfit', system-ui, sans-serif";
          ctx.textAlign = "center";
          ctx.textBaseline = "middle";
          ctx.lineWidth = 9;
          ctx.lineJoin = "round";
          ctx.strokeStyle = "#0B0E14";
          ctx.strokeText(clean, size / 2, y, size - 56);
          ctx.fillStyle = fill;
          ctx.fillText(clean, size / 2, y, size - 56);
        };

        drawCaption(stk.captionTop, 64, "#FFFFFF");
        drawCaption(stk.captionBottom, size - 64, "#FFB300");

        canvas.toBlob((blob) => resolve(blob || null), "image/png");
      } catch {
        resolve(null);
      }
    });
  }

  async function buildStickerShareFile(stk, customBlob) {
    const safeName = (stk.id || "sigmaog_sticker").replace(/[^a-z0-9_-]/gi, "_");

    if (customBlob instanceof Blob) {
      return new File([customBlob], safeName + "_edited.png", {
        type: customBlob.type || "image/png"
      });
    }

    // 1. Render crisp 512x512 PNG sticker with captions from the selected preview
    const renderedBlob = await renderStickerPreviewBlob(stk);
    if (renderedBlob) {
      return new File([renderedBlob], safeName + ".png", { type: "image/png" });
    }

    // 2. Fallback: fetch the raw sticker image bytes directly (works for CORS-enabled sources)
    const imgEl = document.getElementById("modalStickerImg");
    const srcUrl = (imgEl && (imgEl.currentSrc || imgEl.src)) || "";
    if (srcUrl) {
      try {
        const res = await fetch(srcUrl, { mode: "cors" });
        if (res.ok) {
          const blob = await res.blob();
          if (blob && blob.size > 0) {
            const mime = blob.type && blob.type.startsWith("image/") ? blob.type : "image/jpeg";
            const ext = mime.includes("png") ? "png" : mime.includes("webp") ? "webp" : "jpg";
            return new File([blob], safeName + "." + ext, { type: mime });
          }
        }
      } catch {
        // Cross-origin image host blocked raw byte fetch; fall back to link sharing below
      }
    }
    return null;
  }

  function launchWhatsAppDeepLink(messageText) {
    const encoded = encodeURIComponent(messageText);
    const deepLink = "whatsapp://send?text=" + encoded;
    const isMobile = /Android|iPhone|iPad|iPod/i.test(navigator.userAgent || "");

    window.location.href = deepLink;
    showToast("Opening WhatsApp...");

    // On desktop browsers where whatsapp:// protocol may not be registered, fall back to WhatsApp Web if tab stays active
    if (!isMobile) {
      setTimeout(() => {
        if (!document.hidden) {
          window.open("https://wa.me/?text=" + encoded, "_blank", "noopener,noreferrer");
        }
      }, 900);
    }
  }

  function buildOnlinePackUrl(stk) {
    const packId = (stk && stk.packId) ? stk.packId : "pack_real_desi_memes";
    return "https://sigmaog-wa-stickers.vercel.app/?pack=" + encodeURIComponent(packId);
  }

  async function copyOnlinePackLink(stk) {
    const url = buildOnlinePackUrl(stk);
    try {
      if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
        await navigator.clipboard.writeText(url);
        showToast("Pack link copied: " + url);
        return;
      }
    } catch {
      // Fallback below
    }
    const ta = document.createElement("textarea");
    ta.value = url;
    ta.style.position = "fixed";
    ta.style.opacity = "0";
    document.body.appendChild(ta);
    ta.select();
    try {
      document.execCommand("copy");
      showToast("Pack link copied: " + url);
    } catch {
      showToast("Pack link: " + url);
    }
    ta.remove();
  }

  async function shareStickerToWhatsApp(stk, customBlob, triggerBtn) {
    const caption = (editorText.trim() || stk.captionTop) + " — SigmaOG WA Stickers";
    const shareUrl = stk.externalUrl && isSafeHttpsUrl(stk.externalUrl) ? stk.externalUrl : buildOnlinePackUrl(stk);
    const shareMessage = caption + " " + shareUrl;
    const labelSpan = triggerBtn ? triggerBtn.querySelector("span") : null;
    const originalText = labelSpan ? labelSpan.textContent : (triggerBtn ? triggerBtn.textContent : "");

    if (triggerBtn) {
      triggerBtn.disabled = true;
      if (labelSpan) {
        labelSpan.textContent = "Preparing Sticker...";
      } else {
        triggerBtn.textContent = "Preparing Sticker...";
      }
    }

    try {
      if (typeof navigator.share === "function") {
        const imageFile = await buildStickerShareFile(stk, customBlob);

        if (imageFile && typeof navigator.canShare === "function" && navigator.canShare({ files: [imageFile] })) {
          await navigator.share({
            title: stk.captionTop,
            text: caption,
            files: [imageFile]
          });
          showToast("Sticker image shared!");
          return;
        }

        // Browser supports Web Share API but not file attachments — share sticker text + link
        await navigator.share({
          title: stk.captionTop,
          text: caption,
          url: shareUrl
        });
        showToast("Shared sticker!");
        return;
      }

      // Fallback when Web Share API is unavailable: direct WhatsApp deep link
      launchWhatsAppDeepLink(shareMessage);
    } catch (err) {
      if (err && err.name === "AbortError") {
        return;
      }
      launchWhatsAppDeepLink(shareMessage);
    } finally {
      if (triggerBtn) {
        triggerBtn.disabled = false;
        if (labelSpan) {
          labelSpan.textContent = originalText;
        } else {
          triggerBtn.textContent = originalText;
        }
      }
    }
  }

  function exportEditedCanvasBlob(callback) {
    const canvas = document.getElementById("stickerEditorCanvas");
    try {
      canvas.toBlob((blob) => callback(blob), "image/png");
    } catch {
      callback(null);
    }
  }

  // Live Internet Memes Feed (Safe DOM construction, HTTPS-only URLs)
  async function loadLiveInternetMemes() {
    const grid = document.getElementById("liveMemesGrid");
    grid.textContent = "";
    const loading = document.createElement("div");
    loading.className = "loading-placeholder";
    loading.textContent = "Fetching live trending memes...";
    grid.appendChild(loading);

    try {
      const response = await fetch("https://meme-api.com/gimme/memes/6");
      if (!response.ok) throw new Error("Feed unavailable");
      const data = await response.json();
      const memes = Array.isArray(data.memes) ? data.memes.filter((m) => !m.nsfw && isSafeHttpsUrl(m.url)) : [];

      grid.textContent = "";
      if (memes.length === 0) throw new Error("No safe memes returned");

      memes.slice(0, 6).forEach((meme, idx) => {
        const card = document.createElement("article");
        card.className = "live-meme-card";
        card.tabIndex = 0;
        card.setAttribute("role", "button");
        const memeTitle = typeof meme.title === "string" ? meme.title : "Viral Meme";
        const subreddit = typeof meme.subreddit === "string" ? meme.subreddit : "memes";
        card.setAttribute("aria-label", "Preview live meme " + memeTitle);

        const previewObj = {
          id: "live_meme_" + idx,
          packId: "pack_internet_real_memes",
          packName: "Live Web Feed • r/" + subreddit,
          captionTop: memeTitle.slice(0, 42).toUpperCase(),
          captionBottom: "LIVE INTERNET MEME",
          category: "live",
          animClass: "anim-pulse",
          animLabel: "Live Pulse",
          sfxKey: idx % 2 === 0 ? "vine_boom" : "airhorn",
          sfxLabel: idx % 2 === 0 ? "Vine Boom SFX" : "Airhorn Hype SFX",
          externalUrl: meme.url,
          isExternalMeme: true
        };

        card.addEventListener("click", () => openStickerModal(previewObj, true));
        card.addEventListener("keydown", (e) => {
          if (e.key === "Enter" || e.key === " ") {
            e.preventDefault();
            openStickerModal(previewObj, true);
          }
        });

        const img = document.createElement("img");
        img.src = meme.url;
        img.alt = memeTitle;
        img.loading = "lazy";

        const body = document.createElement("div");
        body.className = "live-meme-body";

        const title = document.createElement("div");
        title.className = "live-meme-title";
        title.textContent = memeTitle;

        const sub = document.createElement("div");
        sub.className = "live-meme-sub";
        const ups = typeof meme.ups === "number" ? meme.ups.toLocaleString() : "1k+";
        sub.textContent = "r/" + subreddit + " \u2022 " + ups + " upvotes \u2022 Tap to preview";

        body.append(title, sub);
        card.append(img, body);
        grid.appendChild(card);
      });
    } catch {
      grid.textContent = "";
      const fallback = document.createElement("div");
      fallback.className = "loading-placeholder";
      fallback.textContent = "Live meme feed paused right now — tap Refresh Live Feed or open the Android app for offline meme packs.";
      grid.appendChild(fallback);
    }
  }

  // Event Wiring
  function wireEvents() {
    const searchInput = document.getElementById("stickerSearchInput");
    const clearBtn = document.getElementById("clearSearchBtn");

    searchInput.addEventListener("input", () => {
      searchQuery = searchInput.value;
      clearBtn.classList.toggle("hidden", searchQuery.length === 0);
      renderStickerGrid();
    });

    clearBtn.addEventListener("click", () => {
      searchQuery = "";
      searchInput.value = "";
      clearBtn.classList.add("hidden");
      renderStickerGrid();
      searchInput.focus();
    });

    document.getElementById("categoryChipBar").addEventListener("click", (e) => {
      const btn = e.target.closest(".filter-chip");
      if (!btn) return;
      activeFilter = btn.dataset.filter || "all";
      document.querySelectorAll(".filter-chip").forEach((c) => c.classList.toggle("active", c === btn));
      renderStickerGrid();
    });

    document.getElementById("resetFiltersBtn").addEventListener("click", () => {
      activeFilter = "all";
      searchQuery = "";
      searchInput.value = "";
      clearBtn.classList.add("hidden");
      document.querySelectorAll(".filter-chip").forEach((c) => {
        c.classList.toggle("active", c.dataset.filter === "all");
      });
      renderStickerGrid();
    });

    document.getElementById("modalCloseBtn").addEventListener("click", closeStickerModal);
    document.getElementById("stickerModal").addEventListener("click", (e) => {
      if (e.target.id === "stickerModal") closeStickerModal();
    });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && currentModalSticker) closeStickerModal();
    });

    document.getElementById("modalFavBtn").addEventListener("click", () => {
      if (currentModalSticker) toggleFavorite(currentModalSticker.id);
    });

    document.getElementById("modalPlaySfxBtn").addEventListener("click", () => {
      if (currentModalSticker) {
        playMemeSfx(currentModalSticker.sfxKey);
        showToast("Playing " + currentModalSticker.sfxLabel);
      }
    });

    document.getElementById("modalSaveStickerBtn").addEventListener("click", () => {
      if (currentModalSticker) runSigmaFaceDownload(currentModalSticker);
    });

    const modalShareWhatsAppBtn = document.getElementById("modalShareWhatsAppBtn");
    if (modalShareWhatsAppBtn) {
      modalShareWhatsAppBtn.addEventListener("click", async () => {
        const stk = currentModalSticker;
        if (!stk) return;

        const caption = stk.captionTop + " — SigmaOG WA Stickers";
        const shareUrl = stk.externalUrl && isSafeHttpsUrl(stk.externalUrl) ? stk.externalUrl : buildOnlinePackUrl(stk);
        const shareMessage = caption + " " + shareUrl;
        const labelSpan = modalShareWhatsAppBtn.querySelector("span");
        const originalText = labelSpan ? labelSpan.textContent : modalShareWhatsAppBtn.textContent;

        modalShareWhatsAppBtn.disabled = true;
        if (labelSpan) labelSpan.textContent = "Preparing Sticker...";

        try {
          if (typeof navigator.share === "function") {
            const imageFile = await buildStickerShareFile(stk, null);
            if (imageFile && typeof navigator.canShare === "function" && navigator.canShare({ files: [imageFile] })) {
              await navigator.share({
                title: stk.captionTop,
                text: caption,
                files: [imageFile]
              });
              showToast("Sticker image shared!");
              return;
            }
            await navigator.share({
              title: stk.captionTop,
              text: caption,
              url: shareUrl
            });
            showToast("Shared sticker!");
          } else {
            launchWhatsAppDeepLink(shareMessage);
          }
        } catch (err) {
          if (err && err.name === "AbortError") {
            return;
          }
          launchWhatsAppDeepLink(shareMessage);
        } finally {
          modalShareWhatsAppBtn.disabled = false;
          if (labelSpan) labelSpan.textContent = originalText;
        }
      });
    }

    const modalCopyPackLinkBtn = document.getElementById("modalCopyPackLinkBtn");
    if (modalCopyPackLinkBtn) {
      modalCopyPackLinkBtn.addEventListener("click", () => {
        if (currentModalSticker) {
          copyOnlinePackLink(currentModalSticker);
        }
      });
    }

    document.getElementById("modalEditStickerBtn").addEventListener("click", () => {
      if (!currentModalSticker) return;
      editorScale = 1.0;
      editorText = "";
      editorColor = "#FFFFFF";
      editorPos = "bottom";
      document.getElementById("editorScaleSlider").value = "100";
      document.getElementById("editorScaleValue").textContent = "100%";
      document.getElementById("editorTextInput").value = "";
      document.querySelectorAll(".editor-pos-btn").forEach((b) => {
        b.classList.toggle("active", b.dataset.pos === "bottom");
      });
      document.querySelectorAll(".color-dot").forEach((c) => {
        c.classList.toggle("active", c.dataset.color === "#FFFFFF");
      });
      document.getElementById("modalPreviewPane").classList.add("hidden");
      document.getElementById("modalEditorPane").classList.remove("hidden");
      renderEditorCanvas();
    });

    document.getElementById("editorBackBtn").addEventListener("click", () => {
      document.getElementById("modalEditorPane").classList.add("hidden");
      document.getElementById("modalPreviewPane").classList.remove("hidden");
    });

    document.getElementById("editorScaleSlider").addEventListener("input", (e) => {
      const pct = Number(e.target.value) || 100;
      editorScale = pct / 100;
      document.getElementById("editorScaleValue").textContent = pct + "%";
      renderEditorCanvas();
    });

    document.getElementById("editorTextInput").addEventListener("input", (e) => {
      editorText = e.target.value;
      renderEditorCanvas();
    });

    document.getElementById("editorPosGroup").addEventListener("click", (e) => {
      const btn = e.target.closest(".editor-pos-btn");
      if (!btn) return;
      editorPos = btn.dataset.pos || "bottom";
      document.querySelectorAll(".editor-pos-btn").forEach((b) => b.classList.toggle("active", b === btn));
      renderEditorCanvas();
    });

    document.getElementById("editorColorGroup").addEventListener("click", (e) => {
      const dot = e.target.closest(".color-dot");
      if (!dot) return;
      editorColor = dot.dataset.color || "#FFFFFF";
      document.querySelectorAll(".color-dot").forEach((d) => d.classList.toggle("active", d === dot));
      renderEditorCanvas();
    });

    document.getElementById("editorExportBtn").addEventListener("click", () => {
      if (!currentModalSticker) return;
      const stk = currentModalSticker;
      exportEditedCanvasBlob((blob) => {
        if (!blob) {
          triggerBrowserImageDownload(stk);
          showToast("Exported sticker image!");
          return;
        }
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = stk.id + "_edited.png";
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        showToast("Exported edited sticker!");
      });
    });

    const editorShareBtn = document.getElementById("editorShareBtn");
    editorShareBtn.addEventListener("click", () => {
      if (!currentModalSticker) return;
      const stk = currentModalSticker;
      exportEditedCanvasBlob((blob) => shareStickerToWhatsApp(stk, blob, editorShareBtn));
    });

    document.getElementById("modalGetAppBtn").addEventListener("click", () => {
      closeStickerModal();
    });

    const heroTopChip = document.getElementById("heroTopStickerPreviewBtn");
    const heroPreviewFrame = document.getElementById("heroPreviewFrame");
    const openTopHeroSticker = (e) => {
      if (e) e.stopPropagation();
      openStickerModal(STICKERS[0], true);
    };
    if (heroTopChip) {
      heroTopChip.addEventListener("click", openTopHeroSticker);
    }
    if (heroPreviewFrame) {
      heroPreviewFrame.addEventListener("click", () => openStickerModal(STICKERS[0], true));
      heroPreviewFrame.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          openStickerModal(STICKERS[0], true);
        }
      });
    }

    document.getElementById("refreshLiveMemesBtn").addEventListener("click", loadLiveInternetMemes);
  }

  function handleIncomingPackQueryParam() {
    try {
      const params = new URLSearchParams(window.location.search);
      const packParam = (params.get("pack") || "").trim();
      if (!packParam) return;

      if (packParam === "pack_internet_real_memes") {
        const liveSection = document.getElementById("live-memes");
        if (liveSection) liveSection.scrollIntoView({ behavior: "smooth" });
        showToast("Showing Live Internet Memes pack — open Android app for 1-click WhatsApp import!");
        return;
      }

      const matched = STICKERS.find((s) => s.packId === packParam) || STICKERS[0];
      if (matched) {
        const stickersSection = document.getElementById("stickers");
        if (stickersSection) stickersSection.scrollIntoView({ behavior: "smooth" });
        openStickerModal(matched, false);
        showToast("Opened '" + matched.packName + "' online pack!");
      }
    } catch {
      // Ignore malformed query string
    }
  }

  // Boot
  initStaticAssetFallbacks();
  setupApkDownloadLinks();
  setupCarousel();
  wireEvents();
  updateFavCountUI();
  renderRecentlyUsed();
  renderStickerGrid();
  loadLiveInternetMemes();
  handleIncomingPackQueryParam();
})();
