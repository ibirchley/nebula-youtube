package com.liskovsoft.smartyoutubetv2.common.nebula;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * NEBULA: lets Nebula TV show YouTube on its own screens.
 * content://uk.nebula.youtube.data/continue  half-watched videos (from your YouTube history)
 * content://uk.nebula.youtube.data/subs      new uploads from your subscriptions
 * content://uk.nebula.youtube.data/home      YouTube's recommendations
 * content://uk.nebula.youtube.data/live      live streams and premieres from the channels you subscribe to
 * content://uk.nebula.youtube.data/search?q= search results
 * content://uk.nebula.youtube.data/karaoke   how the last karaoke song went (see NebulaKaraoke)
 * Only Nebula TV (tv.nebula.app and its Lite build) and this app may read it.
 * Each row has a "url" that opens the video in Nebula YouTube.
 */
public class NebulaDataProvider extends ContentProvider {
    private static final String[] COLUMNS = {"_id", "video_id", "title", "channel", "info", "thumb", "progress", "duration_ms", "live", "url", "upcoming"};
    private static final long CACHE_MS = 10 * 60 * 1000;
    private static final int MAX = 30;
    private final Map<String, Object[]> mCache = new HashMap<>(); // key -> {time, rows}

    @Override
    public boolean onCreate() {
        return true;
    }

    private boolean allowed() {
        int uid = Binder.getCallingUid();
        if (uid == android.os.Process.myUid()) {
            return true;
        }
        PackageManager pm = getContext() != null ? getContext().getPackageManager() : null;
        String[] pkgs = pm != null ? pm.getPackagesForUid(uid) : null;
        if (pkgs == null) {
            return false;
        }
        for (String p : pkgs) {
            if ("tv.nebula.app".equals(p) || "tv.nebula.app.lite".equals(p)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(COLUMNS);
        if (!allowed()) {
            return cursor;
        }
        String what = uri.getLastPathSegment();
        if (what == null) {
            return cursor;
        }
        if ("karaoke".equals(what)) {
            // NEBULA: how the last karaoke song went (never cached)
            MatrixCursor k = new MatrixCursor(new String[]{"_id", "video_id", "ended", "position_ms", "duration_ms", "time"});
            k.addRow(NebulaKaraoke.state());
            return k;
        }
        String q = uri.getQueryParameter("q");
        String key = what + "|" + (q == null ? "" : q);
        boolean fresh = "1".equals(uri.getQueryParameter("fresh"));

        List<Object[]> rows = null;
        synchronized (mCache) {
            Object[] hit = mCache.get(key);
            if (!fresh && hit != null && System.currentTimeMillis() - (Long) hit[0] < CACHE_MS) {
                rows = castRows(hit[1]);
            }
        }
        if (rows == null) {
            try {
                rows = load(what, q);
                synchronized (mCache) {
                    mCache.put(key, new Object[]{System.currentTimeMillis(), rows});
                }
            } catch (Throwable e) {
                // Not signed in, no network, or YouTube changed: give what we had last time, if anything
                synchronized (mCache) {
                    Object[] hit = mCache.get(key);
                    rows = hit != null ? castRows(hit[1]) : new ArrayList<>();
                }
            }
        }
        for (Object[] r : rows) {
            cursor.addRow(r);
        }
        return cursor;
    }

    @SuppressWarnings("unchecked")
    private static List<Object[]> castRows(Object o) {
        return (List<Object[]>) o;
    }

    private List<Object[]> load(String what, String q) {
        ContentService service = YouTubeServiceManager.instance().getContentService();
        List<MediaItem> items = new ArrayList<>();
        switch (what) {
            case "continue": {
                MediaGroup g = service.getHistoryObserve().timeout(25, TimeUnit.SECONDS).blockingFirst();
                if (g != null && g.getMediaItems() != null) {
                    for (MediaItem i : g.getMediaItems()) {
                        int p = i.getPercentWatched();
                        if (p > 0 && p < 95 && !i.isLive()) {
                            items.add(i);
                        }
                    }
                }
                break;
            }
            case "subs": {
                MediaGroup g = service.getSubscriptionsObserve().timeout(25, TimeUnit.SECONDS).blockingFirst();
                if (g != null && g.getMediaItems() != null) {
                    for (MediaItem i : g.getMediaItems()) {
                        if (!i.isShorts()) {
                            items.add(i);
                        }
                    }
                }
                break;
            }
            case "live": {
                MediaGroup g = service.getSubscriptionsObserve().timeout(25, TimeUnit.SECONDS).blockingFirst();
                if (g != null && g.getMediaItems() != null) {
                    for (MediaItem i : g.getMediaItems()) {
                        if (i.isLive()) {
                            items.add(i);
                        }
                    }
                    for (MediaItem i : g.getMediaItems()) {
                        if (i.isUpcoming()) {
                            items.add(i);
                        }
                    }
                }
                break;
            }
            case "home": {
                MediaGroup g = service.getRecommendedObserve().timeout(25, TimeUnit.SECONDS).blockingFirst();
                if (g != null && g.getMediaItems() != null) {
                    for (MediaItem i : g.getMediaItems()) {
                        if (!i.isShorts()) {
                            items.add(i);
                        }
                    }
                }
                break;
            }
            case "search": {
                if (TextUtils.isEmpty(q)) {
                    break;
                }
                List<MediaGroup> groups = service.getSearchObserve(q).timeout(25, TimeUnit.SECONDS).blockingFirst();
                if (groups != null) {
                    for (MediaGroup g : groups) {
                        if (g != null && g.getMediaItems() != null) {
                            items.addAll(g.getMediaItems());
                        }
                        if (items.size() >= MAX) {
                            break;
                        }
                    }
                }
                break;
            }
            default:
                break;
        }

        List<Object[]> rows = new ArrayList<>();
        long id = 0;
        for (MediaItem i : items) {
            String vid = i.getVideoId();
            if (TextUtils.isEmpty(vid)) {
                continue; // channels and playlists: Nebula only shows videos
            }
            CharSequence info = i.getSecondTitle();
            rows.add(new Object[]{
                    id++, vid, i.getTitle(), i.getAuthor(), info != null ? info.toString() : "",
                    i.getCardImageUrl(), i.getPercentWatched(), i.getDurationMs(), i.isLive() ? 1 : 0,
                    "https://www.youtube.com/watch?v=" + vid, i.isUpcoming() ? 1 : 0
            });
            if (rows.size() >= MAX) {
                break;
            }
        }
        return rows;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        return "vnd.android.cursor.dir/vnd.nebula.youtube";
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        return null;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection, @Nullable String[] selectionArgs) {
        return 0;
    }
}
