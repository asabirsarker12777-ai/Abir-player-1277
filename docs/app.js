(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player-1277";
  const REPO_URL = `https://github.com/${REPO_OWNER}/${REPO_NAME}`;
  const RELEASES_PAGE = `${REPO_URL}/releases`;
  const LATEST_RELEASE_PAGE = `${RELEASES_PAGE}/latest`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;
  const RAW_MAIN_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/main/app-debug.apk`;
  const RAW_MASTER_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/master/app-debug.apk`;
  const CACHE_KEY = "abir_latest_release_1277_amoled";

  const DEFAULT_NOTES = [
    "Pure AMOLED Dark & Light Liquid Glass redesign with Poppins bold typography",
    "Dynamic-Island top floating pop-ups with heavy tactile haptic feedback",
    "Translucent 3-dot & press-and-hold menus across songs, videos & servers",
    "Multi-select batch delete and live Xtream / M3U credential editing",
    "Full-screen In-App Auto-Updater powered by GitHub Releases"
  ];

  const DEFAULT_APK = {
    apkUrl: LATEST_RELEASE_PAGE,
    mirrorUrl: RELEASES_PAGE,
    apkName: "app-debug.apk",
    sizeBytes: 0,
    publishedAt: "",
    notes: DEFAULT_NOTES
  };

  const releaseBadge = document.getElementById("release-badge");
  const navDownloadBtn = document.getElementById("nav-download-btn");
  const downloadBtn = document.getElementById("download-apk-btn");
  const downloadLabel = document.getElementById("download-btn-label");
  const mirrorBtn = document.getElementById("mirror-apk-btn");
  const copyApkBtn = document.getElementById("copy-apk-btn");
  const webviewNotice = document.getElementById("webview-notice");
  const sizeMeta = document.getElementById("apk-size-meta");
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

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return "";
    const mb = bytes / (1024 * 1024);
    return `${mb.toFixed(1)} MB`;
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

  // Strip technical updater metadata (like versionCode: 6) and version strings so the website stays version-free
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
        if (lower.includes("release")) return 3;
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

  function applyReleaseData(info, hintText) {
    if (!info || !info.apkUrl) return;
    currentApkUrl = info.apkUrl;
    const sizeText = formatBytes(info.sizeBytes);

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
      downloadLabel.textContent = sizeText
        ? `Download Latest APK (${sizeText})`
        : "Download Latest APK";
    }
    if (mirrorBtn) {
      mirrorBtn.href = info.mirrorUrl || RELEASES_PAGE;
    }
    if (sizeMeta) {
      sizeMeta.textContent = sizeText || "Latest Build";
    }
    if (hintText && releaseHint) {
      releaseHint.textContent = hintText;
    }

    const pubDate = formatDate(info.publishedAt);
    if (pubDate && dateMeta) {
      dateMeta.textContent = `Updated ${pubDate}`;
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
      return parsed && typeof parsed.apkUrl === "string" && parsed.apkUrl.startsWith("https://")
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
      return {
        ok: true,
        info: {
          apkUrl: apkAsset.browser_download_url,
          mirrorUrl: release.html_url || RELEASES_PAGE,
          apkName: apkAsset.name,
          sizeBytes: Number(apkAsset.size) || 0,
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
      const res = await fetch("version.json", { cache: "no-store" });
      if (!res.ok) return null;
      const data = await res.json();
      if (!data || typeof data.apkUrl !== "string") return null;
      return {
        apkUrl: data.apkUrl,
        mirrorUrl: data.fallbackApkUrl || RELEASES_PAGE,
        apkName: "app-debug.apk",
        sizeBytes: Number(data.sizeBytes) || 0,
        publishedAt: "",
        notes: parseCleanChangelogLines(data.changelog || "")
      };
    } catch (_) {
      return null;
    }
  }

  async function loadLatestRelease() {
    const [releaseResult, verifiedRawApk, manifestInfo] = await Promise.all([
      fetchGitHubRelease(),
      findVerifiedRawApk(),
      fetchVersionManifest()
    ]);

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
        ...(manifestInfo || DEFAULT_APK),
        apkUrl: verifiedRawApk,
        mirrorUrl: RELEASES_PAGE,
        apkName: "app-debug.apk"
      };
      writeCachedRelease(rawFallback);
      applyReleaseData(rawFallback, "Direct repository APK mirror ready.");
      return;
    }

    if (manifestInfo) {
      writeCachedRelease(manifestInfo);
      applyReleaseData(manifestInfo, "Direct APK ready from release manifest.");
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

  loadLatestRelease();
})();
