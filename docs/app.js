(function () {
  const API_URL = "https://api.github.com/repos/justcooking/Select-Tube/releases/latest";
  const CACHE_KEY = "selecttube_latest_release_v1";
  const CACHE_TTL_MS = 10 * 60 * 1000;

  const downloadBtn = document.getElementById("download-btn");
  const downloadLabel = document.getElementById("download-label");
  const releaseMeta = document.getElementById("release-meta");
  const changelogCard = document.getElementById("changelog-card");
  const changelogVersion = document.getElementById("changelog-version");
  const changelogDate = document.getElementById("changelog-date");
  const changelogList = document.getElementById("changelog-list");

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return "";
    const mb = bytes / (1024 * 1024);
    return mb.toFixed(1) + " MB";
  }

  function parseNotes(rawBody) {
    if (!rawBody) return [];
    const linkRegex = /\[([^\]]+)\]\([^)]+\)/g;
    return rawBody
      .split("\n")
      .map((line) => line.trim())
      .filter((line) => {
        if (!line) return false;
        const lower = line.toLowerCase();
        if (lower.startsWith("download apk:")) return false;
        if (lower.includes("direct download")) return false;
        if (lower.includes("download selecttube")) return false;
        if (lower.startsWith("full changelog")) return false;
        if (lower.startsWith("**full changelog")) return false;
        if (/^#{1,6}\s*selecttube\s+v?\d/i.test(line)) return false;
        return true;
      })
      .map((line) =>
        line
          .replace(linkRegex, "$1")
          .replace(/\*\*/g, "")
          .replace(/^#{1,6}\s*/, "")
          .replace(/^[-*]\s+/, "")
          .trim()
      )
      .filter(Boolean);
  }

  function applyRelease(data) {
    if (!data || !data.tag_name) return;

    const tag = data.tag_name;
    const assets = Array.isArray(data.assets) ? data.assets : [];
    const apk = assets.find((a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk"));

    if (apk && apk.browser_download_url) {
      downloadBtn.href = apk.browser_download_url;
      downloadLabel.textContent = `Download for Android (${tag})`;
    } else if (data.html_url) {
      downloadBtn.href = data.html_url;
      downloadLabel.textContent = `Download (${tag})`;
    }

    const sizeText = apk && apk.size ? ` · ${formatBytes(apk.size)}` : "";
    releaseMeta.textContent = `Android 8.0 and up${sizeText} · Free & Open Source · No Ads`;

    const notes = parseNotes(data.body);
    if (notes.length > 0) {
      changelogVersion.textContent = tag;
      if (data.published_at) {
        const d = new Date(data.published_at);
        if (!Number.isNaN(d.getTime())) {
          changelogDate.textContent = d.toLocaleDateString(undefined, {
            year: "numeric",
            month: "short",
            day: "numeric",
          });
        }
      }
      changelogList.innerHTML = "";
      notes.slice(0, 5).forEach((item) => {
        const li = document.createElement("li");
        li.textContent = item;
        changelogList.appendChild(li);
      });
      changelogCard.hidden = false;
    }
  }

  function loadRelease() {
    try {
      const cachedRaw = sessionStorage.getItem(CACHE_KEY);
      if (cachedRaw) {
        const cached = JSON.parse(cachedRaw);
        if (cached && Date.now() - cached.ts < CACHE_TTL_MS && cached.data) {
          applyRelease(cached.data);
          return;
        }
      }
    } catch (_) {
      // Ignore storage errors
    }

    fetch(API_URL, { headers: { Accept: "application/vnd.github.v3+json" } })
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!data) return;
        applyRelease(data);
        try {
          sessionStorage.setItem(CACHE_KEY, JSON.stringify({ ts: Date.now(), data }));
        } catch (_) {
          // Ignore storage errors
        }
      })
      .catch(() => {
        // Fallback href to /releases/latest already set in HTML
      });
  }

  loadRelease();
})();
