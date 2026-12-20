package com.moamen.tv;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Catalog model and loader. Content comes from a JSON file we control, never from a third party. */
public class Catalog {

    private static final String TAG = "Catalog";

    public static class Episode {
        public final String title;
        public final String url;

        public Episode(String title, String url) {
            this.title = title;
            this.url = url;
        }
    }

    public static class Item {
        public String id = "";
        public String title = "";
        public String subtitle = "";
        public String poster = "";
        public String description = "";
        public String url = "";
        public boolean live = false;
        public boolean web = false;
        public boolean header = false;
        public String group = "";
        public final List<Episode> episodes = new ArrayList<>();

        public boolean isSeries() {
            return episodes.size() > 0;
        }
    }

    public static class Section {
        public String id = "";
        public String title = "";
        public final List<Item> items = new ArrayList<>();
    }

    public static final List<Section> sections = new ArrayList<>();

    public static void load(Context context) {
        String json = null;
        try {
            json = fetch(BuildConfig.CATALOG_URL);
        } catch (Exception e) {
            Log.w(TAG, "remote catalog failed: " + e.getMessage());
        }
        if (json == null || json.trim().isEmpty()) {
            try {
                json = readAsset(context, "catalog.json");
            } catch (Exception e) {
                Log.e(TAG, "asset catalog failed: " + e.getMessage());
            }
        }
        sections.clear();
        if (json != null) {
            parse(json);
        }
    }

    private static String readAsset(Context context, String name) throws Exception {
        InputStream in = context.getAssets().open(name);
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append('\n');
        }
        reader.close();
        return sb.toString();
    }

    private static String fetch(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Cache-Control", "no-cache");
        try {
            if (connection.getResponseCode() != 200) {
                return null;
            }
            InputStream in = connection.getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
            return sb.toString();
        } finally {
            connection.disconnect();
        }
    }

    private static void parse(String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONArray array = root.optJSONArray("sections");
            if (array == null) {
                return;
            }
            for (int i = 0; i < array.length(); i++) {
                JSONObject sectionJson = array.getJSONObject(i);
                Section section = new Section();
                section.id = sectionJson.optString("id");
                section.title = sectionJson.optString("title");
                JSONArray itemsJson = sectionJson.optJSONArray("items");
                if (itemsJson != null) {
                    for (int j = 0; j < itemsJson.length(); j++) {
                        section.items.add(parseItem(itemsJson.getJSONObject(j)));
                    }
                }
                if (!section.items.isEmpty()) {
                    sections.add(section);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "parse failed: " + e.getMessage());
        }
    }

    private static Item parseItem(JSONObject json) {
        Item item = new Item();
        item.id = json.optString("id");
        item.title = json.optString("title");
        item.subtitle = json.optString("subtitle");
        item.poster = json.optString("poster");
        item.description = json.optString("description");
        item.url = json.optString("url");
        item.live = json.optBoolean("live", false);
        item.web = json.optBoolean("web", false);
        item.group = json.optString("group");
        JSONArray episodesJson = json.optJSONArray("episodes");
        if (episodesJson != null) {
            for (int i = 0; i < episodesJson.length(); i++) {
                JSONObject episodeJson = episodesJson.optJSONObject(i);
                if (episodeJson != null) {
                    item.episodes.add(new Episode(
                            episodeJson.optString("title"),
                            episodeJson.optString("url")));
                }
            }
        }
        return item;
    }
}
