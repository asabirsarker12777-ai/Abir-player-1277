(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player-1277";
  const REPO_URL = `https://github.com/${REPO_OWNER}/${REPO_NAME}`;
  const RELEASES_PAGE = `${REPO_URL}/releases`;
  const LATEST_RELEASE_PAGE = `${RELEASES_PAGE}/latest`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;
  const RAW_MAIN_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/main/app-release.apk`;
  const RAW_MASTER_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/master/app-release.apk`;
  const CACHE_KEY = "abir_latest_release_1277_v4";

  const prefersReducedMotion =
    window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const isFinePointer =
    window.matchMedia && window.matchMedia("(hover: hover) and (pointer: fine)").matches;
  const isCompactViewport = window.innerWidth <= 680;

  const DEFAULT_NOTES = [
    "Share-to-ABIR: send any YouTube or web link straight into the Media Downloader",
    "Dedicated Running Downloads page with live progress, pause, resume & cancel",
    "Keep-Screen-On during video playback & smoother R8-optimized performance",
    "YouTube MP4 & Audio downloads via NewPipeExtractor with background merging",
    "Full-screen In-App Auto-Updater powered by GitHub Releases"
  ];

  const DEFAULT_APK = {
    apkUrl: RAW_MAIN_APK,
    mirrorUrl: RELEASES_PAGE,
    apkName: "app-release.apk",
    versionName: "",
    versionCode: 0,
    publishedAt: "",
    notes: DEFAULT_NOTES
  };

  document.documentElement.classList.add("js-ready");

  const releaseBadge = document.getElementById("release-badge");
  const navDownloadBtn = document.getElementById("nav-download-btn");
  const downloadBtn = document.getElementById("download-apk-btn");
  const downloadLabel = document.getElementById("download-btn-label");
  const mirrorBtn = document.getElementById("mirror-apk-btn");
  const copyApkBtn = document.getElementById("copy-apk-btn");
  const webviewNotice = document.getElementById("webview-notice");
  const dateMeta = document.getElementById("release-date-meta");
  const releaseHint = document.getElementById("release-status-hint");
  const changelogTitle = document.getElementById("changelog-title");
  const changelogList = document.getElementById("changelog-list");
  const copyRepoBtn = document.getElementById("copy-repo-btn");
  const glassToast = document.getElementById("glass-toast");
  const glassToastText = document.getElementById("glass-toast-text");

  let toastTimer = null;

  function showToast(message) {
    if (!glassToast || !glassToastText) return;
    glassToastText.textContent = message;
    glassToast.hidden = false;
    requestAnimationFrame(() => {
      glassToast.classList.add("show");
    });
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      glassToast.classList.remove("show");
      setTimeout(() => {
        if (!glassToast.classList.contains("show")) {
          glassToast.hidden = true;
        }
      }, 260);
    }, 2400);
  }

  function isInAppWebView() {
    const ua = navigator.userAgent || "";
    return /FBAN|FBAV|Instagram|Telegram|WhatsApp|Line\/|wv\)|; wv/i.test(ua);
  }

  if (webviewNotice && isInAppWebView()) {
    webviewNotice.hidden = false;
  }

  function formatDate(isoString) {
    if (!isoString) return "";
    const d = new Date(isoString);
    if (Number.isNaN(d.getTime())) return "";
    return d.toLocaleDateString(undefined, {
      year: "numeric",
      month: "short",
      day: "numeric"
    });
  }

  function parseCleanChangelogLines(rawBody) {
    if (!rawBody || typeof rawBody !== "string") return DEFAULT_NOTES;
    const cleaned = rawBody
      .split(/\r?\n/)
      .map((line) => line.replace(/^[\s*\-•]+/, "").trim())
      .filter((line) => line.length > 0)
      .filter((line) => !/^versioncode\s*[:=]/i.test(line))
      .filter((line) => !/^versionname\s*[:=]/i.test(line))
      .map((line) =>
        line
          .replace(/\bv?\d+\.\d+(?:\.\d+)?\b/gi, "")
          .replace(/\s{2,}/g, " ")
          .trim()
      )
      .filter((line) => line.length > 3);

    return cleaned.length > 0 ? cleaned.slice(0, 8) : DEFAULT_NOTES;
  }

  function pickApkAsset(assets) {
    if (!Array.isArray(assets)) return null;
    const apks = assets.filter(
      (a) =>
        a &&
        typeof a.name === "string" &&
        a.name.toLowerCase().endsWith(".apk") &&
        typeof a.browser_download_url === "string"
    );
    if (apks.length === 0) return null;
    apks.sort((a, b) => {
      const score = (name) => {
        const lower = name.toLowerCase();
        if (lower.includes("debug")) return -10;
        if (lower.includes("release") || lower.includes("abir-player")) return 3;
        if (lower.includes("universal") || lower.includes("arm64")) return 2;
        return 1;
      };
      return score(b.name) - score(a.name);
    });
    return apks[0];
  }

  let currentApkUrl = DEFAULT_APK.apkUrl;

  function renderNotesList(notes) {
    if (!changelogList) return;
    const items = Array.isArray(notes) && notes.length > 0 ? notes : DEFAULT_NOTES;
    changelogList.textContent = "";
    items.forEach((line) => {
      const li = document.createElement("li");
      li.textContent = line;
      changelogList.appendChild(li);
    });
  }

  function extractVersionString(text) {
    if (!text || typeof text !== "string") return "";
    const match = text.match(/v?(\d+(?:\.\d+)+)/i);
    return match ? match[1] : "";
  }

  function compareVersions(a, b) {
    const parse = (v) =>
      String(v || "")
        .replace(/^v/i, "")
        .split(".")
        .map((n) => parseInt(n, 10))
        .map((n) => (Number.isFinite(n) ? n : 0));
    const pa = parse(a);
    const pb = parse(b);
    const len = Math.max(pa.length, pb.length);
    for (let i = 0; i < len; i++) {
      const da = pa[i] || 0;
      const db = pb[i] || 0;
      if (da !== db) return da - db;
    }
    return 0;
  }

  function withRawCacheBust(url) {
    return url;
  }

  function applyReleaseData(info, hintText) {
    if (!info || !info.apkUrl) return;
    currentApkUrl = info.apkUrl;

    if (releaseBadge) {
      releaseBadge.textContent = "LATEST OFFICIAL RELEASE · ANDROID";
    }
    if (downloadBtn) {
      downloadBtn.href = info.apkUrl;
      downloadBtn.removeAttribute("download");
    }
    if (navDownloadBtn) {
      navDownloadBtn.href = info.apkUrl;
    }
    if (downloadLabel) {
      downloadLabel.textContent = "Download Latest APK";
    }
    if (mirrorBtn) {
      mirrorBtn.href = info.mirrorUrl || RELEASES_PAGE;
    }
    if (hintText && releaseHint) {
      releaseHint.textContent = hintText;
    }

    const pubDate = formatDate(info.publishedAt);
    if (dateMeta) {
      dateMeta.textContent = pubDate ? `Updated ${pubDate}` : "Direct APK · Auto-Update Ready";
    }
    if (changelogTitle) {
      changelogTitle.textContent = "Latest Release Highlights";
    }
    renderNotesList(info.notes);
  }

  function readCachedRelease() {
    try {
      const raw = localStorage.getItem(CACHE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      return parsed &&
        typeof parsed.apkUrl === "string" &&
        parsed.apkUrl.startsWith("https://") &&
        !parsed.apkUrl.toLowerCase().includes("app-debug.apk")
        ? parsed
        : null;
    } catch (_) {
      return null;
    }
  }

  function writeCachedRelease(info) {
    try {
      localStorage.setItem(CACHE_KEY, JSON.stringify(info));
    } catch (_) {
      // Ignore storage quota or private mode restrictions
    }
  }

  const initialInfo = readCachedRelease() || DEFAULT_APK;
  applyReleaseData(initialInfo, "Syncing latest APK package from GitHub Releases...");

  async function findVerifiedRawApk() {
    for (const url of [RAW_MAIN_APK, RAW_MASTER_APK]) {
      try {
        const res = await fetch(url, { method: "HEAD", cache: "no-store" });
        if (res.ok) return url;
      } catch (_) {
        // Ignore transient network errors
      }
    }
    return null;
  }

  async function fetchGitHubRelease() {
    try {
      const res = await fetch(LATEST_API, {
        headers: { Accept: "application/vnd.github+json" },
        cache: "no-store"
      });
      if (!res.ok) {
        return { ok: false, status: res.status };
      }
      const release = await res.json();
      const apkAsset = pickApkAsset(release.assets);
      if (!apkAsset) {
        return { ok: false, status: 404, htmlUrl: release.html_url || RELEASES_PAGE };
      }
      const parsedVersion =
        extractVersionString(release.tag_name) ||
        extractVersionString(release.name) ||
        extractVersionString(apkAsset.name);
      return {
        ok: true,
        info: {
          apkUrl: apkAsset.browser_download_url,
          mirrorUrl: release.html_url || RELEASES_PAGE,
          apkName: apkAsset.name,
          versionName: parsedVersion,
          versionCode: 0,
          publishedAt: release.published_at || "",
          notes: parseCleanChangelogLines(release.body || "")
        }
      };
    } catch (_) {
      return { ok: false, status: 0 };
    }
  }

  async function fetchVersionManifest() {
    try {
      const res = await fetch(`version.json?t=${Date.now()}`, { cache: "no-store" });
      if (!res.ok) return null;
      const data = await res.json();
      if (!data || typeof data.apkUrl !== "string") return null;
      const versionName = extractVersionString(String(data.versionName || ""));
      const versionCode = Number.isFinite(Number(data.versionCode)) ? Number(data.versionCode) : 0;
      const cleanName = data.apkUrl.split("/").pop()?.split("?")[0] || "app-release.apk";
      return {
        apkUrl: withRawCacheBust(data.apkUrl),
        mirrorUrl: data.fallbackApkUrl || RELEASES_PAGE,
        apkName: cleanName,
        versionName,
        versionCode,
        publishedAt: "",
        notes: parseCleanChangelogLines(data.changelog || "")
      };
    } catch (_) {
      return null;
    }
  }

  async function loadLatestRelease() {
    const [releaseResult, manifestInfo, verifiedRawApk] = await Promise.all([
      fetchGitHubRelease(),
      fetchVersionManifest(),
      findVerifiedRawApk()
    ]);

    if (manifestInfo && releaseResult.ok) {
      const relVer = releaseResult.info.versionName;
      const manVer = manifestInfo.versionName;
      const releaseIsStrictlyNewer =
        Boolean(relVer) && Boolean(manVer) && compareVersions(relVer, manVer) > 0;

      if (releaseIsStrictlyNewer) {
        const liveInfo = {
          ...releaseResult.info,
          mirrorUrl: releaseResult.info.mirrorUrl || RELEASES_PAGE
        };
        writeCachedRelease(liveInfo);
        applyReleaseData(liveInfo, `Direct APK ready from GitHub Releases (${liveInfo.apkName}).`);
        return;
      }

      const targetInfo = {
        ...manifestInfo,
        mirrorUrl: manifestInfo.mirrorUrl || releaseResult.info.mirrorUrl || RELEASES_PAGE,
        publishedAt:
          relVer && manVer && compareVersions(relVer, manVer) === 0
            ? releaseResult.info.publishedAt
            : ""
      };
      writeCachedRelease(targetInfo);
      applyReleaseData(targetInfo, `Direct latest release APK ready (${targetInfo.apkName}).`);
      return;
    }

    if (manifestInfo) {
      writeCachedRelease(manifestInfo);
      applyReleaseData(manifestInfo, `Direct latest release APK ready (${manifestInfo.apkName}).`);
      return;
    }

    if (releaseResult.ok) {
      const liveInfo = {
        ...releaseResult.info,
        mirrorUrl: releaseResult.info.mirrorUrl || RELEASES_PAGE
      };
      writeCachedRelease(liveInfo);
      applyReleaseData(liveInfo, `Direct APK ready from GitHub Releases (${liveInfo.apkName}).`);
      return;
    }

    if (verifiedRawApk) {
      const rawFallback = {
        ...DEFAULT_APK,
        apkUrl: verifiedRawApk,
        mirrorUrl: RELEASES_PAGE,
        apkName: "app-release.apk"
      };
      writeCachedRelease(rawFallback);
      applyReleaseData(rawFallback, "Direct repository release APK mirror ready.");
      return;
    }

    const safeTarget =
      releaseResult.status === 404
        ? (releaseResult.htmlUrl || RELEASES_PAGE)
        : LATEST_RELEASE_PAGE;
    applyReleaseData(
      {
        ...DEFAULT_APK,
        apkUrl: safeTarget,
        mirrorUrl: RELEASES_PAGE
      },
      "Tap Download to fetch the newest official APK directly from GitHub Releases."
    );
  }

  if (copyApkBtn) {
    copyApkBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(currentApkUrl);
        showToast("Direct APK link copied");
      } catch (_) {
        window.prompt("Copy this direct APK download URL:", currentApkUrl);
      }
    });
  }

  if (copyRepoBtn) {
    copyRepoBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(REPO_URL);
        showToast("Auto-update repository URL copied");
      } catch (_) {
        window.prompt("Copy this URL for In-App Updates:", REPO_URL);
      }
    });
  }

  /* =========================================================
     LIGHTWEIGHT CANVAS PARTICLE & LIGHT TRAIL SYSTEM
     ========================================================= */
  (function initParticles() {
    if (prefersReducedMotion) return;
    const canvas = document.getElementById("particle-canvas");
    if (!canvas) return;
    const ctx = canvas.getContext("2d", { alpha: true });
    if (!ctx) return;

    const palette = [
      "rgba(56, 189, 248,",
      "rgba(139, 92, 246,",
      "rgba(59, 130, 246,",
      "rgba(248, 250, 252,"
    ];
    let width = 0;
    let height = 0;
    let particles = [];
    let rafId = null;
    let running = true;

    function resize() {
      const dpr = Math.min(window.devicePixelRatio || 1, 1.5);
      width = window.innerWidth;
      height = window.innerHeight;
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

      const count = width <= 680 ? 22 : width <= 1100 ? 34 : 46;
      particles = Array.from({ length: count }, () => ({
        x: Math.random() * width,
        y: Math.random() * height,
        vx: (Math.random() - 0.5) * 0.28,
        vy: -0.14 - Math.random() * 0.24,
        r: 1 + Math.random() * 1.9,
        alpha: 0.2 + Math.random() * 0.55,
        color: palette[Math.floor(Math.random() * palette.length)]
      }));
    }

    function tick() {
      if (!running) {
        rafId = null;
        return;
      }
      ctx.clearRect(0, 0, width, height);

      const linkDist = width <= 680 ? 85 : 120;
      for (let i = 0; i < particles.length; i++) {
        const p = particles[i];
        p.x += p.vx;
        p.y += p.vy;
        if (p.y < -10) {
          p.y = height + 10;
          p.x = Math.random() * width;
        }
        if (p.x < -10) p.x = width + 10;
        if (p.x > width + 10) p.x = -10;

        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fillStyle = `${p.color}${p.alpha.toFixed(2)})`;
        ctx.fill();

        // Delicate connecting light trails between nearby particles
        for (let j = i + 1; j < particles.length; j++) {
          const q = particles[j];
          const dx = p.x - q.x;
          const dy = p.y - q.y;
          const dist = Math.hypot(dx, dy);
          if (dist < linkDist) {
            const lineAlpha = (1 - dist / linkDist) * 0.14;
            ctx.beginPath();
            ctx.moveTo(p.x, p.y);
            ctx.lineTo(q.x, q.y);
            ctx.strokeStyle = `rgba(96, 165, 250, ${lineAlpha.toFixed(3)})`;
            ctx.lineWidth = 0.8;
            ctx.stroke();
          }
        }
      }
      rafId = requestAnimationFrame(tick);
    }

    function start() {
      if (document.hidden || rafId !== null) return;
      running = true;
      rafId = requestAnimationFrame(tick);
    }

    function stop() {
      running = false;
      if (rafId !== null) {
        cancelAnimationFrame(rafId);
        rafId = null;
      }
    }

    resize();
    start();

    let resizeTimer = null;
    window.addEventListener("resize", () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(resize, 160);
    }, { passive: true });

    document.addEventListener("visibilitychange", () => {
      if (document.hidden) stop();
      else start();
    });
  })();

  /* =========================================================
     SMOOTH SLIDING NAVIGATION INDICATOR
     ========================================================= */
  const navLinksWrap = document.getElementById("nav-links");
  const navIndicator = document.getElementById("nav-indicator");
  const navAnchors = navLinksWrap ? Array.from(navLinksWrap.querySelectorAll("a[data-section]")) : [];
  let activeNavAnchor = null;

  function moveNavIndicator(target) {
    if (!navIndicator || !navLinksWrap || !target) {
      if (navIndicator) navIndicator.style.opacity = "0";
      return;
    }
    const wrapRect = navLinksWrap.getBoundingClientRect();
    const targetRect = target.getBoundingClientRect();
    if (targetRect.width === 0) return;
    navIndicator.style.width = `${targetRect.width}px`;
    navIndicator.style.transform = `translate3d(${targetRect.left - wrapRect.left}px, 0, 0)`;
    navIndicator.style.opacity = "1";
  }

  navAnchors.forEach((a) => {
    a.addEventListener("mouseenter", () => moveNavIndicator(a));
    a.addEventListener("click", () => {
      navAnchors.forEach((n) => n.classList.remove("is-active"));
      a.classList.add("is-active");
      activeNavAnchor = a;
      moveNavIndicator(a);
    });
  });

  if (navLinksWrap) {
    navLinksWrap.addEventListener("mouseleave", () => {
      moveNavIndicator(activeNavAnchor);
    });
  }

  if ("IntersectionObserver" in window && navAnchors.length > 0) {
    const navObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            const id = entry.target.id;
            const match = navAnchors.find((a) => a.getAttribute("data-section") === id);
            if (match) {
              navAnchors.forEach((n) => n.classList.remove("is-active"));
              match.classList.add("is-active");
              activeNavAnchor = match;
              moveNavIndicator(match);
            }
          }
        });
      },
      { rootMargin: "-35% 0px -55% 0px", threshold: 0 }
    );
    navAnchors.forEach((a) => {
      const sec = document.getElementById(a.getAttribute("data-section"));
      if (sec) navObserver.observe(sec);
    });
  }

  /* =========================================================
     SCROLL PROGRESS BAR + PARALLAX + 3D STAGE TILT
     ========================================================= */
  const progressBar = document.getElementById("scroll-progress-bar");
  const auroraLayer = document.getElementById("aurora-layer");
  const heroParallax = document.getElementById("hero-parallax");
  const screensStage = document.getElementById("screens-stage");
  let scrollTicking = false;

  function updateScrollEffects() {
    scrollTicking = false;
    const scrollY = window.scrollY || 0;
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    if (progressBar) {
      progressBar.style.transform = `scaleX(${Math.min(1, Math.max(0, scrollY / maxScroll)).toFixed(4)})`;
    }
    if (prefersReducedMotion) return;

    if (auroraLayer) {
      const offset = Math.min(scrollY * 0.08, 120);
      auroraLayer.style.transform = `translate3d(0, ${-offset.toFixed(1)}px, 0)`;
    }
    if (heroParallax && scrollY < 900) {
      const y = scrollY * 0.14;
      heroParallax.style.transform = `translate3d(0, ${y.toFixed(1)}px, 0)`;
    }
    if (screensStage && !isCompactViewport) {
      const rect = screensStage.getBoundingClientRect();
      const vpMid = window.innerHeight / 2;
      const distNorm = Math.max(-1, Math.min(1, (rect.top + rect.height / 2 - vpMid) / window.innerHeight));
      const tiltX = distNorm * 8.5;
      screensStage.style.transform = `perspective(1400px) rotateX(${tiltX.toFixed(2)}deg)`;
    }
  }

  window.addEventListener(
    "scroll",
    () => {
      if (scrollTicking) return;
      scrollTicking = true;
      requestAnimationFrame(updateScrollEffects);
    },
    { passive: true }
  );
  updateScrollEffects();

  /* =========================================================
     INTERACTIVE 3D SMARTPHONE SHOWCASE & AUTO CAROUSEL
     ========================================================= */
  const screenTabs = Array.from(document.querySelectorAll(".screen-tab"));
  const screenShots = Array.from(document.querySelectorAll(".phone-shot"));
  const screensCarousel = document.getElementById("screens-carousel");
  const screensSection = document.getElementById("screenshots");
  const activeCaption = document.getElementById("active-screen-caption");
  const prevBtn = document.getElementById("carousel-prev");
  const nextBtn = document.getElementById("carousel-next");
  const lightbox = document.getElementById("screen-lightbox");
  const lightboxImg = document.getElementById("lightbox-img");
  const lightboxCaption = document.getElementById("lightbox-caption");
  const lightboxClose = document.getElementById("lightbox-close");

  const AUTO_DELAY_MS = 4600;
  let activeIndex = 2; // Start centered on Home
  let scrollRafId = null;
  let autoTimer = null;
  let isStageInView = true;
  let isCarouselPaused = false;
  let lastCaption = "";

  function setFocusedMetadata(index) {
    if (index < 0 || index >= screenShots.length) return;
    activeIndex = index;

    screenTabs.forEach((tab, idx) => {
      const selected = idx === index;
      tab.classList.toggle("is-active", selected);
      tab.classList.remove("is-autoplay");
      tab.setAttribute("aria-selected", selected ? "true" : "false");
      if (selected && !prefersReducedMotion && isStageInView && !isCarouselPaused && !document.hidden) {
        // Trigger CSS progress animation restart
        void tab.offsetWidth;
        tab.classList.add("is-autoplay");
      }
    });

    screenShots.forEach((shot, idx) => {
      shot.classList.toggle("is-focused", idx === index);
    });

    const targetShot = screenShots[index];
    const caption = targetShot.getAttribute("data-caption") || "";
    const nextText = caption ? `${caption} · Tap center photo to zoom` : "";
    if (activeCaption && nextText && nextText !== lastCaption) {
      lastCaption = nextText;
      if (!prefersReducedMotion) {
        activeCaption.classList.add("is-changing");
        setTimeout(() => {
          activeCaption.textContent = nextText;
          activeCaption.classList.remove("is-changing");
        }, 120);
      } else {
        activeCaption.textContent = nextText;
      }
    }

    if (prevBtn) prevBtn.disabled = index <= 0;
    if (nextBtn) nextBtn.disabled = index >= screenShots.length - 1;
  }

  function updateCarouselTransforms() {
    scrollRafId = null;
    if (!screensCarousel || screenShots.length === 0) return;

    const carouselCenter = screensCarousel.scrollLeft + screensCarousel.clientWidth / 2;
    const firstWidth = screenShots[0].offsetWidth || 220;
    const secondLeft = screenShots[1] ? screenShots[1].offsetLeft : firstWidth;
    const stepDistance = Math.max(firstWidth, secondLeft - screenShots[0].offsetLeft);

    let closestIdx = activeIndex;
    let closestDist = Infinity;

    screenShots.forEach((shot, idx) => {
      const cardCenter = shot.offsetLeft + shot.offsetWidth / 2;
      const signed = (cardCenter - carouselCenter) / stepDistance;
      const norm = Math.min(1.5, Math.abs(signed));
      if (Math.abs(cardCenter - carouselCenter) < closestDist) {
        closestDist = Math.abs(cardCenter - carouselCenter);
        closestIdx = idx;
      }
      const focusWeight = Math.max(0, 1 - norm);
      const scale = 0.78 + 0.30 * focusWeight;
      const opacity = Math.max(0.32, 0.50 + 0.50 * focusWeight);
      const rotateY = prefersReducedMotion ? 0 : Math.max(-28, Math.min(28, -signed * 20));
      const translateZ = prefersReducedMotion ? 0 : focusWeight * 48;

      shot.style.transform = `translateZ(${translateZ.toFixed(1)}px) scale(${scale.toFixed(4)}) rotateY(${rotateY.toFixed(2)}deg)`;
      shot.style.opacity = opacity.toFixed(3);
      shot.style.zIndex = focusWeight > 0.55 ? "5" : focusWeight > 0.2 ? "3" : "1";
    });

    if (closestIdx !== activeIndex) {
      setFocusedMetadata(closestIdx);
    }
  }

  function scheduleTransformUpdate() {
    if (scrollRafId !== null) return;
    scrollRafId = requestAnimationFrame(updateCarouselTransforms);
  }

  function scrollToScreen(index, smooth = true) {
    if (!screensCarousel || index < 0 || index >= screenShots.length) return;
    const target = screenShots[index];
    const targetLeft =
      target.offsetLeft + target.offsetWidth / 2 - screensCarousel.clientWidth / 2;
    screensCarousel.scrollTo({
      left: Math.max(0, targetLeft),
      behavior: smooth && !prefersReducedMotion ? "smooth" : "auto"
    });
    setFocusedMetadata(index);
    scheduleTransformUpdate();
    restartAutoplay();
  }

  function stopAutoplay() {
    if (autoTimer !== null) {
      clearInterval(autoTimer);
      autoTimer = null;
    }
    screenTabs.forEach((tab) => tab.classList.remove("is-autoplay"));
  }

  function restartAutoplay() {
    stopAutoplay();
    if (prefersReducedMotion || isCarouselPaused || !isStageInView || document.hidden) return;
    if (lightbox && !lightbox.hidden) return;
    const activeTab = screenTabs[activeIndex];
    if (activeTab) {
      void activeTab.offsetWidth;
      activeTab.classList.add("is-autoplay");
    }
    autoTimer = setInterval(() => {
      const next = (activeIndex + 1) % screenShots.length;
      scrollToScreen(next, true);
    }, AUTO_DELAY_MS);
  }

  screenTabs.forEach((tab, idx) => {
    tab.addEventListener("click", () => scrollToScreen(idx, true));
  });

  if (prevBtn) {
    prevBtn.addEventListener("click", () => scrollToScreen(Math.max(0, activeIndex - 1), true));
  }

  if (nextBtn) {
    nextBtn.addEventListener("click", () => scrollToScreen(Math.min(screenShots.length - 1, activeIndex + 1), true));
  }

  function openLightbox(shot) {
    if (!lightbox || !lightboxImg || !lightboxCaption) return;
    const img = shot.querySelector("img");
    if (!img) return;
    lightboxImg.src = img.src;
    lightboxImg.alt = img.alt;
    lightboxCaption.textContent = shot.getAttribute("data-caption") || "";
    lightbox.hidden = false;
    stopAutoplay();
  }

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.hidden = true;
    restartAutoplay();
  }

  let isPointerDown = false;
  let dragMoved = false;
  let dragStartX = 0;
  let dragStartScroll = 0;

  if (screensCarousel) {
    screensCarousel.addEventListener("scroll", scheduleTransformUpdate, { passive: true });
    screensCarousel.addEventListener("mouseenter", () => {
      isCarouselPaused = true;
      stopAutoplay();
    });
    screensCarousel.addEventListener("mouseleave", () => {
      isCarouselPaused = false;
      restartAutoplay();
    });
    screensCarousel.addEventListener(
      "touchstart",
      () => {
        isCarouselPaused = true;
        stopAutoplay();
      },
      { passive: true }
    );
    screensCarousel.addEventListener(
      "touchend",
      () => {
        isCarouselPaused = false;
        setTimeout(restartAutoplay, 1200);
      },
      { passive: true }
    );

    screensCarousel.addEventListener("pointerdown", (e) => {
      if (e.pointerType !== "mouse") return;
      isPointerDown = true;
      dragMoved = false;
      dragStartX = e.clientX;
      dragStartScroll = screensCarousel.scrollLeft;
      screensCarousel.classList.add("is-dragging");
    });

    window.addEventListener("pointermove", (e) => {
      if (!isPointerDown || !screensCarousel) return;
      const dx = e.clientX - dragStartX;
      if (Math.abs(dx) > 6) dragMoved = true;
      if (dragMoved) screensCarousel.scrollLeft = dragStartScroll - dx;
    });

    window.addEventListener("pointerup", () => {
      if (!isPointerDown || !screensCarousel) return;
      isPointerDown = false;
      screensCarousel.classList.remove("is-dragging");
      if (dragMoved) scrollToScreen(activeIndex, true);
    });

    window.addEventListener("resize", () => {
      scrollToScreen(activeIndex, false);
      if (activeNavAnchor) moveNavIndicator(activeNavAnchor);
    }, { passive: true });
  }

  screenShots.forEach((shot, idx) => {
    shot.addEventListener("click", () => {
      if (dragMoved) {
        dragMoved = false;
        return;
      }
      if (idx === activeIndex) {
        openLightbox(shot);
      } else {
        scrollToScreen(idx, true);
      }
    });
  });

  if (lightboxClose) lightboxClose.addEventListener("click", closeLightbox);
  if (lightbox) {
    lightbox.addEventListener("click", (e) => {
      if (e.target === lightbox) closeLightbox();
    });
  }
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && lightbox && !lightbox.hidden) {
      closeLightbox();
    } else if (lightbox && lightbox.hidden && isStageInView) {
      if (e.key === "ArrowLeft") scrollToScreen(Math.max(0, activeIndex - 1), true);
      if (e.key === "ArrowRight") scrollToScreen(Math.min(screenShots.length - 1, activeIndex + 1), true);
    }
  });

  document.addEventListener("visibilitychange", () => {
    if (document.hidden) stopAutoplay();
    else restartAutoplay();
  });

  // Pause carousel autoplay & offscreen section ambient animations
  if ("IntersectionObserver" in window && screensSection) {
    const stageObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          isStageInView = entry.isIntersecting;
          if (isStageInView) restartAutoplay();
          else stopAutoplay();
        });
      },
      { threshold: 0.15 }
    );
    stageObserver.observe(screensSection);
  }

  scrollToScreen(activeIndex, false);

  /* =========================================================
     INTERACTIVE 3D HOVER TILT & CURSOR SPOTLIGHT (DESKTOP)
     ========================================================= */
  if (isFinePointer && !prefersReducedMotion) {
    const tiltCards = Array.from(document.querySelectorAll(".tilt-card"));
    tiltCards.forEach((card) => {
      let frameId = null;
      card.addEventListener("pointermove", (e) => {
        if (e.pointerType !== "mouse") return;
        const rect = card.getBoundingClientRect();
        const px = (e.clientX - rect.left) / rect.width;
        const py = (e.clientY - rect.top) / rect.height;
        const maxTilt = card.classList.contains("yt-spotlight") ? 3.2 : 6;
        const rx = (0.5 - py) * maxTilt * 2;
        const ry = (px - 0.5) * maxTilt * 2;

        if (frameId) cancelAnimationFrame(frameId);
        frameId = requestAnimationFrame(() => {
          card.style.setProperty("--mx", `${(px * 100).toFixed(1)}%`);
          card.style.setProperty("--my", `${(py * 100).toFixed(1)}%`);
          card.style.transform = `perspective(950px) rotateX(${rx.toFixed(2)}deg) rotateY(${ry.toFixed(2)}deg) translate3d(0, -3px, 0)`;
        });
      });

      card.addEventListener("pointerleave", () => {
        if (frameId) cancelAnimationFrame(frameId);
        card.style.transform = "";
      });
    });
  }

  /* =========================================================
     SCROLL REVEAL + OFFSCREEN ANIMATION PAUSING
     ========================================================= */
  const revealNodes = Array.from(document.querySelectorAll(".reveal"));
  if ("IntersectionObserver" in window && revealNodes.length > 0) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            entry.target.classList.remove("is-offscreen");
          } else {
            entry.target.classList.add("is-offscreen");
          }
        });
      },
      { threshold: 0.06, rootMargin: "0px 0px -24px 0px" }
    );
    revealNodes.forEach((node) => observer.observe(node));
  } else {
    revealNodes.forEach((node) => node.classList.add("is-visible"));
  }

  // Pause hero logo animations when scrolled far past hero
  const heroSection = document.getElementById("hero-section");
  if ("IntersectionObserver" in window && heroSection) {
    const heroObs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          heroSection.classList.toggle("is-offscreen", !entry.isIntersecting);
        });
      },
      { threshold: 0.01 }
    );
    heroObs.observe(heroSection);
  }

  loadLatestRelease();
})();
