package com.moamen.tv;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Moamen's own links: added by him, stored only on this device. */
public class MyLinks {

    private static final String PREFS = "moamen_tv_links";
    private static final String KEY = "items";
    private static final String SEEDED = "seeded_v1";

    /** Moamen's first saved link, seeded once on install. */
    private static final String[][] DEFAULTS = {
            {"Tout le monde m'appelle Mike - TV5MONDE Plus",
                    "https://www.tv5mondeplus.com/ar/films/policier-et-suspense/tout-le-monde-m-appelle-mike/play"}
    };

    public static boolean isMedia(String url) {
        if (url == null) {
            return false;
        }
        String lower = url.toLowerCase();
        return lower.contains(".mp4") || lower.contains(".m3u8") || lower.contains(".mkv")
                || lower.contains(".webm") || lower.contains(".m3u");
    }

    private static void seedIfNeeded(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(SEEDED, false)) {
            return;
        }
        JSONArray array = new JSONArray();
        for (String[] entry : DEFAULTS) {
            JSONObject json = new JSONObject();
            try {
                json.put("title", entry[0]);
                json.put("url", entry[1]);
            } catch (Exception ignored) {
            }
            array.put(json);
        }
        prefs.edit().putBoolean(SEEDED, true).putString(KEY, array.toString()).apply();
    }

    public static List<Catalog.Item> load(Context context) {
        seedIfNeeded(context);
        List<Catalog.Item> items = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.getJSONObject(i);
                Catalog.Item item = new Catalog.Item();
                item.title = json.optString("title");
                item.url = json.optString("url");
                item.subtitle = json.optString("subtitle", "من روابطي");
                items.add(item);
            }
        } catch (Exception ignored) {
        }
        return items;
    }

    public static void add(Context context, String title, String url) {
        List<Catalog.Item> items = load(context);
        Catalog.Item item = new Catalog.Item();
        item.title = title;
        item.url = url;
        item.subtitle = "من روابطي";
        items.add(0, item);
        save(context, items);
    }

    public static void remove(Context context, String url) {
        List<Catalog.Item> items = load(context);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).url.equals(url)) {
                items.remove(i);
                break;
            }
        }
        save(context, items);
    }

    private static void save(Context context, List<Catalog.Item> items) {
        JSONArray array = new JSONArray();
        for (Catalog.Item item : items) {
            JSONObject json = new JSONObject();
            try {
                json.put("title", item.title);
                json.put("url", item.url);
            } catch (Exception ignored) {
            }
            array.put(json);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, array.toString()).apply();
    }
}
