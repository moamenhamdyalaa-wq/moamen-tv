package com.moamen.tv;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

/** Plays a story through the official YouTube embed inside the app. */
public class YouTubeActivity extends AppCompatActivity {

    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_youtube);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        String videoId = getIntent().getStringExtra("video_id");
        String title = getIntent().getStringExtra("title");

        MaterialToolbar toolbar = findViewById(R.id.youtube_toolbar);
        toolbar.setTitle(title == null ? "" : title);
        toolbar.setNavigationOnClickListener(v -> finish());

        ProgressBar loading = findViewById(R.id.youtube_loading);
        web = findViewById(R.id.youtube_view);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUserAgentString(settings.getUserAgentString().replace("; wv", ""));
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                loading.setVisibility(View.GONE);
            }
        });
        web.setWebChromeClient(new WebChromeClient());

        findViewById(R.id.youtube_open_external).setOnClickListener(v -> {
            if (videoId == null || videoId.isEmpty()) {
                return;
            }
            Uri page = Uri.parse("https://www.youtube.com/watch?v=" + videoId);
            Intent intent = new Intent(Intent.ACTION_VIEW, page);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(intent);
            } catch (Exception e) {
                Log.w("YouTubeActivity", "no app to open link: " + e.getMessage());
            }
        });

        String url = "https://www.youtube.com/embed/" + (videoId == null ? "" : videoId)
                + "?autoplay=1&playsinline=1&rel=0&list=" + Stories.PLAYLIST_ID;
        web.loadUrl(url);
        web.setBackgroundColor(0xFF000000);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (web != null) {
            web.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (web != null) {
            web.destroy();
            web = null;
        }
    }
}
