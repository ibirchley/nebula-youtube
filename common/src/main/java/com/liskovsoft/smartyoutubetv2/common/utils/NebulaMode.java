package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;

/**
 * NEBULA: true in the personal Nebula YouTube build (package uk.nebula.youtube).
 * Used to switch on the Nebula look without changing the other builds.
 */
public final class NebulaMode {
    public static final String PACKAGE = "uk.nebula.youtube";
    private static Boolean sOn;

    private NebulaMode() {
    }

    public static boolean on(Context context) {
        if (sOn == null && context != null) {
            sOn = PACKAGE.equals(context.getPackageName());
        }
        return sOn != null && sOn;
    }
}
