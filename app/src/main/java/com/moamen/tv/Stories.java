package com.moamen.tv;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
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

    public static void load() {
        stories.clear();
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(FEED).openConnection();
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(12000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12)");
            if (connection.getResponseCode() != 200) {
                return;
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
            parse(sb.toString());
        } catch (Exception e) {
            Log.w(TAG, "feed failed: " + e.getMessage());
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
