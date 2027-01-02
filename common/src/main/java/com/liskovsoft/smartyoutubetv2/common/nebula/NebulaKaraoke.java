package com.liskovsoft.smartyoutubetv2.common.nebula;

import android.content.Intent;

import com.liskovsoft.mediaserviceinterfaces.data.SponsorSegment;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.SponsorBlockData;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * NEBULA: karaoke songs sent by Nebula TV.
 * Nebula opens a song with the extra "nebula_karaoke" (and "nebula_banner", e.g. "Now singing: Iain · Next: Charlotte").
 * For that song only: the banner shows, talking bits are skipped (sponsors, intros, outros, "subscribe"),
 * and Nebula can ask content://uk.nebula.youtube.data/karaoke whether it played to the end.
 */
public final class NebulaKaraoke {
    public static final String EXTRA = "nebula_karaoke";
    public static final String EXTRA_BANNER = "nebula_banner";
    private static final Set<String> SKIP = new HashSet<>(Arrays.asList(
            SponsorSegment.CATEGORY_SPONSOR, SponsorSegment.CATEGORY_SELF_PROMO, SponsorSegment.CATEGORY_INTERACTION,
            SponsorSegment.CATEGORY_INTRO, SponsorSegment.CATEGORY_OUTRO, SponsorSegment.CATEGORY_PREVIEW_RECAP,
            SponsorSegment.CATEGORY_MUSIC_OFF_TOPIC));

    private static volatile String sVideoId;
    private static volatile String sBanner;
    private static volatile boolean sBannerShown;
    // What Nebula reads back
    private static volatile String sLastId;
    private static volatile boolean sLastEnded;
    private static volatile long sLastPosMs;
    private static volatile long sLastDurMs;
    private static volatile long sLastTime;

    private NebulaKaraoke() {
    }

    /** Called for every video link that opens the player. */
    public static void fromIntent(Intent intent, String videoId) {
        boolean k = intent != null && (intent.getBooleanExtra(EXTRA, false) || "true".equals(intent.getStringExtra(EXTRA)));
        if (k && videoId != null) {
            sVideoId = videoId;
            sBanner = intent.getStringExtra(EXTRA_BANNER);
            sBannerShown = false;
            sLastId = videoId;
            sLastEnded = false;
            sLastPosMs = 0;
            sLastDurMs = 0;
            sLastTime = System.currentTimeMillis();
        } else {
            sVideoId = null;
        }
    }

    public static boolean is(Video v) {
        String id = sVideoId;
        return id != null && v != null && id.equals(v.videoId);
    }

    /** The banner, once per song. */
    public static String takeBanner(Video v) {
        if (!is(v) || sBannerShown) return null;
        sBannerShown = true;
        String b = sBanner;
        return b != null && !b.trim().isEmpty() ? b : null;
    }

    public static Set<String> categories() {
        return SKIP;
    }

    /** For a karaoke song: skip the talking bits without asking, whatever the sponsor settings say. */
    public static int action(Video v, String category, int normal) {
        if (is(v) && SKIP.contains(category)) return SponsorBlockData.ACTION_SKIP_ONLY;
        return normal;
    }

    public static void ended(Video v, long posMs, long durMs) {
        if (!is(v)) return;
        sLastEnded = true;
        sLastPosMs = posMs;
        sLastDurMs = durMs;
        sLastTime = System.currentTimeMillis();
    }

    public static void progress(Video v, long posMs, long durMs) {
        if (!is(v)) return;
        sLastPosMs = posMs;
        sLastDurMs = durMs;
        sLastTime = System.currentTimeMillis();
    }

    /** {video_id, ended, position_ms, duration_ms, time} */
    public static Object[] state() {
        return new Object[]{0L, sLastId, sLastEnded ? 1 : 0, sLastPosMs, sLastDurMs, sLastTime};
    }
}
