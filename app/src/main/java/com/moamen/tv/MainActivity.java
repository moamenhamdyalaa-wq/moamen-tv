package com.moamen.tv;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ItemAdapter.Listener {

    private RecyclerView grid;
    private TabLayout tabs;
    private ProgressBar loading;
    private TextView error;
    private SwipeRefreshLayout refresh;
    private FloatingActionButton addButton;
    private LinearLayout updateBanner;
    private TextView updateText;
    private MaterialButton updateButton;
    private ImageButton updateClose;

    private boolean showingMyLinks = false;
    private boolean showingStories = false;
    private final List<Catalog.Item> visible = new ArrayList<>();
    private ItemAdapter adapter;
    private int selectedTab = 0;
    private UpdateChecker.Release pendingRelease;
    private ActivityResultLauncher<String[]> filePicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setSubtitle("v" + BuildConfig.VERSION_NAME);
        toolbar.inflateMenu(R.menu.main_menu);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_import_m3u) {
                showImportDialog();
                return true;
            }
            return false;
        });

        filePicker = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) {
                importFromUri(uri);
            }
        });

        grid = findViewById(R.id.grid);
        tabs = findViewById(R.id.tabs);
        loading = findViewById(R.id.loading);
        error = findViewById(R.id.error);
        refresh = findViewById(R.id.refresh);
        addButton = findViewById(R.id.add_link);
        updateBanner = findViewById(R.id.update_banner);
        updateText = findViewById(R.id.update_text);
        updateButton = findViewById(R.id.update_button);
        updateClose = findViewById(R.id.update_close);

        addButton.setOnClickListener(v -> showAddDialog());
        updateButton.setOnClickListener(v -> UpdateChecker.startUpdate(this, pendingRelease));
        updateClose.setOnClickListener(v -> {
            if (pendingRelease != null) {
                UpdateChecker.dismiss(this, pendingRelease.versionCode);
            }
            updateBanner.setVisibility(View.GONE);
        });

        adapter = new ItemAdapter(visible, this);
        final GridLayoutManager layoutManager = new GridLayoutManager(this, 2);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                if (position >= 0 && position < visible.size() && visible.get(position).header) {
                    return 2;
                }
                return 1;
            }
        });
        grid.setLayoutManager(layoutManager);
        grid.setAdapter(adapter);

        refresh.setOnRefreshListener(this::loadCatalog);
        loadCatalog();
        checkUpdates();
    }

    private void checkUpdates() {
        new Thread(() -> {
            UpdateChecker.Release release = UpdateChecker.fetch();
            runOnUiThread(() -> {
                if (release == null || release.apkUrl.isEmpty()) {
                    return;
                }
                if (release.versionCode <= BuildConfig.VERSION_CODE) {
                    return;
                }
                if (UpdateChecker.isDismissed(this, release.versionCode)) {
                    return;
                }
                pendingRelease = release;
                updateText.setText("نسخة جديدة " + release.tag + " متاحة");
                updateBanner.setVisibility(View.VISIBLE);
            });
        }).start();
    }

    private void loadCatalog() {
        loading.setVisibility(View.VISIBLE);
        error.setVisibility(View.GONE);
        new Thread(() -> {
            Catalog.load(getApplicationContext());
            runOnUiThread(() -> {
                loading.setVisibility(View.GONE);
                refresh.setRefreshing(false);
                if (Catalog.sections.isEmpty()) {
                    error.setVisibility(View.VISIBLE);
                    return;
                }
                buildTabs();
                showSection(selectedTab);
            });
        }).start();
    }

    private void buildTabs() {
        tabs.clearOnTabSelectedListeners();
        tabs.removeAllTabs();
        for (Catalog.Section section : Catalog.sections) {
            tabs.addTab(tabs.newTab().setText(section.title));
        }
        tabs.addTab(tabs.newTab().setText(R.string.tab_stories));
        tabs.addTab(tabs.newTab().setText(R.string.tab_my_links));
        if (selectedTab >= tabs.getTabCount()) {
            selectedTab = 0;
        }
        tabs.selectTab(tabs.getTabAt(selectedTab));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedTab = tab.getPosition();
                showSection(selectedTab);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void showSection(int index) {
        visible.clear();
        int storyTab = Catalog.sections.size();
        int linksTab = Catalog.sections.size() + 1;
        showingStories = index == storyTab;
        showingMyLinks = index == linksTab;
        if (showingStories) {
            addButton.setVisibility(View.GONE);
            loadStories();
            return;
        }
        addButton.setVisibility(showingMyLinks ? View.VISIBLE : View.GONE);
        if (showingMyLinks) {
            visible.addAll(MyLinks.load(this));
        } else if (index >= 0 && index < Catalog.sections.size()) {
            if ("live".equals(Catalog.sections.get(index).id)) {
                List<MyChannels.Channel> mine = MyChannels.load(this);
                if (!mine.isEmpty()) {
                    Catalog.Item header = new Catalog.Item();
                    header.header = true;
                    header.title = getString(R.string.my_channels_group);
                    visible.add(header);
                    for (MyChannels.Channel channel : mine) {
                        Catalog.Item item = new Catalog.Item();
                        item.title = channel.name;
                        item.subtitle = channel.group.isEmpty() ? "اشتراكي" : channel.group;
                        item.url = channel.url;
                        item.live = true;
                        visible.add(item);
                    }
                }
            }
            String currentGroup = "";
            for (Catalog.Item item : Catalog.sections.get(index).items) {
                if (item.group != null && !item.group.isEmpty() && !item.group.equals(currentGroup)) {
                    currentGroup = item.group;
                    Catalog.Item header = new Catalog.Item();
                    header.header = true;
                    header.title = currentGroup;
                    visible.add(header);
                }
                visible.add(item);
            }
        }
        adapter.notifyDataSetChanged();
        grid.scrollToPosition(0);
    }

    private void loadStories() {
        if (!Stories.stories.isEmpty()) {
            renderStories();
            return;
        }
        loading.setVisibility(View.VISIBLE);
        new Thread(() -> {
            Stories.load(this);
            runOnUiThread(() -> {
                loading.setVisibility(View.GONE);
                renderStories();
            });
        }).start();
    }

    private void renderStories() {
        visible.clear();
        if (Stories.stories.isEmpty()) {
            Catalog.Item empty = new Catalog.Item();
            empty.id = "";
            empty.title = getString(R.string.stories_failed);
            empty.subtitle = getString(R.string.stories_retry_note);
            visible.add(empty);
            adapter.notifyDataSetChanged();
            return;
        }
        for (Stories.Story story : Stories.stories) {
            Catalog.Item item = new Catalog.Item();
            item.id = story.videoId;
            item.title = story.title;
            item.subtitle = getString(R.string.stories_audio_note);
            item.poster = story.thumbnail;
            item.web = true;
            visible.add(item);
        }
        adapter.notifyDataSetChanged();
        grid.scrollToPosition(0);
    }

    private void showImportDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (getResources().getDisplayMetrics().density * 20);
        box.setPadding(pad, pad, pad, 0);

        EditText link = new EditText(this);
        link.setHint(R.string.m3u_hint);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        box.addView(link);

        TextView note = new TextView(this);
        note.setText(R.string.subscription_note);
        note.setTextSize(11);
        box.addView(note);

        new AlertDialog.Builder(this)
                .setTitle(R.string.import_m3u)
                .setView(box)
                .setPositiveButton(R.string.import_from_link, (dialog, which) -> {
                    String url = link.getText().toString().trim();
                    if (!url.isEmpty()) {
                        importFromUrl(url);
                    }
                })
                .setNeutralButton(R.string.import_from_file, (dialog, which) -> filePicker.launch(new String[]{"*/*"}))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void importFromUrl(String url) {
        Toast.makeText(this, R.string.import_m3u, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String text = null;
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(20000);
                if (connection.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(
                            connection.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    reader.close();
                    text = sb.toString();
                }
                connection.disconnect();
            } catch (Exception ignored) {
            }
            finishImport(text);
        }).start();
    }

    private void importFromUri(Uri uri) {
        new Thread(() -> {
            String text = null;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in != null) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                    reader.close();
                    text = sb.toString();
                }
            } catch (Exception ignored) {
            }
            finishImport(text);
        }).start();
    }

    private void finishImport(String text) {
        List<MyChannels.Channel> channels = MyChannels.parse(text);
        runOnUiThread(() -> {
            if (channels.isEmpty()) {
                Toast.makeText(this, R.string.import_failed, Toast.LENGTH_LONG).show();
                return;
            }
            MyChannels.save(this, channels);
            Toast.makeText(this, getString(R.string.import_done, channels.size()), Toast.LENGTH_LONG).show();
            showSection(selectedTab);
        });
    }

    private void showAddDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (getResources().getDisplayMetrics().density * 20);
        box.setPadding(pad, pad, pad, 0);

        EditText title = new EditText(this);
        title.setHint(R.string.link_title_hint);
        box.addView(title);

        EditText url = new EditText(this);
        url.setHint(R.string.link_url_hint);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        box.addView(url);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_link)
                .setView(box)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String name = title.getText().toString().trim();
                    String link = url.getText().toString().trim();
                    if (link.isEmpty()) {
                        return;
                    }
                    if (name.isEmpty()) {
                        name = link;
                    }
                    MyLinks.add(this, name, link);
                    showSection(selectedTab);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onItemLongClicked(Catalog.Item item) {
        if (!showingMyLinks || item.header) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(item.title)
                .setMessage(R.string.delete_link_question)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    MyLinks.remove(this, item.url);
                    showSection(selectedTab);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onItemClicked(Catalog.Item item) {
        if (item.header) {
            return;
        }
        if (item.isSeries()) {
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra("title", item.title);
            intent.putExtra("poster", item.poster);
            intent.putExtra("description", item.description);
            ArrayList<String> titles = new ArrayList<>();
            ArrayList<String> urls = new ArrayList<>();
            for (Catalog.Episode episode : item.episodes) {
                titles.add(episode.title);
                urls.add(episode.url);
            }
            intent.putStringArrayListExtra("episode_titles", titles);
            intent.putStringArrayListExtra("episode_urls", urls);
            startActivity(intent);
            return;
        }
        if (showingStories) {
            if (item.id == null || item.id.isEmpty()) {
                Stories.stories.clear();
                loadStories();
                return;
            }
            Intent youtube = new Intent(this, YouTubeActivity.class);
            youtube.putExtra("video_id", item.id);
            youtube.putExtra("title", item.title);
            startActivity(youtube);
            return;
        }
        String url = item.url;
        if (url == null || url.isEmpty()) {
            return;
        }
        boolean openInBrowser = item.web || (showingMyLinks && !MyLinks.isMedia(url));
        if (openInBrowser) {
            Intent web = new Intent(this, WebViewActivity.class);
            web.putExtra("title", item.title);
            web.putExtra("url", url);
            startActivity(web);
            return;
        }
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra("title", item.title);
        intent.putExtra("url", url);
        startActivity(intent);
    }
}
