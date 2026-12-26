package com.shurikvpn.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final int background = Color.rgb(13, 18, 30);
    private final int panel = Color.rgb(25, 33, 50);
    private final int accent = Color.rgb(76, 145, 255);
    private final int primaryText = Color.WHITE;
    private final int secondaryText = Color.rgb(174, 186, 205);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        getWindow().getDecorView().setSystemUiVisibility(0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        scroll.addView(root);

        TextView title = text("Шурик VPN", 30, primaryText, true);
        root.addView(title);

        TextView subtitle = text("Защищённое подключение", 15, secondaryText, false);
        LinearLayout.LayoutParams subtitleParams = params(-1, -2);
        subtitleParams.topMargin = dp(6);
        root.addView(subtitle, subtitleParams);

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(20), dp(20), dp(20), dp(20));
        statusCard.setBackgroundColor(panel);
        LinearLayout.LayoutParams cardParams = params(-1, -2);
        cardParams.topMargin = dp(30);
        root.addView(statusCard, cardParams);

        TextView statusLabel = text("СОСТОЯНИЕ", 12, secondaryText, true);
        statusCard.addView(statusLabel);

        TextView status = text("VPN не подключён", 21, primaryText, true);
        LinearLayout.LayoutParams statusParams = params(-1, -2);
        statusParams.topMargin = dp(12);
        statusCard.addView(status, statusParams);

        TextView note = text(
            "Это тестовая сборка интерфейса. VPN-движок ещё не подключён, поэтому трафик пока не проходит через VPN.",
            14, secondaryText, false
        );
        LinearLayout.LayoutParams noteParams = params(-1, -2);
        noteParams.topMargin = dp(10);
        statusCard.addView(note, noteParams);

        Button connect = button("Подключить");
        connect.setOnClickListener(v -> Toast.makeText(
            this, "VPN-движок будет добавлен на следующем этапе", Toast.LENGTH_LONG
        ).show());
        LinearLayout.LayoutParams connectParams = params(-1, dp(52));
        connectParams.topMargin = dp(22);
        root.addView(connect, connectParams);

        TextView section = text("Подключение", 20, primaryText, true);
        LinearLayout.LayoutParams sectionParams = params(-1, -2);
        sectionParams.topMargin = dp(32);
        root.addView(section, sectionParams);

        addAction(root, "Выбрать сервер", "Список серверов появится после подключения движка.");
        addAction(root, "Добавить конфигурацию", "Импорт ссылок, QR-кодов и файлов будет реализован отдельно.");
        addAction(root, "Режим работы: Автоматический", "Автоматический выбор маршрута пока не активен.");

        TextView footer = text("Версия 0.1.0 · тестовая сборка", 12, secondaryText, false);
        LinearLayout.LayoutParams footerParams = params(-1, -2);
        footerParams.topMargin = dp(30);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer, footerParams);

        setContentView(scroll);
    }

    private void addAction(LinearLayout root, String label, String message) {
        Button action = button(label);
        action.setBackgroundColor(panel);
        action.setTextColor(primaryText);
        LinearLayout.LayoutParams p = params(-1, dp(54));
        p.topMargin = dp(12);
        root.addView(action, p);
        action.setOnClickListener(v ->
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        );
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
