/**
 * KINO Download Website Configuration
 * -----------------------------------
 * Update `apkUrl` after exporting your APK from AI Studio Settings
 * and uploading it to an HTTPS host (e.g., GitHub Releases or Firebase Hosting).
 */
const KINO_CONFIG = {
  appName: "KINO",
  versionName: "1.0",
  versionCode: "1",
  minAndroid: "7.0+",
  minSdk: "24",
  targetSdk: "37",
  packageId: "com.aistudio.kinosocial.vzqktm",
  apkUrl: "", // Example: "https://github.com/yourname/kino/releases/download/v1.0/kino-v1.0.apk"
  apkSizeLabel: "", // Example: "28 MB"
  sha256: "", // Optional: paste SHA-256 checksum of your APK for user verification
  playStoreUrl: "", // Optional: Google Play Store URL if published
  supportEmail: "", // Optional: e.g. "support@yourdomain.com"
  releaseNotes: "Guest browsing, Creator Studio, Cloudinary media, Profile galleries & DMs",
};

function showToast(message) {
  const toast = document.getElementById("toast");
  if (!toast) return;
  toast.textContent = message;
  toast.classList.add("is-visible");
  window.clearTimeout(showToast._timer);
  showToast._timer = window.setTimeout(() => {
    toast.classList.remove("is-visible");
  }, 2600);
}

function applyConfig() {
  document.querySelectorAll("[data-bind]").forEach((el) => {
    const key = el.getAttribute("data-bind");
    if (key && KINO_CONFIG[key]) {
      el.textContent = KINO_CONFIG[key];
    }
  });

  const yearEl = document.getElementById("year");
  if (yearEl) {
    yearEl.textContent = String(new Date().getFullYear());
  }

  if (KINO_CONFIG.apkSizeLabel) {
    const pill = document.getElementById("apkSizePill");
    if (pill) pill.hidden = false;
  }

  if (KINO_CONFIG.sha256) {
    const row = document.getElementById("checksumRow");
    const val = document.getElementById("checksumValue");
    if (row && val) {
      val.textContent = KINO_CONFIG.sha256;
      row.hidden = false;
    }
  }

  if (KINO_CONFIG.playStoreUrl) {
    const btn = document.getElementById("playStoreBtn");
    if (btn) {
      btn.href = KINO_CONFIG.playStoreUrl;
      btn.hidden = false;
    }
  }

  if (KINO_CONFIG.supportEmail) {
    const mail = document.getElementById("supportEmailLink");
    if (mail) {
      mail.href = `mailto:${KINO_CONFIG.supportEmail}`;
      mail.hidden = false;
    }
  }
}

function initThemeToggle() {
  const root = document.documentElement;
  const saved = window.localStorage.getItem("kino_site_theme");
  if (saved === "light" || saved === "dark") {
    root.setAttribute("data-theme", saved);
  }

  const toggle = document.getElementById("themeToggle");
  if (!toggle) return;
  toggle.addEventListener("click", () => {
    const next = root.getAttribute("data-theme") === "light" ? "dark" : "light";
    root.setAttribute("data-theme", next);
    window.localStorage.setItem("kino_site_theme", next);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute("content", next === "light" ? "#f8f9fc" : "#070709");
    }
  });
}

function initPreviewSwitcher() {
  const buttons = Array.from(document.querySelectorAll("[data-preview-target]"));
  const screens = Array.from(document.querySelectorAll(".phone-screen"));
  const navItems = Array.from(document.querySelectorAll(".phone-bottomnav [data-nav]"));

  function activate(target) {
    buttons.forEach((btn) => {
      const isActive = btn.getAttribute("data-preview-target") === target;
      btn.classList.toggle("is-active", isActive);
      btn.setAttribute("aria-selected", String(isActive));
    });
    screens.forEach((screen) => {
      screen.classList.toggle("is-active", screen.getAttribute("data-screen") === target);
    });
    navItems.forEach((nav) => {
      const navTarget = nav.getAttribute("data-nav");
      nav.classList.toggle("active", navTarget === target);
    });
  }

  buttons.forEach((btn, idx) => {
    btn.addEventListener("click", () => activate(btn.getAttribute("data-preview-target")));
    btn.addEventListener("keydown", (event) => {
      if (event.key === "ArrowRight") {
        const next = buttons[(idx + 1) % buttons.length];
        next.focus();
        activate(next.getAttribute("data-preview-target"));
      } else if (event.key === "ArrowLeft") {
        const prev = buttons[(idx - 1 + buttons.length) % buttons.length];
        prev.focus();
        activate(prev.getAttribute("data-preview-target"));
      }
    });
  });
}

function initDownloadsAndActions() {
  const dialog = document.getElementById("setupDialog");
  const closeBtn = document.getElementById("closeDialogBtn");
  const okBtn = document.getElementById("dialogOkBtn");

  document.querySelectorAll("[data-download-trigger]").forEach((btn) => {
    btn.addEventListener("click", () => {
      if (KINO_CONFIG.apkUrl && /^https:\/\//i.test(KINO_CONFIG.apkUrl.trim())) {
        const link = document.createElement("a");
        link.href = KINO_CONFIG.apkUrl.trim();
        link.download = `KINO-v${KINO_CONFIG.versionName}.apk`;
        link.rel = "noopener noreferrer";
        document.body.appendChild(link);
        link.click();
        link.remove();
        showToast("Starting KINO APK download...");
      } else if (dialog && typeof dialog.showModal === "function") {
        dialog.showModal();
      } else {
        showToast("Set apkUrl in website/script.js to enable downloads.");
      }
    });
  });

  [closeBtn, okBtn].forEach((el) => {
    if (el && dialog) {
      el.addEventListener("click", () => dialog.close());
    }
  });

  const copyPageBtn = document.getElementById("copyPageLinkBtn");
  if (copyPageBtn) {
    copyPageBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(window.location.href);
        showToast("Download page link copied.");
      } catch {
        showToast("Copy the URL from your browser address bar.");
      }
    });
  }

  const copyChecksumBtn = document.getElementById("copyChecksumBtn");
  if (copyChecksumBtn) {
    copyChecksumBtn.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(KINO_CONFIG.sha256);
        showToast("SHA-256 checksum copied.");
      } catch {
        showToast("Could not copy checksum automatically.");
      }
    });
  }
}

document.addEventListener("DOMContentLoaded", () => {
  applyConfig();
  initThemeToggle();
  initPreviewSwitcher();
  initDownloadsAndActions();
});
