package com.superequalizerx;

import android.app.Activity;
import android.media.audiofx.Equalizer;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

public class MainActivity extends Activity {
    private Equalizer eq;
    private TextView status, rangeInfo;
    private LinearLayout bandsLayout;
    private boolean enabled = false;
    private short minMb = -1500, maxMb = 1500;
    private short bandCount = 0;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        buildUi();
        testOutputMix();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(24), dp(18), dp(28));
        page.setBackgroundColor(Color.rgb(11,16,32));
        scroll.addView(page);

        TextView title = text("SUPER EQUALIZER X", 23, Color.rgb(66,214,255));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(3));
        page.addView(title);
        TextView subtitle = text("PIXEL 7a COMPATIBILITY TEST", 11, Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);

        status = text("端末の音声エフェクトを確認しています…", 14, Color.WHITE);
        status.setPadding(0, dp(18), 0, dp(12));
        page.addView(status);

        LinearLayout actions = new LinearLayout(this);
        Button retry = button("再接続テスト");
        retry.setOnClickListener(v -> testOutputMix());
        actions.addView(retry, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button toggle = button("EQ ON / OFF");
        toggle.setOnClickListener(v -> toggleEq());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
        p.leftMargin = dp(8);
        actions.addView(toggle, p);
        page.addView(actions);

        rangeInfo = text("周波数帯域を確認中", 12, Color.LTGRAY);
        rangeInfo.setPadding(0, dp(14), 0, dp(8));
        page.addView(rangeInfo);

        TextView heading = text("利用可能なバンド", 17, Color.WHITE);
        heading.setPadding(0, dp(18), 0, dp(8));
        page.addView(heading);
        bandsLayout = new LinearLayout(this);
        bandsLayout.setOrientation(LinearLayout.VERTICAL);
        page.addView(bandsLayout);

        TextView note = text(
            "重要：このテストはAndroidの出力ミックス用Equalizer（audio session 0）を確認します。" +
            "端末・OS・音楽アプリの音声経路によっては、YouTube MusicやAWAに反映されない場合があります。" +
            "反映を保証するものではありません。", 12, Color.rgb(166,184,211));
        note.setPadding(0, dp(20), 0, dp(8));
        page.addView(note);

        setContentView(scroll);
    }

    private void testOutputMix() {
        releaseEq();
        try {
            eq = new Equalizer(0, 0);
            eq.setEnabled(false);
            bandCount = eq.getNumberOfBands();
            short[] range = eq.getBandLevelRange();
            minMb = range[0]; maxMb = range[1];
            boolean control = eq.hasControl();
            boolean activeReadback = eq.getEnabled();
            status.setText("出力ミックス用EQを生成できました。\n制御権：" +
                (control ? "取得" : "なし") + " ／ 有効状態：" +
                (activeReadback ? "ON" : "OFF") +
                "\nYouTube Music / AWAでの実音確認が必要です。");
            rangeInfo.setText(String.format(Locale.JAPAN,
                "端末が報告したバンド数：%d ／ 調整範囲：%.1f ～ %.1f dB",
                bandCount, minMb/100f, maxMb/100f));
            renderBands();
        } catch (Throwable t) {
            status.setText("出力ミックス用EQを利用できませんでした。\n" +
                t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
            rangeInfo.setText("この端末の標準APIでは出力ミックスEQを利用できない可能性があります。");
            bandsLayout.removeAllViews();
        }
    }

    private void renderBands() {
        bandsLayout.removeAllViews();
        if (eq == null) return;
        for (short i=0; i<bandCount; i++) {
            final short band = i;
            int center = eq.getCenterFreq(band);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(5), 0, dp(5));
            TextView label = text(String.format(Locale.JAPAN, "%.0f Hz", center/1000f), 13, Color.WHITE);
            row.addView(label);
            SeekBar seek = new SeekBar(this);
            seek.setMax(maxMb-minMb);
            try { seek.setProgress(eq.getBandLevel(band)-minMb); } catch (Throwable ignored) {}
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int progress, boolean user) {
                    if (user && eq != null) {
                        try { eq.setBandLevel(band, (short)(minMb+progress)); }
                        catch (Throwable ignored) {}
                    }
                }
                public void onStartTrackingTouch(SeekBar s) {}
                public void onStopTrackingTouch(SeekBar s) {}
            });
            row.addView(seek);
            bandsLayout.addView(row);
        }
    }

    private void toggleEq() {
        if (eq == null) {
            status.setText("EQを利用できません。再接続テストを実行してください。");
            return;
        }
        try {
            enabled = !enabled;
            eq.setEnabled(enabled);
            status.setText(enabled
                ? "EQをONにしました。YouTube Music / AWAで音の変化を確認してください。"
                : "EQをOFFにしました。");
        } catch (Throwable t) {
            status.setText("EQ切替エラー：" + t.getClass().getSimpleName());
        }
    }

    private void releaseEq() {
        if (eq != null) {
            try { eq.setEnabled(false); } catch (Throwable ignored) {}
            try { eq.release(); } catch (Throwable ignored) {}
            eq = null;
        }
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        return t;
    }
    private Button button(String s) {
        Button b = new Button(this); b.setText(s); return b;
    }
    private int dp(int v) { return (int)(v*getResources().getDisplayMetrics().density+0.5f); }

    @Override protected void onDestroy() {
        releaseEq();
        super.onDestroy();
    }
}
