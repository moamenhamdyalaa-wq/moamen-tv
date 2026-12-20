package com.moamen.tv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Moamen's own subscription channels (e.g. his paid beIN playlist).
 * Imported from his M3U on the device and stored only here. Never uploaded anywhere.
 */
public class MyChannels {

    private static final String TAG = "MyChannels";
    private static final String PREFS = "moamen_tv_channels";
    private static final String KEY = "items";

    public static class Channel {
        public String name = "";
        public String url = "";
        public String group = "";
    }

    public static List<Channel> load(Context context) {
        List<Channel> channels = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.getJSONObject(i);
                Channel channel = new Channel();
                channel.name = json.optString("name");
                channel.url = json.optString("url");
                channel.group = json.optString("group");
                if (!channel.url.isEmpty()) {
                    channels.add(channel);
                }
            }
        } catch (Exception ignored) {
        }
        return channels;
    }

    public static void save(Context context, List<Channel> channels) {
        JSONArray array = new JSONArray();
        for (Channel channel : channels) {
            JSONObject json = new JSONObject();
            try {
                json.put("name", channel.name);
                json.put("url", channel.url);
                json.put("group", channel.group);
            } catch (Exception ignored) {
            }
            array.put(json);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, array.toString()).apply();
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply();
    }

    /** Parses an M3U/M3U8 playlist: #EXTINF name + group attributes, then the stream URL line. */
    public static List<Channel> parse(String text) {
        List<Channel> channels = new ArrayList<>();
        if (text == null) {
            return channels;
        }
        String pendingName = null;
        String pendingGroup = "";
        for (String rawLine : text.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("#EXTINF")) {
                int comma = line.lastIndexOf(',');
                pendingName = comma >= 0 ? line.substring(comma + 1).trim() : "";
                int groupAt = line.indexOf("group-title=\"");
                if (groupAt >= 0) {
                    int start = groupAt + "group-title=\"".length();
                    int end = line.indexOf('"', start);
                    if (end > start) {
                        pendingGroup = line.substring(start, end);
                    }
                }
                int tvgAt = line.indexOf("tvg-name=\"");
                if (tvgAt >= 0 && pendingName.isEmpty()) {
                    int start = tvgAt + "tvg-name=\"".length();
                    int end = line.indexOf('"', start);
                    if (end > start) {
                        pendingName = line.substring(start, end);
                    }
                }
                continue;
            }
            if (line.startsWith("#")) {
                continue;
            }
            if (!line.startsWith("http")) {
                continue;
            }
            Channel channel = new Channel();
            channel.name = pendingName == null || pendingName.isEmpty() ? "قناة" : pendingName;
            channel.url = line;
            channel.group = pendingGroup;
            channels.add(channel);
            pendingName = null;
            pendingGroup = "";
        }
        Log.i(TAG, "parsed channels: " + channels.size());
        return channels;
    }
}
