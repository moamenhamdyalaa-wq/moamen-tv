package com.moamen.tv;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class DetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        MaterialToolbar toolbar = findViewById(R.id.detail_toolbar);
        String title = getIntent().getStringExtra("title");
        toolbar.setTitle(title == null ? "" : title);
        toolbar.setNavigationOnClickListener(v -> finish());

        ImageView poster = findViewById(R.id.detail_poster);
        String posterUrl = getIntent().getStringExtra("poster");
        if (posterUrl != null && !posterUrl.isEmpty()) {
            Glide.with(this).load(posterUrl).centerCrop().into(poster);
        }

        TextView description = findViewById(R.id.detail_description);
        String descriptionText = getIntent().getStringExtra("description");
        description.setText(descriptionText == null ? "" : descriptionText);

        List<String> titles = getIntent().getStringArrayListExtra("episode_titles");
        List<String> urls = getIntent().getStringArrayListExtra("episode_urls");
        if (titles == null) {
            titles = new ArrayList<>();
        }
        if (urls == null) {
            urls = new ArrayList<>();
        }

        RecyclerView list = findViewById(R.id.detail_episodes);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(new EpisodeAdapter(titles, urls));
    }

    private class EpisodeAdapter extends RecyclerView.Adapter<EpisodeAdapter.Holder> {

        private final List<String> titles;
        private final List<String> urls;

        EpisodeAdapter(List<String> titles, List<String> urls) {
            this.titles = titles;
            this.urls = urls;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_episode, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            holder.title.setText(titles.get(position));
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(DetailActivity.this, PlayerActivity.class);
                intent.putExtra("title", titles.get(position));
                intent.putExtra("url", urls.get(position));
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return titles.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView title;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.episode_title);
            }
        }
    }
}
