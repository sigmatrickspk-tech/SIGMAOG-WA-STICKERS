(() => {
  "use strict";

  const STORAGE_FAVS_KEY = "sigmaog_web_favorites_v1";
  const STORAGE_RECENT_KEY = "sigmaog_web_recent_v1";
  const STORAGE_SEEN_UPDATE_VERSION_KEY = "sigmaog_seen_floating_update_version";
  const STORAGE_CLAIMED_WEB_PACK_KEY = "sigmaog_web_claimed_pack_v1";
  const COOKIE_CLAIMED_WEB_PACK_NAME = "sigmaog_claimed_pack";
  const STORAGE_ADDED_WEB_PACKS_KEY = "sigmaog_web_added_packs_v1";
  const STORAGE_PROMO_UNLOCK_KEY = "sigmaog_web_promo_unlocked_v1";
  const COOKIE_PROMO_UNLOCK_NAME = "sigmaog_promo_pro";
  const PROMO_UNLOCK_CODE = "SIGMAOGPRO";
  const SITE_APP_VERSION = "OG1.1.3";
  const PACK_PUBLISHER_BRAND = "made by SIGMA OG 1 \u2022 SigmaOG WA Stickers";
  const ANDROID_APP_PACKAGE = "com.aistudio.sigmaogstickers.k7m2x9";

  const WEB_STICKER_PACKS = [
    {
      id: "pack_daily_greetings_chat",
      name: "Daily Greetings & Chat",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Daily Chat",
      badgeText: "NEW OG1.1.3",
      description: "Everyday WhatsApp greetings: Assalamualaikum, Walaikum Assalam, I Love You, Hy, Good, OK, Sad, Crying & Laughing!",
      trayEmoji: "\uD83D\uDC4B",
      trayColor: "#25D366",
      stickers: [
        { emoji: "\uD83E\uDD32", captionTop: "ASSALAMUALAIKUM", captionBottom: "PEACE BE UPON YOU", emotionBadge: "SALAAM", accentColor: "#25D366", sfxKey: "vine_boom", sfxLabel: "Peace Chime" },
        { emoji: "\uD83D\uDE4F", captionTop: "WALAIKUM ASSALAM", captionBottom: "KHAIR MUBARAK", emotionBadge: "REPLY", accentColor: "#00E5FF", sfxKey: "vine_boom", sfxLabel: "Warm Reply" },
        { emoji: "\u2764\uFE0F", captionTop: "I LOVE YOU", captionBottom: "ALWAYS & FOREVER", emotionBadge: "LOVE", accentColor: "#FF3B8D", sfxKey: "airhorn", sfxLabel: "Love Pop" },
        { emoji: "\uD83D\uDC4B", captionTop: "HY!", captionBottom: "KYA HAAL HAI?", emotionBadge: "HELLO", accentColor: "#FFB300", sfxKey: "rimshot", sfxLabel: "Hey Pop" },
        { emoji: "\uD83D\uDC4D", captionTop: "GOOD", captionBottom: "AWESOME JOB!", emotionBadge: "GOOD", accentColor: "#25D366", sfxKey: "airhorn", sfxLabel: "Hype" },
        { emoji: "\uD83D\uDC4C", captionTop: "OK", captionBottom: "DONE DEAL", emotionBadge: "OK", accentColor: "#00E5FF", sfxKey: "bruh", sfxLabel: "Confirm" },
        { emoji: "\uD83D\uDE22", captionTop: "SAD", captionBottom: "NOT IN MOOD", emotionBadge: "SAD", accentColor: "#5C9CFF", sfxKey: "sad_moye", sfxLabel: "Sad Moye" },
        { emoji: "\uD83D\uDE2D", captionTop: "CRYING", captionBottom: "DIL TOOT GAYA", emotionBadge: "CRYING", accentColor: "#A855F7", sfxKey: "sad_moye", sfxLabel: "Sad Violin" },
        { emoji: "\uD83D\uDE02", captionTop: "LAUGHING", captionBottom: "HAHAHA TOO FUNNY", emotionBadge: "LAUGH", accentColor: "#FFB300", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" }
      ]
    },
    {
      id: "pack_all_emotions_emojis",
      name: "All Emotions Emoji Pack",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Emojis",
      badgeText: "ALL EMOJIS",
      description: "Complete expressive emoji stickers for every mood: Laughing, Crying, Love, Angry, Shocked, Cool, Thinking & Party!",
      trayEmoji: "\uD83D\uDE02",
      trayColor: "#FFB300",
      stickers: [
        { emoji: "\uD83D\uDE02", captionTop: "HAHAHAHA", captionBottom: "CAN'T STOP LAUGHING", emotionBadge: "LAUGH", accentColor: "#FFB300", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" },
        { emoji: "\uD83D\uDE2D", captionTop: "SO SAD", captionBottom: "CRYING REAL TEARS", emotionBadge: "CRY", accentColor: "#5C9CFF", sfxKey: "sad_moye", sfxLabel: "Sad Moye" },
        { emoji: "\uD83D\uDE0D", captionTop: "HEART EYES", captionBottom: "ABSOLUTELY LOVED IT", emotionBadge: "LOVE", accentColor: "#FF3B8D", sfxKey: "airhorn", sfxLabel: "Love Pop" },
        { emoji: "\uD83D\uDE21", captionTop: "ANGRY MODE", captionBottom: "DON'T MESS WITH ME", emotionBadge: "ANGRY", accentColor: "#FF4444", sfxKey: "vine_boom", sfxLabel: "Vine Boom" },
        { emoji: "\uD83D\uDE31", captionTop: "SHOCKED", captionBottom: "NO WAY BRO!", emotionBadge: "SHOCK", accentColor: "#00E5FF", sfxKey: "bruh", sfxLabel: "Bruh Drop" },
        { emoji: "\uD83D\uDE0E", captionTop: "COOL VIBES", captionBottom: "SIGMA BOSS MODE", emotionBadge: "COOL", accentColor: "#25D366", sfxKey: "vine_boom", sfxLabel: "Vine Boom" },
        { emoji: "\uD83E\uDD14", captionTop: "THINKING", captionBottom: "WAIT A SECOND...", emotionBadge: "HMM", accentColor: "#FFB300", sfxKey: "scratch", sfxLabel: "Scratch" },
        { emoji: "\uD83E\uDD73", captionTop: "PARTY TIME", captionBottom: "CELEBRATION MODE!", emotionBadge: "PARTY", accentColor: "#FF3B8D", sfxKey: "airhorn", sfxLabel: "Airhorn" }
      ]
    },
    {
      id: "pack_sigmaog1_avatar_emotions",
      name: "SIGMA OG 1 Avatar \u2022 Emotions",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Avatar & Emotions",
      badgeText: "SIGMA AVATAR",
      description: "Expressive SIGMA OG 1 chibi avatar stickers covering Funny, Sad Moye, Sigma Boss & Full Hype reactions.",
      trayFile: "sigmaog_creator_avatar.jpg",
      stickers: [
        { file: "sigmaog_creator_avatar.jpg", captionTop: "HAHA FULL FUNNY", captionBottom: "PET DARD HO GAYA", emotionBadge: "FUNNY LAUGH", accentColor: "#25D366", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" },
        { file: "sigmaog_creator_avatar.jpg", captionTop: "MOYE MOYE", captionBottom: "DIL TOOT GAYA", emotionBadge: "SAD MOOD", accentColor: "#00E5FF", sfxKey: "sad_moye", sfxLabel: "Sad Moye" },
        { file: "sigmaog_creator_avatar.jpg", captionTop: "SIGMA OG 1", captionBottom: "ATTITUDE LEVEL MAX", emotionBadge: "BOSS MODE", accentColor: "#FFB300", sfxKey: "vine_boom", sfxLabel: "Vine Boom" },
        { file: "sigmaog_creator_avatar.jpg", captionTop: "FULL FIRE HYPE", captionBottom: "SCENE ON HAI BRO", emotionBadge: "HYPE ACTION", accentColor: "#FF3B8D", sfxKey: "airhorn", sfxLabel: "Airhorn Hype" }
      ]
    },
    {
      id: "pack_real_desi_memes",
      name: "Real Desi Memes Vol. 1",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Desi Viral",
      badgeText: "MOST POPULAR",
      description: "Classic viral Desi chat reactions with Vine Boom, Bruh, Sad Moye & Ba-Dum-Tss meme vibes.",
      trayFile: "meme_smug_sigma_1795778957265.jpg",
      stickers: [
        { file: "meme_smug_sigma_1795778957265.jpg", captionTop: "SIGMA MODE", captionBottom: "NO REPLY ONLY ATTITUDE", sfxKey: "vine_boom", sfxLabel: "Vine Boom" },
        { file: "meme_shocked_bro_1795778955452.jpg", captionTop: "KYA BOLTI PUBLIC", captionBottom: "FULL SHOCK HO GAYA", sfxKey: "bruh", sfxLabel: "Bruh Drop" },
        { file: "meme_sad_moye_1795778958472.jpg", captionTop: "MOYE MOYE", captionBottom: "SEEN PE CHHOD DIYA", sfxKey: "sad_moye", sfxLabel: "Sad Moye" },
        { file: "meme_laughing_roast_1795778959721.jpg", captionTop: "BHAI ROAST HO GAYA", captionBottom: "EMOTIONAL DAMAGE", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" }
      ]
    },
    {
      id: "pack_sigmaog_roast",
      name: "Sigma Roast Factory",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Savage Roast",
      badgeText: "SAVAGE PACK",
      description: "Savage group-chat comebacks, emotional damage roasts, and month-end wallet reality checks.",
      trayFile: "img_pack_sigma_roast_1795769907118.jpg",
      stickers: [
        { file: "img_pack_sigma_roast_1795769907118.jpg", captionTop: "ROAST READY", captionBottom: "KOI BACH NAHI SAKTA", sfxKey: "vine_boom", sfxLabel: "Vine Boom" },
        { file: "meme_laughing_roast_1795778959721.jpg", captionTop: "FULL BEIZZATI", captionBottom: "GROUP LEFT KAR DE", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" },
        { file: "meme_paisa_barbaad_1795779026934.jpg", captionTop: "PAISA BARBAAD", captionBottom: "ZERO BALANCE BRO", sfxKey: "scratch", sfxLabel: "Record Scratch" },
        { file: "meme_smug_sigma_1795778957265.jpg", captionTop: "EXCUSE ME BRO", captionBottom: "LEVEL DEKH APNA", sfxKey: "dun_dun", sfxLabel: "Dramatic Sting" }
      ]
    },
    {
      id: "pack_scene_kya_hai",
      name: "Chai Vibes & Desi Swag",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Chill & Food",
      badgeText: "DESI CHILL",
      description: "Chai pe charcha, biryani priorities, and late-night hangouts with your squad.",
      trayFile: "img_pack_chai_vibes_1795769906084.jpg",
      stickers: [
        { file: "img_pack_chai_vibes_1795769906084.jpg", captionTop: "SCENE KYA HAI", captionBottom: "CHAI PE MILTE HAIN", sfxKey: "airhorn", sfxLabel: "Airhorn Hype" },
        { file: "meme_chai_uncle_1795778960553.jpg", captionTop: "CHAI PE CHARCHA", captionBottom: "SUBAH HO GAYI BRO", sfxKey: "bruh", sfxLabel: "Bruh Drop" },
        { file: "meme_biryani_boss_1795778997048.jpg", captionTop: "BIRYANI FIRST", captionBottom: "BAKI BAAD MEIN", sfxKey: "dun_dun", sfxLabel: "Dramatic Sting" },
        { file: "meme_shocked_bro_1795778955452.jpg", captionTop: "BILL KAUN DEGA", captionBottom: "MERA WALLET GHAR PE HAI", sfxKey: "scratch", sfxLabel: "Record Scratch" }
      ]
    },
    {
      id: "pack_kya_bolti_public",
      name: "Street Hype & Cricket Mania",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Cricket & Hype",
      badgeText: "MATCH DAY",
      description: "Stadium sixer hype, match-day celebrations, and street-swagger stickers for cricket groups.",
      trayFile: "img_pack_street_hype_1795769905113.jpg",
      stickers: [
        { file: "img_pack_street_hype_1795769905113.jpg", captionTop: "KYA BOLTI PUBLIC", captionBottom: "FULL HYPE MODE", sfxKey: "airhorn", sfxLabel: "Stadium Airhorn" },
        { file: "meme_cricket_hype_1795778964339.jpg", captionTop: "OUT OF THE PARK", captionBottom: "SIXER MOMENT", sfxKey: "airhorn", sfxLabel: "Stadium Airhorn" },
        { file: "meme_laughing_roast_1795778959721.jpg", captionTop: "CATCH CHHOD DIYA", captionBottom: "MATCH HAAR GAYE", sfxKey: "rimshot", sfxLabel: "Ba-Dum-Tss" },
        { file: "meme_smug_sigma_1795778957265.jpg", captionTop: "KING ENTRY", captionBottom: "GAME OVER BOSS", sfxKey: "vine_boom", sfxLabel: "Vine Boom" }
      ]
    },
    {
      id: "pack_sad_month_end",
      name: "Broke Month-End & Sad Moye",
      publisher: PACK_PUBLISHER_BRAND,
      category: "Relatable Pain",
      badgeText: "RELATABLE",
      description: "Empty pockets, blue-ticked messages, and dramatic Sad Moye reactions when salary hasn't hit yet.",
      trayFile: "meme_paisa_barbaad_1795779026934.jpg",
      stickers: [
        { file: "meme_paisa_barbaad_1795779026934.jpg", captionTop: "PAISA BARBAAD", captionBottom: "MONTH END VIBES", sfxKey: "scratch", sfxLabel: "Record Scratch" },
        { file: "meme_sad_moye_1795778958472.jpg", captionTop: "SEEN & IGNORED", captionBottom: "MOYE MOYE AGAIN", sfxKey: "sad_moye", sfxLabel: "Sad Moye" },
        { file: "meme_chai_uncle_1795778960553.jpg", captionTop: "UDHAAR CHAHIYE", captionBottom: "KAL PAKKA WAPAS", sfxKey: "bruh", sfxLabel: "Bruh Drop" },
        { file: "meme_biryani_boss_1795778997048.jpg", captionTop: "FREE KHANA MILA", captionBottom: "MOOD INSTANT HAPPY", sfxKey: "vine_boom", sfxLabel: "Vine Boom" }
      ]
    }
  ];

  const STICKERS = [
    {
      id: "stk_sigmaog1_avatar_lead",
      packId: "pack_sigmaog1_avatar_emotions",
      packName: "SIGMA OG 1 Avatar \u2022 Emotions",
      captionTop: "SIGMA OG 1",
      captionBottom: "EMOTIONS & ACTIONS PACK",
      category: "trending",
      trending: true,
      animated: true,
      voiced: true,
      animClass: "anim-bounce",
      animLabel: "Animated WebP",
      sfxKey: "vine_boom",
      sfxLabel: "Original Vine Boom",
      file: "sigmaog_creator_avatar.jpg"
    },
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
      badge: "UPDATE " + SITE_APP_VERSION,
      title: "SigmaOG WA Stickers " + SITE_APP_VERSION + " — Avatars & Animated Packs",
      subtitle: "SIGMA OG 1 emotion & animated avatars, Face-to-Avatar pack maker, daily animated internet drops & original meme audios.",
      ctaText: "Download APK",
      href: DIRECT_APK_URL,
      isDirectApk: true
    },
    {
      badge: "NEW IN " + SITE_APP_VERSION,
      title: "Custom Face-to-Avatar Sticker Pack Maker",
      subtitle: "Upload your selfie, confirm your clean cartoon avatar, pick emotion & action templates, and add to WhatsApp in 1 click.",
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
  let currentModalPack = null;
  let claimedWebPackId = "";
  let addedWebPackIds = new Set();
  let isPromoUnlocked = false;
  let pendingGatePack = null;
  let isExportingWebPack = false;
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

  let activePublishedVersion = SITE_APP_VERSION;

  function parseOgVersionParts(raw) {
    const cleaned = String(raw || "").trim().replace(/^(?:OG|v)/i, "");
    return cleaned.split(".").map((part) => {
      const m = part.match(/\d+/);
      return m ? parseInt(m[0], 10) : 0;
    });
  }

  function compareOgVersions(a, b) {
    const pa = parseOgVersionParts(a);
    const pb = parseOgVersionParts(b);
    const len = Math.max(pa.length, pb.length);
    for (let i = 0; i < len; i++) {
      const diff = (pa[i] || 0) - (pb[i] || 0);
      if (diff !== 0) return diff;
    }
    return 0;
  }

  function extractOgVersionFromRelease(release) {
    if (!release || typeof release !== "object") return null;
    const sources = [release.name, release.tag_name, release.body];
    for (const src of sources) {
      if (typeof src !== "string") continue;
      const match = src.match(/\b(OG\d+(?:\.\d+)+)\b/i);
      if (match && match[1]) {
        return match[1].toUpperCase();
      }
    }
    return null;
  }

  function showFloatingUpdateCard(versionLabel) {
    const card = document.getElementById("floatingUpdateNotif");
    const pill = document.getElementById("floatingUpdateReopenPill");
    if (!card) return;
    if (pill) pill.classList.add("hidden");
    card.classList.remove("hidden");
    requestAnimationFrame(() => card.classList.add("visible"));
    activePublishedVersion = versionLabel;
  }

  function dismissFloatingUpdateCard(rememberVersion) {
    const card = document.getElementById("floatingUpdateNotif");
    const pill = document.getElementById("floatingUpdateReopenPill");
    if (!card) return;
    card.classList.remove("visible");
    clearTimeout(card._hideTimer);
    card._hideTimer = setTimeout(() => {
      card.classList.add("hidden");
    }, 240);
    if (rememberVersion) {
      try {
        localStorage.setItem(STORAGE_SEEN_UPDATE_VERSION_KEY, activePublishedVersion);
      } catch {
        // Ignore storage errors
      }
    }
    if (pill) pill.classList.remove("hidden");
  }

  function applyLiveVersionToPage(versionLabel, forcePopupIfUnseen) {
    const normalized = String(versionLabel || SITE_APP_VERSION).trim().toUpperCase();
    activePublishedVersion = normalized;

    PROMO_SLIDES[0].badge = "UPDATE " + normalized;
    PROMO_SLIDES[0].title = "SigmaOG WA Stickers " + normalized + " — 1-Click WhatsApp Export";

    const heroPill = document.getElementById("heroVersionPillText");
    if (heroPill) {
      heroPill.textContent = "Version " + normalized + " Live \u2022 Interactive Sticker Preview";
    }
    const badgeEl = document.getElementById("floatingUpdateBadge");
    if (badgeEl) {
      badgeEl.textContent = "NEW UPDATE \u2022 " + normalized;
    }
    const titleEl = document.getElementById("floatingUpdateTitle");
    if (titleEl) {
      titleEl.textContent = "SigmaOG WA Stickers " + normalized + " Released!";
    }
    const dlBtn = document.getElementById("floatingUpdateDownloadBtn");
    if (dlBtn) {
      dlBtn.textContent = "Download " + normalized + " APK";
    }
    const pillText = document.getElementById("floatingUpdatePillText");
    if (pillText) {
      pillText.textContent = normalized + " Update Live";
    }
    const apkGateLabel = document.getElementById("apkGateDownloadLabel");
    if (apkGateLabel) {
      apkGateLabel.textContent = "Download SigmaOG " + normalized + " APK";
    }
    const carouselBadge = document.getElementById("carouselBadge");
    const carouselTitle = document.getElementById("carouselTitle");
    if (slideIndex === 0 && carouselBadge && carouselTitle) {
      carouselBadge.textContent = PROMO_SLIDES[0].badge;
      carouselTitle.textContent = PROMO_SLIDES[0].title;
    }

    if (forcePopupIfUnseen) {
      let seenVersion = "";
      try {
        seenVersion = localStorage.getItem(STORAGE_SEEN_UPDATE_VERSION_KEY) || "";
      } catch {
        seenVersion = "";
      }
      if (seenVersion !== normalized) {
        showFloatingUpdateCard(normalized);
      } else {
        const pill = document.getElementById("floatingUpdateReopenPill");
        if (pill) pill.classList.remove("hidden");
      }
    }
  }

  function initFloatingUpdateNotification() {
    const closeBtn = document.getElementById("floatingUpdateCloseBtn");
    const laterBtn = document.getElementById("floatingUpdateLaterBtn");
    const reopenPill = document.getElementById("floatingUpdateReopenPill");

    if (closeBtn) {
      closeBtn.addEventListener("click", () => dismissFloatingUpdateCard(true));
    }
    if (laterBtn) {
      laterBtn.addEventListener("click", () => dismissFloatingUpdateCard(true));
    }
    if (reopenPill) {
      reopenPill.addEventListener("click", () => showFloatingUpdateCard(activePublishedVersion));
    }

    // Pop the floating update notification for the current site version (OG1.1.1 -> OG1.1.2 -> ...)
    setTimeout(() => {
      applyLiveVersionToPage(activePublishedVersion, true);
    }, 650);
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
        showToast("Starting SigmaOG-WA-Stickers " + activePublishedVersion + " APK download...");
      });
    });

    // Live metadata refresh (file size, asset URL & latest OG1.1.X release version). Never overwrite working APK link if API is rate-limited.
    fetch("https://api.github.com/repos/" + REPO_SLUG + "/releases/latest", {
      headers: { Accept: "application/vnd.github+json" }
    })
      .then((res) => (res.ok ? res.json() : null))
      .then((release) => {
        if (!release) return;
        const detectedVersion = extractOgVersionFromRelease(release);
        if (detectedVersion && compareOgVersions(detectedVersion, activePublishedVersion) > 0) {
          applyLiveVersionToPage(detectedVersion, true);
        }

        const apkAsset = Array.isArray(release.assets)
          ? release.assets.find((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"))
          : null;

        if (apkAsset && isSafeHttpsUrl(apkAsset.browser_download_url)) {
          applyDirectApkHref(apkAsset.browser_download_url);
          const mb = typeof apkAsset.size === "number" ? (apkAsset.size / (1024 * 1024)).toFixed(1) : "37.8";
          if (caption) {
            caption.textContent = "Verified signed Android APK • " + activePublishedVersion + " (" + mb + " MB) • Instant 1-tap download";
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

    drawSigmaWatermarkOnCanvas(ctx, size);
  }

  function drawSigmaWatermarkOnCanvas(ctx, size) {
    const tag = "made by SIGMAOG1";
    ctx.save();
    ctx.font = "800 18px 'Outfit', system-ui, sans-serif";
    ctx.textAlign = "right";
    ctx.textBaseline = "bottom";
    const metrics = ctx.measureText(tag);
    const padX = 10;
    const pillH = 26;
    const pillW = metrics.width + padX * 2;
    const rx = size - 16 - pillW;
    const ry = size - 14 - pillH;
    ctx.fillStyle = "rgba(8, 12, 16, 0.72)";
    ctx.beginPath();
    ctx.roundRect(rx, ry, pillW, pillH, 10);
    ctx.fill();
    ctx.strokeStyle = "rgba(37, 211, 102, 0.65)";
    ctx.lineWidth = 1.5;
    ctx.stroke();
    ctx.fillStyle = "#25D366";
    ctx.fillText(tag, size - 16 - padX, size - 18);
    ctx.restore();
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
        drawSigmaWatermarkOnCanvas(ctx, size);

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

  // =========================================================================
  // 6-PACK WEBSITE SHOWCASE + REAL 1-PACK WHATSAPP EXPORT + APK DOWNLOAD GATE
  // =========================================================================
  function readCookieValue(name) {
    try {
      const prefix = name + "=";
      const parts = (document.cookie || "").split(";");
      for (let i = 0; i < parts.length; i++) {
        const item = parts[i].trim();
        if (item.startsWith(prefix)) {
          return decodeURIComponent(item.slice(prefix.length));
        }
      }
    } catch {
      // Ignore cookie read error
    }
    return "";
  }

  function loadClaimedWebPackId() {
    let id = "";
    try {
      id = (localStorage.getItem(STORAGE_CLAIMED_WEB_PACK_KEY) || "").trim();
    } catch {
      id = "";
    }
    if (!id) {
      id = readCookieValue(COOKIE_CLAIMED_WEB_PACK_NAME).trim();
    }
    if (id && WEB_STICKER_PACKS.some((p) => p.id === id)) {
      claimedWebPackId = id;
      // Keep both storages synced
      try {
        localStorage.setItem(STORAGE_CLAIMED_WEB_PACK_KEY, id);
      } catch {
        // Ignore
      }
      return id;
    }
    claimedWebPackId = "";
    return "";
  }

  function saveClaimedWebPackId(packId) {
    claimedWebPackId = packId;
    try {
      localStorage.setItem(STORAGE_CLAIMED_WEB_PACK_KEY, packId);
    } catch {
      // Ignore storage errors
    }
    try {
      const maxAge = 60 * 60 * 24 * 365;
      document.cookie =
        COOKIE_CLAIMED_WEB_PACK_NAME +
        "=" +
        encodeURIComponent(packId) +
        "; max-age=" +
        maxAge +
        "; path=/; SameSite=Lax";
    } catch {
      // Ignore cookie errors
    }
  }

  function loadPromoUnlockedState() {
    let unlocked = false;
    try {
      unlocked = localStorage.getItem(STORAGE_PROMO_UNLOCK_KEY) === "1";
    } catch {
      unlocked = false;
    }
    if (!unlocked) {
      unlocked = readCookieValue(COOKIE_PROMO_UNLOCK_NAME).trim() === "1";
    }
    isPromoUnlocked = unlocked;
    if (unlocked) {
      try {
        localStorage.setItem(STORAGE_PROMO_UNLOCK_KEY, "1");
      } catch {
        // Ignore
      }
    }
    addedWebPackIds = loadStringSet(STORAGE_ADDED_WEB_PACKS_KEY);
    if (claimedWebPackId) {
      addedWebPackIds.add(claimedWebPackId);
    }
    return isPromoUnlocked;
  }

  function savePromoUnlockedState() {
    isPromoUnlocked = true;
    try {
      localStorage.setItem(STORAGE_PROMO_UNLOCK_KEY, "1");
    } catch {
      // Ignore storage errors
    }
    try {
      const maxAge = 60 * 60 * 24 * 365;
      document.cookie =
        COOKIE_PROMO_UNLOCK_NAME + "=1; max-age=" + maxAge + "; path=/; SameSite=Lax";
    } catch {
      // Ignore cookie errors
    }
  }

  function markWebPackAdded(packId) {
    if (!packId) return;
    if (!claimedWebPackId) {
      saveClaimedWebPackId(packId);
    }
    addedWebPackIds.add(packId);
    try {
      localStorage.setItem(STORAGE_ADDED_WEB_PACKS_KEY, JSON.stringify(Array.from(addedWebPackIds)));
    } catch {
      // Ignore storage errors
    }
  }

  function isPackAddedOnWeb(packId) {
    return isPromoUnlocked ? addedWebPackIds.has(packId) : claimedWebPackId === packId;
  }

  function isPackLockedByWebLimit(packId) {
    if (isPromoUnlocked) return false;
    return Boolean(claimedWebPackId && claimedWebPackId !== packId);
  }

  function showPromoFeedback(el, message, isError) {
    if (!el) return;
    if (!message) {
      el.textContent = "";
      el.classList.add("hidden");
      el.classList.remove("promo-feedback-error", "promo-feedback-success");
      return;
    }
    el.textContent = message;
    el.classList.remove("hidden", "promo-feedback-error", "promo-feedback-success");
    el.classList.add(isError ? "promo-feedback-error" : "promo-feedback-success");
  }

  function applyPromoCode(rawCode, feedbackEl, fromGateModal) {
    const normalized = String(rawCode || "").trim().toUpperCase();
    if (!normalized) {
      showPromoFeedback(feedbackEl, "Please enter a promo code.", true);
      return false;
    }

    if (normalized !== PROMO_UNLOCK_CODE) {
      showPromoFeedback(feedbackEl, "Invalid promo code. Please check the code and try again.", true);
      showToast("Invalid promo code. Please try again.");
      return false;
    }

    savePromoUnlockedState();
    showPromoFeedback(document.getElementById("promoStatusMsg"), "", false);
    showPromoFeedback(document.getElementById("gatePromoError"), "", false);

    const barInput = document.getElementById("promoCodeInput");
    const gateInput = document.getElementById("gatePromoInput");
    if (barInput) barInput.value = "";
    if (gateInput) gateInput.value = "";

    playMemeSfx("airhorn");
    renderWebPacksGrid();

    if (fromGateModal) {
      const resumePack = pendingGatePack;
      pendingGatePack = null;
      closeApkGateModal();
      if (resumePack) {
        setTimeout(() => openPackPreviewModal(resumePack), 240);
      }
    } else if (currentModalPack) {
      openPackPreviewModal(currentModalPack);
    }

    showToast("SIGMAOGPRO unlocked! Unlimited Add to WhatsApp packs are now active on this website!");
    return true;
  }

  function getPackById(packId) {
    return WEB_STICKER_PACKS.find((p) => p.id === packId) || null;
  }

  function updateWebPackQuotaUI() {
    const bar = document.getElementById("webPackQuotaBar");
    const pill = document.getElementById("webPackQuotaPill");
    const text = document.getElementById("webPackQuotaText");
    const apkBtn = document.getElementById("webPackQuotaApkBtn");
    const promoForm = document.getElementById("promoUnlockForm");
    const promoBadge = document.getElementById("promoUnlockedBadge");
    const promoStatus = document.getElementById("promoStatusMsg");
    if (!bar || !pill || !text) return;

    if (isPromoUnlocked) {
      bar.classList.remove("quota-exhausted");
      bar.classList.add("quota-pro-unlocked");
      pill.className = "quota-pill quota-pro";
      pill.textContent = "PRO UNLOCKED \u2022 UNLIMITED WEB PACKS";
      text.textContent =
        "Promo code SIGMAOGPRO active \u2014 add unlimited sticker packs directly to WhatsApp from the website!";
      if (apkBtn) apkBtn.classList.add("hidden");
      if (promoForm) promoForm.classList.add("hidden");
      if (promoBadge) promoBadge.classList.remove("hidden");
      showPromoFeedback(promoStatus, "", false);
    } else if (!claimedWebPackId) {
      bar.classList.remove("quota-exhausted", "quota-pro-unlocked");
      pill.className = "quota-pill quota-open";
      pill.textContent = "1 / 1 FREE WEB PACK AVAILABLE";
      text.textContent =
        "Choose any 1 of the " +
        WEB_STICKER_PACKS.length +
        " packs below to add to WhatsApp, or enter a promo code for unlimited packs.";
      if (apkBtn) apkBtn.classList.add("hidden");
      if (promoForm) promoForm.classList.remove("hidden");
      if (promoBadge) promoBadge.classList.add("hidden");
    } else {
      const claimedPack = getPackById(claimedWebPackId);
      const packName = claimedPack ? claimedPack.name : "1 Pack";
      bar.classList.remove("quota-pro-unlocked");
      bar.classList.add("quota-exhausted");
      pill.className = "quota-pill quota-locked";
      pill.textContent = "1 / 1 FREE WEB PACK USED";
      text.textContent =
        "Added '" +
        packName +
        "'! Enter a promo code for unlimited website packs, or download the Android APK.";
      if (apkBtn) apkBtn.classList.remove("hidden");
      if (promoForm) promoForm.classList.remove("hidden");
      if (promoBadge) promoBadge.classList.add("hidden");
    }
  }

  function renderWebPacksGrid() {
    const grid = document.getElementById("webPacksGrid");
    if (!grid) return;
    grid.textContent = "";
    updateWebPackQuotaUI();

    WEB_STICKER_PACKS.forEach((pack) => {
      const isAdded = isPackAddedOnWeb(pack.id);
      const isLocked = isPackLockedByWebLimit(pack.id);

      const card = document.createElement("article");
      card.className = "pack-card" + (isAdded ? " pack-claimed" : "") + (isLocked ? " pack-locked" : "");

      // Header Row
      const topRow = document.createElement("div");
      topRow.className = "pack-card-top";

      const titleCol = document.createElement("div");
      const titleEl = document.createElement("h3");
      titleEl.className = "pack-card-title";
      titleEl.textContent = pack.name;

      const pubEl = document.createElement("div");
      pubEl.className = "pack-card-pub";
      pubEl.textContent = pack.publisher;
      titleCol.append(titleEl, pubEl);

      const statusPill = document.createElement("span");
      if (isAdded) {
        statusPill.className = "pack-status-pill pill-added";
        statusPill.textContent = "ADDED \u2713";
      } else if (isLocked) {
        statusPill.className = "pack-status-pill pill-apk-lock";
        statusPill.textContent = "PROMO / APK";
      } else if (isPromoUnlocked) {
        statusPill.className = "pack-status-pill pill-pro-unlocked";
        statusPill.textContent = "PRO UNLOCKED";
      } else {
        statusPill.className = "pack-status-pill pill-free";
        statusPill.textContent = pack.badgeText || "FREE WEB PACK";
      }
      topRow.append(titleCol, statusPill);

      // 4-Sticker Preview Strip
      const strip = document.createElement("div");
      strip.className = "pack-preview-strip";
      strip.setAttribute("role", "button");
      strip.tabIndex = 0;
      strip.setAttribute("aria-label", "Preview " + pack.name + " sticker pack");
      strip.addEventListener("click", () => openPackPreviewModal(pack));
      strip.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          openPackPreviewModal(pack);
        }
      });

      pack.stickers.slice(0, 4).forEach((stk) => {
        const tile = document.createElement("div");
        tile.className = "pack-mini-tile";

        if (stk.emoji && !stk.file) {
          const emojiArt = document.createElement("div");
          emojiArt.className = "pack-emoji-thumb";
          emojiArt.style.borderColor = stk.accentColor || "#25D366";
          emojiArt.textContent = stk.emoji;
          tile.appendChild(emojiArt);
        } else {
          const img = document.createElement("img");
          img.alt = stk.captionTop;
          img.loading = "lazy";
          bindAssetFallback(img, stk.file);
          tile.appendChild(img);
        }

        const badge = document.createElement("span");
        badge.className = "pack-mini-badge";
        badge.textContent = stk.emotionBadge || stk.captionTop;

        tile.appendChild(badge);
        strip.appendChild(tile);
      });

      // Meta Row
      const metaRow = document.createElement("div");
      metaRow.className = "pack-card-meta-row";

      const tagSpan = document.createElement("span");
      tagSpan.className = "pack-card-tag";
      tagSpan.textContent = pack.category + " \u2022 " + pack.stickers.length + " Stickers";

      const fmtSpan = document.createElement("span");
      fmtSpan.textContent = "512\u00d7512 WebP";
      metaRow.append(tagSpan, fmtSpan);

      // Action Buttons
      const actionsRow = document.createElement("div");
      actionsRow.className = "pack-card-actions";

      const previewBtn = document.createElement("button");
      previewBtn.type = "button";
      previewBtn.className = "btn btn-outline btn-sm";
      previewBtn.textContent = "Preview";
      previewBtn.addEventListener("click", () => openPackPreviewModal(pack));

      const actionBtn = document.createElement("button");
      actionBtn.type = "button";
      if (isLocked) {
        actionBtn.className = "btn btn-locked-apk btn-sm pack-primary-btn";
        actionBtn.textContent = "Unlock (Promo / APK)";
        actionBtn.addEventListener("click", () => openApkGateModal(pack));
      } else if (isAdded) {
        actionBtn.className = "btn btn-whatsapp btn-sm pack-primary-btn";
        actionBtn.textContent = "Add Again to WhatsApp";
        actionBtn.addEventListener("click", () => {
          openPackPreviewModal(pack);
          exportWebPackToWhatsApp(pack, "whatsapp");
        });
      } else {
        actionBtn.className = "btn btn-whatsapp btn-sm pack-primary-btn";
        actionBtn.textContent = "Add to WhatsApp";
        actionBtn.addEventListener("click", () => {
          openPackPreviewModal(pack);
          exportWebPackToWhatsApp(pack, "whatsapp");
        });
      }

      actionsRow.append(previewBtn, actionBtn);
      card.append(topRow, strip, metaRow, actionsRow);
      grid.appendChild(card);
    });
  }

  function setPackProgress(percent, statusText) {
    const box = document.getElementById("packProgressBox");
    const fill = document.getElementById("packProgressFill");
    const pctEl = document.getElementById("packProgressPct");
    const thumb = document.getElementById("packFaceThumb");
    const label = document.getElementById("packProgressLabel");
    if (box) box.classList.remove("hidden");
    const clamped = Math.max(0, Math.min(100, percent));
    if (fill) fill.style.width = clamped + "%";
    if (pctEl) pctEl.textContent = Math.round(clamped) + "%";
    if (thumb) thumb.style.left = "calc(" + clamped + "% - " + (clamped * 0.36).toFixed(2) + "px)";
    if (label && statusText) label.textContent = statusText;
  }

  function openPackPreviewModal(pack, showInstallAlert) {
    currentModalPack = pack;
    const isAdded = isPackAddedOnWeb(pack.id);
    const isLocked = isPackLockedByWebLimit(pack.id);

    const badgeEl = document.getElementById("packModalBadge");
    const titleEl = document.getElementById("packModalTitle");
    const pubEl = document.getElementById("packModalPublisher");
    const descEl = document.getElementById("packModalDesc");
    const gridEl = document.getElementById("packModalStickerGrid");
    const progressBox = document.getElementById("packProgressBox");
    const installAlert = document.getElementById("packModalInstallAlert");
    const addBtn = document.getElementById("packModalAddBtn");
    const addBtnLabel = document.getElementById("packModalAddBtnLabel");
    const openAppBtn = document.getElementById("packModalOpenAppBtn");
    const dlFileBtn = document.getElementById("packModalDownloadFileBtn");
    const footnote = document.getElementById("packModalFootnote");

    if (badgeEl) {
      if (isPromoUnlocked) {
        badgeEl.textContent = isAdded
          ? "PRO UNLOCKED \u2022 ADDED \u2713"
          : "PRO UNLOCKED \u2022 UNLIMITED WEB ACCESS";
      } else {
        badgeEl.textContent = isAdded
          ? "YOUR FREE WEB PACK \u2713"
          : isLocked
            ? "LOCKED \u2022 PROMO CODE OR APK REQUIRED"
            : "FREE WEB PACK (1 / 1 AVAILABLE)";
      }
    }
    if (titleEl) titleEl.textContent = pack.name;
    if (pubEl) pubEl.textContent = pack.publisher;
    if (descEl) descEl.textContent = pack.description;
    if (progressBox) progressBox.classList.add("hidden");
    if (installAlert) {
      if (showInstallAlert) {
        installAlert.classList.remove("hidden");
      } else {
        installAlert.classList.add("hidden");
      }
    }

    if (addBtn && addBtnLabel) {
      addBtn.disabled = false;
      if (isLocked) {
        addBtn.className = "btn btn-locked-apk btn-lg btn-full";
        addBtnLabel.textContent = "Unlock with Promo Code or APK";
      } else if (isPromoUnlocked) {
        addBtn.className = "btn btn-whatsapp btn-lg btn-full";
        addBtnLabel.textContent = isAdded
          ? "Add Pack Again to WhatsApp (Unlimited)"
          : "Add Pack to WhatsApp (Unlimited Pro)";
      } else if (isAdded) {
        addBtn.className = "btn btn-whatsapp btn-lg btn-full";
        addBtnLabel.textContent = "Add Pack Again to WhatsApp";
      } else {
        addBtn.className = "btn btn-whatsapp btn-lg btn-full";
        addBtnLabel.textContent = "Add Pack to WhatsApp (Direct)";
      }
    }

    if (openAppBtn) {
      openAppBtn.disabled = false;
      openAppBtn.textContent = isLocked ? "Unlock with Promo / APK" : "Open Exact Pack in App";
    }

    if (dlFileBtn) {
      dlFileBtn.disabled = false;
      dlFileBtn.textContent = isLocked ? "Unlock Pack File" : "Download .wastickers";
    }

    if (footnote) {
      if (isPromoUnlocked) {
        footnote.textContent =
          "SIGMAOGPRO unlocked: tapping Add Pack to WhatsApp opens this exact pack in SigmaOG App and adds it directly to WhatsApp (or tap Download .wastickers to open offline).";
      } else if (isLocked) {
        footnote.textContent =
          "You already used your 1 free web pack. Enter promo code or download the Android APK to unlock unlimited packs.";
      } else {
        footnote.textContent =
          "On Android, Add Pack to WhatsApp opens this exact pack in SigmaOG App and pops WhatsApp's real Add Sticker Pack dialog immediately!";
      }
    }

    if (gridEl) {
      gridEl.textContent = "";
      pack.stickers.forEach((stk) => {
        const tile = document.createElement("div");
        tile.className = "pack-modal-tile";
        tile.setAttribute("role", "button");
        tile.tabIndex = 0;
        tile.addEventListener("click", () => {
          playMemeSfx(stk.sfxKey);
          showToast("Playing " + stk.sfxLabel + " \u2022 " + stk.captionTop);
        });

        const art = document.createElement("div");
        art.className = "pack-modal-tile-art" + (stk.emoji && !stk.file ? " pack-modal-tile-emoji-art" : "");

        if (stk.emoji && !stk.file) {
          const emojiEl = document.createElement("div");
          emojiEl.className = "pack-modal-emoji-glyph";
          emojiEl.textContent = stk.emoji;
          art.style.borderColor = stk.accentColor || "#25D366";
          art.appendChild(emojiEl);
        } else {
          const img = document.createElement("img");
          img.alt = stk.captionTop;
          bindAssetFallback(img, stk.file);
          art.appendChild(img);
        }

        const capTop = document.createElement("div");
        capTop.className = "sticker-caption-top";
        capTop.textContent = stk.captionTop;

        const capBottom = document.createElement("div");
        capBottom.className = "sticker-caption-bottom";
        capBottom.textContent = stk.captionBottom;

        art.append(capTop, capBottom);

        const row = document.createElement("div");
        row.className = "pack-modal-tile-label";

        const leftTxt = document.createElement("span");
        leftTxt.textContent = stk.emotionBadge || stk.captionTop;

        const rightSfx = document.createElement("span");
        rightSfx.className = "pack-modal-tile-sfx";
        rightSfx.textContent = "\u25b6 " + stk.sfxLabel;

        row.append(leftTxt, rightSfx);
        tile.append(art, row);
        gridEl.appendChild(tile);
      });
    }

    const modalEl = document.getElementById("packPreviewModal");
    if (!modalEl) return;
    clearTimeout(modalEl._closeTimer);
    modalEl.classList.remove("hidden");
    requestAnimationFrame(() => modalEl.classList.add("modal-visible"));
    document.body.classList.add("modal-open");
  }

  function closePackPreviewModal() {
    const modalEl = document.getElementById("packPreviewModal");
    if (!modalEl) return;
    modalEl.classList.remove("modal-visible");
    document.body.classList.remove("modal-open");
    currentModalPack = null;
    clearTimeout(modalEl._closeTimer);
    modalEl._closeTimer = setTimeout(() => {
      modalEl.classList.add("hidden");
    }, 220);
  }

  function openApkGateModal(requestedPack) {
    closePackPreviewModal();
    pendingGatePack = requestedPack || null;
    const claimedPack = getPackById(claimedWebPackId);
    const claimedName = claimedPack ? claimedPack.name : "your free pack";
    const reqName = requestedPack ? requestedPack.name : "more sticker packs";

    const msgEl = document.getElementById("apkGateMessage");
    if (msgEl) {
      msgEl.textContent =
        "You already added '" +
        claimedName +
        "' to WhatsApp from the website (1 free web pack limit). Enter a promo code below to unlock '" +
        reqName +
        "' & unlimited packs right on the website, or download the SigmaOG " +
        activePublishedVersion +
        " Android APK!";
    }
    const dlLabel = document.getElementById("apkGateDownloadLabel");
    if (dlLabel) {
      dlLabel.textContent = "Download SigmaOG " + activePublishedVersion + " APK";
    }

    const gateInput = document.getElementById("gatePromoInput");
    if (gateInput) gateInput.value = "";
    showPromoFeedback(document.getElementById("gatePromoError"), "", false);

    const modalEl = document.getElementById("apkGateModal");
    if (!modalEl) return;
    clearTimeout(modalEl._closeTimer);
    modalEl.classList.remove("hidden");
    requestAnimationFrame(() => modalEl.classList.add("modal-visible"));
    document.body.classList.add("modal-open");
  }

  function closeApkGateModal() {
    const modalEl = document.getElementById("apkGateModal");
    if (!modalEl) return;
    modalEl.classList.remove("modal-visible");
    document.body.classList.remove("modal-open");
    clearTimeout(modalEl._closeTimer);
    modalEl._closeTimer = setTimeout(() => {
      modalEl.classList.add("hidden");
    }, 220);
  }

  // Pure-JS Image loader with primary + fallback path
  function loadLocalAssetImage(fileName) {
    return new Promise((resolve) => {
      const img = new Image();
      img.crossOrigin = "anonymous";
      let triedFallback = false;
      img.onload = () => resolve(img);
      img.onerror = () => {
        if (!triedFallback) {
          triedFallback = true;
          img.src = "../app/src/main/res/drawable/" + fileName;
        } else {
          resolve(null);
        }
      };
      img.src = "assets/" + fileName;
    });
  }

  async function renderPackStickerToWebp(stk) {
    const size = 512;
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");

    const pad = 22;
    const drawSide = size - pad * 2;
    const radius = Math.round(drawSide * 0.16);
    const accent = stk.accentColor || "#25D366";

    // Outer die-cut sticker border
    ctx.save();
    ctx.fillStyle = accent;
    ctx.beginPath();
    ctx.roundRect(pad - 6, pad - 6, drawSide + 12, drawSide + 12, radius + 4);
    ctx.fill();
    ctx.restore();

    // Clipped artwork (Photo OR Glossy Emoji Card)
    ctx.save();
    ctx.beginPath();
    ctx.roundRect(pad, pad, drawSide, drawSide, radius);
    ctx.clip();

    if (stk.emoji && !stk.file) {
      const grad = ctx.createRadialGradient(size / 2, 180, 20, size / 2, size / 2, 310);
      grad.addColorStop(0, "#243547");
      grad.addColorStop(0.6, "#131C26");
      grad.addColorStop(1, "#0B1016");
      ctx.fillStyle = grad;
      ctx.fillRect(pad, pad, drawSide, drawSide);

      // Glossy central halo behind emoji
      ctx.fillStyle = accent + "2B";
      ctx.beginPath();
      ctx.arc(size / 2, 186, 108, 0, Math.PI * 2);
      ctx.fill();

      ctx.font = "156px 'Apple Color Emoji', 'Segoe UI Emoji', 'Noto Color Emoji', sans-serif";
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      ctx.fillText(stk.emoji, size / 2, 192);
    } else {
      const img = await loadLocalAssetImage(stk.file);
      if (img) {
        const minSide = Math.min(img.naturalWidth || size, img.naturalHeight || size);
        const sx = Math.max(0, ((img.naturalWidth || size) - minSide) / 2);
        const sy = Math.max(0, ((img.naturalHeight || size) - minSide) / 2);
        ctx.drawImage(img, sx, sy, minSide, minSide, pad, pad, drawSide, drawSide);
      } else {
        ctx.fillStyle = "#18212c";
        ctx.fillRect(pad, pad, drawSide, drawSide);
      }
      // Subtle top & bottom readability vignettes (keeps center face crystal clear)
      const topGrad = ctx.createLinearGradient(0, pad, 0, pad + 130);
      topGrad.addColorStop(0, "rgba(8,12,16,0.68)");
      topGrad.addColorStop(1, "rgba(8,12,16,0)");
      ctx.fillStyle = topGrad;
      ctx.fillRect(pad, pad, drawSide, 130);

      const botGrad = ctx.createLinearGradient(0, size - 150, 0, size - pad);
      botGrad.addColorStop(0, "rgba(8,12,16,0)");
      botGrad.addColorStop(1, "rgba(8,12,16,0.78)");
      ctx.fillStyle = botGrad;
      ctx.fillRect(pad, size - 150, drawSide, 150);
    }
    ctx.restore();

    // Optional emotion badge pill at very top (only on photo avatar stickers so it never collides)
    if (stk.emotionBadge && stk.file) {
      ctx.save();
      ctx.font = "900 20px 'Outfit', system-ui, sans-serif";
      const badgeW = Math.min(280, ctx.measureText(stk.emotionBadge).width + 26);
      const bx = Math.round((size - badgeW) / 2);
      const by = 28;
      ctx.fillStyle = accent;
      ctx.beginPath();
      ctx.roundRect(bx, by, badgeW, 30, 15);
      ctx.fill();
      ctx.fillStyle = "#080C10";
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      ctx.fillText(stk.emotionBadge, size / 2, by + 16);
      ctx.restore();
    }

    // Auto-fitting zero-overlap caption renderer (strictly keeps top & bottom separated above watermark!)
    const drawFittedOutlinedCaption = (text, y, fill, maxFontPx) => {
      const clean = (text || "").trim().toUpperCase();
      if (!clean) return;
      ctx.save();
      let fontPx = maxFontPx || 36;
      const maxWidth = size - 76;
      while (fontPx > 20) {
        ctx.font = "900 " + fontPx + "px 'Outfit', system-ui, sans-serif";
        if (ctx.measureText(clean).width <= maxWidth) break;
        fontPx -= 2;
      }
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      ctx.lineWidth = Math.max(6, Math.round(fontPx * 0.24));
      ctx.lineJoin = "round";
      ctx.strokeStyle = "#080C10";
      ctx.strokeText(clean, size / 2, y, maxWidth);
      ctx.fillStyle = fill;
      ctx.fillText(clean, size / 2, y, maxWidth);
      ctx.restore();
    };

    if (stk.emoji && !stk.file) {
      // Emoji layout: Emoji occupies y=80..290, Top text at y=346, Bottom text at y=408, Watermark at y=476
      drawFittedOutlinedCaption(stk.captionTop, 346, "#FFFFFF", 38);
      drawFittedOutlinedCaption(stk.captionBottom, 408, "#FFB300", 28);
    } else {
      // Photo layout: Top text at y=86 (or 66), center 140..365 completely clear, Bottom text at y=418, Watermark at y=476
      drawFittedOutlinedCaption(stk.captionTop, stk.emotionBadge ? 88 : 66, "#FFFFFF", 36);
      drawFittedOutlinedCaption(stk.captionBottom, 418, "#FFB300", 30);
    }
    drawSigmaWatermarkOnCanvas(ctx, size);

    const blob = await new Promise((resolve) => {
      canvas.toBlob((b) => {
        if (b && b.size > 0) {
          resolve(b);
        } else {
          canvas.toBlob((pngBlob) => resolve(pngBlob), "image/png");
        }
      }, "image/webp", 0.9);
    });
    const arrayBuf = await blob.arrayBuffer();
    const mime = blob.type || "image/webp";
    const ext = mime.includes("webp") ? "webp" : "png";
    return { blob, bytes: new Uint8Array(arrayBuf), mime, ext };
  }

  async function renderPackTrayPng(pack) {
    const size = 96;
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");

    ctx.save();
    ctx.beginPath();
    ctx.roundRect(4, 4, size - 8, size - 8, 22);
    ctx.clip();
    if (pack && pack.trayEmoji && !pack.trayFile) {
      ctx.fillStyle = "#121A24";
      ctx.fillRect(0, 0, size, size);
      ctx.strokeStyle = pack.trayColor || "#25D366";
      ctx.lineWidth = 5;
      ctx.strokeRect(5, 5, size - 10, size - 10);
      ctx.font = "54px 'Apple Color Emoji', 'Segoe UI Emoji', 'Noto Color Emoji', sans-serif";
      ctx.textAlign = "center";
      ctx.textBaseline = "middle";
      ctx.fillText(pack.trayEmoji, size / 2, size / 2 + 2);
    } else {
      const img = pack && pack.trayFile ? await loadLocalAssetImage(pack.trayFile) : null;
      if (img) {
        const minSide = Math.min(img.naturalWidth || size, img.naturalHeight || size);
        const sx = Math.max(0, ((img.naturalWidth || size) - minSide) / 2);
        const sy = Math.max(0, ((img.naturalHeight || size) - minSide) / 2);
        ctx.drawImage(img, sx, sy, minSide, minSide, 4, 4, size - 8, size - 8);
      } else {
        ctx.fillStyle = "#25D366";
        ctx.fillRect(0, 0, size, size);
      }
    }
    ctx.restore();

    const blob = await new Promise((resolve) => canvas.toBlob((b) => resolve(b), "image/png"));
    const buf = await blob.arrayBuffer();
    return new Uint8Array(buf);
  }

  // Standard IEEE CRC-32 + Pure-JS PKZIP (STORE) builder for real .wastickers packs
  const CRC32_TABLE = (() => {
    const tbl = new Uint32Array(256);
    for (let i = 0; i < 256; i++) {
      let c = i;
      for (let k = 0; k < 8; k++) {
        c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
      }
      tbl[i] = c >>> 0;
    }
    return tbl;
  })();

  function computeCrc32(bytes) {
    let crc = 0xffffffff;
    for (let i = 0; i < bytes.length; i++) {
      crc = CRC32_TABLE[(crc ^ bytes[i]) & 0xff] ^ (crc >>> 8);
    }
    return (crc ^ 0xffffffff) >>> 0;
  }

  function buildZipArchiveBytes(entries) {
    const encoder = new TextEncoder();
    const localParts = [];
    const centralParts = [];
    let offset = 0;

    entries.forEach((entry) => {
      const nameBytes = encoder.encode(entry.name);
      const dataBytes = entry.data instanceof Uint8Array ? entry.data : encoder.encode(String(entry.data));
      const crc = computeCrc32(dataBytes);

      const localHeader = new Uint8Array(30 + nameBytes.length);
      const ldv = new DataView(localHeader.buffer);
      ldv.setUint32(0, 0x04034b50, true); // Local file header signature
      ldv.setUint16(4, 20, true);         // Version needed
      ldv.setUint16(6, 0x0800, true);     // UTF-8 flag
      ldv.setUint16(8, 0, true);          // STORE (uncompressed)
      ldv.setUint16(10, 0, true);         // Mod time
      ldv.setUint16(12, 0, true);         // Mod date
      ldv.setUint32(14, crc, true);
      ldv.setUint32(18, dataBytes.length, true);
      ldv.setUint32(22, dataBytes.length, true);
      ldv.setUint16(26, nameBytes.length, true);
      ldv.setUint16(28, 0, true);
      localHeader.set(nameBytes, 30);

      localParts.push(localHeader, dataBytes);

      const centralHeader = new Uint8Array(46 + nameBytes.length);
      const cdv = new DataView(centralHeader.buffer);
      cdv.setUint32(0, 0x02014b50, true); // Central directory signature
      cdv.setUint16(4, 20, true);
      cdv.setUint16(6, 20, true);
      cdv.setUint16(8, 0x0800, true);
      cdv.setUint16(10, 0, true);
      cdv.setUint16(12, 0, true);
      cdv.setUint16(14, 0, true);
      cdv.setUint32(16, crc, true);
      cdv.setUint32(20, dataBytes.length, true);
      cdv.setUint32(24, dataBytes.length, true);
      cdv.setUint16(28, nameBytes.length, true);
      cdv.setUint16(30, 0, true);
      cdv.setUint16(32, 0, true);
      cdv.setUint16(34, 0, true);
      cdv.setUint16(36, 0, true);
      cdv.setUint32(38, 0, true);
      cdv.setUint32(42, offset, true);
      centralHeader.set(nameBytes, 46);

      centralParts.push(centralHeader);
      offset += localHeader.length + dataBytes.length;
    });

    const centralSize = centralParts.reduce((sum, p) => sum + p.length, 0);
    const eocd = new Uint8Array(22);
    const edv = new DataView(eocd.buffer);
    edv.setUint32(0, 0x06054b50, true);
    edv.setUint16(4, 0, true);
    edv.setUint16(6, 0, true);
    edv.setUint16(8, entries.length, true);
    edv.setUint16(10, entries.length, true);
    edv.setUint32(12, centralSize, true);
    edv.setUint32(16, offset, true);
    edv.setUint16(20, 0, true);

    const totalLen = offset + centralSize + eocd.length;
    const output = new Uint8Array(totalLen);
    let cursor = 0;
    localParts.forEach((part) => {
      output.set(part, cursor);
      cursor += part.length;
    });
    centralParts.forEach((part) => {
      output.set(part, cursor);
      cursor += part.length;
    });
    output.set(eocd, cursor);
    return output;
  }

  function triggerBlobFileDownload(blob, fileName) {
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 2500);
  }

  function buildSigmaOgAppDeepLink(packId, action) {
    const cleanId = String(packId || "pack_daily_greetings_chat").replace(/[^a-zA-Z0-9_-]/g, "");
    const cleanAction = action === "view" ? "view" : "add";
    const promoFlag = isPromoUnlocked ? "1" : "0";
    const fallbackUrl =
      window.location.origin +
      window.location.pathname +
      "?pack=" +
      encodeURIComponent(cleanId) +
      "&install_app=1";
    const isAndroid = /android/i.test(navigator.userAgent || "");
    if (isAndroid) {
      return (
        "intent://pack/" +
        encodeURIComponent(cleanId) +
        "?pack=" +
        encodeURIComponent(cleanId) +
        "&action=" +
        cleanAction +
        "&promo=" +
        promoFlag +
        "#Intent;scheme=sigmaog;package=" +
        ANDROID_APP_PACKAGE +
        ";S.browser_fallback_url=" +
        encodeURIComponent(fallbackUrl) +
        ";end"
      );
    }
    return (
      "sigmaog://pack/" +
      encodeURIComponent(cleanId) +
      "?pack=" +
      encodeURIComponent(cleanId) +
      "&action=" +
      cleanAction +
      "&promo=" +
      promoFlag
    );
  }

  async function exportWebPackToWhatsApp(pack, mode) {
    if (!pack || isExportingWebPack) return;

    // Strictly enforce 1 Free Web Pack limit before exporting any second pack (unless SIGMAOGPRO unlocked)
    if (isPackLockedByWebLimit(pack.id)) {
      openApkGateModal(pack);
      return;
    }

    const isAndroid = /android/i.test(navigator.userAgent || "");

    // Open exact pack inside SigmaOG App (view mode)
    if (mode === "app") {
      showToast("Opening '" + pack.name + "' inside SigmaOG App...");
      window.location.href = buildSigmaOgAppDeepLink(pack.id, "view");
      return;
    }

    // Primary direct WhatsApp flow:
    // On Android, WhatsApp ONLY accepts third-party sticker packs via an installed Android ContentProvider
    // (ENABLE_STICKER_PACK intent). So we immediately deep-link into SigmaOG App on THIS EXACT pack
    // with action=add, which opens the exact pack and launches WhatsApp's real "Add to WhatsApp" dialog!
    if (mode === "whatsapp" && isAndroid) {
      markWebPackAdded(pack.id);
      playMemeSfx("vine_boom");
      renderWebPacksGrid();
      showToast("Opening '" + pack.name + "' in SigmaOG App \u2192 Adding directly to WhatsApp!");
      window.location.href = buildSigmaOgAppDeepLink(pack.id, "add");
      return;
    }

    // File download mode (or Desktop/iOS fallback): build real .wastickers archive with pack_id.txt embedded
    isExportingWebPack = true;
    const addBtn = document.getElementById("packModalAddBtn");
    const addBtnLabel = document.getElementById("packModalAddBtnLabel");
    const openAppBtn = document.getElementById("packModalOpenAppBtn");
    const dlFileBtn = document.getElementById("packModalDownloadFileBtn");
    if (addBtn) addBtn.disabled = true;
    if (openAppBtn) openAppBtn.disabled = true;
    if (dlFileBtn) dlFileBtn.disabled = true;
    if (addBtnLabel) addBtnLabel.textContent = "Building WhatsApp Sticker Pack...";

    try {
      setPackProgress(12, "Preparing 96\u00d796 tray icon...");
      const trayPngBytes = await renderPackTrayPng(pack);

      const renderedStickers = [];
      for (let i = 0; i < pack.stickers.length; i++) {
        const pct = 20 + Math.round(((i + 1) / pack.stickers.length) * 62);
        setPackProgress(pct, "Rendering sticker " + (i + 1) + "/" + pack.stickers.length + " (512\u00d7512 WebP)...");
        const item = await renderPackStickerToWebp(pack.stickers[i]);
        renderedStickers.push(item);
      }

      setPackProgress(92, "Building genuine .wastickers WhatsApp Pack...");
      const zipEntries = [
        { name: "pack_id.txt", data: pack.id },
        { name: "title.txt", data: pack.name },
        { name: "author.txt", data: pack.publisher },
        { name: "tray.png", data: trayPngBytes }
      ];
      renderedStickers.forEach((item, idx) => {
        zipEntries.push({
          name: (idx + 1) + "." + item.ext,
          data: item.bytes
        });
      });

      const zipBytes = buildZipArchiveBytes(zipEntries);
      const safePackSlug = pack.id.replace(/[^a-z0-9_-]/gi, "_");
      const wastickersFileName = "SigmaOG_" + safePackSlug + ".wastickers";
      const wastickersBlob = new Blob([zipBytes], { type: "application/octet-stream" });

      setPackProgress(100, "WhatsApp Sticker Pack Ready! Open with SigmaOG App to add to WhatsApp.");
      triggerBlobFileDownload(wastickersBlob, wastickersFileName);

      markWebPackAdded(pack.id);
      playMemeSfx("vine_boom");
      renderWebPacksGrid();
      openPackPreviewModal(pack, !isAndroid);
      showToast(
        isAndroid
          ? "Saved '" + wastickersFileName + "'! Tap the downloaded file and choose SigmaOG App to add directly to WhatsApp."
          : "Saved '" + wastickersFileName + "'! Open on Android with SigmaOG App to add directly to WhatsApp."
      );
    } catch (err) {
      showToast("Could not build pack right now — install SigmaOG Android APK for instant 1-tap Add to WhatsApp.");
    } finally {
      isExportingWebPack = false;
      if (addBtn) addBtn.disabled = false;
      if (openAppBtn) openAppBtn.disabled = false;
      if (dlFileBtn) dlFileBtn.disabled = false;
      if (currentModalPack) {
        const isLocked = isPackLockedByWebLimit(currentModalPack.id);
        const isAdded = isPackAddedOnWeb(currentModalPack.id);
        if (addBtnLabel) {
          addBtnLabel.textContent = isLocked
            ? "Unlock with Promo Code or APK"
            : isPromoUnlocked
              ? isAdded
                ? "Add Pack Again to WhatsApp (Unlimited)"
                : "Add Pack to WhatsApp (Unlimited Pro)"
              : isAdded
                ? "Add Pack Again to WhatsApp"
                : "Add Pack to WhatsApp (Direct)";
        }
      }
    }
  }

  function wireWebPackEvents() {
    const packCloseBtn = document.getElementById("packModalCloseBtn");
    const packModal = document.getElementById("packPreviewModal");
    const packAddBtn = document.getElementById("packModalAddBtn");
    const packOpenAppBtn = document.getElementById("packModalOpenAppBtn");
    const packDlBtn = document.getElementById("packModalDownloadFileBtn");

    if (packCloseBtn) packCloseBtn.addEventListener("click", closePackPreviewModal);
    if (packModal) {
      packModal.addEventListener("click", (e) => {
        if (e.target.id === "packPreviewModal") closePackPreviewModal();
      });
    }
    if (packAddBtn) {
      packAddBtn.addEventListener("click", () => {
        if (!currentModalPack) return;
        exportWebPackToWhatsApp(currentModalPack, "whatsapp");
      });
    }
    if (packOpenAppBtn) {
      packOpenAppBtn.addEventListener("click", () => {
        if (!currentModalPack) return;
        exportWebPackToWhatsApp(currentModalPack, "app");
      });
    }
    if (packDlBtn) {
      packDlBtn.addEventListener("click", () => {
        if (!currentModalPack) return;
        exportWebPackToWhatsApp(currentModalPack, "file");
      });
    }

    const promoInput = document.getElementById("promoCodeInput");
    const promoApplyBtn = document.getElementById("promoApplyBtn");
    const promoStatusMsg = document.getElementById("promoStatusMsg");
    if (promoApplyBtn && promoInput) {
      promoApplyBtn.addEventListener("click", () => {
        applyPromoCode(promoInput.value, promoStatusMsg, false);
      });
      promoInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          applyPromoCode(promoInput.value, promoStatusMsg, false);
        }
      });
      promoInput.addEventListener("input", () => {
        showPromoFeedback(promoStatusMsg, "", false);
      });
    }

    const gatePromoInput = document.getElementById("gatePromoInput");
    const gatePromoApplyBtn = document.getElementById("gatePromoApplyBtn");
    const gatePromoError = document.getElementById("gatePromoError");
    if (gatePromoApplyBtn && gatePromoInput) {
      gatePromoApplyBtn.addEventListener("click", () => {
        applyPromoCode(gatePromoInput.value, gatePromoError, true);
      });
      gatePromoInput.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          applyPromoCode(gatePromoInput.value, gatePromoError, true);
        }
      });
      gatePromoInput.addEventListener("input", () => {
        showPromoFeedback(gatePromoError, "", false);
      });
    }

    const gateCloseBtn = document.getElementById("apkGateCloseBtn");
    const gateLaterBtn = document.getElementById("apkGateLaterBtn");
    const gateModal = document.getElementById("apkGateModal");
    if (gateCloseBtn) gateCloseBtn.addEventListener("click", closeApkGateModal);
    if (gateLaterBtn) gateLaterBtn.addEventListener("click", closeApkGateModal);
    if (gateModal) {
      gateModal.addEventListener("click", (e) => {
        if (e.target.id === "apkGateModal") closeApkGateModal();
      });
    }

    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        if (currentModalPack) closePackPreviewModal();
        const gm = document.getElementById("apkGateModal");
        if (gm && !gm.classList.contains("hidden")) closeApkGateModal();
      }
    });
  }

  function handleIncomingPackQueryParam() {
    try {
      const params = new URLSearchParams(window.location.search);
      const promoParam = (params.get("promo") || "").trim().toUpperCase();
      if (promoParam === PROMO_UNLOCK_CODE && !isPromoUnlocked) {
        applyPromoCode(promoParam, document.getElementById("promoStatusMsg"), false);
      }

      const packParam = (params.get("pack") || "").trim();
      const installPrompt = params.get("install_app") === "1";
      if (!packParam) return;

      if (packParam === "pack_internet_real_memes") {
        const liveSection = document.getElementById("live-memes");
        if (liveSection) liveSection.scrollIntoView({ behavior: "smooth" });
        showToast("Showing Live Internet Memes pack — open Android app for 1-click WhatsApp import!");
        return;
      }

      const matchedWebPack = getPackById(packParam);
      if (matchedWebPack) {
        const packsSection = document.getElementById("packs");
        if (packsSection) packsSection.scrollIntoView({ behavior: "smooth" });
        openPackPreviewModal(matchedWebPack, installPrompt);
        showToast(
          installPrompt
            ? "Install SigmaOG Android APK below to add '" + matchedWebPack.name + "' directly into WhatsApp!"
            : "Opened '" + matchedWebPack.name + "' WhatsApp pack!"
        );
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
  loadClaimedWebPackId();
  loadPromoUnlockedState();
  initStaticAssetFallbacks();
  setupApkDownloadLinks();
  setupCarousel();
  wireEvents();
  wireWebPackEvents();
  renderWebPacksGrid();
  updateFavCountUI();
  renderRecentlyUsed();
  renderStickerGrid();
  loadLiveInternetMemes();
  handleIncomingPackQueryParam();
  initFloatingUpdateNotification();
})();
