package com.wuji.app;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.OutputStream;

public class MainActivity extends Activity {
    private WebView wv;
    private ValueCallback<Uri[]> fileCallback;
    private static final int REQ_FILE = 1001;
    /** 网页当前是否有浮层打开（由 WujiNative.setOverlay 同步过来） */
    private volatile boolean overlayOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 19) {
            WebView.setWebContentsDebuggingEnabled(true);
        }
        wv = new WebView(this);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        wv.addJavascriptInterface(new Bridge(), "WujiNative");

        wv.setWebViewClient(new WebViewClient());
        // 关键：接管 <input type=file>，否则 WebView 内点击上传无任何反应
        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView webView,
                                             ValueCallback<Uri[]> cb,
                                             FileChooserParams params) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }
                fileCallback = cb;

                Intent intent;
                try {
                    intent = params.createIntent();
                } catch (Exception e) {
                    intent = null;
                }
                if (intent == null) {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("image/*");
                }
                if (params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                }
                try {
                    startActivityForResult(Intent.createChooser(intent, "选择图片"), REQ_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    cb.onReceiveValue(null);
                    return false;
                }
                return true;
            }
        });
        wv.setBackgroundColor(Color.parseColor("#241812"));
        wv.setOverScrollMode(View.OVER_SCROLL_NEVER);

        setContentView(wv);

        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor("#17110E"));
        w.setNavigationBarColor(Color.parseColor("#17110E"));

        wv.loadUrl("file:///android_asset/index.html");
    }

    /** 供网页调用：把 dataURL 图片存进系统相册的 Pictures/物记 目录 */
    class Bridge {
        @JavascriptInterface
        public void setOverlay(final boolean open) {
            overlayOpen = open;
        }

        /** 供网页调用：下载更新包。用系统 DownloadManager，下完通知栏点击即可安装 */
        @JavascriptInterface
        public void installApk(final String url) {
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        android.app.DownloadManager dm =
                                (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                        android.app.DownloadManager.Request req =
                                new android.app.DownloadManager.Request(Uri.parse(url));
                        req.setTitle("物记 更新包");
                        req.setDescription("下载完成后点击通知安装");
                        req.setMimeType("application/vnd.android.package-archive");
                        req.setNotificationVisibility(
                                android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                        req.setDestinationInExternalPublicDir(
                                Environment.DIRECTORY_DOWNLOADS, "wuji-update.apk");
                        dm.enqueue(req);
                        Toast.makeText(MainActivity.this,
                                "开始下载，完成后点通知栏安装",
                                Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this,
                                "下载失败：" + e.getClass().getSimpleName(),
                                Toast.LENGTH_LONG).show();
                    }
                }
            });
        }

        @JavascriptInterface
        public void saveImage(final String dataUrl, final String name) {
            new Thread(new Runnable() {
                public void run() {
                    String okTip = null;
                    String errTip = null;
                    try {
                        String b64 = dataUrl;
                        int comma = b64.indexOf(",");
                        if (comma > 0) b64 = b64.substring(comma + 1);
                        byte[] bytes = Base64.decode(b64, Base64.DEFAULT);

                        String fileName = (name == null || name.length() == 0)
                                ? ("wuji-" + System.currentTimeMillis() + ".jpg") : name;

                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                        if (Build.VERSION.SDK_INT >= 29) {
                            cv.put(MediaStore.Images.Media.RELATIVE_PATH,
                                    Environment.DIRECTORY_PICTURES + "/物记");
                            cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                        }
                        ContentResolver cr = getContentResolver();
                        Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                        if (uri == null) {
                            errTip = "保存失败：无法创建文件";
                        } else {
                            OutputStream os = cr.openOutputStream(uri);
                            os.write(bytes);
                            os.flush();
                            os.close();
                            if (Build.VERSION.SDK_INT >= 29) {
                                cv.clear();
                                cv.put(MediaStore.Images.Media.IS_PENDING, 0);
                                cr.update(uri, cv, null, null);
                            }
                            okTip = "已保存到相册 · Pictures/物记";
                        }
                    } catch (Exception e) {
                        errTip = "保存失败：" + e.getClass().getSimpleName();
                    }
                    final String a = okTip, b = errTip;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    a != null ? a : (b != null ? b : "保存失败"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }).start();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE) {
            if (fileCallback == null) {
                super.onActivityResult(requestCode, resultCode, data);
                return;
            }
            Uri[] results = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    results = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        results[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    results = new Uri[]{data.getData()};
                }
            }
            fileCallback.onReceiveValue(results);
            fileCallback = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    /**
     * 返回键 / 手势左滑返回：
     * 1) 若网页里有打开的浮层（详情、新增、设置、凭证大图、命令面板、排序面板）
     *    或当前不在「物品」主视图，先交给网页逐层关闭，本次返回被消费，不退出；
     * 2) 网页无浮层时才按浏览历史后退；
     * 3) 都没有才真正退出应用。
     */
    @Override
    public void onBackPressed() {
        if (wv == null) {
            super.onBackPressed();
            return;
        }
        // 有浮层时同步消费掉，绝不退出（不依赖异步回调，避免竞态）
        if (overlayOpen) {
            wv.evaluateJavascript(
                    "(function(){try{window.WujiBack&&window.WujiBack();}catch(e){}})()", null);
            return;
        }
        wv.evaluateJavascript(
                "(function(){try{return (window.WujiBack&&window.WujiBack())?'1':'0';}catch(e){return '0';}})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        boolean consumed = value != null && value.contains("1");
                        if (consumed) {
                            return;
                        }
                        if (wv != null && wv.canGoBack()) {
                            wv.goBack();
                        } else {
                            MainActivity.super.onBackPressed();
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (wv != null) {
            wv.destroy();
            wv = null;
        }
        super.onDestroy();
    }
}
