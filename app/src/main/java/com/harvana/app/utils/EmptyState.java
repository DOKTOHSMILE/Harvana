package com.harvana.app.utils;

import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.TextView;

import androidx.appcompat.content.res.AppCompatResources;

/**
 * Puts one of the app's empty-state illustrations (res/drawable/illus_*) above an empty-list line, centred. The
 * pictures use the theme's colours, so they follow light and dark. Calling it again swaps the picture; 0 removes it.
 */
public final class EmptyState {
    private EmptyState() {}

    public static TextView illustrate(TextView line, int illustrationRes) {
        if (line == null) return null;
        Drawable d = illustrationRes == 0 ? null : AppCompatResources.getDrawable(line.getContext(), illustrationRes);
        line.setCompoundDrawablesRelativeWithIntrinsicBounds(null, d, null, null);
        line.setCompoundDrawablePadding(Math.round(12 * line.getResources().getDisplayMetrics().density));
        line.setGravity(Gravity.CENTER);
        if (d != null && line.getPaddingTop() < dp(line, 16)) {
            line.setPadding(line.getPaddingLeft(), dp(line, 16), line.getPaddingRight(), Math.max(line.getPaddingBottom(), dp(line, 16)));
        }
        return line;
    }

    /**
     * One button under an empty line: the next step (Receive, Find groups…). Added once, next to the line in its parent;
     * calling again updates it and gives it the line's visibility. {@code label} null removes it.
     */
    public static void action(TextView line, String label, Runnable run) {
        if (line == null || !(line.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup parent = (android.view.ViewGroup) line.getParent();
        Object tag = "empty_action_" + line.hashCode();
        android.view.View old = parent.findViewWithTag(tag);
        if (label == null) { if (old != null) parent.removeView(old); return; }
        com.google.android.material.button.MaterialButton b;
        if (old instanceof com.google.android.material.button.MaterialButton) b = (com.google.android.material.button.MaterialButton) old;
        else {
            b = new com.google.android.material.button.MaterialButton(line.getContext());
            b.setTag(tag);
            b.setAllCaps(false);
            android.view.ViewGroup.LayoutParams lp;
            if (parent instanceof android.widget.LinearLayout) {
                android.widget.LinearLayout.LayoutParams l = new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT, dp(line, 48));
                l.gravity = Gravity.CENTER_HORIZONTAL;
                l.bottomMargin = dp(line, 16);
                lp = l;
            } else lp = new android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, dp(line, 48));
            parent.addView(b, parent.indexOfChild(line) + 1, lp);
        }
        b.setText(label);
        b.setOnClickListener(v -> run.run());
        b.setVisibility(line.getVisibility());
    }

    private static int dp(TextView v, int x) { return Math.round(x * v.getResources().getDisplayMetrics().density); }
}
