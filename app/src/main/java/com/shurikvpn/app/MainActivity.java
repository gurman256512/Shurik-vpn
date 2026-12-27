package com.shurikvpn.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private final int background = Color.rgb(13, 18, 30);
    private final int panel = Color.rgb(25, 33, 50);
    private final int accent = Color.rgb(76, 145, 255);
    private final int primaryText = Color.WHITE;
    private final int secondaryText = Color.rgb(174, 186, 205);
    private SharedPreferences prefs;
    private LinearLayout root;
    private TextView status;
    private TextView serverList;
    private Button connectButton;
    private static final int PICK_CONFIG = 41;
    private static final int REQUEST_VPN_PERMISSION = 42;
    private String pendingVpnConfig = "";
    private static final String PREF_PER_APP = "per_app_enabled";
    private static final String PREF_ALLOWED_PACKAGES = "allowed_packages";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            prefs = getSharedPreferences("shurik_vpn", MODE_PRIVATE);
            buildScreen();
            handleIncomingIntent(getIntent());
        } catch (Throwable error) {
            showStartupError(error);
        }
    }

    private void showStartupError(Throwable error) {
        StringBuilder details = new StringBuilder();
        details.append("Shurik VPN: ошибка запуска\\n\\n");
        Throwable current = error;
        int depth = 0;
        while (current != null && depth++ < 5) {
            details.append(current.getClass().getName()).append(": ")
                .append(current.getMessage()).append("\\n");
            current = current.getCause();
        }
        TextView diagnostic = new TextView(this);
        diagnostic.setText(details.toString());
        diagnostic.setTextSize(15);
        diagnostic.setTextColor(Color.WHITE);
        diagnostic.setPadding(dp(20), dp(28), dp(20), dp(28));
        diagnostic.setBackgroundColor(background);
        setContentView(diagnostic);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void buildScreen() {
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(26), dp(22), dp(28));
        scroll.addView(root);

        root.addView(text("Шурик VPN", 30, primaryText, true));
        addTop(text("Импорт конфигураций · sing-box 1.14.11", 14, secondaryText, false), 5);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackgroundColor(panel);
        addTop(card, 24);
        card.addView(text("СОСТОЯНИЕ", 12, secondaryText, true));
        status = text("VPN отключён", 18, primaryText, true);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(10);
        card.addView(status, statusParams);
        TextView disclaimer = text(
            "Для подключения требуется конфигурация sing-box в формате JSON. Ссылки VLESS/VMess и другие URI пока не преобразуются автоматически.",
            13, secondaryText, false);
        LinearLayout.LayoutParams disclaimerParams = new LinearLayout.LayoutParams(-1, -2);
        disclaimerParams.topMargin = dp(8);
        card.addView(disclaimer, disclaimerParams);

        addTop(text("Серверы и конфигурации", 20, primaryText, true), 28);
        serverList = text("", 14, secondaryText, false);
        addTop(serverList, 10);
        refreshServers();

        Button paste = button("Вставить ссылку из буфера");
        addTop(paste, 16);
        paste.setOnClickListener(v -> pasteFromClipboard());

        Button add = button("Добавить вручную");
        addTop(add, 10);
        add.setOnClickListener(v -> showImportDialog(""));

        Button file = button("Импортировать файл");
        addTop(file, 10);
        file.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, PICK_CONFIG);
        });

        Button apps = button("Приложения через VPN");
        addTop(apps, 18);
        apps.setOnClickListener(v -> showAppSelection());

        connectButton = button("Подключить");
        addTop(connectButton, 24);
        connectButton.setOnClickListener(v -> toggleVpn());

        TextView footer = text("Версия 0.3.1 · sing-box 1.14.11", 12, secondaryText, false);
        footer.setGravity(Gravity.CENTER);
        addTop(footer, 26);
        setContentView(scroll);
    }

    private void showAppSelection() {
        final ArrayList<ApplicationInfo> installed = new ArrayList<>();
        final ArrayList<String> labels = new ArrayList<>();
        final PackageManager pm = getPackageManager();
        for (ApplicationInfo info : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (info.packageName.equals(getPackageName())) continue;
            installed.add(info);
        }
        java.util.Collections.sort(installed, (a, b) ->
            pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        for (ApplicationInfo info : installed) {
            labels.add(pm.getApplicationLabel(info) + "  ·  " + info.packageName);
        }

        Set<String> saved = new LinkedHashSet<>(prefs.getStringSet(PREF_ALLOWED_PACKAGES, new LinkedHashSet<>()));
        boolean onlySelected = prefs.getBoolean(PREF_PER_APP, false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(8), dp(20), dp(4));
        CheckBox mode = new CheckBox(this);
        mode.setText("Через VPN идут только отмеченные приложения");
        mode.setTextColor(primaryText);
        mode.setChecked(onlySelected);
        content.addView(mode);

        ListView list = new ListView(this);
        list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        list.setAdapter(new ArrayAdapter<String>(this,
            android.R.layout.simple_list_item_multiple_choice, labels));
        for (int i = 0; i < installed.size(); i++) {
            list.setItemChecked(i, saved.contains(installed.get(i).packageName));
        }
        content.addView(list, new LinearLayout.LayoutParams(-1, dp(420)));

        new android.app.AlertDialog.Builder(this)
            .setTitle("Выбор приложений")
            .setView(content)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", (dialog, which) -> {
                LinkedHashSet<String> selected = new LinkedHashSet<>();
                for (int i = 0; i < installed.size(); i++) {
                    if (list.isItemChecked(i)) selected.add(installed.get(i).packageName);
                }
                prefs.edit().putBoolean(PREF_PER_APP, mode.isChecked())
                    .putStringSet(PREF_ALLOWED_PACKAGES, selected).apply();
                toast(mode.isChecked()
                    ? "Сохранён выбор: " + selected.size() + " приложений."
                    : "Режим выбора приложений отключён.");
            }).show();
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String value = null;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            value = intent.getStringExtra(Intent.EXTRA_TEXT);
        } else if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            value = intent.getData().toString();
        }
        if (value != null && !value.trim().isEmpty()) showImportDialog(value.trim());
    }

    private void pasteFromClipboard() {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null || !manager.hasPrimaryClip()) {
            toast("Буфер обмена пуст");
            return;
        }
        ClipData clip = manager.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            toast("Буфер обмена пуст");
            return;
        }
        CharSequence value = clip.getItemAt(0).coerceToText(this);
        showImportDialog(value == null ? "" : value.toString());
    }

    private void showImportDialog(String initial) {
        EditText input = new EditText(this);
        input.setText(initial);
        input.setTextColor(primaryText);
        input.setHintTextColor(secondaryText);
        input.setHint("sing-box JSON или ссылка сервера");
        input.setMinLines(3);
        input.setGravity(Gravity.TOP);
        new android.app.AlertDialog.Builder(this)
            .setTitle("Импорт конфигурации")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", (dialog, which) -> importText(input.getText().toString()))
            .show();
    }

    private void importText(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            toast("Нет данных для импорта");
            return;
        }
        Set<String> saved = new LinkedHashSet<>(prefs.getStringSet("profiles", new LinkedHashSet<>()));
        int added = 0;
        if (value.startsWith("{") || value.startsWith("[")) {
            if (saved.add(value)) added++;
        } else {
            for (String line : value.split("\\r?\\n")) {
                String item = line.trim();
                if (item.isEmpty() || item.startsWith("#")) continue;
                if (isSupportedConfig(item) && saved.add(item)) added++;
            }
        }
        prefs.edit().putStringSet("profiles", saved).apply();
        refreshServers();
        toast(added > 0 ? "Добавлено конфигураций: " + added
            : "Поддерживаемые ссылки не найдены или уже сохранены");
    }

    private boolean isSupportedConfig(String value) {
        String lower = value.toLowerCase();
        return lower.startsWith("vless://") || lower.startsWith("vmess://")
            || lower.startsWith("trojan://") || lower.startsWith("ss://")
            || lower.startsWith("hysteria2://") || lower.startsWith("hy2://");
    }

    private void refreshServers() {
        if (serverList == null) return;
        Set<String> saved = prefs.getStringSet("profiles", new LinkedHashSet<>());
        if (saved == null || saved.isEmpty()) {
            serverList.setText("Пока нет сохранённых конфигураций. Добавьте ссылку или файл.");
            return;
        }
        StringBuilder builder = new StringBuilder();
        int i = 1;
        for (String item : saved) {
            builder.append(i++).append(". ").append(describe(item)).append("\\n");
        }
        serverList.setText(builder.toString());
    }

    private String describe(String raw) {
        if (raw.startsWith("{") || raw.startsWith("[")) return "Конфигурация sing-box JSON";
        int end = raw.indexOf("://");
        String scheme = end > 0 ? raw.substring(0, end).toUpperCase() : "CONFIG";
        String tail = raw.substring(Math.min(raw.length(), end > 0 ? end + 3 : 0));
        int at = tail.indexOf('@');
        if (at >= 0) tail = tail.substring(at + 1);
        int query = tail.indexOf('?');
        if (query >= 0) tail = tail.substring(0, query);
        int hash = tail.indexOf('#');
        if (hash >= 0) tail = tail.substring(0, hash);
        return scheme + " · " + (tail.isEmpty() ? "импортировано" : tail);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_CONFIG && resultCode == RESULT_OK && data != null && data.getData() != null) {
            readConfigFile(data.getData());
        } else if (requestCode == REQUEST_VPN_PERMISSION) {
            if (resultCode == RESULT_OK) {
                startVpnWithPendingConfig();
            } else {
                pendingVpnConfig = "";
                toast("Разрешение Android на VPN не выдано");
            }
        }
    }

    private void toggleVpn() {
        boolean running = prefs.getBoolean("vpn_running", false);
        if (running) {
            Intent stop = new Intent(this, ShurikVpnService.class);
            stop.setAction(ShurikVpnService.ACTION_STOP);
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(stop);
                else startService(stop);
                prefs.edit().putBoolean("vpn_running", false).apply();
                status.setText("VPN отключён");
                connectButton.setText("Подключить");
            } catch (Exception e) {
                toast("Не удалось остановить VPN: " + e.getMessage());
            }
            return;
        }

        Set<String> profiles = prefs.getStringSet("profiles", new LinkedHashSet<>());
        if (profiles == null || profiles.isEmpty()) {
            toast("Сначала импортируйте конфигурацию");
            return;
        }
        pendingVpnConfig = "";
        for (String item : profiles) {
            if (item.trim().startsWith("{")) {
                pendingVpnConfig = item;
                break;
            }
        }
        if (pendingVpnConfig.isEmpty()) {
            toast("Ссылки VLESS/VMess пока не преобразуются. Нужен готовый sing-box JSON.");
            return;
        }
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) startActivityForResult(prepare, REQUEST_VPN_PERMISSION);
        else startVpnWithPendingConfig();
    }

    private void startVpnWithPendingConfig() {
        if (pendingVpnConfig.isEmpty()) return;
        Intent start = new Intent(this, ShurikVpnService.class);
        start.setAction(ShurikVpnService.ACTION_START);
        start.putExtra(ShurikVpnService.EXTRA_CONFIG, pendingVpnConfig);
        start.putExtra(ShurikVpnService.EXTRA_PER_APP, prefs.getBoolean(PREF_PER_APP, false));
        Set<String> selected = prefs.getStringSet(PREF_ALLOWED_PACKAGES, new LinkedHashSet<>());
        start.putStringArrayListExtra(ShurikVpnService.EXTRA_PACKAGES, new ArrayList<>(selected));
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(start);
            else startService(start);
            prefs.edit().putBoolean("vpn_running", true).apply();
            status.setText("Запуск VPN-службы…");
            connectButton.setText("Отключить");
            toast("Запрос на запуск VPN отправлен");
        } catch (Exception e) {
            prefs.edit().putBoolean("vpn_running", false).apply();
            status.setText("Ошибка запуска VPN");
            connectButton.setText("Подключить");
            toast("Не удалось запустить VPN: " + e.getMessage());
        }
    }

    private void readConfigFile(Uri uri) {
        try (InputStream stream = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder content = new StringBuilder();
            String line;
            int total = 0;
            while ((line = reader.readLine()) != null && total < 1024 * 1024) {
                content.append(line).append('\\n');
                total += line.length();
            }
            importText(content.toString());
        } catch (Exception e) {
            toast("Не удалось прочитать файл конфигурации: " + e.getMessage());
        }
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void addTop(android.view.View view, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(margin);
        root.addView(view, p);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
