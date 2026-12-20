package com.moamen.tv;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ItemAdapter.Listener {

    private RecyclerView grid;
    private TabLayout tabs;
    private ProgressBar loading;
    private TextView error;
    private SwipeRefreshLayout refresh;
    private final List<Catalog.Item> visible = new ArrayList<>();
    private ItemAdapter adapter;
    private int selectedTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        grid = findViewById(R.id.grid);
        tabs = findViewById(R.id.tabs);
        loading = findViewById(R.id.loading);
        error = findViewById(R.id.error);
        refresh = findViewById(R.id.refresh);

        adapter = new ItemAdapter(visible, this);
        grid.setLayoutManager(new GridLayoutManager(this, 2));
        grid.setAdapter(adapter);

        refresh.setOnRefreshListener(this::loadCatalog);
        loadCatalog();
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
        tabs.removeAllTabs();
        for (Catalog.Section section : Catalog.sections) {
            tabs.addTab(tabs.newTab().setText(section.title));
        }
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
        if (index >= 0 && index < Catalog.sections.size()) {
            visible.addAll(Catalog.sections.get(index).items);
        }
        adapter.notifyDataSetChanged();
        grid.scrollToPosition(0);
    }

    @Override
    public void onItemClicked(Catalog.Item item) {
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
        String url = item.url;
        if (url == null || url.isEmpty()) {
            return;
        }
        Intent intent = new Intent(this, PlayerActivity.class);
        intent.putExtra("title", item.title);
        intent.putExtra("url", url);
        startActivity(intent);
    }
}
