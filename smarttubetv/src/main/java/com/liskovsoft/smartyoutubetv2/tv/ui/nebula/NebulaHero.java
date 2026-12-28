package com.liskovsoft.smartyoutubetv2.tv.ui.nebula;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.lang.ref.WeakReference;

/**
 * NEBULA: the big banner at the top of the browse screen, like the hero on Nebula TV's Home.
 * It shows the video you're on: its picture fading into the background, the channel, the title and the views.
 */
public class NebulaHero {
    private static WeakReference<NebulaHero> sCurrent = new WeakReference<>(null);

    private final Context mContext;
    private final FrameLayout mRoot;
    private final FrameLayout mArt;
    private final ImageView mImage;
    private final LinearLayout mText;
    private final TextView mMeta;
    private final TextView mTitle;
    private final TextView mInfo;
    private final TextView mDesc;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Video mPending;
    private String mShownKey;
    private int mHeight;
    private boolean mVisible = true;

    private final Runnable mShowTask = new Runnable() {
        @Override
        public void run() {
            Video v = mPending;
            if (v != null) {
                bind(v);
            }
        }
    };

    private NebulaHero(ViewGroup parent) {
        mContext = parent.getContext();

        mRoot = new FrameLayout(mContext);
        mRoot.setId(R.id.nebula_hero);
        mRoot.setClickable(false);
        mRoot.setFocusable(false);
        mRoot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        // The picture, top right, fading into the page on the left and at the bottom
        mArt = new FrameLayout(mContext);
        mImage = new ImageView(mContext);
        mImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mArt.addView(mImage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View fadeLeft = new View(mContext);
        fadeLeft.setBackgroundResource(R.drawable.nebula_fade_left);
        mArt.addView(fadeLeft, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));
        fadeLeft.setTag("fadeLeft");
        View fadeBottom = new View(mContext);
        fadeBottom.setBackgroundResource(R.drawable.nebula_fade_bottom);
        mArt.addView(fadeBottom, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM));
        fadeBottom.setTag("fadeBottom");
        mRoot.addView(mArt, new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.END));

        // The words, on the left
        mText = new LinearLayout(mContext);
        mText.setOrientation(LinearLayout.VERTICAL);
        mMeta = text(14, R.color.nebula_muted, true);
        mTitle = text(32, R.color.nebula_text, true);
        mTitle.setMaxLines(2);
        mTitle.setLetterSpacing(-0.02f);
        mTitle.setShadowLayer(dp(12), 0, dp(1), 0x59000000);
        mInfo = text(15, R.color.nebula_muted, false);
        mDesc = text(14, R.color.nebula_muted, false);
        mDesc.setMaxLines(2);
        mText.addView(mMeta, wrap(0));
        mText.addView(mTitle, wrap(dp(6)));
        mText.addView(mInfo, wrap(dp(8)));
        mText.addView(mDesc, wrap(dp(10)));
        mRoot.addView(mText, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START));

        parent.addView(mRoot, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Puts the banner behind everything else in the browse screen. */
    public static NebulaHero attach(ViewGroup parent) {
        NebulaHero hero = new NebulaHero(parent);
        sCurrent = new WeakReference<>(hero);
        return hero;
    }

    /** Called whenever a card gets focus anywhere in the browse screen. */
    public static void select(Video video) {
        NebulaHero hero = sCurrent.get();
        if (hero != null && video != null) {
            hero.show(video);
        }
    }

    /** Lays the banner out for a screen of this size. Returns where the rows should start. */
    public int layout(int screenW, int screenH) {
        mHeight = Math.round(screenH * 0.46f);

        int artW = Math.round(screenW * 0.70f);
        int artH = mHeight + dp(56);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) mArt.getLayoutParams();
        if (lp.width != artW || lp.height != artH) {
            lp.width = artW;
            lp.height = artH;
            mArt.setLayoutParams(lp);
            View fadeLeft = mArt.findViewWithTag("fadeLeft");
            fadeLeft.getLayoutParams().width = Math.round(artW * 0.55f);
            View fadeBottom = mArt.findViewWithTag("fadeBottom");
            fadeBottom.getLayoutParams().height = Math.round(artH * 0.5f);
        }

        FrameLayout.LayoutParams tp = (FrameLayout.LayoutParams) mText.getLayoutParams();
        int textW = Math.round(screenW * 0.52f);
        if (tp.width != textW) {
            tp.width = textW;
            tp.leftMargin = mContext.getResources().getDimensionPixelSize(R.dimen.nebula_pad);
            tp.topMargin = dp(84);
            mText.setLayoutParams(tp);
        }

        return mHeight;
    }

    public void setVisible(boolean visible) {
        mVisible = visible;
        mRoot.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void show(Video video) {
        if (!mVisible) {
            return;
        }
        mPending = video;
        mHandler.removeCallbacks(mShowTask);
        mHandler.postDelayed(mShowTask, 180);
    }

    private void bind(Video v) {
        String key = v.videoId != null ? v.videoId : String.valueOf(v.getTitle()) + v.cardImageUrl;
        if (key.equals(mShownKey)) {
            return;
        }
        mShownKey = key;

        // Channel, live or the length of the video
        StringBuilder meta = new StringBuilder();
        if (v.isLive) {
            meta.append("\u25CF LIVE");
        } else if (v.isUpcoming) {
            meta.append("UPCOMING");
        } else if (!TextUtils.isEmpty(v.badge)) {
            meta.append(v.badge);
        }
        String author = v.getAuthor();
        if (!TextUtils.isEmpty(author)) {
            if (meta.length() > 0) {
                meta.append("   ");
            }
            meta.append(author.toUpperCase());
        }
        mMeta.setText(meta);
        mMeta.setTextColor(ContextCompat.getColor(mContext, v.isLive ? R.color.nebula_live : R.color.nebula_muted));
        mMeta.setVisibility(meta.length() > 0 ? View.VISIBLE : View.GONE);

        mTitle.setText(v.getTitle());

        CharSequence info = v.getSecondTitle();
        mInfo.setText(info);
        mInfo.setVisibility(TextUtils.isEmpty(info) ? View.GONE : View.VISIBLE);

        String desc = v.description;
        mDesc.setText(desc);
        mDesc.setVisibility(TextUtils.isEmpty(desc) ? View.GONE : View.VISIBLE);

        // The sharpest picture YouTube has, falling back to the card's own
        String fallback = v.cardImageUrl != null ? v.cardImageUrl : v.bgImageUrl;
        String best = !TextUtils.isEmpty(v.videoId) && !v.isShorts
                ? "https://i.ytimg.com/vi/" + v.videoId + "/maxresdefault.jpg" : fallback;

        try {
            Glide.with(mContext)
                    .load(best)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade(260))
                    .error(Glide.with(mContext).load(fallback).diskCacheStrategy(DiskCacheStrategy.ALL))
                    .into(mImage);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The activity is closing
        }
    }

    private TextView text(int sp, int colorRes, boolean bold) {
        TextView t = new TextView(mContext);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(ContextCompat.getColor(mContext, colorRes));
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setMaxLines(1);
        t.setIncludeFontPadding(false);
        return t;
    }

    private LinearLayout.LayoutParams wrap(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = top;
        return lp;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, mContext.getResources().getDisplayMetrics()));
    }
}
