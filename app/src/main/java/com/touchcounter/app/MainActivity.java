package com.touchcounter.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextPaint;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final String PREFS = "touch_counter_prefs";
    private static final String KEY_COUNTERS = "counters";
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_CARD_WIDTH = "card_width";
    private static final String KEY_CARD_HEIGHT = "card_height";
    private static final String KEY_TITLE_SIZE = "title_size";
    private static final String KEY_IMMERSIVE = "immersive";
    private static final int REQUEST_IMPORT = 41;
    private static final int REQUEST_EXPORT = 42;
    private static final int DEFAULT_CARD_WIDTH = 0;
    private static final int DEFAULT_CARD_HEIGHT = 150;
    private static final int DEFAULT_TITLE_SIZE = 17;
    private static final String SOURCE_CODE_URL = "https://github.com/emilia-t/TouchCounter";

    private final List<Counter> counters = new ArrayList<>();
    private final List<LinearLayout> panels = new ArrayList<>();
    private int activeIndex = 0;
    private int cardWidthDp = DEFAULT_CARD_WIDTH;
    private int cardHeightDp = DEFAULT_CARD_HEIGHT;
    private int titleSizeSp = DEFAULT_TITLE_SIZE;
    private boolean immersiveMode = false;
    private boolean darkMode = false;
    private boolean bindingInputs = false;

    private LinearLayout root;
    private LinearLayout counterList;
    private TextView titleView;
    private TextView hintView;
    private TextView editTitleView;
    private EditText nameInput;
    private EditText stepInput;
    private EditText targetInput;
    private EditText cardWidthInput;
    private EditText cardHeightInput;
    private EditText titleSizeInput;
    private CheckBox lockCheck;
    private CheckBox feedbackCheck;
    private CheckBox immersiveCheck;
    private Button resetAllButton;

    private int bgColor;
    private int sectionColor;
    private int primaryText;
    private int secondaryText;

    /** 初始化 Activity，加载本地状态并创建界面。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadState();
        applyImmersiveMode();
        applyPalette();
        buildLayout();
        render();
    }

    /** 创建应用主界面，并按计数区、设置区、关于区组织内容。 */
    private void buildLayout() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setPadding(dp(18), dp(16), dp(18), dp(20));

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scrollView);

        LinearLayout toolbar = row();
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        titleView = label("TouchCounter", 24, true);
        toolbar.addView(titleView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        resetAllButton = actionButton("全部清零");
        toolbar.addView(resetAllButton);
        root.addView(toolbar);

        hintView = label("点击任意计数框增加，长按减少；点击编辑可修改该计数器。", 13, false);
        root.addView(hintView, matchWrap());

        root.addView(sectionHeader("计数"));
        counterList = new LinearLayout(this);
        counterList.setOrientation(LinearLayout.VERTICAL);
        root.addView(counterList, matchWrap());

        root.addView(sectionHeader("设置"));
        buildSettingsSection();

        root.addView(sectionHeader("关于"));
        buildAboutSection();
    }

    /** 创建底部设置区，包括计数器编辑、外观设置、沉浸模式和数据操作。 */
    private void buildSettingsSection() {
        LinearLayout managePanel = panel();
        LinearLayout manageActions = row();
        manageActions.addView(actionButton("新增"), equalCell());
        manageActions.addView(actionButton("删除当前"), equalCell());
        manageActions.addView(actionButton("复制数据"), equalCell());
        managePanel.addView(manageActions);
        root.addView(managePanel, sectionParams());

        LinearLayout editPanel = panel();
        editTitleView = label("编辑计数器", 17, true);
        editPanel.addView(editTitleView);
        editPanel.addView(fieldLabel("名称"));
        nameInput = textInput("计数器名称", InputType.TYPE_CLASS_TEXT);
        editPanel.addView(nameInput, matchWrap());
        editPanel.addView(fieldLabel("步长"));
        stepInput = textInput("1", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        editPanel.addView(stepInput, matchWrap());
        editPanel.addView(fieldLabel("目标"));
        targetInput = textInput("0 表示无目标", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        editPanel.addView(targetInput, matchWrap());
        root.addView(editPanel, sectionParams());

        LinearLayout statePanel = panel();
        lockCheck = new CheckBox(this);
        lockCheck.setText("锁定当前计数器");
        feedbackCheck = new CheckBox(this);
        feedbackCheck.setText("触感和声音反馈");
        statePanel.addView(lockCheck);
        statePanel.addView(feedbackCheck);
        LinearLayout quickActions = row();
        quickActions.addView(actionButton("-"), equalCell());
        quickActions.addView(actionButton("+"), equalCell());
        quickActions.addView(actionButton("清零"), equalCell());
        statePanel.addView(quickActions);
        root.addView(statePanel, sectionParams());

        LinearLayout appearancePanel = panel();
        appearancePanel.addView(label("显示设置", 17, true));
        appearancePanel.addView(fieldLabel("计数框宽度 dp（0 表示铺满）"));
        cardWidthInput = textInput("0", InputType.TYPE_CLASS_NUMBER);
        appearancePanel.addView(cardWidthInput, matchWrap());
        appearancePanel.addView(fieldLabel("计数框高度 dp"));
        cardHeightInput = textInput("150", InputType.TYPE_CLASS_NUMBER);
        appearancePanel.addView(cardHeightInput, matchWrap());
        appearancePanel.addView(fieldLabel("计数器标题字体大小 sp"));
        titleSizeInput = textInput("17", InputType.TYPE_CLASS_NUMBER);
        appearancePanel.addView(titleSizeInput, matchWrap());
        immersiveCheck = new CheckBox(this);
        immersiveCheck.setText("隐藏状态栏（状态栏沉浸）");
        appearancePanel.addView(immersiveCheck);
        Button applyAppearanceButton = actionButton("应用显示设置");
        appearancePanel.addView(applyAppearanceButton, matchWrap());
        root.addView(appearancePanel, sectionParams());

        LinearLayout filePanel = panel();
        LinearLayout fileActions = row();
        fileActions.addView(actionButton("导入"), equalCell());
        fileActions.addView(actionButton("导出"), equalCell());
        fileActions.addView(actionButton("分享"), equalCell());
        filePanel.addView(fileActions);
        root.addView(filePanel, sectionParams());

        bindActions(manageActions, quickActions, fileActions, applyAppearanceButton);
        bindFieldSaving();
    }

    /** 创建底部关于区 */
    private void buildAboutSection() {
        LinearLayout aboutPanel = panel();
        aboutPanel.addView(label("TouchCounter", 18, true));
        aboutPanel.addView(smallText("版本号：" + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")"));
        aboutPanel.addView(smallText("作者：Minxi Wan"));
        aboutPanel.addView(smallText("申明：本应用为开源软件，源代码可在 GitHub 上获取。"));
        aboutPanel.addView(sourceLinkText("源代码：" + SOURCE_CODE_URL));
        root.addView(aboutPanel, sectionParams());
    }

    /** 分发触摸事件，点击输入框外部时清除焦点并隐藏软键盘。 */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            clearInputFocusWhenTouchOutside(event);
        }
        return super.dispatchTouchEvent(event);
    }

    /** 绑定按钮点击事件，连接计数器管理、快捷操作、文件操作和外观设置。 */
    private void bindActions(LinearLayout manageActions, LinearLayout quickActions, LinearLayout fileActions, Button applyAppearanceButton) {
        manageActions.getChildAt(0).setOnClickListener(v -> {
            updateCounterFromInputs();
            counters.add(new Counter("计数器 " + (counters.size() + 1)));
            activeIndex = counters.size() - 1;
            saveAndRender();
        });
        manageActions.getChildAt(1).setOnClickListener(v -> {
            if (counters.size() <= 1) {
                toast("至少保留一个计数器");
                return;
            }
            counters.remove(activeIndex);
            activeIndex = Math.min(activeIndex, counters.size() - 1);
            saveAndRender();
        });
        manageActions.getChildAt(2).setOnClickListener(v -> copyJson());

        quickActions.getChildAt(0).setOnClickListener(v -> changeCount(activeIndex, -activeCounter().step));
        quickActions.getChildAt(1).setOnClickListener(v -> changeCount(activeIndex, activeCounter().step));
        quickActions.getChildAt(2).setOnClickListener(v -> resetCounter(activeIndex));

        fileActions.getChildAt(0).setOnClickListener(v -> openImportFile());
        fileActions.getChildAt(1).setOnClickListener(v -> createExportFile());
        fileActions.getChildAt(2).setOnClickListener(v -> shareJson());

        resetAllButton.setOnClickListener(v -> resetAllCounters());
        applyAppearanceButton.setOnClickListener(v -> applyAppearanceInputs());
    }

    /** 绑定输入控件的自动保存事件，离开输入框时同步当前计数器。 */
    private void bindFieldSaving() {
        View.OnFocusChangeListener saver = (v, hasFocus) -> {
            if (!hasFocus) {
                updateCounterFromInputs();
                applyAppearanceInputsWithoutToast();
                renderCounterList();
                renderEditor();
                renderAppearanceSettings();
            }
        };
        nameInput.setOnFocusChangeListener(saver);
        stepInput.setOnFocusChangeListener(saver);
        targetInput.setOnFocusChangeListener(saver);
        lockCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingInputs) {
                activeCounter().locked = isChecked;
                saveAndRender();
            }
        });
        feedbackCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingInputs) {
                activeCounter().feedback = isChecked;
                saveState();
            }
        });
        immersiveCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!bindingInputs) {
                immersiveMode = isChecked;
                applyImmersiveMode();
                saveAndRender();
            }
        });
    }

    /** 根据当前数据和系统主题刷新整个界面。 */
    private void render() {
        darkMode = isSystemInDarkMode();
        applyPalette();
        root.setBackgroundColor(bgColor);
        titleView.setTextColor(primaryText);
        hintView.setTextColor(secondaryText);
        for (LinearLayout panel : panels) {
            panel.setBackgroundResource(darkMode ? R.drawable.panel_dark : R.drawable.panel_light);
        }
        renderCounterList();
        renderEditor();
        renderAppearanceSettings();
    }

    /** 刷新纵向排列的计数器点击框列表。 */
    private void renderCounterList() {
        counterList.removeAllViews();
        for (int i = 0; i < counters.size(); i++) {
            counterList.addView(createCounterCard(i), cardParams());
        }
    }

    /** 创建单个计数器点击框，并绑定点击、长按和编辑操作。 */
    private View createCounterCard(int index) {
        Counter counter = counters.get(index);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(10), dp(14), dp(10));
        card.setBackgroundResource(darkMode ? R.drawable.panel_dark : R.drawable.panel_light);
        card.setAlpha(counter.locked ? 0.62f : 1f);
        card.setOnClickListener(v -> changeCount(index, counter.step));
        card.setOnLongClickListener(v -> {
            changeCount(index, -counter.step);
            return true;
        });
        card.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.985f).scaleY(0.985f).setDuration(70).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(90).start();
            }
            return false;
        });

        LinearLayout top = row();
        top.setPadding(0, 0, 0, 0);
        TextView name = label(counter.name, titleSizeSp, true);
        name.setTextColor(primaryText);
        top.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Button edit = actionButton(index == activeIndex ? "编辑中" : "编辑");
        edit.setAlpha(index == activeIndex ? 1f : 0.82f);
        edit.setOnClickListener(v -> {
            updateCounterFromInputs();
            activeIndex = index;
            hideKeyboard();
            saveAndRender();
        });
        top.addView(edit);
        card.addView(top, matchWrap());

        TextView value = label(String.valueOf(counter.value), 52, true);
        value.setGravity(Gravity.CENTER);
        value.setTextColor(primaryText);
        card.addView(value, matchWrap());

        TextView meta = label(counterMeta(counter), 13, false);
        meta.setGravity(Gravity.CENTER);
        meta.setTextColor(secondaryText);
        card.addView(meta, matchWrap());

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        int target = Math.max(0, counter.target);
        progress.setMax(target > 0 ? target : 100);
        progress.setProgress(target > 0 ? Math.min(Math.max(counter.value, 0), target) : 0);
        card.addView(progress, matchWrap());
        return card;
    }

    /** 生成计数器底部状态文案，包含步长、锁定状态和目标进度。 */
    private String counterMeta(Counter counter) {
        String state = counter.locked ? "已锁定" : "步长 " + counter.step;
        if (counter.target <= 0) {
            return state + " · 未设置目标";
        }
        int remaining = counter.target - counter.value;
        return remaining > 0 ? state + " · 距离目标还差 " + remaining : state + " · 目标已达成";
    }

    /** 刷新当前计数器编辑区的输入值和开关状态。 */
    private void renderEditor() {
        Counter counter = activeCounter();
        editTitleView.setText("编辑：" + counter.name);
        editTitleView.setTextColor(primaryText);

        bindingInputs = true;
        setTextIfNeeded(nameInput, counter.name);
        setTextIfNeeded(stepInput, String.valueOf(counter.step));
        setTextIfNeeded(targetInput, String.valueOf(counter.target));
        lockCheck.setChecked(counter.locked);
        feedbackCheck.setChecked(counter.feedback);
        bindingInputs = false;

        nameInput.setTextColor(primaryText);
        stepInput.setTextColor(primaryText);
        targetInput.setTextColor(primaryText);
        nameInput.setHintTextColor(secondaryText);
        stepInput.setHintTextColor(secondaryText);
        targetInput.setHintTextColor(secondaryText);
        lockCheck.setTextColor(primaryText);
        feedbackCheck.setTextColor(primaryText);
        enableInputs(!counter.locked);
    }

    /** 刷新外观设置区的输入值、文字颜色和沉浸模式开关。 */
    private void renderAppearanceSettings() {
        bindingInputs = true;
        setTextIfNeeded(cardWidthInput, String.valueOf(cardWidthDp));
        setTextIfNeeded(cardHeightInput, String.valueOf(cardHeightDp));
        setTextIfNeeded(titleSizeInput, String.valueOf(titleSizeSp));
        immersiveCheck.setChecked(immersiveMode);
        bindingInputs = false;

        cardWidthInput.setTextColor(primaryText);
        cardHeightInput.setTextColor(primaryText);
        titleSizeInput.setTextColor(primaryText);
        cardWidthInput.setHintTextColor(secondaryText);
        cardHeightInput.setHintTextColor(secondaryText);
        titleSizeInput.setHintTextColor(secondaryText);
        immersiveCheck.setTextColor(primaryText);
    }

    /** 启用或禁用当前计数器的编辑输入框。 */
    private void enableInputs(boolean enabled) {
        nameInput.setEnabled(enabled);
        stepInput.setEnabled(enabled);
        targetInput.setEnabled(enabled);
    }

    /** 根据底部显示设置输入框应用计数框尺寸、标题字体和沉浸状态栏。 */
    private void applyAppearanceInputs() {
        updateCounterFromInputs();
        cardWidthDp = clamp(parseInt(cardWidthInput.getText().toString(), cardWidthDp), 0, 720);
        cardHeightDp = clamp(parseInt(cardHeightInput.getText().toString(), cardHeightDp), 96, 420);
        titleSizeSp = clamp(parseInt(titleSizeInput.getText().toString(), titleSizeSp), 12, 32);
        immersiveMode = immersiveCheck.isChecked();
        applyImmersiveMode();
        saveAndRender();
        toast("显示设置已应用");
    }

    /** 修改指定计数器的数值，正数为增加，负数为减少。 */
    private void changeCount(int index, int delta) {
        updateCounterFromInputs();
        activeIndex = index;
        Counter counter = counters.get(index);
        if (counter.locked) {
            toast("计数器已锁定");
            render();
            return;
        }
        counter.value += delta;
        feedback(counter);
        saveAndRender();
    }

    /** 将指定计数器清零。 */
    private void resetCounter(int index) {
        updateCounterFromInputs();
        activeIndex = index;
        Counter counter = counters.get(index);
        if (counter.locked) {
            toast("计数器已锁定");
            render();
            return;
        }
        counter.value = 0;
        feedback(counter);
        saveAndRender();
    }

    /** 清空所有未锁定计数器的数值。 */
    private void resetAllCounters() {
        updateCounterFromInputs();
        boolean changed = false;
        for (Counter counter : counters) {
            if (!counter.locked && counter.value != 0) {
                counter.value = 0;
                changed = true;
            }
        }
        if (!changed) {
            toast("没有可清零的计数器");
            return;
        }
        saveAndRender();
    }

    /** 将编辑区输入同步到当前计数器对象。 */
    private void updateCounterFromInputs() {
        if (nameInput == null || activeIndex < 0 || activeIndex >= counters.size()) {
            return;
        }
        Counter counter = activeCounter();
        counter.name = nonEmpty(nameInput.getText().toString().trim(), counter.name);
        counter.step = Math.max(1, parseInt(stepInput.getText().toString(), counter.step));
        counter.target = Math.max(0, parseInt(targetInput.getText().toString(), counter.target));
    }

    /** 根据系统深浅色模式设置应用配色。 */
    private void applyPalette() {
        bgColor = darkMode ? Color.rgb(18, 24, 27) : Color.rgb(252, 249, 241);
        sectionColor = darkMode ? Color.rgb(32, 42, 47) : Color.rgb(239, 233, 220);
        primaryText = darkMode ? Color.rgb(244, 248, 247) : Color.rgb(26, 34, 33);
        secondaryText = darkMode ? Color.rgb(185, 202, 200) : Color.rgb(89, 102, 99);
    }

    /** 根据沉浸模式设置显示或隐藏系统状态栏。 */
    private void applyImmersiveMode() {
        Window window = getWindow();
        if (immersiveMode) {
            window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
    }

    /** 创建统一风格的操作按钮。 */
    private Button actionButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(14);
        button.setBackgroundResource(R.drawable.counter_button);
        button.setPadding(dp(10), dp(8), dp(10), dp(8));
        return button;
    }

    /** 创建普通文本标签，可选加粗。 */
    private TextView label(String text, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(primaryText);
        if (bold) {
            view.setTypeface(view.getTypeface(), Typeface.BOLD);
        }
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    /** 创建设置区字段标题。 */
    private TextView fieldLabel(String text) {
        TextView view = label(text, 13, true);
        view.setTextColor(secondaryText);
        return view;
    }

    /** 创建关于区和说明文案的小字号文本。 */
    private TextView smallText(String text) {
        TextView view = label(text, 13, false);
        view.setTextColor(secondaryText);
        return view;
    }

    /** 创建关于区源代码链接文本，保持说明文字颜色并添加下划线。 */
    private TextView sourceLinkText(String text) {
        TextView view = smallText(text);
        TextPaint paint = view.getPaint();
        paint.setUnderlineText(true);
        view.setOnClickListener(v -> openSourceCode());
        return view;
    }

    /** 创建分区标题，用于分割计数区、设置区和关于区。 */
    private TextView sectionHeader(String text) {
        TextView view = label(text, 16, true);
        view.setTextColor(primaryText);
        view.setBackgroundColor(sectionColor);
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        return view;
    }

    /** 创建单行输入框，并设置输入类型和基础颜色。 */
    private EditText textInput(String hint, int inputType) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setInputType(inputType);
        editText.setSingleLine(true);
        editText.setTextColor(primaryText);
        editText.setHintTextColor(secondaryText);
        return editText;
    }

    /** 创建水平排列容器。 */
    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(0, dp(6), 0, dp(6));
        return layout;
    }

    /** 创建带背景的设置面板容器。 */
    private LinearLayout panel() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundResource(darkMode ? R.drawable.panel_dark : R.drawable.panel_light);
        layout.setPadding(dp(12), dp(10), dp(12), dp(10));
        panels.add(layout);
        return layout;
    }

    /** 创建横向铺满、高度自适应的布局参数。 */
    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    /** 创建等分按钮单元格的布局参数。 */
    private LinearLayout.LayoutParams equalCell() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(dp(4), 0, dp(4), 0);
        return params;
    }

    /** 创建计数器点击框的布局参数，应用自定义宽度和高度。 */
    private LinearLayout.LayoutParams cardParams() {
        int width = cardWidthDp <= 0 ? LinearLayout.LayoutParams.MATCH_PARENT : dp(cardWidthDp);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, dp(cardHeightDp));
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.setMargins(0, dp(6), 0, dp(8));
        return params;
    }

    /** 创建设置区和关于区面板的外边距参数。 */
    private LinearLayout.LayoutParams sectionParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(8), 0, dp(10));
        return params;
    }

    /** 从 SharedPreferences 读取计数器、当前索引和显示设置。 */
    private void loadState() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        darkMode = isSystemInDarkMode();
        activeIndex = prefs.getInt(KEY_ACTIVE, 0);
        cardWidthDp = prefs.getInt(KEY_CARD_WIDTH, DEFAULT_CARD_WIDTH);
        cardHeightDp = prefs.getInt(KEY_CARD_HEIGHT, DEFAULT_CARD_HEIGHT);
        titleSizeSp = prefs.getInt(KEY_TITLE_SIZE, DEFAULT_TITLE_SIZE);
        immersiveMode = prefs.getBoolean(KEY_IMMERSIVE, false);
        String raw = prefs.getString(KEY_COUNTERS, "");
        counters.clear();
        if (!raw.isEmpty()) {
            try {
                JSONArray array = new JSONArray(raw);
                for (int i = 0; i < array.length(); i++) {
                    counters.add(Counter.fromJson(array.getJSONObject(i)));
                }
            } catch (JSONException ignored) {
                counters.clear();
            }
        }
        if (counters.isEmpty()) {
            counters.add(new Counter("日常计数"));
        }
        activeIndex = Math.min(Math.max(activeIndex, 0), counters.size() - 1);
    }

    /** 保存状态后立即刷新界面。 */
    private void saveAndRender() {
        saveState();
        render();
    }

    /** 将计数器和显示设置保存到 SharedPreferences。 */
    private void saveState() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        editor.putString(KEY_COUNTERS, countersToJson().toString());
        editor.putInt(KEY_ACTIVE, activeIndex);
        editor.putInt(KEY_CARD_WIDTH, cardWidthDp);
        editor.putInt(KEY_CARD_HEIGHT, cardHeightDp);
        editor.putInt(KEY_TITLE_SIZE, titleSizeSp);
        editor.putBoolean(KEY_IMMERSIVE, immersiveMode);
        editor.apply();
    }

    /** 将全部计数器转换为 JSON 数组。 */
    private JSONArray countersToJson() {
        JSONArray array = new JSONArray();
        for (Counter counter : counters) {
            array.put(counter.toJson());
        }
        return array;
    }

    /** 构建完整导出 JSON 数据。 */
    private JSONObject exportJson() throws JSONException {
        JSONObject rootJson = new JSONObject();
        rootJson.put("app", "TouchCounter");
        rootJson.put("version", 1);
        rootJson.put("activeIndex", activeIndex);
        rootJson.put("cardWidthDp", cardWidthDp);
        rootJson.put("cardHeightDp", cardHeightDp);
        rootJson.put("titleSizeSp", titleSizeSp);
        rootJson.put("immersiveMode", immersiveMode);
        rootJson.put("counters", countersToJson());
        return rootJson;
    }

    /** 从 JSON 字符串导入计数器和可选显示设置。 */
    private void importJson(String raw) throws JSONException {
        JSONObject rootJson = null;
        JSONArray array;
        String trimmed = raw.trim();
        if (trimmed.startsWith("[")) {
            array = new JSONArray(trimmed);
        } else {
            rootJson = new JSONObject(trimmed);
            array = rootJson.optJSONArray("counters");
        }
        if (array == null) {
            throw new JSONException("missing counters");
        }
        List<Counter> imported = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            imported.add(Counter.fromJson(array.getJSONObject(i)));
        }
        if (imported.isEmpty()) {
            throw new JSONException("empty counters");
        }
        counters.clear();
        counters.addAll(imported);
        if (rootJson != null) {
            activeIndex = Math.min(Math.max(rootJson.optInt("activeIndex", 0), 0), counters.size() - 1);
            cardWidthDp = clamp(rootJson.optInt("cardWidthDp", cardWidthDp), 0, 720);
            cardHeightDp = clamp(rootJson.optInt("cardHeightDp", cardHeightDp), 96, 420);
            titleSizeSp = clamp(rootJson.optInt("titleSizeSp", titleSizeSp), 12, 32);
            immersiveMode = rootJson.optBoolean("immersiveMode", immersiveMode);
            applyImmersiveMode();
        } else {
            activeIndex = 0;
        }
        saveAndRender();
    }

    /** 判断当前系统是否处于深色模式。 */
    private boolean isSystemInDarkMode() {
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightMode == Configuration.UI_MODE_NIGHT_YES;
    }

    /** 将当前导出 JSON 复制到剪贴板。 */
    private void copyJson() {
        try {
            ClipboardManager manager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            manager.setPrimaryClip(ClipData.newPlainText("TouchCounter JSON", exportJson().toString(2)));
            toast("已复制 JSON 数据");
        } catch (JSONException e) {
            toast("复制失败");
        }
    }

    /** 调用系统分享面板分享当前 JSON 数据。 */
    private void shareJson() {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_SUBJECT, "TouchCounter 数据");
            intent.putExtra(Intent.EXTRA_TEXT, exportJson().toString(2));
            startActivity(Intent.createChooser(intent, "分享计数器数据"));
        } catch (JSONException e) {
            toast("分享失败");
        }
    }

    /** 打开系统文件选择器以导入 JSON 文件。 */
    private void openImportFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_IMPORT);
    }

    /** 打开系统文件创建器以导出 JSON 文件。 */
    private void createExportFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "touchcounter.json");
        startActivityForResult(intent, REQUEST_EXPORT);
    }

    /** 打开源代码仓库链接。 */
    private void openSourceCode() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_CODE_URL));
            startActivity(intent);
        } catch (Exception e) {
            toast("无法打开浏览器");
        }
    }

    /** 处理系统文件导入和导出的回调结果。 */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_IMPORT) {
            try {
                importJson(readText(uri));
                toast("导入完成");
            } catch (IOException | JSONException e) {
                toast("导入失败，请检查 JSON 文件");
            }
        } else if (requestCode == REQUEST_EXPORT) {
            try {
                writeText(uri, exportJson().toString(2));
                toast("导出完成");
            } catch (IOException | JSONException e) {
                toast("导出失败");
            }
        }
    }

    /** 使用 UTF-8 从指定 Uri 读取文本内容。 */
    private String readText(Uri uri) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (InputStream input = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString();
    }

    /** 使用 UTF-8 向指定 Uri 写入文本内容。 */
    private void writeText(Uri uri, String text) throws IOException {
        try (OutputStream output = getContentResolver().openOutputStream(uri)) {
            output.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** 根据计数器设置播放震动和短提示音反馈。 */
    private void feedback(Counter counter) {
        if (!counter.feedback) {
            return;
        }
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(28);
            }
        }
        ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 45);
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 55);
        root.postDelayed(tone::release, 120);
    }

    /** 获取当前正在编辑的计数器。 */
    private Counter activeCounter() {
        return counters.get(activeIndex);
    }

    /** 在输入框未聚焦时设置文本，避免打断用户输入。 */
    private void setTextIfNeeded(EditText editText, String value) {
        if (!editText.getText().toString().equals(value) && !editText.hasFocus()) {
            editText.setText(value);
        }
    }

    /** 将字符串解析为整数，失败时返回备用值。 */
    private int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** 将数值限制在指定最小值和最大值之间。 */
    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 当字符串为空时返回备用字符串。 */
    private String nonEmpty(String value, String fallback) {
        return value.isEmpty() ? fallback : value;
    }

    /** 隐藏软键盘并清理当前焦点。 */
    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View view = getCurrentFocus();
        if (manager != null && view != null) {
            manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
    }

    /** 判断触摸点是否离开当前输入框，离开时主动提交并清除输入焦点。 */
    private void clearInputFocusWhenTouchOutside(MotionEvent event) {
        View view = getCurrentFocus();
        if (!(view instanceof EditText)) {
            return;
        }
        Rect rect = new Rect();
        view.getGlobalVisibleRect(rect);
        if (!rect.contains((int) event.getRawX(), (int) event.getRawY())) {
            updateCounterFromInputs();
            applyAppearanceInputsWithoutToast();
            hideKeyboard();
        }
    }

    /** 静默应用显示设置，用于输入框失焦时保存用户输入。 */
    private void applyAppearanceInputsWithoutToast() {
        if (cardWidthInput == null || cardHeightInput == null || titleSizeInput == null) {
            return;
        }
        cardWidthDp = clamp(parseInt(cardWidthInput.getText().toString(), cardWidthDp), 0, 720);
        cardHeightDp = clamp(parseInt(cardHeightInput.getText().toString(), cardHeightDp), 96, 420);
        titleSizeSp = clamp(parseInt(titleSizeInput.getText().toString(), titleSizeSp), 12, 32);
        immersiveMode = immersiveCheck != null && immersiveCheck.isChecked();
        applyImmersiveMode();
        saveState();
    }

    /** 显示短 Toast 提示。 */
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /** 将 dp 数值转换为当前屏幕像素。 */
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class Counter {
        String name;
        int value;
        int step;
        int target;
        boolean locked;
        boolean feedback;

        /** 创建一个默认计数器。 */
        Counter(String name) {
            this.name = name;
            this.value = 0;
            this.step = 1;
            this.target = 0;
            this.locked = false;
            this.feedback = true;
        }

        /** 将计数器转换为 JSON 对象。 */
        JSONObject toJson() {
            JSONObject json = new JSONObject();
            try {
                json.put("name", name);
                json.put("value", value);
                json.put("step", step);
                json.put("target", target);
                json.put("locked", locked);
                json.put("feedback", feedback);
            } catch (JSONException ignored) {
                // JSONObject 的 put 在这些基础类型上不会失败。
            }
            return json;
        }

        /** 从 JSON 对象恢复计数器。 */
        static Counter fromJson(JSONObject json) {
            Counter counter = new Counter(json.optString("name", "计数器"));
            counter.value = json.optInt("value", 0);
            counter.step = Math.max(1, json.optInt("step", 1));
            counter.target = Math.max(0, json.optInt("target", 0));
            counter.locked = json.optBoolean("locked", false);
            counter.feedback = json.optBoolean("feedback", true);
            return counter;
        }
    }
}
