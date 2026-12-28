package com.liskovsoft.smartyoutubetv2.tv.ui.nebula;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * NEBULA: the side menu, laid out like the real YouTube app on TV and coloured like Nebula.
 * A thin column of icons down the left; when you move into it, it widens to show the names.
 * Search at the top, then your pages (Home, Shorts, Subscriptions...), then your account.
 */
public class NebulaRail extends LinearLayout {
    public interface Host {
        int count();
        CharSequence name(int index);
        int iconRes(int index);
        String iconUrl(int index);
        int selected();
        /** The page changes a moment after you land on it, like YouTube */
        void preview(int index);
        /** OK: go into the page */
        void open(int index);
        void longPress(int index);
        void search();
        void account();
        /** Where Right goes: the videos */
        View content();
    }

    private static final int SEARCH = -2;
    private static final int ACCOUNT = -3;

    private final Host mHost;
    private final LinearLayout mList;
    private final ScrollView mScroll;
    private final int mCollapsedW;
    private final int mExpandedW;
    private boolean mExpanded;
    private TextView mLogoWord;
    private final Runnable mPreview = this::runPreview;
    private int mPending = -1;

    public NebulaRail(Context context, Host host) {
        super(context);
        mHost = host;
        mCollapsedW = dp(84);
        mExpandedW = dp(290);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setBackgroundResource(R.drawable.nebula_rail_collapsed);
        setPadding(dp(14), dp(24), 0, dp(16));

        // The Nebula YouTube logo at the top: the tile alone when narrow, with the name when wide
        LinearLayout logo = new LinearLayout(context);
        logo.setOrientation(HORIZONTAL);
        logo.setGravity(Gravity.CENTER_VERTICAL);
        logo.setPadding(dp(8), 0, 0, 0);
        ImageView mark = new ImageView(context);
        int markRes = getResources().getIdentifier("nebula_yt_mark", "drawable", context.getPackageName());
        if (markRes != 0) {
            mark.setImageResource(markRes);
        }
        logo.addView(mark, new LayoutParams(dp(40), dp(40)));
        TextView word = new TextView(context);
        word.setTag("label");
        android.text.SpannableString name = new android.text.SpannableString("Nebula YouTube");
        name.setSpan(new android.text.style.ForegroundColorSpan(ContextCompat.getColor(context, R.color.nebula_accent)), 7, 14, 0);
        word.setText(name);
        word.setTextColor(ContextCompat.getColor(context, R.color.nebula_text));
        word.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        word.setTypeface(NebulaHero.font(context, R.font.nebula_manrope_heavy));
        word.setSingleLine(true);
        LayoutParams wl = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wl.setMarginStart(dp(12));
        logo.addView(word, wl);
        mLogoWord = word;
        LayoutParams ll = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ll.bottomMargin = dp(22);
        addView(logo, ll);

        mScroll = new ScrollView(context);
        mScroll.setVerticalScrollBarEnabled(false);
        mScroll.setClipChildren(false);
        mScroll.setClipToPadding(false);
        mScroll.setFillViewport(true);
        mList = new LinearLayout(context);
        mList.setOrientation(VERTICAL);
        mList.setClipChildren(false);
        mScroll.addView(mList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(mScroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> setExpanded(hasFocus(), false));
    }

    public int collapsedWidth() {
        return mCollapsedW;
    }

    /** Puts the rail over the left edge of the browse screen. */
    public FrameLayout.LayoutParams params() {
        return new FrameLayout.LayoutParams(mCollapsedW, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START);
    }

    public void rebuild() {
        mList.removeAllViews();
        mList.addView(item(SEARCH, "Search", R.drawable.nebula_ic_search, null));
        addGap();
        for (int i = 0; i < mHost.count(); i++) {
            mList.addView(item(i, mHost.name(i), mHost.iconRes(i), mHost.iconUrl(i)));
        }
        addGap();
        mList.addView(item(ACCOUNT, "Account", R.drawable.nebula_ic_account, null));
        mark(mHost.selected());
        setExpanded(hasFocus(), true);
    }

    public void mark(int position) {
        for (int i = 0; i < mList.getChildCount(); i++) {
            View v = mList.getChildAt(i);
            Object tag = v.getTag();
            v.setActivated(tag instanceof Integer && (Integer) tag == position);
        }
    }

    /** Back or Left from the videos: land on the page you're viewing */
    public boolean focusCurrent() {
        View current = currentItem();
        return current != null && current.requestFocus();
    }

    public View currentItem() {
        for (int i = 0; i < mList.getChildCount(); i++) {
            View v = mList.getChildAt(i);
            if (v.isActivated()) {
                return v;
            }
        }
        for (int i = 0; i < mList.getChildCount(); i++) {
            View v = mList.getChildAt(i);
            if (v.isFocusable()) {
                return v;
            }
        }
        return null;
    }

    @Override
    public View focusSearch(View focused, int direction) {
        if (direction == FOCUS_RIGHT) {
            View content = mHost.content();
            return content != null ? content : focused;
        }
        if (direction == FOCUS_LEFT) {
            return focused;
        }
        View next = FocusFinder.getInstance().findNextFocus(mList, focused, direction);
        return next != null ? next : focused;
    }

    private void setExpanded(boolean expanded, boolean force) {
        if (expanded == mExpanded && !force) {
            return;
        }
        mExpanded = expanded;
        setBackgroundResource(expanded ? R.drawable.nebula_rail_bg : R.drawable.nebula_rail_collapsed);
        ViewGroup.LayoutParams lp = getLayoutParams();
        if (lp != null) {
            lp.width = expanded ? mExpandedW : mCollapsedW;
            setLayoutParams(lp);
        }
        if (mLogoWord != null) {
            mLogoWord.setVisibility(expanded ? VISIBLE : GONE);
        }
        for (int i = 0; i < mList.getChildCount(); i++) {
            View label = mList.getChildAt(i).findViewWithTag("label");
            if (label != null) {
                label.setVisibility(expanded ? VISIBLE : GONE);
            }
        }
    }

    private void addGap() {
        View gap = new View(getContext());
        mList.addView(gap, new LayoutParams(1, dp(10)));
    }

    private View item(final int index, CharSequence name, int iconRes, String iconUrl) {
        Context c = getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag(index);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setClickable(true);
        row.setBackgroundResource(R.drawable.nebula_rail_item);
        row.setPadding(dp(16), 0, dp(22), 0);
        row.setMinimumHeight(dp(44));
        ColorStateList fg = ContextCompat.getColorStateList(c, R.color.nebula_rail_fg);

        ImageView icon = new ImageView(c);
        icon.setDuplicateParentStateEnabled(true);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (iconUrl != null) {
            try {
                Glide.with(c).load(iconUrl).circleCrop().into(icon);
            } catch (IllegalArgumentException | IllegalStateException e) {
                // closing
            }
        } else if (iconRes > 0) {
            icon.setImageDrawable(ContextCompat.getDrawable(c, iconRes));
            if (Build.VERSION.SDK_INT >= 21) {
                icon.setImageTintList(fg);
            }
        }
        row.addView(icon, new LayoutParams(dp(24), dp(24)));

        TextView label = new TextView(c);
        label.setTag("label");
        label.setDuplicateParentStateEnabled(true);
        label.setText(name);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        Typeface tf = NebulaHero.font(c, R.font.nebula_manrope);
        label.setTypeface(Build.VERSION.SDK_INT >= 28 ? Typeface.create(tf, 600, false) : Typeface.create(tf, Typeface.BOLD));
        label.setTextColor(fg);
        label.setSingleLine(true);
        LayoutParams llp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMarginStart(dp(18));
        row.addView(label, llp);

        row.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && index >= 0) {
                mPending = index;
                removeCallbacks(mPreview);
                postDelayed(mPreview, 350);
            }
        });
        row.setOnClickListener(v -> {
            removeCallbacks(mPreview);
            mPending = -1;
            if (index == SEARCH) {
                mHost.search();
            } else if (index == ACCOUNT) {
                mHost.account();
            } else {
                mHost.open(index);
            }
        });
        if (index >= 0) {
            row.setOnLongClickListener(v -> {
                mHost.longPress(index);
                return true;
            });
        }

        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        row.setLayoutParams(lp);
        return row;
    }

    private void runPreview() {
        int index = mPending;
        mPending = -1;
        if (index >= 0 && index != mHost.selected()) {
            mHost.preview(index);
        }
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
