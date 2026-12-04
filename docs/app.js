(function () {
  const REPO_OWNER = "asabirsarker12777-ai";
  const REPO_NAME = "Abir-player";
  const RELEASES_PAGE = `https://github.com/${REPO_OWNER}/${REPO_NAME}/releases`;
  const LATEST_API = `https://api.github.com/repos/${REPO_OWNER}/${REPO_NAME}/releases/latest`;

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
    if (!bytes || bytes <= 0) return "22.6 MB";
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

  async function loadLatestRelease() {
    try {
      const res = await fetch(LATEST_API, {
        headers: { Accept: "application/vnd.github+json" }
      });

      if (!res.ok) {
        if (res.status === 404) {
          releaseHint.textContent =
            "Publish your first Release with an .apk on GitHub to activate 1-tap direct APK download.";
        }
        return;
      }

      const release = await res.json();
      const rawTag = (release.tag_name || release.name || "v1.0").trim();
      const cleanVersion = rawTag.startsWith("v") || rawTag.startsWith("V") ? rawTag : `v${rawTag}`;
      const apkAsset = pickApkAsset(release.assets);

      versionBadge.textContent = `${cleanVersion} · Android 7.0+`;

      if (apkAsset) {
        const sizeText = formatBytes(apkAsset.size);
        downloadBtn.href = apkAsset.browser_download_url;
        downloadBtn.setAttribute("download", apkAsset.name);
        downloadLabel.textContent = `Download APK (${cleanVersion} · ${sizeText})`;
        sizeMeta.textContent = sizeText;
        releaseHint.textContent = `Direct download ready from GitHub Releases (${apkAsset.name}).`;
      } else {
        downloadBtn.href = release.html_url || RELEASES_PAGE;
        downloadLabel.textContent = `Get ${cleanVersion} on GitHub`;
      }

      const pubDate = formatDate(release.published_at);
      if (pubDate) {
        dateMeta.textContent = `Updated ${pubDate}`;
      }

      if (changelogTitle) {
        changelogTitle.textContent = release.name
          ? `${release.name} (${cleanVersion})`
          : `Release ${cleanVersion}`;
      }
      if (changelogBody) {
        const notes = (release.body || "").trim();
        changelogBody.textContent =
          notes || "Latest ABIR PLAYER build with FFmpeg audio decoding, Xtream IPTV, and Liquid Glass UI.";
      }
    } catch (_) {
      releaseHint.textContent =
        "Downloads are served directly from GitHub Releases.";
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
