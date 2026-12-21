package com.moamen.tv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Moamen's stories playlist, read from the public YouTube playlist feed and played in the official embed. */
public class Stories {

    private static final String TAG = "Stories";
    public static final String PLAYLIST_ID = "PLd2bItOIVSNnJ42x9WsGGOcDFYRRy2X5q";
    private static final String FEED =
            "https://www.youtube.com/feeds/videos.xml?playlist_id=" + PLAYLIST_ID;

    public static class Story {
        public String videoId = "";
        public String title = "";
        public String thumbnail = "";
    }

    public static final List<Story> stories = new ArrayList<>();

    private static final String PREFS = "moamen_tv_stories";
    private static final String KEY_CACHE = "cache";
    private static final String UA_ANDROID = "Mozilla/5.0 (Linux; Android 12)";
    private static final String UA_DESKTOP =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36";

    public static void load(Context context) {
        stories.clear();
        String xml = fetch(UA_ANDROID);
        if (xml == null) {
            xml = fetch(UA_DESKTOP);
        }
        if (xml != null) {
            parse(xml);
        }
        if (!stories.isEmpty()) {
            saveCache(context);
        } else {
            loadCache(context);
        }
        if (stories.isEmpty()) {
            loadBundled(context);
        }
        Log.i(TAG, "stories ready: " + stories.size());
    }

    private static String fetch(String userAgent) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(FEED).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(12000);
            connection.setRequestProperty("User-Agent", userAgent);
            if (connection.getResponseCode() != 200) {
                connection.disconnect();
                return null;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            reader.close();
            connection.disconnect();
            return sb.toString();
        } catch (Exception e) {
            Log.w(TAG, "feed failed: " + e.getMessage());
            return null;
        }
    }

    private static void loadBundled(Context context) {
        try {
            InputStream in = context.getAssets().open("stories.json");
            byte[] buffer = new byte[in.available()];
            int read = in.read(buffer);
            in.close();
            JSONArray array = new JSONArray(new String(buffer, 0, Math.max(read, 0), StandardCharsets.UTF_8));
            for (int i = 0; i < array.length(); i++) {
                JSONObject row = array.getJSONObject(i);
                Story story = new Story();
                story.videoId = row.optString("id");
                story.title = row.optString("title");
                story.thumbnail = row.optString("thumb");
                if (!story.videoId.isEmpty()) {
                    stories.add(story);
                }
            }
            Log.i(TAG, "stories from bundle: " + stories.size());
        } catch (Exception e) {
            Log.w(TAG, "bundle load failed: " + e.getMessage());
        }
    }

    private static void saveCache(Context context) {
        try {
            JSONArray array = new JSONArray();
            for (Story story : stories) {
                JSONObject row = new JSONObject();
                row.put("id", story.videoId);
                row.put("title", story.title);
                row.put("thumb", story.thumbnail);
                array.put(row);
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_CACHE, array.toString()).apply();
        } catch (Exception e) {
            Log.w(TAG, "cache save failed: " + e.getMessage());
        }
    }

    private static void loadCache(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String raw = prefs.getString(KEY_CACHE, "");
            if (raw == null || raw.isEmpty()) {
                return;
            }
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject row = array.getJSONObject(i);
                Story story = new Story();
                story.videoId = row.optString("id");
                story.title = row.optString("title");
                story.thumbnail = row.optString("thumb");
                if (!story.videoId.isEmpty()) {
                    stories.add(story);
                }
            }
            Log.i(TAG, "stories from cache: " + stories.size());
        } catch (Exception e) {
            Log.w(TAG, "cache load failed: " + e.getMessage());
        }
    }

    private static void parse(String xml) {
        Pattern entry = Pattern.compile("<entry>(.*?)</entry>", Pattern.DOTALL);
        Matcher entries = entry.matcher(xml);
        while (entries.find()) {
            String block = entries.group(1);
            Story story = new Story();
            story.videoId = first(block, "<yt:videoId>(.*?)</yt:videoId>");
            story.title = first(block, "<title>(.*?)</title>");
            story.thumbnail = first(block, "<media:thumbnail url=\"(.*?)\"");
            if (story.thumbnail.isEmpty() && !story.videoId.isEmpty()) {
                story.thumbnail = "https://i.ytimg.com/vi/" + story.videoId + "/hqdefault.jpg";
            }
            if (!story.videoId.isEmpty()) {
                stories.add(story);
            }
        }
        Log.i(TAG, "stories: " + stories.size());
    }

    private static String first(String text, String regex) {
        Matcher matcher = Pattern.compile(regex, Pattern.DOTALL).matcher(text);
        if (matcher.find()) {
            String value = matcher.group(1);
            return value.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                    .replace("&lt;", "<").replace("&gt;", ">").trim();
        }
        return "";
    }
}
