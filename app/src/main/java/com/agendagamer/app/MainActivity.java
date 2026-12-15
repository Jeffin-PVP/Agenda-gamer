package com.agendagamer.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.OpenableColumns;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int REQ_PICK = 1, REQ_SAVE = 2, REQ_GALLERY = 3, REQ_CAMERA = 4, REQ_FILE = 5, REQ_NOTIF = 6;
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingData, pendingTag;
    private Uri cameraUri;
    private File cameraFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(0xFF0B0820);
        w.setNavigationBarColor(0xFF120D30);
        Reminders.ensureChannel(this);

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0820);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);

        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                fileCallback = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(Intent.createChooser(i, "Escolha o backup"), REQ_PICK);
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    private File f(String rel) {
        if (rel == null || rel.contains("..") || rel.startsWith("/")) return new File(getFilesDir(), "_invalid_");
        return new File(getFilesDir(), rel);
    }

    private void js(String code) { web.post(() -> web.evaluateJavascript(code, null)); }

    private void picked(String tag, JSONObject o) {
        js("window.onPicked&&onPicked(" + JSONObject.quote(tag == null ? "" : tag) + "," + (o == null ? "null" : o.toString()) + ")");
    }

    class Bridge {
        @JavascriptInterface
        public void openUrl(String url) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void saveFile(String name, String data) {
            pendingData = data;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, name);
            startActivityForResult(i, REQ_SAVE);
        }

        @JavascriptInterface
        public String filesUrl() { return Uri.fromFile(getFilesDir()).toString() + "/"; }

        @JavascriptInterface
        public void pick(String kind, String tag) { runOnUiThread(() -> doPick(kind, tag)); }

        @JavascriptInterface
        public boolean exists(String rel) { return f(rel).exists(); }

        @JavascriptInterface
        public void deleteFile(String rel) { f(rel).delete(); }

        @JavascriptInterface
        public void openFile(String rel, String mime) {
            runOnUiThread(() -> {
                File file = f(rel);
                if (!file.exists()) { toast("Arquivo não encontrado neste aparelho"); return; }
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".fileprovider", file),
                        mime == null || mime.isEmpty() ? "*/*" : mime);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try { startActivity(i); } catch (ActivityNotFoundException e) { toast("Nenhum app para abrir este arquivo"); }
            });
        }

        @JavascriptInterface
        public void shareFile(String rel, String mime, String text) {
            runOnUiThread(() -> {
                File file = f(rel);
                if (!file.exists()) { toast("Arquivo não encontrado neste aparelho"); return; }
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime == null || mime.isEmpty() ? "*/*" : mime);
                i.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".fileprovider", file));
                if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(i, "Compartilhar"));
            });
        }

        @JavascriptInterface
        public void scheduleAll(String json) { Reminders.scheduleAll(MainActivity.this, json); }

        @JavascriptInterface
        public boolean notifEnabled() {
            return getSystemService(android.app.NotificationManager.class).areNotificationsEnabled();
        }

        @JavascriptInterface
        public void requestNotifPerm() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            });
        }

        @JavascriptInterface
        public void testNotif() {
            runOnUiThread(() -> {
                if (!notifEnabled()) {
                    requestNotifPerm();
                    toast("Permita as notificações e toque em Testar de novo");
                    return;
                }
                Reminders.show(MainActivity.this, 999, "🔔 Teste de lembrete", "Pronto! Os lembretes estão funcionando.");
            });
        }

        @JavascriptInterface
        public boolean bioAvailable() {
            if (Build.VERSION.SDK_INT < 29) return false;
            BiometricManager bm = getSystemService(BiometricManager.class);
            if (bm == null) return false;
            int r = Build.VERSION.SDK_INT >= 30
                    ? bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                    : bm.canAuthenticate();
            return r == BiometricManager.BIOMETRIC_SUCCESS;
        }

        @JavascriptInterface
        public void bio() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT < 29 || !bioAvailable()) return;
                BiometricPrompt p = new BiometricPrompt.Builder(MainActivity.this)
                        .setTitle("Agenda Gamer")
                        .setSubtitle("Desbloqueie com sua biometria")
                        .setNegativeButton("Usar senha", getMainExecutor(), (d, which) -> { })
                        .build();
                p.authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                        js("window.onBiometric&&onBiometric(true)");
                    }
                });
            });
        }

        @JavascriptInterface
        public void setBars(String bg, String nav, boolean light) {
            runOnUiThread(() -> {
                try {
                    Window w = getWindow();
                    w.setStatusBarColor(Color.parseColor(bg));
                    w.setNavigationBarColor(Color.parseColor(nav));
                    int fl = 0;
                    if (light) {
                        fl |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                        if (Build.VERSION.SDK_INT >= 26) fl |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    }
                    w.getDecorView().setSystemUiVisibility(fl);
                    web.setBackgroundColor(Color.parseColor(bg));
                } catch (Exception ignored) {}
            });
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    private void doPick(String kind, String tag) {
        pendingTag = tag;
        try {
            if ("camera".equals(kind)) {
                File dir = new File(getCacheDir(), "camera");
                dir.mkdirs();
                cameraFile = new File(dir, UUID.randomUUID() + ".jpg");
                cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", cameraFile);
                Intent i = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraUri);
                i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(i, REQ_CAMERA);
            } else {
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("gallery".equals(kind) ? "image/*" : "*/*");
                startActivityForResult(Intent.createChooser(i, "gallery".equals(kind) ? "Escolher foto" : "Escolher arquivo"),
                        "gallery".equals(kind) ? REQ_GALLERY : REQ_FILE);
            }
        } catch (Exception e) {
            toast("Não foi possível abrir (" + kind + ")");
            picked(tag, null);
        }
    }

    private String saveImage(Uri uri) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
        int max = 1600, sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / sample > max * 2) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        Bitmap b;
        try (InputStream in = getContentResolver().openInputStream(uri)) { b = BitmapFactory.decodeStream(in, null, o); }
        if (b == null) throw new IOException("decode");
        int rot = 0;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            rot = ori == 6 ? 90 : ori == 3 ? 180 : ori == 8 ? 270 : 0;
        } catch (Exception ignored) {}
        float sc = Math.min(1f, (float) max / Math.max(b.getWidth(), b.getHeight()));
        Matrix m = new Matrix();
        if (sc < 1f) m.postScale(sc, sc);
        if (rot != 0) m.postRotate(rot);
        if (!m.isIdentity()) b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        new File(getFilesDir(), "portfolio").mkdirs();
        String rel = "portfolio/" + UUID.randomUUID() + ".jpg";
        try (FileOutputStream out = new FileOutputStream(new File(getFilesDir(), rel))) {
            b.compress(Bitmap.CompressFormat.JPEG, 85, out);
        }
        return rel;
    }

    private JSONObject saveAnyFile(Uri uri) throws Exception {
        String name = "arquivo", mime = getContentResolver().getType(uri);
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int ix = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (ix >= 0 && c.getString(ix) != null) name = c.getString(ix);
            }
        }
        new File(getFilesDir(), "files").mkdirs();
        String rel = "files/" + UUID.randomUUID().toString().substring(0, 8) + "_" + name.replaceAll("[^\\p{L}\\p{N}._-]", "_");
        try (InputStream in = getContentResolver().openInputStream(uri); OutputStream out = new FileOutputStream(new File(getFilesDir(), rel))) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
        return new JSONObject().put("path", rel).put("name", name).put("mime", mime == null ? "" : mime);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        Uri uri = (res == RESULT_OK && data != null) ? data.getData() : null;
        if (req == REQ_PICK && fileCallback != null) {
            fileCallback.onReceiveValue(uri != null ? new Uri[]{uri} : null);
            fileCallback = null;
        } else if (req == REQ_SAVE && uri != null && pendingData != null) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                os.write(pendingData.getBytes(StandardCharsets.UTF_8));
                toast("Backup salvo!");
            } catch (Exception e) {
                toast("Erro ao salvar backup");
            }
            pendingData = null;
        } else if (req == REQ_GALLERY || req == REQ_CAMERA || req == REQ_FILE) {
            final String tag = pendingTag;
            final Uri src = req == REQ_CAMERA ? (res == RESULT_OK ? cameraUri : null) : uri;
            final boolean image = req != REQ_FILE;
            if (src == null) { picked(tag, null); return; }
            new Thread(() -> {
                try {
                    JSONObject o;
                    if (image) {
                        String rel = saveImage(src);
                        o = new JSONObject().put("path", rel).put("name", "foto.jpg").put("mime", "image/jpeg");
                    } else {
                        o = saveAnyFile(src);
                    }
                    picked(tag, o);
                } catch (Exception e) {
                    runOnUiThread(() -> toast("Erro ao salvar o arquivo"));
                    picked(tag, null);
                } finally {
                    if (cameraFile != null) { cameraFile.delete(); cameraFile = null; }
                }
            }).start();
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.onAndroidBack&&window.onAndroidBack()", v -> {
            if (!"true".equals(v)) MainActivity.super.onBackPressed();
        });
    }
}
