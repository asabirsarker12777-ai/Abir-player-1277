(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player-1277";
  const RELEASES_PAGE = `https://github.com/${REPO_OWNER}/${REPO_NAME}/releases`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;
  const CACHE_KEY = "abir_latest_release_1277_v1_1_0";

  const DEFAULT_APK = {
    version: "v1.1.0",
    apkUrl: `https://github.com/${REPO_OWNER}/${REPO_NAME}/releases/download/v1.1.0/app-debug.apk`,
    apkName: "app-debug.apk",
    sizeBytes: 24939817,
    publishedAt: "",
    title: "ABIR PLAYER v1.1.0",
    body: "- Premium Dark Blue, Royal Indigo, Pastel Mist & multi-color gradient themes\n- Private Folder with PIN, 3x3 Pattern, Alphanumeric Password & Biometric Touch Lock\n- Video Player Touch Lock to block accidental taps during playback\n- Bolder typography, swipe down Pull-to-Refresh & auto-updating playlists on app open"
  };

  const versionBadge = document.getElementById("version-badge");
  const downloadBtn = document.getElementById("download-apk-btn");
  const downloadLabel = document.getElementById("download-btn-label");
  const sizeMeta = document.getElementById("apk-size-meta");
  const dateMeta = document.getElementById("release-date-meta");
  const releaseHint = document.getElementById("release-status-hint");
  const changelogTitle = document.getElementById("changelog-title");
  const changelogBody = document.getElementById("changelog-body");
  const copyRepoBtn = document.getElementById("copy-repo-btn");

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return "23.8 MB";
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

  function applyReleaseData(info, hintText) {
    if (!info || !info.apkUrl) return;
    const sizeText = formatBytes(info.sizeBytes);
    versionBadge.textContent = `${info.version} · Android 7.0+`;
    downloadBtn.href = info.apkUrl;
    downloadBtn.setAttribute("download", info.apkName || "ABIR-PLAYER.apk");
    downloadLabel.textContent = `Download APK (${info.version} · ${sizeText})`;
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

  // Apply cached or guaranteed direct APK immediately so clicking Download never opens the HTML page
  const initialInfo = readCachedRelease() || DEFAULT_APK;
  applyReleaseData(
    initialInfo,
    `Direct APK ready (${initialInfo.apkName}).`
  );

  async function loadLatestRelease() {
    try {
      const res = await fetch(LATEST_API, {
        headers: { Accept: "application/vnd.github+json" },
        cache: "no-store"
      });

      if (!res.ok) {
        if (res.status === 403) {
          // GitHub unauthenticated API rate limit hit — keep direct APK link active
          releaseHint.textContent = `Direct download ready (${initialInfo.apkName}).`;
        } else if (res.status === 404) {
          releaseHint.textContent = `Direct download ready (${initialInfo.apkName}).`;
        }
        return;
      }

      const release = await res.json();
      const rawTag = (release.tag_name || release.name || "v1.0").trim();
      const cleanVersion = rawTag.startsWith("v") || rawTag.startsWith("V") ? rawTag : `v${rawTag}`;
      const apkAsset = pickApkAsset(release.assets);

      if (apkAsset) {
        const liveInfo = {
          version: cleanVersion,
          apkUrl: apkAsset.browser_download_url,
          apkName: apkAsset.name,
          sizeBytes: apkAsset.size || 0,
          publishedAt: release.published_at || "",
          title: release.name || `Release ${cleanVersion}`,
          body: (release.body || "").trim() || DEFAULT_APK.body
        };
        writeCachedRelease(liveInfo);
        applyReleaseData(
          liveInfo,
          `Direct download ready from GitHub Releases (${apkAsset.name}).`
        );
      } else if (release.html_url) {
        downloadBtn.href = release.html_url || RELEASES_PAGE;
        downloadLabel.textContent = `Get ${cleanVersion} on GitHub`;
      }
    } catch (_) {
      // Network/API issue — preserve cached/default direct APK download link
      releaseHint.textContent = `Direct download ready (${initialInfo.apkName}).`;
    }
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
