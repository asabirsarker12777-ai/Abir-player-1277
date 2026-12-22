(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player-1277";
  const REPO_URL = `https://github.com/${REPO_OWNER}/${REPO_NAME}`;
  const RELEASES_PAGE = `${REPO_URL}/releases`;
  const LATEST_RELEASE_PAGE = `${RELEASES_PAGE}/latest`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;
  const RAW_MAIN_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/main/app-release.apk`;
  const RAW_MASTER_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/master/app-release.apk`;
  const CACHE_KEY = "abir_latest_release_1277_amoled_v3";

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
      }, 240);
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

  function withRawCacheBust(url, versionName, versionCode) {
    if (!url || !url.includes("raw.githubusercontent.com")) return url;
    const tag = [versionName, versionCode].filter(Boolean).join("-");
    if (!tag) return url;
    const sep = url.includes("?") ? "&" : "?";
    return `${url}${sep}v=${encodeURIComponent(tag)}`;
  }

  function applyReleaseData(info, hintText) {
    if (!info || !info.apkUrl) return;
    currentApkUrl = info.apkUrl;
    const vLabel = info.versionName ? `v${String(info.versionName).replace(/^v/i, "")}` : "";

    if (releaseBadge) {
      releaseBadge.textContent = vLabel
        ? `LATEST OFFICIAL RELEASE · ${vLabel} · ANDROID`
        : "LATEST OFFICIAL RELEASE · ANDROID";
    }
    if (downloadBtn) {
      downloadBtn.href = info.apkUrl;
      downloadBtn.removeAttribute("download");
    }
    if (navDownloadBtn) {
      navDownloadBtn.href = info.apkUrl;
    }
    if (downloadLabel) {
      downloadLabel.textContent = vLabel ? `Download APK ${vLabel}` : "Download Latest APK";
    }
    if (mirrorBtn) {
      mirrorBtn.href = info.mirrorUrl || RELEASES_PAGE;
    }
    if (hintText && releaseHint) {
      releaseHint.textContent = hintText;
    }

    const pubDate = formatDate(info.publishedAt);
    if (dateMeta) {
      if (pubDate) {
        dateMeta.textContent = `Updated ${pubDate}`;
      } else if (vLabel) {
        dateMeta.textContent = `${vLabel} · Android APK`;
      }
    }
    if (changelogTitle) {
      changelogTitle.textContent = vLabel ? `What's New in ${vLabel}` : "Latest Release Highlights";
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
        apkUrl: withRawCacheBust(data.apkUrl, versionName, versionCode),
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

    // Compare version.json (main/app-release.apk) against GitHub Releases API so the website
    // never serves an older GitHub Release when a newer APK is already pushed to main.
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
        mirrorUrl:
          manifestInfo.mirrorUrl || releaseResult.info.mirrorUrl || RELEASES_PAGE,
        publishedAt:
          relVer && manVer && compareVersions(relVer, manVer) === 0
            ? releaseResult.info.publishedAt
            : ""
      };
      writeCachedRelease(targetInfo);
      applyReleaseData(
        targetInfo,
        `Direct latest release APK ready (${targetInfo.versionName ? `v${targetInfo.versionName}` : targetInfo.apkName}).`
      );
      return;
    }

    if (manifestInfo) {
      writeCachedRelease(manifestInfo);
      applyReleaseData(
        manifestInfo,
        `Direct latest release APK ready (${manifestInfo.versionName ? `v${manifestInfo.versionName}` : manifestInfo.apkName}).`
      );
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

  // Interactive 3-in-View Center-Focus Carousel, Smooth Swipe & Lightbox
  const screenTabs = Array.from(document.querySelectorAll(".screen-tab"));
  const screenShots = Array.from(document.querySelectorAll(".phone-shot"));
  const screensCarousel = document.getElementById("screens-carousel");
  const activeCaption = document.getElementById("active-screen-caption");
  const prevBtn = document.getElementById("carousel-prev");
  const nextBtn = document.getElementById("carousel-next");
  const lightbox = document.getElementById("screen-lightbox");
  const lightboxImg = document.getElementById("lightbox-img");
  const lightboxCaption = document.getElementById("lightbox-caption");
  const lightboxClose = document.getElementById("lightbox-close");

  let activeIndex = 2; // Start centered on Home (index 2) so 3 photos appear at once
  let scrollRafId = null;

  function setFocusedMetadata(index) {
    if (index < 0 || index >= screenShots.length) return;
    activeIndex = index;

    screenTabs.forEach((tab, idx) => {
      const selected = idx === index;
      tab.classList.toggle("is-active", selected);
      tab.setAttribute("aria-selected", selected ? "true" : "false");
    });

    screenShots.forEach((shot, idx) => {
      shot.classList.toggle("is-focused", idx === index);
    });

    const targetShot = screenShots[index];
    const caption = targetShot.getAttribute("data-caption") || "";
    if (activeCaption && caption) {
      activeCaption.textContent = `${caption} · Tap center photo to zoom`;
    }

    if (prevBtn) prevBtn.disabled = index <= 0;
    if (nextBtn) nextBtn.disabled = index >= screenShots.length - 1;
  }

  function updateCarouselTransforms() {
    scrollRafId = null;
    if (!screensCarousel || screenShots.length === 0) return;

    const carouselCenter = screensCarousel.scrollLeft + screensCarousel.clientWidth / 2;
    const firstWidth = screenShots[0].offsetWidth || 200;
    const secondLeft = screenShots[1] ? screenShots[1].offsetLeft : firstWidth;
    const stepDistance = Math.max(firstWidth, secondLeft - screenShots[0].offsetLeft);

    let closestIdx = activeIndex;
    let closestDist = Infinity;

    screenShots.forEach((shot, idx) => {
      const cardCenter = shot.offsetLeft + shot.offsetWidth / 2;
      const dist = Math.abs(cardCenter - carouselCenter);
      if (dist < closestDist) {
        closestDist = dist;
        closestIdx = idx;
      }
      const norm = Math.min(1, dist / stepDistance);
      const focusWeight = 1 - norm;
      const scale = 0.76 + 0.38 * focusWeight;
      const opacity = 0.58 + 0.42 * focusWeight;
      shot.style.transform = `scale(${scale.toFixed(4)})`;
      shot.style.opacity = opacity.toFixed(3);
      shot.style.zIndex = focusWeight > 0.55 ? "3" : "1";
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
      behavior: smooth ? "smooth" : "auto"
    });
    setFocusedMetadata(index);
    scheduleTransformUpdate();
  }

  screenTabs.forEach((tab, idx) => {
    tab.addEventListener("click", () => {
      scrollToScreen(idx, true);
    });
  });

  if (prevBtn) {
    prevBtn.addEventListener("click", () => {
      scrollToScreen(Math.max(0, activeIndex - 1), true);
    });
  }

  if (nextBtn) {
    nextBtn.addEventListener("click", () => {
      scrollToScreen(Math.min(screenShots.length - 1, activeIndex + 1), true);
    });
  }

  function openLightbox(shot) {
    if (!lightbox || !lightboxImg || !lightboxCaption) return;
    const img = shot.querySelector("img");
    if (!img) return;
    lightboxImg.src = img.src;
    lightboxImg.alt = img.alt;
    lightboxCaption.textContent = shot.getAttribute("data-caption") || "";
    lightbox.hidden = false;
  }

  function closeLightbox() {
    if (!lightbox) return;
    lightbox.hidden = true;
  }

  // Smooth desktop pointer drag + distinction between drag and click
  let isPointerDown = false;
  let dragMoved = false;
  let dragStartX = 0;
  let dragStartScroll = 0;

  if (screensCarousel) {
    screensCarousel.addEventListener("scroll", scheduleTransformUpdate, { passive: true });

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
      if (Math.abs(dx) > 6) {
        dragMoved = true;
      }
      if (dragMoved) {
        screensCarousel.scrollLeft = dragStartScroll - dx;
      }
    });

    window.addEventListener("pointerup", () => {
      if (!isPointerDown || !screensCarousel) return;
      isPointerDown = false;
      screensCarousel.classList.remove("is-dragging");
      if (dragMoved) {
        scrollToScreen(activeIndex, true);
      }
    });

    window.addEventListener("resize", () => {
      scrollToScreen(activeIndex, false);
    });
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

  if (lightboxClose) {
    lightboxClose.addEventListener("click", closeLightbox);
  }
  if (lightbox) {
    lightbox.addEventListener("click", (e) => {
      if (e.target === lightbox) closeLightbox();
    });
  }
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && lightbox && !lightbox.hidden) {
      closeLightbox();
    }
  });

  // Initialize centered on Home immediately without animation
  scrollToScreen(activeIndex, false);

  // Smooth Scroll Reveal using IntersectionObserver
  const revealNodes = Array.from(document.querySelectorAll(".reveal"));
  if ("IntersectionObserver" in window && revealNodes.length > 0) {
    const observer = new IntersectionObserver(
      (entries, obs) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            obs.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.08, rootMargin: "0px 0px -24px 0px" }
    );
    revealNodes.forEach((node) => observer.observe(node));
  } else {
    revealNodes.forEach((node) => node.classList.add("is-visible"));
  }

  loadLatestRelease();
})();
