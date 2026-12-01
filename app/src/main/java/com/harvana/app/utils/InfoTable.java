package com.harvana.app.utils;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Important figures as a table: one row per fact, its name on the left and its value on the right, grouped under small
 * section titles. Used wherever the app used to explain numbers in a sentence (swap details, staking estimates, swap
 * records), so a figure is always found in the same place and never buried in text.
 *
 *   InfoTable t = new InfoTable(context);
 *   t.section("This swap");
 *   t.row("You pay", "1,000 hNGN");
 *   t.row("Price impact", "0.63%", UiColors.warning());
 *   parent.addView(t.view());
 */
public final class InfoTable {

    private final Context c;
    private final LinearLayout box;
    private final float d;

    /** Simple mode shows this many rows; the rest open under Details. */
    private static final int SHOWN = 3;
    private boolean full;
    private int rows;
    private final java.util.List<View> extra = new java.util.ArrayList<>();
    private TextView toggle;
    private boolean open;
    private View lastRow;

    public InfoTable(Context c) {
        this.c = c;
        this.d = c.getResources().getDisplayMetrics().density;
        box = (LinearLayout) android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.view_info_table, null, false);
    }

    public LinearLayout view() { return box; }

    /** Every row stays visible, in Simple mode too: what a person signs or commits to (owner, Dec 2026). */
    public InfoTable full() {
        full = true;
        for (View v : extra) v.setVisibility(View.VISIBLE);
        extra.clear();
        if (toggle != null) { box.removeView(toggle); toggle = null; }
        return this;
    }

    /** Removes every row (to refill it with new figures). */
    public InfoTable clear() { box.removeAllViews(); rows = 0; extra.clear(); toggle = null; return this; }

    /** Simple mode: past the first rows, a view goes under Details (hidden until opened), and Details stays last. */
    private void place(View v, boolean isRow) {
        boolean fold = !full && rows >= SHOWN && UiMode.isSimple(c);
        if (isRow) rows++;
        if (toggle != null) box.removeView(toggle);
        if (fold) {
            v.setVisibility(open ? View.VISIBLE : View.GONE);
            extra.add(v);
        }
        box.addView(v);
        if (!extra.isEmpty()) {
            if (toggle == null) {
                toggle = (TextView) android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.item_info_details, box, false);
                toggle.setOnClickListener(x -> {
                    open = !open;
                    for (View e : extra) e.setVisibility(open ? View.VISIBLE : View.GONE);
                    toggle.setText(open ? "Less" : "Details");
                });
                toggle.setText(open ? "Less" : "Details");
            }
            box.addView(toggle);
        }
    }

    /** A small title above the rows that follow. */
    public InfoTable section(String title) {
        TextView t = (TextView) android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.item_info_section, box, false);
        t.setText(title);
        if (box.getChildCount() == 0) t.setPadding(0, px(6), 0, px(4));
        place(t, false);
        return this;
    }

    public InfoTable row(String label, CharSequence value) { return row(label, value, UiColors.textPrimary()); }

    /** One fact. Rows are divided by a hairline; each row is res/layout/item_info_row.xml (50dp). */
    public InfoTable row(String label, CharSequence value, int valueColor) {
        return row(0, label, value, valueColor);
    }

    /** A row with an icon before its label (a coin's logo, a calendar, a wallet…); 0 for none. */
    public InfoTable row(int iconRes, String label, CharSequence value) { return row(iconRes, label, value, UiColors.textPrimary()); }

    public InfoTable row(int iconRes, String label, CharSequence value, int valueColor) {
        View r = android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.item_info_row, box, false);
        ((TextView) r.findViewById(com.harvana.app.R.id.info_label)).setText(label);
        TextView v = r.findViewById(com.harvana.app.R.id.info_value);
        v.setText(value == null || value.length() == 0 ? "\u2014" : value);
        v.setTextColor(valueColor);
        if (iconRes != 0) {
            android.widget.ImageView i = r.findViewById(com.harvana.app.R.id.info_icon);
            i.setImageResource(iconRes);
            i.setVisibility(View.VISIBLE);
        }
        lastRow = r;
        addDivided(r);
        return this;
    }

    /** A row whose icon is a drawable (a stable coin's logo is drawn, not a resource). */
    public InfoTable row(android.graphics.drawable.Drawable icon, String label, CharSequence value) {
        row(0, label, value, UiColors.textPrimary());
        View r = lastRow;
        android.widget.ImageView i = r == null ? null : r.findViewById(com.harvana.app.R.id.info_icon);
        if (icon != null && i != null) { i.setImageDrawable(icon); i.setVisibility(View.VISIBLE); }
        return this;
    }

    private void addDivided(View r) {
        int last = box.getChildCount() - 1;
        if (toggle != null && last >= 0 && box.getChildAt(last) == toggle) last--;
        if (last >= 0 && !(box.getChildAt(last) instanceof TextView)) {
            place(android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.item_info_divider, box, false), false);
        }
        place(r, true);
    }

    /** A short note under the rows (only for what is not a figure). */
    public InfoTable note(String text) {
        TextView t = (TextView) android.view.LayoutInflater.from(c).inflate(com.harvana.app.R.layout.item_info_note, box, false);
        t.setText(text);
        place(t, false);
        return this;
    }

    private int px(int dp) { return Math.round(dp * d); }
}
