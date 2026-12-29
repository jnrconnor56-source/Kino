# KINO Download Website

This folder contains a standalone, responsive landing page for downloading the **KINO** Android app. It is intentionally kept outside the Android `app/` module so it does not affect Gradle builds.

## 1. Attach Your Real APK Link

1. In AI Studio, export your Android app's **APK** from the Settings menu.
2. Upload the `.apk` file to an HTTPS host (for example, **GitHub Releases**, **Firebase Hosting**, or **Cloudflare R2**).
3. Open `script.js` and update `KINO_CONFIG`:
   - `apkUrl`: direct HTTPS URL to your `.apk` file.
   - `apkSizeLabel` *(optional)*: e.g. `"28 MB"`.
   - `sha256` *(optional)*: SHA-256 checksum of the APK for integrity verification.
   - `playStoreUrl` *(optional)*: link if you publish to Google Play.
   - `supportEmail` *(optional)*: shown in the footer when set.

Until `apkUrl` is set to a valid `https://` URL, clicking **Download APK** displays a setup prompt instead of a broken link.

## 2. Host the Website

Deploy the `website/` folder to any static hosting provider:

- **Netlify Drop**: drag the `website/` folder onto app.netlify.com/drop.
- **Vercel**: import the repo and set the root/output directory to `website`.
- **GitHub Pages**: publish the `website/` folder from your repository settings.
- **Firebase Hosting**: run `firebase init hosting` and set the public directory to `website`.
