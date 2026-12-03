package com.foper.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.foper.inject.FoperMediaPermission;

public class MainActivity extends Activity {

    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildScreen();

        // Demonstration: the same method is called by the Smali hook in a host app.
        FoperMediaPermission.request(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionStatus();
    }

    private void buildScreen() {
        int background = Color.rgb(11, 13, 20);
        int panel = Color.rgb(24, 27, 39);
        int accent = Color.rgb(155, 140, 255);
        int mainText = Color.rgb(245, 245, 250);
        int secondaryText = Color.rgb(166, 170, 188);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        root.setBackgroundColor(background);

        TextView brand = new TextView(this);
        brand.setText("FOPER");
        brand.setTextColor(accent);
        brand.setTextSize(13);
        brand.setLetterSpacing(0.22f);
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView title = new TextView(this);
        title.setText("Media permission helper");
        title.setTextColor(mainText);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(12);

        TextView description = new TextView(this);
        description.setText("A small Java helper that requests Android Photos & Videos access with a clear user choice.");
        description.setTextColor(secondaryText);
        description.setTextSize(14);
        description.setLineSpacing(dp(4), 1.0f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        descriptionParams.topMargin = dp(10);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable cardBackground = new GradientDrawable();
        cardBackground.setColor(panel);
        cardBackground.setCornerRadius(dp(18));
        card.setBackground(cardBackground);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(28);

        TextView statusTitle = new TextView(this);
        statusTitle.setText("CURRENT STATUS");
        statusTitle.setTextColor(secondaryText);
        statusTitle.setTextSize(11);
        statusTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        statusTitle.setLetterSpacing(0.12f);

        statusView = new TextView(this);
        statusView.setTextColor(mainText);
        statusView.setTextSize(16);
        statusView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(9);

        card.addView(statusTitle);
        card.addView(statusView, statusParams);

        Button requestButton = new Button(this);
        requestButton.setText("Request permission");
        requestButton.setAllCaps(false);
        requestButton.setTextColor(Color.rgb(15, 14, 25));
        requestButton.setTextSize(15);
        requestButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        requestButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        buttonParams.topMargin = dp(22);
        requestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                FoperMediaPermission.request(MainActivity.this);
            }
        });

        TextView note = new TextView(this);
        note.setText("Limited access may mean the app can see only the photos or videos you selected.");
        note.setTextColor(secondaryText);
        note.setTextSize(12);
        note.setLineSpacing(dp(3), 1.0f);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = dp(18);

        root.addView(brand);
        root.addView(title, titleParams);
        root.addView(description, descriptionParams);
        root.addView(card, cardParams);
        root.addView(requestButton, buttonParams);
        root.addView(note, noteParams);

        setContentView(root);
        updatePermissionStatus();
    }

    private void updatePermissionStatus() {
        if (statusView == null) {
            return;
        }
        if (FoperMediaPermission.hasMediaAccess(this)) {
            statusView.setText("Media access granted (may be limited)");
            statusView.setTextColor(Color.rgb(143, 226, 176));
        } else {
            statusView.setText("Permission not granted");
            statusView.setTextColor(Color.rgb(255, 170, 170));
        }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
