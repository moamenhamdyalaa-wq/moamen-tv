package com.moamen.tv;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.Holder> {

    public interface Listener {
        void onItemClicked(Catalog.Item item);

        void onItemLongClicked(Catalog.Item item);
    }

    private final List<Catalog.Item> items;
    private final Listener listener;

    public ItemAdapter(List<Catalog.Item> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).header ? 0 : 1;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == 0) {
            View header = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_header, parent, false);
            return new Holder(header);
        }
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_card, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Catalog.Item item = items.get(position);
        if (item.header) {
            holder.headerTitle.setText(item.title);
            holder.itemView.setOnClickListener(null);
            holder.itemView.setOnLongClickListener(null);
            return;
        }
        holder.title.setText(item.title);
        if (item.live) {
            holder.badge.setVisibility(View.VISIBLE);
            holder.badge.setText(R.string.badge_live);
        } else if (item.isSeries()) {
            holder.badge.setVisibility(View.VISIBLE);
            holder.badge.setText(R.string.badge_series);
        } else {
            holder.badge.setVisibility(View.GONE);
        }
        holder.subtitle.setText(item.subtitle == null ? "" : item.subtitle);
        if (item.poster != null && !item.poster.isEmpty()) {
            holder.poster.setBackground(null);
            Glide.with(holder.poster.getContext())
                    .load(item.poster)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.poster_placeholder)
                    .error(R.drawable.poster_placeholder)
                    .centerCrop()
                    .into(holder.poster);
        } else if (item.live) {
            holder.poster.setBackgroundResource(R.drawable.live_bg);
            holder.poster.setImageDrawable(null);
        } else {
            holder.poster.setBackground(null);
            holder.poster.setImageResource(R.drawable.poster_placeholder);
        }
        holder.itemView.setOnClickListener(v -> listener.onItemClicked(item));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onItemLongClicked(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView headerTitle;
        final ImageView poster;
        final TextView title;
        final TextView subtitle;
        final TextView badge;

        Holder(@NonNull View itemView) {
            super(itemView);
            headerTitle = itemView.findViewById(R.id.header_title);
            poster = itemView.findViewById(R.id.poster);
            title = itemView.findViewById(R.id.title);
            subtitle = itemView.findViewById(R.id.subtitle);
            badge = itemView.findViewById(R.id.badge);
        }
    }
}
