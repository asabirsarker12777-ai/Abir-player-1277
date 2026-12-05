(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player-1277";
  const RELEASES_PAGE = `https://github.com/${REPO_OWNER}/${REPO_NAME}/releases`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;
  const RAW_FALLBACK_APK = `https://raw.githubusercontent.com/${REPO_OWNER}/${REPO_NAME}/main/app-debug.apk`;
  const LOCAL_VERSION_JSON = "./version.json";
  const CACHE_KEY = "abir_latest_release_1277_v1_1_0_r2";

  const DEFAULT_APK = {
    version: "v1.1.0",
    apkUrl: RAW_FALLBACK_APK,
    mirrorUrl: RAW_FALLBACK_APK,
    apkName: "app-debug.apk",
    sizeBytes: 24833340,
    publishedAt: "",
    title: "ABIR PLAYER v1.1.0",
    body: "- Premium Dark Blue, Royal Indigo, Pastel Mist & multi-color gradient themes\n- Private Folder with PIN, 3x3 Pattern, Alphanumeric Password & Biometric Touch Lock\n- Video Player Touch Lock to block accidental taps during playback\n- Bolder typography, swipe down Pull-to-Refresh & auto-updating playlists on app open"
  };

  const versionBadge = document.getElementById("version-badge");
  const downloadBtn = document.getElementById("download-apk-btn");
  const downloadLabel = document.getElementById("download-btn-label");
  const mirrorBtn = document.getElementById("mirror-apk-btn");
  const copyApkBtn = document.getElementById("copy-apk-btn");
  const webviewNotice = document.getElementById("webview-notice");
  const sizeMeta = document.getElementById("apk-size-meta");
  const dateMeta = document.getElementById("release-date-meta");
  const releaseHint = document.getElementById("release-status-hint");
  const changelogTitle = document.getElementById("changelog-title");
  const changelogBody = document.getElementById("changelog-body");
  const copyRepoBtn = document.getElementById("copy-repo-btn");

  function isInAppWebView() {
    const ua = navigator.userAgent || "";
    return /FBAN|FBAV|Instagram|Telegram|WhatsApp|Line\/|wv\)|; wv/i.test(ua);
  }

  if (webviewNotice && isInAppWebView()) {
    webviewNotice.hidden = false;
  }

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return "23.7 MB";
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

  function normalizeVersionTag(raw) {
    const clean = (raw || "1.1.0").trim();
    return clean.startsWith("v") || clean.startsWith("V") ? clean : `v${clean}`;
  }

  function compareSemver(a, b) {
    const parts = (v) =>
      String(v || "")
        .replace(/^[vV]/, "")
        .match(/\d+/g)
        ?.map((n) => parseInt(n, 10)) || [0];
    const ap = parts(a);
    const bp = parts(b);
    const len = Math.max(ap.length, bp.length);
    for (let i = 0; i < len; i += 1) {
      const av = ap[i] || 0;
      const bv = bp[i] || 0;
      if (av !== bv) return av - bv;
    }
    return 0;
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

  function applyReleaseData(info, hintText) {
    if (!info || !info.apkUrl) return;
    currentApkUrl = info.apkUrl;
    const sizeText = formatBytes(info.sizeBytes);
    versionBadge.textContent = `${info.version} · Android 7.0+`;
    downloadBtn.href = info.apkUrl;
    // Remove cross-origin download attribute so mobile OEM browsers honor server redirect & filename
    downloadBtn.removeAttribute("download");
    downloadLabel.textContent = `Download APK (${info.version} · ${sizeText})`;
    if (mirrorBtn) {
      mirrorBtn.href = info.mirrorUrl || RAW_FALLBACK_APK;
    }
    sizeMeta.textContent = sizeText;
    if (hintText) {
      releaseHint.textContent = hintText;
    }

    const pubDate = formatDate(info.publishedAt);
    if (pubDate) {
      dateMeta.textContent = `Updated ${pubDate}`;
    }
    if (changelogTitle && info.title) {
      changelogTitle.textContent = `${info.title} (${info.version})`;
    }
    if (changelogBody && info.body) {
      changelogBody.textContent = info.body;
    }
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
      // Ignore storage quota / private mode failures
    }
  }

  const initialInfo = readCachedRelease() || DEFAULT_APK;
  applyReleaseData(initialInfo, `Direct APK ready (${initialInfo.apkName}).`);

  async function fetchSameOriginManifest() {
    try {
      const res = await fetch(`${LOCAL_VERSION_JSON}?t=${Date.now()}`, { cache: "no-store" });
      if (!res.ok) return null;
      const data = await res.json();
      const version = normalizeVersionTag(data.versionName || "1.1.0");
      return {
        version,
        apkUrl: data.apkUrl || RAW_FALLBACK_APK,
        mirrorUrl: data.fallbackApkUrl || RAW_FALLBACK_APK,
        apkName: "app-debug.apk",
        sizeBytes: Number(data.sizeBytes) || DEFAULT_APK.sizeBytes,
        publishedAt: "",
        title: `ABIR PLAYER ${version}`,
        body: (data.changelog || "").trim() || DEFAULT_APK.body
      };
    } catch (_) {
      return null;
    }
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
      const cleanVersion = normalizeVersionTag(release.tag_name || release.name || "v1.1.0");
      const apkAsset = pickApkAsset(release.assets);
      if (!apkAsset) {
        return { ok: false, status: 404, htmlUrl: release.html_url || RELEASES_PAGE };
      }
      return {
        ok: true,
        info: {
          version: cleanVersion,
          apkUrl: apkAsset.browser_download_url,
          mirrorUrl: RAW_FALLBACK_APK,
          apkName: apkAsset.name,
          sizeBytes: apkAsset.size || DEFAULT_APK.sizeBytes,
          publishedAt: release.published_at || "",
          title: release.name || `Release ${cleanVersion}`,
          body: (release.body || "").trim() || DEFAULT_APK.body
        }
      };
    } catch (_) {
      return { ok: false, status: 0 };
    }
  }

  async function loadLatestRelease() {
    const [manifestInfo, releaseResult] = await Promise.all([
      fetchSameOriginManifest(),
      fetchGitHubRelease()
    ]);

    if (releaseResult.ok) {
      const liveInfo = releaseResult.info;
      const chosen =
        manifestInfo && compareSemver(manifestInfo.version, liveInfo.version) > 0
          ? { ...manifestInfo, apkUrl: manifestInfo.mirrorUrl || RAW_FALLBACK_APK }
          : liveInfo;
      writeCachedRelease(chosen);
      applyReleaseData(chosen, `Direct download ready (${chosen.apkName}).`);
      return;
    }

    // No GitHub Release published yet (404) or API rate-limited (403) on this carrier IP:
    // Use direct repo APK mirror so download succeeds on every phone without 404 or rate limits.
    const fallback = manifestInfo || DEFAULT_APK;
    const directFallback = {
      ...fallback,
      apkUrl:
        releaseResult.status === 404
          ? fallback.mirrorUrl || RAW_FALLBACK_APK
          : fallback.apkUrl || RAW_FALLBACK_APK,
      mirrorUrl: fallback.mirrorUrl || RAW_FALLBACK_APK
    };
    writeCachedRelease(directFallback);
    applyReleaseData(
      directFallback,
      releaseResult.status === 404
        ? "Direct repository APK mirror ready for all browsers."
        : "Direct CDN mirror ready (bypassed GitHub API rate limit)."
    );
  }

  if (copyApkBtn) {
    copyApkBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(currentApkUrl);
        copyApkBtn.textContent = "Copied Direct Link!";
        setTimeout(() => {
          copyApkBtn.textContent = "Copy Direct APK Link";
        }, 2200);
      } catch (_) {
        window.prompt("Copy this direct APK download URL:", currentApkUrl);
      }
    });
  }

  if (copyRepoBtn) {
    copyRepoBtn.addEventListener("click", async () => {
      const url = `https://github.com/${REPO_OWNER}/${REPO_NAME}`;
      try {
        await navigator.clipboard.writeText(url);
        copyRepoBtn.textContent = "Copied Update URL!";
        setTimeout(() => {
          copyRepoBtn.textContent = "Copy Update URL";
        }, 2200);
      } catch (_) {
        window.prompt("Copy this URL for In-App Updates:", url);
      }
    });
  }

  loadLatestRelease();
})();
