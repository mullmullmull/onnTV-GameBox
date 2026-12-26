package com.dustin.gamebox;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.AbsListView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A grid cell: box art on a dark card with the title underneath. Lights up when selected. */
final class GameCell extends LinearLayout {
    final ImageView image;
    final TextView label;
    String artKey;
    private final GradientDrawable card = new GradientDrawable();

    GameCell(Context ctx, int w, int h, float s) {
        super(ctx);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setLayoutParams(new AbsListView.LayoutParams(w, h));
        int pad = Math.round(10 * s);
        setPadding(pad, pad, pad, pad);
        card.setCornerRadius(18 * s);
        setBackground(card);

        image = new ImageView(ctx);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(image, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        label = new TextView(ctx);
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, 24 * s);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, Math.round(40 * s));
        lp.topMargin = Math.round(6 * s);
        addView(label, lp);
        style(false);
    }

    void setBitmap(Bitmap b) {
        image.setImageBitmap(b);
    }

    @Override
    public void setSelected(boolean sel) {
        super.setSelected(sel);
        style(sel);
    }

    private void style(boolean sel) {
        card.setColor(sel ? 0xFF2D3B5C : 0xFF161C29);
        card.setStroke(sel ? Math.round(4 * getResources().getDisplayMetrics().density) : 0, 0xFF7CB7FF);
        label.setTextColor(sel ? 0xFFFFFFFF : 0xFFB9C2D3);
        float z = sel ? 1.07f : 1f;
        animate().scaleX(z).scaleY(z).setDuration(110).start();
        if (sel) bringToFront();
    }
}
