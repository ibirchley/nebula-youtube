package com.liskovsoft.smartyoutubetv2.tv.ui.nebula;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.lang.ref.WeakReference;

/**
 * NEBULA: the hero card at the top of the browse screen, drawn like the one on Nebula TV's Home:
 * a big rounded card, the title in huge letters, a teal progress line, the details, Nebula's pill buttons,
 * and the picture in its own rounded frame on the right with a red Live badge.
 */
public class NebulaHero {
    private static WeakReference<NebulaHero> sCurrent = new WeakReference<>(null);

    private final Context mContext;
    private final FrameLayout mRoot;
    private final FrameLayout mCard;
    private final LinearLayout mText;
    private final TextView mTitle;
    private final ProgressBar mProgress;
    private final TextView mInfo;
    private final TextView mDesc;
    private final TextView mPlay;
    private final FrameLayout mArt;
    private final ImageView mImage;
    private final TextView mLive;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private Video mPending;
    private String mShownKey;
    private int mBottom;
    private int mLaidW;
    private int mLaidH;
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
        mRoot.setFocusable(false);
        mRoot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        // The card
        mCard = new FrameLayout(mContext);
        mCard.setBackgroundResource(R.drawable.nebula_hero_card);
        round(mCard, 18);
        mRoot.addView(mCard, new FrameLayout.LayoutParams(0, 0, Gravity.TOP | Gravity.START));

        // The picture in its own frame on the right
        mArt = new FrameLayout(mContext);
        mArt.setBackgroundResource(R.drawable.nebula_hero_art);
        round(mArt, 14);
        mImage = new ImageView(mContext);
        mImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mArt.addView(mImage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mLive = new TextView(mContext);
        mLive.setText("Live");
        mLive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        mLive.setTypeface(font(mContext, R.font.nebula_manrope_heavy));
        mLive.setTextColor(0xFFFFFFFF);
        mLive.setBackgroundResource(R.drawable.nebula_live);
        mLive.setPadding(dp(9), dp(2), dp(9), dp(3));
        FrameLayout.LayoutParams lv = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
        lv.leftMargin = dp(8);
        lv.bottomMargin = dp(8);
        mArt.addView(mLive, lv);
        mCard.addView(mArt, new FrameLayout.LayoutParams(0, 0, Gravity.CENTER_VERTICAL | Gravity.END));

        // The words on the left
        mText = new LinearLayout(mContext);
        mText.setOrientation(LinearLayout.VERTICAL);
        mText.setGravity(Gravity.CENTER_VERTICAL);
        mTitle = text(28, R.color.nebula_text, R.font.nebula_manrope_heavy);
        mTitle.setMaxLines(2);
        mTitle.setLetterSpacing(-0.02f);
        mTitle.setLineSpacing(0, 0.95f);
        mProgress = new ProgressBar(mContext, null, android.R.attr.progressBarStyleHorizontal);
        mProgress.setProgressDrawable(ContextCompat.getDrawable(mContext, R.drawable.nebula_progress_track));
        mProgress.setMax(100);
        mInfo = text(16, R.color.nebula_info, R.font.nebula_manrope);
        mInfo.setMaxLines(2);
        mDesc = text(15, R.color.nebula_desc, R.font.nebula_manrope);
        mDesc.setMaxLines(1);
        mText.addView(mTitle, wrap(0));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(300), dp(4));
        pp.topMargin = dp(10);
        mText.addView(mProgress, pp);
        mText.addView(mInfo, wrap(dp(12)));
        mText.addView(mDesc, wrap(dp(8)));

        LinearLayout buttons = new LinearLayout(mContext);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        mPlay = pill("\u25B6   Play", true);
        buttons.addView(mPlay, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        TextView more = pill("\u2261   Hold OK for more", false);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        mp.setMarginStart(dp(10));
        buttons.addView(more, mp);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(16);
        mText.addView(buttons, bp);
        mCard.addView(mText, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));

        parent.addView(mRoot, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Puts the hero card behind everything else in the browse screen. */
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

    /** Lays the card out for a screen of this size. Returns where the rows should start. */
    public int layout(int screenW, int screenH) {
        if (screenW == mLaidW && screenH == mLaidH) {
            return mBottom;
        }
        mLaidW = screenW;
        mLaidH = screenH;

        // Same proportions as Nebula TV's Home: under the tabs, about two thirds of the way down
        int side = dp(40);
        int top = dp(72);
        int cardW = screenW - side * 2;
        int cardH = Math.round(screenH * 0.56f) - top;
        FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) mCard.getLayoutParams();
        cp.width = cardW;
        cp.height = cardH;
        cp.leftMargin = side;
        cp.topMargin = top;
        mCard.setLayoutParams(cp);

        int artW = Math.round(screenW * 0.27f);
        int artH = Math.min(Math.round(artW * 9f / 16f), cardH - dp(36));
        artW = Math.round(artH * 16f / 9f);
        int pad = dp(32);
        FrameLayout.LayoutParams ap = (FrameLayout.LayoutParams) mArt.getLayoutParams();
        ap.width = artW;
        ap.height = artH;
        ap.rightMargin = pad;
        mArt.setLayoutParams(ap);

        FrameLayout.LayoutParams tp = (FrameLayout.LayoutParams) mText.getLayoutParams();
        tp.width = cardW - artW - pad * 3;
        tp.leftMargin = pad + dp(4);
        mText.setLayoutParams(tp);

        mBottom = top + cardH + dp(10);
        return mBottom;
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

        mTitle.setText(v.getTitle());

        // The teal line under the title: how much you've watched
        int watched = Math.round(v.percentWatched);
        mProgress.setProgress(Math.max(0, Math.min(100, watched)));
        mProgress.setVisibility(watched > 0 && watched < 100 ? View.VISIBLE : View.GONE);

        CharSequence info = v.getSecondTitle();
        if (TextUtils.isEmpty(info)) {
            info = v.getAuthor();
        }
        mInfo.setText(info);
        mInfo.setVisibility(TextUtils.isEmpty(info) ? View.GONE : View.VISIBLE);

        mDesc.setText(v.description);
        mDesc.setVisibility(TextUtils.isEmpty(v.description) ? View.GONE : View.VISIBLE);

        boolean playable = !TextUtils.isEmpty(v.videoId);
        mPlay.setText(v.isLive ? "\u25B6   Watch" : playable ? "\u25B6   Play" : "Open");
        mLive.setVisibility(v.isLive ? View.VISIBLE : View.GONE);

        // The sharpest picture YouTube has, falling back to the card's own
        String fallback = v.cardImageUrl != null ? v.cardImageUrl : v.bgImageUrl;
        String best = playable && !v.isShorts
                ? "https://i.ytimg.com/vi/" + v.videoId + "/maxresdefault.jpg" : fallback;

        try {
            Glide.with(mContext)
                    .load(best)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade(220))
                    .error(Glide.with(mContext).load(fallback).diskCacheStrategy(DiskCacheStrategy.ALL))
                    .into(mImage);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // The activity is closing
        }
    }

    /** Manrope, the font Nebula TV uses */
    public static Typeface font(Context context, int res) {
        try {
            Typeface tf = ResourcesCompat.getFont(context, res);
            if (tf != null) {
                return tf;
            }
        } catch (Exception e) {
            // fall back to the system font
        }
        return Typeface.create("sans-serif", Typeface.BOLD);
    }

    private TextView text(int sp, int colorRes, int fontRes) {
        TextView t = new TextView(mContext);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(ContextCompat.getColor(mContext, colorRes));
        t.setTypeface(font(mContext, fontRes));
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setMaxLines(1);
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView pill(String label, boolean primary) {
        TextView t = new TextView(mContext);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTypeface(font(mContext, R.font.nebula_manrope));
        t.setTypeface(t.getTypeface(), Typeface.BOLD);
        t.setTextColor(ContextCompat.getColor(mContext, primary ? R.color.nebula_solid : R.color.nebula_accent));
        t.setBackgroundResource(primary ? R.drawable.nebula_btn_primary : R.drawable.nebula_btn);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(22), 0, dp(24), 0);
        t.setSingleLine(true);
        t.setFocusable(false);
        return t;
    }

    private void round(View view, final int radiusDp) {
        if (Build.VERSION.SDK_INT >= 21) {
            final float r = dp(radiusDp);
            view.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline outline) {
                    outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                }
            });
            view.setClipToOutline(true);
        }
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
