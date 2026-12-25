package com.tabletdesktop;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.DragAndDropPermissions;
import android.view.DragEvent;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.util.Log;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.lang.reflect.Method;

public class MainActivity extends Activity {
    private static final String TAG = "DeskLauncher";
    private static final String PREFS_NAME = "desk_settings";
    private static final String PREF_LIGHT_THEME = "light_theme";
    private static final String PREF_HIDDEN_PACKAGES = "hidden_packages";
    private static final String PREF_PINNED_PACKAGES = "pinned_packages";
    private static final String PREF_RECENT_PACKAGES = "recent_running_packages";
    private static final String PREF_CLOCK_WIDGET = "clock_widget_enabled";
    private static final String PREF_CALENDAR_WIDGET = "calendar_widget_enabled";
    private static final int MAX_DOCK_RECENT_APPS = 16;
    private static final int IMAGE_PICK_REQUEST = 410;
    private static final int FILE_PICK_REQUEST = 411;
    private static final int STORAGE_PERMISSION_REQUEST = 412;
    private static final int ICON_CELL_WIDTH_DP = 92;
    private static final int ICON_CELL_HEIGHT_DP = 104;
    private static final int ICON_TILE_DP = 56;
    private static final int GRID_MARGIN_LEFT_DP = 24;
    private static final int GRID_MARGIN_TOP_DP = 44;
    private static final int GRID_BOTTOM_RESERVE_DP = 112;
    private static final int PILL_HEIGHT_DP = 70;
    private static final int PILL_BOTTOM_MARGIN_DP = 26;
    private static final int PILL_CORNER_RADIUS_DP = 35;
    private static final float PILL_BLUR_RADIUS = 30f;
    private static final int TRAY_WIDTH_DP = 254;
    private static final int TRAY_ICON_TILE_DP = 42;
    private static final float TRAY_ICON_STROKE_DP = 1.7f;
    private static final String[] PINNED_PACKAGES = {
            "com.android.chrome",
            "com.kiwibrowser.browser",
            "com.huawei.filemanager",
            "com.android.settings",
            "com.example.app1",
            "com.example.app2",
            "com.example.app3",
            "com.example.app4"
    };

    private final Handler handler = new Handler();
    private final ArrayList<AppEntry> apps = new ArrayList<>();
    private final ArrayList<AppEntry> filteredApps = new ArrayList<>();
    private final ArrayList<SpringAnimation> drawerAnimations = new ArrayList<>();
    private final java.util.HashMap<View, ArrayList<SpringAnimation>> panelSpringAnimations =
            new java.util.HashMap<>();
    private final ArrayList<SpringAnimation> returnAnimations = new ArrayList<>();
    private final Set<String> hiddenPackages = new HashSet<>();
    private final LinkedHashSet<String> pinnedPackages = new LinkedHashSet<>();
    private final ArrayList<String> recentRunningPackages = new ArrayList<>();
    private final Set<String> activeBackgroundPackages = new HashSet<>();
    private final java.util.HashMap<String, Long> dismissedRecentTimestamps = new java.util.HashMap<>();
    private final java.util.HashMap<String, Long> lastUsedTimestamps = new java.util.HashMap<>();
    private boolean lightTheme;
    private boolean settingsOpen;
    private boolean appManagerOpen;
    private boolean showClockWidget;
    private boolean showCalendarWidget;
    private boolean gboxOnly;
    private boolean pendingExternalLaunch;
    private boolean returningFromExternalApp;
    private int textColor;
    private int mutedColor;
    private int glassTint;
    private DeskWallpaperStore wallpaperStore;
    private DesktopItemStore desktopStore;
    private final ArrayList<DesktopItem> desktopItems = new ArrayList<>();
    private final ArrayList<AppEntry> pickerFilteredApps = new ArrayList<>();
    private BlurTarget blurTarget;
    private FrameLayout rootView;
    private FrameLayout desktopIconsLayer;
    private BlurView drawerView;
    private BlurView settingsView;
    private BlurView appManagerView;
    private BlurView appPickerView;
    private BlurView folderView;
    private TextView folderTitleView;
    private TextView folderCountView;
    private TextView folderPathView;
    private FrameLayout folderBackBtn;
    private LinearLayout folderGridContainer;
    private View folderEmptyView;
    private final ArrayList<DesktopItem> folderStack = new ArrayList<>();
    private DesktopItem openFolderItem;
    private DesktopItem pendingFolderTarget;
    private boolean folderOpen;
    private BlurView dockView;
    private BlurView trayView;
    private BlurView addIconDropZone;
    private TextView addIconDropZoneLabel;
    private FileDropOverlayView fileDropOverlay;
    private View activeContextMenu;
    private View activeContextIcon;
    private View activeGlassDialog;
    private View lastLaunchSource;
    private WallpaperView wallpaperView;
    private View desktopWidgetsView;
    private boolean drawerOpen;
    private boolean appPickerOpen;
    private boolean addIconDropHover;
    private int pendingPickCol = -1;
    private int pendingPickRow = -1;
    private int lastDesktopLayoutW = -1;
    private int lastDesktopLayoutH = -1;
    private float lastDesktopTouchX;
    private float lastDesktopTouchY;
    private List<Uri> pendingPermissionUris;
    private String pendingPermissionMime;
    private int pendingPermissionCol = -1;
    private int pendingPermissionRow = -1;
    private EditText appPickerSearch;
    private LinearLayout appPickerRows;
    private TextView clockView;
    private TextView clockDateView;
    private TextView appsCountView;
    private TextView allAppsTab;
    private TextView gboxAppsTab;
    private TextView gboxEmptyView;
    private TextView batteryView;
    private BatteryGlyphView batteryGlyph;
    private TextView desktopClockTime;
    private TextView desktopClockDate;
    private TextView desktopCalendarDate;
    private EditText searchField;
    private ArrayAdapter<AppEntry> appAdapter;
    private TextView wallpaperStatus;
    private LinearLayout appManagerRows;
    private TextView appManagerStatus;

    private final Runnable clockUpdater = new Runnable() {
        @Override
        public void run() {
            Date now = new Date();
            String time = DateFormat.getTimeFormat(MainActivity.this).format(now);
            String date = DateFormat.getDateFormat(MainActivity.this).format(now);
            if (clockView != null) {
                clockView.setText(time);
            }
            if (clockDateView != null) {
                clockDateView.setText(date);
            }
            if (desktopClockTime != null) {
                desktopClockTime.setText(time);
            }
            if (desktopClockDate != null) {
                desktopClockDate.setText(date);
            }
            if (desktopCalendarDate != null) {
                desktopCalendarDate.setText(date);
            }
            handler.postDelayed(this, 30_000);
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int percent = scale > 0 ? Math.round(level * 100f / scale) : 0;
            if (batteryView != null) {
                batteryView.setText(percent + "%");
            }
            if (batteryGlyph != null) {
                batteryGlyph.setLevel(percent);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        lightTheme = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .getBoolean(PREF_LIGHT_THEME, false);
        hiddenPackages.addAll(readPackageSet(PREF_HIDDEN_PACKAGES));
        String storedPins = preferences.getString(PREF_PINNED_PACKAGES, null);
        if (storedPins == null) {
            Collections.addAll(pinnedPackages, PINNED_PACKAGES);
        } else if (!storedPins.isEmpty()) {
            Collections.addAll(pinnedPackages, storedPins.split(","));
        }
        loadRecentRunningPackages();
        showClockWidget = preferences.getBoolean(PREF_CLOCK_WIDGET, true);
        showCalendarWidget = preferences.getBoolean(PREF_CALENDAR_WIDGET, true);
        updateThemeColors();
        wallpaperStore = new DeskWallpaperStore(this);
        desktopStore = new DesktopItemStore(this);
        desktopItems.addAll(desktopStore.loadItems());
        apps.addAll(loadApps());
        syncRecentAppsFromUsageStats();
        setContentView(buildDesktop());
        wallpaperStore.loadSaved(wallpaperListener());
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        handler.post(clockUpdater);
        setTaskDescription(new ActivityManager.TaskDescription(
            "Desk", null, lightTheme ? Color.rgb(238, 241, 246) : Color.rgb(20, 25, 38)));
        handleIncomingShareIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingShareIntent(intent);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(clockUpdater);
        for (SpringAnimation animation : returnAnimations) {
            animation.cancel();
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        if (pendingExternalLaunch) {
            pendingExternalLaunch = false;
            returningFromExternalApp = true;
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncRecentAppsFromUsageStats();
        refreshDock();
        if (returningFromExternalApp) {
            returningFromExternalApp = false;
            animateLauncherReturn();
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_SPACE
                    && (event.isCtrlPressed() || event.isMetaPressed())) {
                toggleStartMenu();
                return true;
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_V
                    && (event.isCtrlPressed() || event.isMetaPressed())) {
                View focused = getCurrentFocus();
                if (!(focused instanceof EditText)) {
                    pasteFromClipboard(-1, -1);
                    return true;
                }
            }
            if (event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE
                    || event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                if (activeGlassDialog != null) {
                    dismissGlassDialog();
                    return true;
                }
                if (activeContextMenu != null) {
                    dismissContextMenu();
                    return true;
                }
                if (appPickerOpen) {
                    closeAppPickerPanel();
                    return true;
                }
                if (folderOpen) {
                    if (folderStack.size() > 1) {
                        navigateFolderBack();
                    } else {
                        closeFolderPanel();
                    }
                    return true;
                }
                if (drawerOpen) {
                    closeStartMenu();
                    return true;
                }
                if (settingsOpen) {
                    closeSettingsPanel();
                    return true;
                }
                if (appManagerOpen) {
                    closeAppManagerPanel();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private View buildDesktop() {
        rootView = new FrameLayout(this);
        rootView.setBackgroundColor(lightTheme ? Color.rgb(220, 228, 240) : Color.rgb(18, 23, 35));
        rootView.setOnClickListener(view -> dismissOverlays());

        blurTarget = new BlurTarget(this);
        wallpaperView = new WallpaperView(this);
        blurTarget.addView(wallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootView.addView(blurTarget, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        desktopWidgetsView = buildDesktopWidgets();
        FrameLayout.LayoutParams widgetParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.START);
        widgetParams.leftMargin = dp(28);
        widgetParams.topMargin = dp(52);
        rootView.addView(desktopWidgetsView, widgetParams);

        desktopIconsLayer = new FrameLayout(this);
        desktopIconsLayer.setClipChildren(false);
        desktopIconsLayer.setClipToPadding(false);
        desktopIconsLayer.setElevation(dp(8));
        setupDesktopBackgroundGestures(desktopIconsLayer);
        desktopIconsLayer.addOnLayoutChangeListener((v, left, top, right, bottom,
                                                     oldLeft, oldTop, oldRight, oldBottom) -> {
            int w = right - left;
            int h = bottom - top;
            if (w > 0 && h > 0 && (w != lastDesktopLayoutW || h != lastDesktopLayoutH)) {
                lastDesktopLayoutW = w;
                lastDesktopLayoutH = h;
                desktopIconsLayer.post(this::nudgeIconsOffWidgets);
            }
        });
        rootView.addView(desktopIconsLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        fileDropOverlay = new FileDropOverlayView(this);
        fileDropOverlay.setVisibility(View.GONE);
        fileDropOverlay.setElevation(dp(30));
        rootView.addView(fileDropOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addIconDropZone = buildAddIconDropZone();
        addIconDropZone.setElevation(dp(32));
        FrameLayout.LayoutParams dropZoneParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(52),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        dropZoneParams.topMargin = dp(22);
        rootView.addView(addIconDropZone, dropZoneParams);

        rootView.setOnDragListener(this::handleDesktopDrag);

        dockView = buildDock();
        FrameLayout.LayoutParams dockParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(PILL_HEIGHT_DP),
            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dockParams.bottomMargin = dp(PILL_BOTTOM_MARGIN_DP);
        rootView.addView(dockView, dockParams);

        trayView = buildTray();
        FrameLayout.LayoutParams trayParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(PILL_HEIGHT_DP),
            Gravity.BOTTOM | Gravity.END);
        trayParams.bottomMargin = dp(PILL_BOTTOM_MARGIN_DP);
        trayParams.setMarginEnd(dp(24));
        rootView.addView(trayView, trayParams);

        drawerView = buildStartMenu();
        drawerView.setElevation(dp(22));
        int drawerWidth = Math.min(dp(520), getResources().getDisplayMetrics().widthPixels - dp(36));
        int drawerHeight = Math.min(dp(590), getResources().getDisplayMetrics().heightPixels - dp(150));
        FrameLayout.LayoutParams drawerParams = new FrameLayout.LayoutParams(
                drawerWidth, drawerHeight, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        drawerParams.bottomMargin = dp(112);
        rootView.addView(drawerView, drawerParams);

        settingsView = buildSettingsPanel();
        settingsView.setElevation(dp(22));
        rootView.addView(settingsView, new FrameLayout.LayoutParams(drawerParams));

        appManagerView = buildAppManagerPanel();
        appManagerView.setElevation(dp(22));
        rootView.addView(appManagerView, new FrameLayout.LayoutParams(drawerParams));

        appPickerView = buildAppPickerPanel();
        appPickerView.setElevation(dp(35));
        rootView.addView(appPickerView, new FrameLayout.LayoutParams(drawerParams));

        folderView = buildFolderPanel();
        folderView.setElevation(dp(34));
        int folderW = Math.min(dp(720), getResources().getDisplayMetrics().widthPixels - dp(72));
        int folderH = Math.min(dp(560), getResources().getDisplayMetrics().heightPixels - dp(120));
        FrameLayout.LayoutParams folderParams = new FrameLayout.LayoutParams(
                folderW, folderH, Gravity.CENTER);
        rootView.addView(folderView, folderParams);
        return rootView;
    }

    private void dismissOverlays() {
        if (activeGlassDialog != null) {
            dismissGlassDialog();
            return;
        }
        if (activeContextMenu != null) {
            dismissContextMenu();
            return;
        }
        if (appPickerOpen) {
            closeAppPickerPanel();
        } else if (folderOpen) {
            closeFolderPanel();
        } else if (drawerOpen) {
            closeStartMenu();
        } else if (settingsOpen) {
            closeSettingsPanel();
        } else if (appManagerOpen) {
            closeAppManagerPanel();
        }
    }

    private void updateThemeColors() {
        if (lightTheme) {
            textColor = Color.rgb(32, 39, 52);
            mutedColor = Color.rgb(86, 96, 112);
            glassTint = 0x5AFFFFFF;
            getWindow().setStatusBarColor(Color.rgb(220, 228, 240));
            getWindow().setNavigationBarColor(Color.rgb(220, 228, 240));
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        } else {
            textColor = Color.rgb(247, 248, 252);
            mutedColor = Color.rgb(202, 207, 218);
            glassTint = 0x30FFFFFF;
            getWindow().setStatusBarColor(Color.rgb(20, 25, 38));
            getWindow().setNavigationBarColor(Color.rgb(20, 25, 38));
            getWindow().getDecorView().setSystemUiVisibility(0);
        }
    }

    private void toggleStartMenu() {
        if (drawerOpen) {
            closeStartMenu();
        } else {
            openStartMenu();
        }
    }

    private void openStartMenu() {
        dismissContextMenu();
        if (settingsOpen) {
            settingsOpen = false;
            settingsView.setVisibility(View.GONE);
        }
        if (appManagerOpen) {
            appManagerOpen = false;
            appManagerView.setVisibility(View.GONE);
        }
        if (appPickerOpen) {
            appPickerOpen = false;
            appPickerView.setVisibility(View.GONE);
        }
        if (folderOpen) {
            folderOpen = false;
            folderView.setVisibility(View.GONE);
        }
        drawerOpen = true;
        gboxOnly = false;
        refreshAppFilter("");
        searchField.setText("");
        drawerView.setVisibility(View.VISIBLE);
        drawerView.setAlpha(0f);
        drawerView.setScaleX(0.94f);
        drawerView.setScaleY(0.94f);
        drawerView.setTranslationY(dp(18));
        animateDrawer(true);
    }

    private void closeStartMenu() {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        searchField.clearFocus();
        animateDrawer(false);
    }

    private void animateDrawer(boolean opening) {
        for (SpringAnimation animation : drawerAnimations) {
            animation.cancel();
        }
        drawerAnimations.clear();
        float alpha = opening ? 1f : 0f;
        float scale = opening ? 1f : 0.96f;
        float offset = opening ? 0f : dp(14);
        SpringAnimation alphaAnimation = springTo(drawerView, DynamicAnimation.ALPHA, alpha);
        drawerAnimations.add(alphaAnimation);
        drawerAnimations.add(springTo(drawerView, DynamicAnimation.SCALE_X, scale));
        drawerAnimations.add(springTo(drawerView, DynamicAnimation.SCALE_Y, scale));
        drawerAnimations.add(springTo(drawerView, DynamicAnimation.TRANSLATION_Y, offset));
        if (!opening) {
            alphaAnimation.addEndListener((animation, canceled, value, velocity) -> {
                if (!canceled && !drawerOpen) {
                    drawerView.setVisibility(View.GONE);
                }
            });
        }
    }

    private SpringAnimation springTo(View view, DynamicAnimation.ViewProperty property, float target) {
        SpringForce force = new SpringForce(target)
                .setDampingRatio(0.82f)
                .setStiffness(460f);
        SpringAnimation animation = new SpringAnimation(view, property, target);
        animation.setSpring(force);
        animation.start();
        return animation;
    }

    private BlurView buildDock() {
        BlurView dock = createGlassSurface(PILL_BLUR_RADIUS, dp(PILL_CORNER_RADIUS_DP), glassTint);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(12), dp(6), dp(12), dp(6));

        FrameLayout start = new FrameLayout(this);
        start.setBackground(roundBackground(0x20FFFFFF, dp(16)));
        start.setContentDescription("Open app library");
        start.setTooltipText("Start");
        start.setOnClickListener(view -> toggleStartMenu());
        start.setOnHoverListener(this::handleHover);
        StartGlyphView startGlyph = new StartGlyphView(this);
        FrameLayout.LayoutParams glyphParams = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        start.addView(startGlyph, glyphParams);
        content.addView(start, new LinearLayout.LayoutParams(dp(46), dp(46)));

        View divider = new View(this);
        divider.setBackgroundColor(0x36FFFFFF);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(dp(1), dp(30));
        dividerParams.leftMargin = dp(9);
        dividerParams.rightMargin = dp(6);
        content.addView(divider, dividerParams);

        LinearLayout appRow = new LinearLayout(this);
        appRow.setOrientation(LinearLayout.HORIZONTAL);
        appRow.setGravity(Gravity.CENTER_VERTICAL);

        int pinnedShown = 0;
        for (String packageName : pinnedPackages) {
            if (hiddenPackages.contains(packageName)) {
                continue;
            }
            AppEntry app = findApp(packageName);
            if (app != null) {
                appRow.addView(buildDockAppItem(app, true),
                        new LinearLayout.LayoutParams(dp(48), dp(54)));
                pinnedShown++;
            }
        }

        ArrayList<AppEntry> runningUnpinned = getUnpinnedRunningApps(pinnedShown);
        if (!runningUnpinned.isEmpty()) {
            View runDivider = new View(this);
            runDivider.setBackgroundColor(0x46FFFFFF);
            LinearLayout.LayoutParams runDividerParams = new LinearLayout.LayoutParams(dp(1), dp(30));
            runDividerParams.leftMargin = dp(8);
            runDividerParams.rightMargin = dp(6);
            appRow.addView(runDivider, runDividerParams);

            for (AppEntry app : runningUnpinned) {
                appRow.addView(buildDockAppItem(app, false),
                        new LinearLayout.LayoutParams(dp(48), dp(54)));
            }
        }

        int appRowWidth = 0;
        if (appRow.getChildCount() > 0) {
            appRow.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(dp(54), View.MeasureSpec.EXACTLY));
            appRowWidth = appRow.getMeasuredWidth();
        }

        int screenWidth = rootView != null && rootView.getWidth() > 0
                ? rootView.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int trayReserved = dp(TRAY_WIDTH_DP + 48);
        int maxDockWidth = Math.max(dp(260), screenWidth - trayReserved * 2);
        int fixedWidth = dp(12 + 46 + 9 + 1 + 6 + 12);
        int availableAppWidth = Math.max(dp(48), maxDockWidth - fixedWidth);
        int visibleAppWidth = Math.min(appRowWidth, availableAppWidth);

        if (appRow.getChildCount() > 0) {
            HorizontalScrollView scroller = new HorizontalScrollView(this);
            scroller.setHorizontalScrollBarEnabled(false);
            scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);
            scroller.setFillViewport(false);
            scroller.addView(appRow, new FrameLayout.LayoutParams(
                    appRowWidth, ViewGroup.LayoutParams.MATCH_PARENT));
            content.addView(scroller, new LinearLayout.LayoutParams(
                    visibleAppWidth, dp(54)));
        }

        int dockWidth = fixedWidth + visibleAppWidth;
        content.measure(View.MeasureSpec.makeMeasureSpec(dockWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dp(PILL_HEIGHT_DP), View.MeasureSpec.EXACTLY));
        dock.addView(content, new FrameLayout.LayoutParams(
                dockWidth, dp(PILL_HEIGHT_DP), Gravity.CENTER));
        dock.addView(new GlassBorderView(this, dp(PILL_CORNER_RADIUS_DP)),
                new FrameLayout.LayoutParams(dockWidth, dp(PILL_HEIGHT_DP)));
        return dock;
    }

    private View buildDockAppItem(AppEntry app, boolean isPinned) {
        String packageName = app.resolveInfo.activityInfo.packageName;
        boolean isRunning = activeBackgroundPackages.contains(packageName);

        FrameLayout slot = new FrameLayout(this);
        slot.setContentDescription(app.label);
        slot.setTooltipText(app.label);
        slot.setOnHoverListener(this::handleHover);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.loadIcon(this));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setPadding(dp(3), dp(3), dp(3), dp(3));
        icon.setBackground(roundBackground(0x18FFFFFF, dp(12)));
        icon.setClipToOutline(true);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                dp(44), dp(44), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        iconParams.topMargin = dp(2);
        slot.addView(icon, iconParams);

        if (isRunning) {
            View dot = new View(this);
            float d = getResources().getDisplayMetrics().density;
            int dotSize = Math.max(4, Math.round(3.5f * d));
            dot.setBackground(roundBackground(lightTheme ? 0x6B202734 : 0x88FFFFFF, dotSize));
            FrameLayout.LayoutParams dotParams = new FrameLayout.LayoutParams(
                    dotSize, dotSize, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            dotParams.bottomMargin = dp(2);
            slot.addView(dot, dotParams);
        }

        slot.setOnClickListener(view -> {
            if (isRunning) {
                resumeOrLaunchApp(app, view);
            } else {
                pressAndLaunch(view, app);
            }
        });
        slot.setOnLongClickListener(view -> {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            showDockIconMenu(app, isPinned, view);
            return true;
        });
        slot.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0) {
                showDockIconMenu(app, isPinned, v);
                return true;
            }
            return false;
        });
        return slot;
    }

    private void showDockIconMenu(AppEntry app, boolean isPinned, View anchor) {
        if (dockView == null || rootView == null) {
            return;
        }
        String packageName = app.resolveInfo.activityInfo.packageName;
        boolean isRunning = activeBackgroundPackages.contains(packageName);
        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        anchor.getLocationOnScreen(loc);
        rootView.getLocationOnScreen(rootLoc);

        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        labels.add("Otwórz");
        actions.add(() -> resumeOrLaunchApp(app, anchor));
        labels.add("Otwórz w oknie");
        actions.add(() -> launchApp(app, anchor, windowBoundsAt(loc[0] - rootLoc[0], loc[1] - rootLoc[1]), true));
        labels.add(isPinned ? "Odepnij z docka" : "Przypnij do docka");
        actions.add(() -> togglePinnedPackage(packageName));
        if (isRunning) {
            labels.add("Zamknij aplikację");
            actions.add(() -> closeRunningApp(packageName, app.label));
        } else if (!isPinned) {
            labels.add("Usuń z docka");
            actions.add(() -> {
                recentRunningPackages.remove(packageName);
                activeBackgroundPackages.remove(packageName);
                dismissedRecentTimestamps.put(packageName, System.currentTimeMillis());
                saveRecentRunningPackages();
                refreshDock();
            });
        }

        float anchorCenterX = loc[0] - rootLoc[0] + anchor.getWidth() / 2f;
        int[] dockLoc = new int[2];
        dockView.getLocationOnScreen(dockLoc);
        float dockTopY = dockLoc[1] - rootLoc[1];
        showContextMenuPositioned(anchorCenterX, dockTopY - dp(10),
                buildAppPreviewCard(app, isRunning), null, null, true,
                labels.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    private void showAppMenuContextMenu(AppEntry app, View anchor) {
        if (rootView == null) {
            return;
        }
        String packageName = app.resolveInfo.activityInfo.packageName;
        boolean isRunning = activeBackgroundPackages.contains(packageName);
        boolean onDesktop = isAppOnDesktop(packageName);
        boolean isPinned = pinnedPackages.contains(packageName);

        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();

        labels.add("Otwórz");
        actions.add(() -> {
            closeStartMenu();
            launchApp(app, anchor);
        });

        labels.add("Otwórz w oknie");
        actions.add(() -> {
            int[] loc = new int[2];
            int[] rootLoc = new int[2];
            anchor.getLocationOnScreen(loc);
            rootView.getLocationOnScreen(rootLoc);
            int centerX = loc[0] - rootLoc[0] + anchor.getWidth() / 2;
            int centerY = loc[1] - rootLoc[1] + anchor.getHeight() / 2;
            Rect bounds = windowBoundsAt(centerX, centerY);
            closeStartMenu();
            launchApp(app, anchor, bounds, true);
        });

        labels.add(onDesktop ? "Usuń z pulpitu" : "Dodaj na pulpit");
        actions.add(() -> {
            toggleAppOnDesktop(app);
            closeStartMenu();
        });

        labels.add(isPinned ? "Odepnij z docka" : "Przypnij do docka");
        actions.add(() -> togglePinnedPackage(packageName));

        labels.add("Informacje o aplikacji");
        actions.add(() -> {
            closeStartMenu();
            try {
                Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + packageName));
                details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(details);
            } catch (Exception exception) {
                Toast.makeText(this, "Nie można otworzyć informacji o aplikacji",
                        Toast.LENGTH_SHORT).show();
            }
        });

        if (isRunning) {
            labels.add("Zamknij aplikację");
            actions.add(() -> closeRunningApp(packageName, app.label));
        }

        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        anchor.getLocationOnScreen(loc);
        rootView.getLocationOnScreen(rootLoc);
        float x = loc[0] - rootLoc[0] + anchor.getWidth() - dp(264) - dp(12);
        float y = loc[1] - rootLoc[1];
        showContextMenuWithPreview(x, y, buildAppPreviewCard(app, isRunning), app.label, null,
                labels.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    private BlurView buildTray() {
        BlurView tray = createGlassSurface(PILL_BLUR_RADIUS, dp(PILL_CORNER_RADIUS_DP), glassTint);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER);
        content.setPadding(dp(15), dp(6), dp(18), dp(6));

        FrameLayout wifiButton = glyphButton(new WifiGlyphView(this), "Wi-Fi settings");
        wifiButton.setOnClickListener(view -> {
            try {
                startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            } catch (Exception ignored) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        LinearLayout.LayoutParams wifiParams = new LinearLayout.LayoutParams(
            dp(TRAY_ICON_TILE_DP), dp(TRAY_ICON_TILE_DP));
        wifiParams.rightMargin = dp(10);
        content.addView(wifiButton, wifiParams);

        View divider = new View(this);
        divider.setBackgroundColor(0x36FFFFFF);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(dp(1), dp(34));
        dividerParams.rightMargin = dp(13);
        content.addView(divider, dividerParams);

        batteryGlyph = new BatteryGlyphView(this);
        LinearLayout battery = new LinearLayout(this);
        battery.setOrientation(LinearLayout.HORIZONTAL);
        battery.setGravity(Gravity.CENTER);
        battery.addView(batteryGlyph, new LinearLayout.LayoutParams(dp(26), dp(18)));
        batteryView = new TextView(this);
        batteryView.setText("--%");
        batteryView.setTextColor(textColor);
        batteryView.setTextSize(14);
        batteryView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        batteryView.setIncludeFontPadding(false);
        LinearLayout.LayoutParams batteryTextParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        batteryTextParams.leftMargin = dp(6);
        battery.addView(batteryView, batteryTextParams);
        LinearLayout.LayoutParams batteryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(46));
        batteryParams.rightMargin = dp(14);
        content.addView(battery, batteryParams);

        LinearLayout clockColumn = new LinearLayout(this);
        clockColumn.setOrientation(LinearLayout.VERTICAL);
        clockColumn.setGravity(Gravity.CENTER);

        clockView = new TextView(this);
        clockView.setTextColor(textColor);
        clockView.setTextSize(15);
        clockView.setGravity(Gravity.CENTER);
        clockView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockView.setIncludeFontPadding(false);
        clockView.setSingleLine(true);
        clockColumn.addView(clockView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        clockDateView = new TextView(this);
        clockDateView.setTextColor(mutedColor);
        clockDateView.setTextSize(11);
        clockDateView.setGravity(Gravity.CENTER);
        clockDateView.setIncludeFontPadding(false);
        clockDateView.setSingleLine(true);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.topMargin = dp(2);
        clockColumn.addView(clockDateView, dateParams);

        content.addView(clockColumn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)));

        content.measure(View.MeasureSpec.UNSPECIFIED,
                View.MeasureSpec.makeMeasureSpec(dp(PILL_HEIGHT_DP), View.MeasureSpec.EXACTLY));
        int trayWidth = Math.max(dp(TRAY_WIDTH_DP), content.getMeasuredWidth());
        tray.addView(content, new FrameLayout.LayoutParams(
                trayWidth, dp(PILL_HEIGHT_DP), Gravity.CENTER));
        tray.addView(new GlassBorderView(this, dp(PILL_CORNER_RADIUS_DP)),
                new FrameLayout.LayoutParams(trayWidth, dp(PILL_HEIGHT_DP)));
        return tray;
    }

    private FrameLayout glyphButton(View glyph, String description) {
        FrameLayout button = new FrameLayout(this);
        button.setContentDescription(description);
        button.setTooltipText(description);
        button.setBackground(roundBackground(0x18FFFFFF, dp(14)));
        button.setOnHoverListener(this::handleHover);
        button.addView(glyph, new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER));
        return button;
    }

    private BlurView buildStartMenu() {
        BlurView drawer = createGlassSurface(34f, dp(30), glassTint);
        drawer.setVisibility(View.GONE);
        drawer.setClickable(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(16), dp(18), dp(14));

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Applications");
        title.setTextColor(textColor);
        title.setTextSize(18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.addView(title, new LinearLayout.LayoutParams(0, dp(32), 1f));
        TextView countView = new TextView(this);
        countView.setText(String.valueOf(apps.size()));
        countView.setTextColor(mutedColor);
        countView.setTextSize(12);
        appsCountView = countView;
        heading.addView(countView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        content.addView(heading);

        LinearLayout appTabs = new LinearLayout(this);
        appTabs.setOrientation(LinearLayout.HORIZONTAL);
        appTabs.setPadding(dp(3), dp(3), dp(3), dp(3));
        appTabs.setBackground(roundBackground(lightTheme ? 0x24FFFFFF : 0x24101624, dp(13)));
        allAppsTab = createAppTab("All", false);
        gboxAppsTab = createAppTab("GBox", true);
        appTabs.addView(allAppsTab, new LinearLayout.LayoutParams(0, dp(34), 1f));
        appTabs.addView(gboxAppsTab, new LinearLayout.LayoutParams(0, dp(34), 1f));
        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        tabParams.topMargin = dp(8);
        content.addView(appTabs, tabParams);

        searchField = new EditText(this);
        searchField.setSingleLine(true);
        searchField.setTextSize(14);
        searchField.setTextColor(textColor);
        searchField.setHintTextColor(mutedColor);
        searchField.setHint("Search apps");
        searchField.setPadding(dp(14), 0, dp(14), 0);
        searchField.setBackground(roundBackground(0x22FFFFFF, dp(14)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        searchParams.topMargin = dp(10);
        searchParams.bottomMargin = dp(12);
        content.addView(searchField, searchParams);

        View settingsTile = buildSettingsTile();
        LinearLayout.LayoutParams settingsTileParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(58));
        settingsTileParams.bottomMargin = dp(8);
        content.addView(settingsTile, settingsTileParams);

        LinearLayout quickActions = buildStartMenuQuickActions();
        LinearLayout.LayoutParams quickParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(38));
        quickParams.bottomMargin = dp(8);
        content.addView(quickActions, quickParams);

        ListView list = new ListView(this);
        list.setDivider(new ColorDrawable(0x24FFFFFF));
        list.setDividerHeight(dp(1));
        list.setSelector(new ColorDrawable(Color.TRANSPARENT));
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setVerticalScrollBarEnabled(false);
        gboxEmptyView = new TextView(this);
        gboxEmptyView.setText("GBox does not expose virtual apps to Android. Open GBox to launch them.");
        gboxEmptyView.setTextColor(mutedColor);
        gboxEmptyView.setTextSize(13);
        gboxEmptyView.setGravity(Gravity.CENTER);
        gboxEmptyView.setPadding(dp(22), dp(12), dp(22), dp(12));
        content.addView(gboxEmptyView, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        list.setEmptyView(gboxEmptyView);
        appAdapter = new ArrayAdapter<AppEntry>(this, android.R.layout.simple_list_item_1, filteredApps) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row;
                ImageView icon;
                TextView label;
                if (convertView instanceof LinearLayout && ((LinearLayout) convertView).getChildCount() >= 2) {
                    row = (LinearLayout) convertView;
                    icon = (ImageView) row.getChildAt(0);
                    label = (TextView) row.getChildAt(1);
                } else {
                    row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(8), dp(4), dp(8), dp(4));
                    row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
                    row.setBackground(new RippleDrawable(
                            ColorStateList.valueOf(lightTheme ? 0x26000000 : 0x2EFFFFFF),
                            roundBackground(Color.TRANSPARENT, dp(12)),
                            roundBackground(Color.WHITE, dp(12))));
                    icon = new ImageView(MainActivity.this);
                    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    icon.setPadding(dp(3), dp(3), dp(3), dp(3));
                    icon.setBackground(roundBackground(0x26FFFFFF, dp(11)));
                    icon.setClipToOutline(true);
                    row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
                    label = new TextView(MainActivity.this);
                    label.setTextColor(textColor);
                    label.setTextSize(14);
                    label.setMaxLines(1);
                    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                    labelParams.leftMargin = dp(12);
                    row.addView(label, labelParams);

                    row.setOnHoverListener(MainActivity.this::handleHover);
                }
                AppEntry app = getItem(position);
                String packageName = app.resolveInfo.activityInfo.packageName;
                icon.setImageDrawable(app.loadIcon(MainActivity.this));
                label.setText(app.label);
                row.setContentDescription(app.label);
                row.setOnClickListener(v -> {
                    closeStartMenu();
                    launchApp(app, v);
                });
                final float[] touchDownX = new float[1];
                final float[] touchDownY = new float[1];
                final boolean[] longPressActive = new boolean[1];
                final boolean[] dragStarted = new boolean[1];
                final int touchSlop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
                row.setOnLongClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    longPressActive[0] = true;
                    dragStarted[0] = false;
                    if (v.getParent() != null) {
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    showAppMenuContextMenu(app, v);
                    return true;
                });
                row.setOnTouchListener((v, event) -> {
                    switch (event.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            touchDownX[0] = event.getRawX();
                            touchDownY[0] = event.getRawY();
                            longPressActive[0] = false;
                            dragStarted[0] = false;
                            break;
                        case MotionEvent.ACTION_MOVE:
                            if (longPressActive[0] && !dragStarted[0]) {
                                float dx = event.getRawX() - touchDownX[0];
                                float dy = event.getRawY() - touchDownY[0];
                                if (dx * dx + dy * dy > (float) touchSlop * touchSlop) {
                                    dragStarted[0] = true;
                                    dismissContextMenu();
                                    ClipData dragData = ClipData.newPlainText(
                                            app.label, packageName);
                                    return v.startDragAndDrop(
                                            dragData, new View.DragShadowBuilder(v), app, 0);
                                }
                            }
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            longPressActive[0] = false;
                            if (v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(false);
                            }
                            break;
                    }
                    return false;
                });
                return row;
            }
        };
        list.setAdapter(appAdapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            AppEntry app = filteredApps.get(position);
            closeStartMenu();
            launchApp(app, view);
        });
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        searchField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int addedCount) {
                refreshAppFilter(text.toString());
            }

            @Override
            public void afterTextChanged(Editable text) {
            }
        });
        searchField.setOnKeyListener((view, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN
                    && !filteredApps.isEmpty()) {
                AppEntry app = filteredApps.get(0);
                closeStartMenu();
                launchApp(app, searchField);
                return true;
            }
            return false;
        });

        drawer.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(drawer, dp(30));
        return drawer;
    }

    private View buildSettingsTile() {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(10), dp(6), dp(12), dp(6));
        tile.setBackground(roundBackground(lightTheme ? 0x22FFFFFF : 0x22FFFFFF, dp(14)));
        tile.setOnHoverListener(this::handleHover);
        SettingsGlyphView glyph = new SettingsGlyphView(this);
        tile.addView(glyph, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(11), 0, 0, 0);
        TextView title = new TextView(this);
        title.setText("Desk Settings");
        title.setTextColor(textColor);
        title.setTextSize(14);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        labels.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("Theme and wallpaper");
        subtitle.setTextColor(mutedColor);
        subtitle.setTextSize(11);
        labels.addView(subtitle);
        tile.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(mutedColor);
        arrow.setTextSize(24);
        tile.addView(arrow);
        tile.setOnClickListener(view -> showSettingsPanel());
        return tile;
    }

    private TextView createAppTab(String label, boolean gboxTab) {
        TextView tab = new TextView(this);
        tab.setText(label);
        tab.setTextColor(textColor);
        tab.setTextSize(12);
        tab.setGravity(Gravity.CENTER);
        tab.setOnClickListener(view -> {
            gboxOnly = gboxTab;
            refreshAppFilter(searchField.getText().toString());
        });
        return tab;
    }

    private void refreshAppFilter(String queryText) {
        String query = queryText.trim().toLowerCase(Locale.ROOT);
        filteredApps.clear();
        for (AppEntry app : apps) {
            String packageName = app.resolveInfo.activityInfo.packageName;
            if (hiddenPackages.contains(packageName)) {
                continue;
            }
            if (gboxOnly && !isGboxVisibleApp(app)) {
                continue;
            }
            if (app.label.toLowerCase(Locale.ROOT).contains(query)) {
                filteredApps.add(app);
            }
        }
        if (appAdapter != null) {
            appAdapter.notifyDataSetChanged();
        }
        if (appsCountView != null) {
            appsCountView.setText(String.valueOf(filteredApps.size()));
        }
        updateAppTabs();
        if (gboxEmptyView != null) {
            gboxEmptyView.setVisibility(gboxOnly && filteredApps.isEmpty()
                    ? View.VISIBLE : View.GONE);
        }
    }

    private boolean isGboxVisibleApp(AppEntry app) {
        String packageName = app.resolveInfo.activityInfo.packageName.toLowerCase(Locale.ROOT);
        return packageName.equals("com.gbox.android")
                || packageName.startsWith("com.gbox.")
                || packageName.contains(".gbox.")
                || app.label.toLowerCase(Locale.ROOT).contains("gbox");
    }

    private void updateAppTabs() {
        if (allAppsTab == null || gboxAppsTab == null) {
            return;
        }
        allAppsTab.setBackground(roundBackground(!gboxOnly
                ? (lightTheme ? 0xDFFFFFFF : 0x365D7E9C) : Color.TRANSPARENT, dp(10)));
        gboxAppsTab.setBackground(roundBackground(gboxOnly
                ? (lightTheme ? 0xDFFFFFFF : 0x365D7E9C) : Color.TRANSPARENT, dp(10)));
    }

    private View buildDesktopWidgets() {
        desktopClockTime = null;
        desktopClockDate = null;
        desktopCalendarDate = null;
        LinearLayout widgets = new LinearLayout(this);
        widgets.setOrientation(LinearLayout.VERTICAL);
        if (showClockWidget) {
            widgets.addView(buildClockWidget(), new LinearLayout.LayoutParams(dp(240), dp(116)));
        }
        if (showCalendarWidget) {
            BlurView calendar = buildCalendarWidget();
            LinearLayout.LayoutParams calendarParams = new LinearLayout.LayoutParams(dp(190), dp(82));
            calendarParams.topMargin = dp(showClockWidget ? 12 : 0);
            widgets.addView(calendar, calendarParams);
        }
        return widgets;
    }

    private void refreshDesktopWidgets() {
        if (rootView == null || desktopWidgetsView == null) {
            return;
        }
        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) desktopWidgetsView.getLayoutParams();
        int index = rootView.indexOfChild(desktopWidgetsView);
        rootView.removeView(desktopWidgetsView);
        desktopWidgetsView = buildDesktopWidgets();
        rootView.addView(desktopWidgetsView, index, params);
        nudgeIconsOffWidgets();
        handler.post(clockUpdater);
    }

    private BlurView buildClockWidget() {
        BlurView widget = createGlassSurface(24f, dp(18), glassTint);
        widget.setElevation(dp(4));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(18), dp(12), dp(18), dp(10));
        TextView label = new TextView(this);
        label.setText("DESK · CLOCK");
        label.setTextColor(mutedColor);
        label.setTextSize(10);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(label);
        desktopClockTime = new TextView(this);
        desktopClockTime.setTextColor(textColor);
        desktopClockTime.setTextSize(31);
        desktopClockTime.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        content.addView(desktopClockTime);
        desktopClockDate = new TextView(this);
        desktopClockDate.setTextColor(mutedColor);
        desktopClockDate.setTextSize(12);
        content.addView(desktopClockDate);
        widget.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(widget, dp(18));
        return widget;
    }

    private BlurView buildCalendarWidget() {
        BlurView widget = createGlassSurface(22f, dp(16), glassTint);
        widget.setElevation(dp(4));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(16), dp(9), dp(16), dp(8));
        TextView label = new TextView(this);
        label.setText("TODAY");
        label.setTextColor(mutedColor);
        label.setTextSize(10);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(label);
        desktopCalendarDate = new TextView(this);
        desktopCalendarDate.setTextColor(textColor);
        desktopCalendarDate.setTextSize(14);
        desktopCalendarDate.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(desktopCalendarDate);
        widget.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(widget, dp(16));
        return widget;
    }

    private BlurView buildSettingsPanel() {
        BlurView panel = createGlassSurface(34f, dp(30), glassTint);
        panel.setVisibility(View.GONE);
        panel.setClickable(true);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(18));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = settingsAction("‹", "Back");
        back.setTextSize(27);
        back.setOnClickListener(view -> closeSettingsPanel());
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView heading = new TextView(this);
        heading.setText("Desk Settings");
        heading.setTextColor(textColor);
        heading.setTextSize(18);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(0, dp(42), 1f);
        headingParams.leftMargin = dp(8);
        header.addView(heading, headingParams);
        content.addView(header);

        content.addView(sectionLabel("Appearance"), sectionParams());
        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        themeRow.setBackground(roundBackground(lightTheme ? 0x24FFFFFF : 0x25101624, dp(16)));
        themeRow.addView(themeOption("Light", true), new LinearLayout.LayoutParams(0, dp(42), 1f));
        themeRow.addView(themeOption("Dark", false), new LinearLayout.LayoutParams(0, dp(42), 1f));
        content.addView(themeRow);

        content.addView(sectionLabel("Desk widgets"), sectionParams());
        content.addView(widgetToggle("Clock widget", PREF_CLOCK_WIDGET, showClockWidget));
        content.addView(widgetToggle("Calendar widget", PREF_CALENDAR_WIDGET, showCalendarWidget));

        TextView manageApps = settingsAction("Manage applications", "Hide apps and pin dock shortcuts");
        manageApps.setGravity(Gravity.CENTER_VERTICAL);
        manageApps.setTextSize(14);
        manageApps.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams manageAppsParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        manageAppsParams.topMargin = dp(10);
        content.addView(manageApps, manageAppsParams);
        manageApps.setOnClickListener(view -> showAppManagerPanel());

        content.addView(sectionLabel("Wallpaper library"), sectionParams());
        TextView photoButton = settingsAction("Choose a photo…", "Choose photo from gallery");
        photoButton.setGravity(Gravity.CENTER_VERTICAL);
        photoButton.setTextSize(14);
        photoButton.setPadding(dp(14), 0, dp(14), 0);
        photoButton.setBackground(roundBackground(lightTheme ? 0x28FFFFFF : 0x24FFFFFF, dp(13)));
        photoButton.setOnClickListener(view -> choosePhoto());
        content.addView(photoButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));

        wallpaperStatus = new TextView(this);
        wallpaperStatus.setText("Inspired palettes · images download on demand");
        wallpaperStatus.setTextColor(mutedColor);
        wallpaperStatus.setTextSize(11);
        wallpaperStatus.setMaxLines(2);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(7);
        statusParams.bottomMargin = dp(5);
        content.addView(wallpaperStatus, statusParams);

        for (DeskWallpaperStore.Preset preset : DeskWallpaperStore.presets()) {
            content.addView(wallpaperRow(preset), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));
        }

        TextView attribution = new TextView(this);
        attribution.setText("Open images from Unsplash · cached on this device");
        attribution.setTextColor(mutedColor);
        attribution.setTextSize(10);
        attribution.setPadding(dp(3), dp(8), dp(3), dp(4));
        content.addView(attribution);

        scrollView.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(scrollView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(panel, dp(30));
        return panel;
    }

    private CheckBox widgetToggle(String label, String preference, boolean checked) {
        CheckBox toggle = new CheckBox(this);
        toggle.setText(label);
        toggle.setTextColor(textColor);
        toggle.setTextSize(14);
        toggle.setButtonTintList(android.content.res.ColorStateList.valueOf(
                lightTheme ? Color.rgb(55, 111, 150) : Color.rgb(111, 190, 220)));
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener((button, enabled) -> {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                    .putBoolean(preference, enabled).apply();
            if (PREF_CLOCK_WIDGET.equals(preference)) {
                showClockWidget = enabled;
            } else {
                showCalendarWidget = enabled;
            }
            refreshDesktopWidgets();
        });
        return toggle;
    }

    private BlurView buildAppManagerPanel() {
        BlurView panel = createGlassSurface(34f, dp(30), glassTint);
        panel.setVisibility(View.GONE);
        panel.setClickable(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = settingsAction("‹", "Back to Desk Settings");
        back.setTextSize(27);
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        back.setOnClickListener(view -> closeAppManagerPanel());
        TextView title = new TextView(this);
        title.setText("Manage applications");
        title.setTextColor(textColor);
        title.setTextSize(18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, dp(42), 1f);
        titleParams.leftMargin = dp(8);
        header.addView(title, titleParams);
        content.addView(header);

        appManagerStatus = new TextView(this);
        appManagerStatus.setText("Hidden apps stay installed. Pin as many shortcuts as you like – the dock scrolls when full.");
        appManagerStatus.setTextColor(mutedColor);
        appManagerStatus.setTextSize(11);
        appManagerStatus.setMaxLines(2);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(6);
        statusParams.bottomMargin = dp(10);
        content.addView(appManagerStatus, statusParams);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        appManagerRows = new LinearLayout(this);
        appManagerRows.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(appManagerRows, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(panel, dp(30));
        rebuildAppManagerRows();
        return panel;
    }

    private void rebuildAppManagerRows() {
        if (appManagerRows == null) {
            return;
        }
        appManagerRows.removeAllViews();
        for (AppEntry app : apps) {
            String packageName = app.resolveInfo.activityInfo.packageName;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(7), dp(5), dp(7), dp(5));
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(app.loadIcon(this));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setBackground(roundBackground(0x26FFFFFF, dp(10)));
            icon.setClipToOutline(true);
            row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));

            TextView label = new TextView(this);
            label.setText(app.label);
            label.setTextColor(textColor);
            label.setTextSize(12);
            label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, dp(44), 1f);
            labelParams.leftMargin = dp(9);
            row.addView(label, labelParams);

            TextView hide = managerAction(hiddenPackages.contains(packageName) ? "Show" : "Hide");
            hide.setOnClickListener(view -> {
                if (hiddenPackages.contains(packageName)) {
                    hiddenPackages.remove(packageName);
                } else {
                    hiddenPackages.add(packageName);
                    pinnedPackages.remove(packageName);
                }
                savePackagePreferences();
                refreshAppFilter(searchField == null ? "" : searchField.getText().toString());
                refreshDock();
                rebuildAppManagerRows();
            });
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(dp(46), dp(36));
            actionParams.leftMargin = dp(4);
            row.addView(hide, actionParams);

            TextView pin = managerAction(pinnedPackages.contains(packageName) ? "Pinned" : "Pin");
            pin.setOnClickListener(view -> togglePinnedPackage(packageName));
            LinearLayout.LayoutParams pinParams = new LinearLayout.LayoutParams(dp(52), dp(36));
            pinParams.leftMargin = dp(4);
            row.addView(pin, pinParams);

            boolean onDesktop = isAppOnDesktop(packageName);
            TextView desktop = managerAction(onDesktop ? "Pulpit ✓" : "+ Pulpit");
            if (onDesktop) {
                desktop.setBackground(roundBackground(0x3335C8B3, dp(11)));
                desktop.setTextColor(Color.rgb(53, 200, 179));
            }
            desktop.setOnClickListener(view -> {
                toggleAppOnDesktop(app);
                rebuildAppManagerRows();
            });
            LinearLayout.LayoutParams deskParams = new LinearLayout.LayoutParams(dp(62), dp(36));
            deskParams.leftMargin = dp(4);
            row.addView(desktop, deskParams);
            appManagerRows.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        }
    }

    private TextView managerAction(String label) {
        TextView action = new TextView(this);
        action.setText(label);
        action.setTextColor(textColor);
        action.setTextSize(10);
        action.setGravity(Gravity.CENTER);
        action.setBackground(roundBackground(lightTheme ? 0x2AFFFFFF : 0x28FFFFFF, dp(11)));
        action.setOnHoverListener(this::handleHover);
        return action;
    }

    private void togglePinnedPackage(String packageName) {
        if (pinnedPackages.contains(packageName)) {
            pinnedPackages.remove(packageName);
        } else if (!hiddenPackages.contains(packageName)) {
            pinnedPackages.add(packageName);
        }
        savePackagePreferences();
        refreshDock();
        rebuildAppManagerRows();
    }

    private void refreshDock() {
        if (rootView == null || dockView == null) {
            return;
        }
        int childIndex = rootView.indexOfChild(dockView);
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) dockView.getLayoutParams();
        layoutParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        rootView.removeView(dockView);
        dockView = buildDock();
        rootView.addView(dockView, childIndex, layoutParams);
    }

    private void loadRecentRunningPackages() {
        recentRunningPackages.clear();
        activeBackgroundPackages.clear();
        String encoded = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(PREF_RECENT_PACKAGES, "");
        if (!encoded.isEmpty()) {
            for (String pkg : encoded.split(",")) {
                String clean = pkg.trim();
                if (!clean.isEmpty() && !clean.equals(getPackageName())
                        && !recentRunningPackages.contains(clean)) {
                    recentRunningPackages.add(clean);
                    activeBackgroundPackages.add(clean);
                }
            }
        }
    }

    private void saveRecentRunningPackages() {
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String pkg : recentRunningPackages) {
            if (count >= 12) {
                break;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(pkg);
            count++;
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putString(PREF_RECENT_PACKAGES, sb.toString()).apply();
    }

    private void recordRunningApp(String packageName) {
        if (packageName == null || packageName.isEmpty()
                || packageName.equals(getPackageName())
                || packageName.equals("com.android.systemui")) {
            return;
        }
        recentRunningPackages.remove(packageName);
        recentRunningPackages.add(0, packageName);
        while (recentRunningPackages.size() > 12) {
            recentRunningPackages.remove(recentRunningPackages.size() - 1);
        }
        activeBackgroundPackages.add(packageName);
        lastUsedTimestamps.put(packageName, System.currentTimeMillis());
        saveRecentRunningPackages();
    }

    private void closeRunningApp(String packageName, String label) {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                am.killBackgroundProcesses(packageName);
            }
        } catch (Exception exception) {
            Log.w(TAG, "killBackgroundProcesses failed for " + packageName, exception);
        }
        activeBackgroundPackages.remove(packageName);
        recentRunningPackages.remove(packageName);
        dismissedRecentTimestamps.put(packageName, System.currentTimeMillis());
        saveRecentRunningPackages();
        refreshDock();
        Toast.makeText(this, "Zamknięto „" + label + "”", Toast.LENGTH_SHORT).show();
    }

    private boolean hasUsageStatsPermission() {
        try {
            AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) {
                return false;
            }
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void syncRecentAppsFromUsageStats() {
        if (!hasUsageStatsPermission()) {
            return;
        }
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            if (usm == null) {
                return;
            }
            long now = System.currentTimeMillis();
            long windowStart = now - 12L * 60L * 60L * 1000L;
            List<UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, windowStart, now);
            if (stats == null || stats.isEmpty()) {
                return;
            }
            ArrayList<UsageStats> recent = new ArrayList<>();
            for (UsageStats stat : stats) {
                String pkg = stat.getPackageName();
                long lastUsed = stat.getLastTimeUsed();
                Long dismissedAt = pkg != null ? dismissedRecentTimestamps.get(pkg) : null;
                if (lastUsed < windowStart
                        || (dismissedAt != null && lastUsed <= dismissedAt)
                        || pkg == null
                        || pkg.equals(getPackageName())
                        || pkg.equals("com.android.systemui")
                        || hiddenPackages.contains(pkg)) {
                    continue;
                }
                if (findApp(pkg) != null) {
                    recent.add(stat);
                }
            }
            Collections.sort(recent, (a, b) -> Long.compare(b.getLastTimeUsed(), a.getLastTimeUsed()));
            for (int i = Math.min(recent.size(), 10) - 1; i >= 0; i--) {
                UsageStats stat = recent.get(i);
                String pkg = stat.getPackageName();
                recentRunningPackages.remove(pkg);
                recentRunningPackages.add(0, pkg);
                activeBackgroundPackages.add(pkg);
                lastUsedTimestamps.put(pkg, stat.getLastTimeUsed());
            }
            while (recentRunningPackages.size() > 12) {
                recentRunningPackages.remove(recentRunningPackages.size() - 1);
            }
            saveRecentRunningPackages();
        } catch (Exception exception) {
            Log.w(TAG, "UsageStats sync failed", exception);
        }
    }

    private ArrayList<AppEntry> getUnpinnedRunningApps(int pinnedCount) {
        ArrayList<AppEntry> result = new ArrayList<>();
        int screenWidth = rootView != null && rootView.getWidth() > 0
                ? rootView.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int trayReserved = dp(TRAY_WIDTH_DP + 48);
        int maxDockWidth = Math.max(dp(260), screenWidth - trayReserved * 2);
        int baseWidth = dp(86) + pinnedCount * dp(48);
        int maxByWidth = Math.max(0, (maxDockWidth - baseWidth - dp(16)) / dp(48));
        int limit = Math.min(MAX_DOCK_RECENT_APPS, Math.max(1, maxByWidth));
        if (screenWidth < dp(720)) {
            limit = Math.min(2, MAX_DOCK_RECENT_APPS);
        }
        for (String pkg : recentRunningPackages) {
            if (result.size() >= limit) {
                break;
            }
            if (pinnedPackages.contains(pkg) || hiddenPackages.contains(pkg)) {
                continue;
            }
            AppEntry app = findApp(pkg);
            if (app != null) {
                result.add(app);
            }
        }
        return result;
    }

    private void resumeOrLaunchApp(AppEntry app, View source) {
        String pkg = app.resolveInfo.activityInfo.packageName;
        recordRunningApp(pkg);
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(new ComponentName(pkg, app.resolveInfo.activityInfo.name));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        lastLaunchSource = source;
        pendingExternalLaunch = true;
        if (rootView != null) {
            rootView.animate().cancel();
            rootView.animate().alpha(0.94f).setDuration(140)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
        try {
            startActivity(intent);
        } catch (Exception exception) {
            Log.w(TAG, "Resume launch failed; falling back", exception);
            launchApp(app, source);
        }
    }

    private void showAppManagerPanel() {
        settingsOpen = false;
        settingsView.setVisibility(View.GONE);
        appManagerOpen = true;
        rebuildAppManagerRows();
        appManagerView.setVisibility(View.VISIBLE);
        appManagerView.setAlpha(0f);
        appManagerView.setScaleX(0.94f);
        appManagerView.setScaleY(0.94f);
        appManagerView.setTranslationY(dp(18));
        animateGlassPanel(appManagerView, true);
    }

    private void closeAppManagerPanel() {
        if (!appManagerOpen) {
            return;
        }
        appManagerOpen = false;
        animateGlassPanel(appManagerView, false);
        settingsOpen = true;
        settingsView.setVisibility(View.VISIBLE);
        settingsView.setAlpha(0f);
        settingsView.setScaleX(0.96f);
        settingsView.setScaleY(0.96f);
        animateGlassPanel(settingsView, true);
    }

    private View sectionLabel(String label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(mutedColor);
        view.setTextSize(12);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setPadding(dp(3), 0, 0, dp(8));
        return view;
    }

    private LinearLayout.LayoutParams sectionParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(17);
        return params;
    }

    private TextView settingsAction(String label, String description) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(textColor);
        view.setGravity(Gravity.CENTER);
        view.setContentDescription(description);
        view.setTooltipText(description);
        view.setBackground(roundBackground(lightTheme ? 0x24FFFFFF : 0x20FFFFFF, dp(13)));
        view.setOnHoverListener(this::handleHover);
        return view;
    }

    private View themeOption(String label, boolean lightOption) {
        TextView option = new TextView(this);
        option.setText(label);
        option.setTextColor(textColor);
        option.setTextSize(13);
        option.setGravity(Gravity.CENTER);
        boolean selected = lightTheme == lightOption;
        option.setBackground(roundBackground(selected
                ? (lightTheme ? 0xDFFFFFFF : 0x365D7E9C)
                : Color.TRANSPARENT, dp(12)));
        option.setOnClickListener(view -> selectTheme(lightOption));
        return option;
    }

    private View wallpaperRow(DeskWallpaperStore.Preset preset) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(7), dp(5), dp(11), dp(5));
        row.setBackground(roundBackground(lightTheme ? 0x18FFFFFF : 0x1DFFFFFF, dp(13)));
        row.setOnHoverListener(this::handleHover);

        View swatch = new View(this);
        GradientDrawable swatchBackground = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, preset.swatchColors);
        swatchBackground.setCornerRadius(dp(11));
        swatch.setBackground(swatchBackground);
        row.addView(swatch, new LinearLayout.LayoutParams(dp(46), dp(46)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(11), 0, dp(4), 0);
        TextView title = new TextView(this);
        title.setText(preset.title);
        title.setTextColor(textColor);
        title.setTextSize(13);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        labels.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(preset.subtitle);
        subtitle.setTextColor(mutedColor);
        subtitle.setTextSize(11);
        labels.addView(subtitle);
        row.addView(labels, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView apply = new TextView(this);
        apply.setText("Set");
        apply.setTextColor(textColor);
        apply.setTextSize(12);
        row.addView(apply);
        row.setOnClickListener(view -> selectWallpaper(preset));
        return row;
    }

    private void showSettingsPanel() {
        dismissContextMenu();
        drawerOpen = false;
        drawerView.setVisibility(View.GONE);
        appManagerOpen = false;
        appManagerView.setVisibility(View.GONE);
        appPickerOpen = false;
        appPickerView.setVisibility(View.GONE);
        if (folderOpen) {
            folderOpen = false;
            folderView.setVisibility(View.GONE);
        }
        settingsOpen = true;
        settingsView.setVisibility(View.VISIBLE);
        settingsView.setAlpha(0f);
        settingsView.setScaleX(0.94f);
        settingsView.setScaleY(0.94f);
        settingsView.setTranslationY(dp(18));
        animateGlassPanel(settingsView, true);
    }

    private void closeSettingsPanel() {
        if (!settingsOpen) {
            return;
        }
        settingsOpen = false;
        animateGlassPanel(settingsView, false);
    }

    private void animateGlassPanel(BlurView panel, boolean opening) {
        ArrayList<SpringAnimation> animations = panelSpringAnimations.get(panel);
        if (animations == null) {
            animations = new ArrayList<>();
            panelSpringAnimations.put(panel, animations);
        } else {
            for (SpringAnimation animation : animations) {
                animation.cancel();
            }
            animations.clear();
        }
        float alpha = opening ? 1f : 0f;
        float scale = opening ? 1f : 0.96f;
        float offset = opening ? 0f : dp(14);
        SpringAnimation alphaAnimation = springTo(panel, DynamicAnimation.ALPHA, alpha);
        animations.add(alphaAnimation);
        animations.add(springTo(panel, DynamicAnimation.SCALE_X, scale));
        animations.add(springTo(panel, DynamicAnimation.SCALE_Y, scale));
        animations.add(springTo(panel, DynamicAnimation.TRANSLATION_Y, offset));
        if (!opening) {
            alphaAnimation.addEndListener((animation, canceled, value, velocity) -> {
                if (!canceled) {
                    boolean stillOpen = (panel == settingsView && settingsOpen)
                            || (panel == appManagerView && appManagerOpen)
                            || (panel == appPickerView && appPickerOpen)
                            || (panel == folderView && folderOpen);
                    if (!stillOpen) {
                        panel.setVisibility(View.GONE);
                    }
                }
            });
        }
    }

    private void selectTheme(boolean light) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putBoolean(PREF_LIGHT_THEME, light).apply();
        recreate();
    }

    private void choosePhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, IMAGE_PICK_REQUEST);
    }

    private void selectWallpaper(DeskWallpaperStore.Preset preset) {
        wallpaperStatus.setText("Downloading " + preset.title + "…");
        wallpaperStore.selectPreset(preset, wallpaperListener());
    }

    private DeskWallpaperStore.Listener wallpaperListener() {
        return new DeskWallpaperStore.Listener() {
            @Override
            public void onWallpaperReady(Bitmap bitmap, String title) {
                if (wallpaperView != null) {
                    wallpaperView.setWallpaper(bitmap);
                }
                if (wallpaperStatus != null) {
                    wallpaperStatus.setText("Applied: " + title);
                }
            }

            @Override
            public void onWallpaperError(String message) {
                if (wallpaperStatus != null) {
                    wallpaperStatus.setText(message);
                }
            }
        };
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICK_REQUEST && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            wallpaperStatus.setText("Applying selected photo…");
            wallpaperStore.selectImage(data.getData(), wallpaperListener());
        } else if (requestCode == FILE_PICK_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<Uri> uris = new ArrayList<>();
            desktopStore.extractUrisFromIntent(data, uris);
            if (!uris.isEmpty()) {
                int col = pendingPickCol;
                int row = pendingPickRow;
                pendingPickCol = -1;
                pendingPickRow = -1;
                importUrisToDesktop(uris, data.getType(), col, row, null);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_REQUEST && pendingPermissionUris != null) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            List<Uri> uris = pendingPermissionUris;
            String mime = pendingPermissionMime;
            int col = pendingPermissionCol;
            int row = pendingPermissionRow;
            pendingPermissionUris = null;
            pendingPermissionMime = null;
            pendingPermissionCol = -1;
            pendingPermissionRow = -1;
            if (granted) {
                importUrisToDesktop(uris, mime, col, row, null);
            } else {
                Toast.makeText(this,
                        "Brak uprawnień do odczytu pliku z pamięci.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private BlurView createGlassSurface(float blurRadius, int cornerRadius, int tint) {
        BlurView glass = new BlurView(this);
        glass.setBackground(roundBackground(0x01FFFFFF, cornerRadius));
        glass.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        glass.setClipToOutline(true);
        glass.setElevation(dp(18));
        glass.setupWith(blurTarget)
                .setFrameClearDrawable(new ColorDrawable(Color.TRANSPARENT))
                .setBlurRadius(blurRadius)
                .setBlurAutoUpdate(true)
                .setBlurEnabled(true)
                .setOverlayColor(tint);
        return glass;
    }

    private void addGlassBorder(BlurView surface, int cornerRadius) {
        surface.addView(new GlassBorderView(this, cornerRadius), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private boolean handleHover(View view, android.view.MotionEvent event) {
        if (event.getAction() == android.view.MotionEvent.ACTION_HOVER_ENTER) {
            view.animate().cancel();
            view.animate().scaleX(1.08f).scaleY(1.08f).translationY(-dp(3))
                    .setDuration(150).setInterpolator(new AccelerateInterpolator()).start();
            view.setElevation(dp(8));
        } else if (event.getAction() == android.view.MotionEvent.ACTION_HOVER_EXIT) {
            view.animate().cancel();
            view.animate().scaleX(1f).scaleY(1f).translationY(0f)
                    .setDuration(180).start();
            view.setElevation(0f);
        }
        return false;
    }

    private void pressAndLaunch(View view, AppEntry app) {
        view.animate().cancel();
        view.animate().scaleX(0.92f).scaleY(0.92f).alpha(0.76f)
                .setDuration(120).setInterpolator(new DecelerateInterpolator())
                .start();
        launchApp(app, view);
    }

    private GradientDrawable roundBackground(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    private void launchApp(AppEntry app, View source) {
        launchApp(app, source, defaultLaunchBounds(), false);
    }

    private Rect defaultLaunchBounds() {
        float density = getResources().getDisplayMetrics().density;
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        return new Rect((int) (24 * density), (int) (24 * density),
                Math.max((int) (320 * density), width - (int) (24 * density)),
                Math.max((int) (320 * density), height - (int) (24 * density)));
    }

    private void launchApp(AppEntry app, View source, Rect bounds, boolean windowed) {
        String pkg = app.resolveInfo.activityInfo.packageName;
        recordRunningApp(pkg);
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setComponent(new ComponentName(pkg, app.resolveInfo.activityInfo.name));
        int launchFlags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK;
        if (!windowed) {
            launchFlags |= Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT;
        }
        intent.addFlags(launchFlags);
        lastLaunchSource = source;
        pendingExternalLaunch = true;
        rootView.animate().cancel();
        rootView.animate().alpha(0.94f).setDuration(150)
            .setInterpolator(new DecelerateInterpolator()).start();
        try {
            if (windowed && tryStartHuaweiFreeform(intent)) {
                return;
            }
            ActivityOptions options;
                if (!windowed && source != null && source.getWindowToken() != null
                    && source.getWidth() > 0 && source.getHeight() > 0) {
                options = ActivityOptions.makeClipRevealAnimation(
                        source, 0, 0, source.getWidth(), source.getHeight());
            } else {
                options = ActivityOptions.makeBasic();
            }
            options.setLaunchBounds(bounds);
            startActivity(intent, options.toBundle());
        } catch (Exception exception) {
            Log.w(TAG, "Clip reveal launch failed; using scale-up", exception);
            pendingExternalLaunch = false;
            try {
                pendingExternalLaunch = true;
                if (!windowed && source != null && source.getWindowToken() != null) {
                    ActivityOptions fallback = ActivityOptions.makeScaleUpAnimation(source,
                            0, 0, Math.max(1, source.getWidth()), Math.max(1, source.getHeight()))
                            ;
                    fallback.setLaunchBounds(bounds);
                    startActivity(intent, fallback.toBundle());
                } else {
                    ActivityOptions fallback = ActivityOptions.makeBasic();
                    fallback.setLaunchBounds(bounds);
                    startActivity(intent, fallback.toBundle());
                }
            } catch (Exception ignored) {
                Log.e(TAG, "Could not launch " + app.label, ignored);
                pendingExternalLaunch = false;
                lastLaunchSource = null;
                rootView.animate().alpha(1f).setDuration(180).start();
                resetLaunchSource(source);
            }
        }
    }

    private boolean tryStartHuaweiFreeform(Intent intent) {
        try {
            Class<?> activityManagerEx = Class.forName("com.huawei.android.app.ActivityManagerEx");
            Method startOneStep = activityManagerEx.getMethod(
                    "startActivityOneStep", Context.class, Intent.class, int.class);
            startOneStep.invoke(null, this, intent, 102);
            Log.i(TAG, "Requested Huawei freeform launch for " + intent.getComponent());
            return true;
        } catch (ReflectiveOperationException | LinkageError exception) {
            Log.w(TAG, "Huawei freeform API unavailable; using launch bounds", exception);
            return false;
        }
    }

    private boolean handleDesktopDrag(View view, DragEvent event) {
        Object draggedItem = event.getLocalState();
        if (draggedItem instanceof AppEntry) {
            return handleAppDrag((AppEntry) draggedItem, event);
        }
        return handleExternalFileDrag(event);
    }

    private boolean handleAppDrag(AppEntry app, DragEvent event) {
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                addIconDropHover = false;
                showAddIconDropZone(true, app.label);
                return true;
            case DragEvent.ACTION_DRAG_LOCATION:
            case DragEvent.ACTION_DRAG_ENTERED:
                boolean overAddZone = isOverAddIconDropZone(event.getX(), event.getY());
                if (overAddZone != addIconDropHover) {
                    addIconDropHover = overAddZone;
                    updateAddIconDropZoneStyle(overAddZone, app.label);
                }
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                addIconDropHover = false;
                updateAddIconDropZoneStyle(false, app.label);
                return true;
            case DragEvent.ACTION_DROP:
                boolean dropOnAddZone = isOverAddIconDropZone(event.getX(), event.getY());
                showAddIconDropZone(false, app.label);
                addIconDropHover = false;
                if (isOverLauncherControl(event.getX(), event.getY())) {
                    return false;
                }
                if (dropOnAddZone) {
                    addAppToDesktop(app, -1, -1);
                } else {
                    int[] cell = gridCellFromPoint(event.getX(), event.getY());
                    addAppToDesktop(app, cell[0], cell[1]);
                }
                closeStartMenu();
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                showAddIconDropZone(false, app.label);
                addIconDropHover = false;
                return true;
            default:
                return true;
        }
    }

    private boolean handleExternalFileDrag(DragEvent event) {
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                ClipDescription desc = event.getClipDescription();
                if (desc == null) {
                    return false;
                }
                Log.i(TAG, "External drag started: mimeCount=" + desc.getMimeTypeCount()
                        + " label=" + desc.getLabel());
                fileDropOverlay.setDropActive(false);
                fileDropOverlay.setTargetCell(null);
                fileDropOverlay.setVisibility(View.VISIBLE);
                return true;
            case DragEvent.ACTION_DRAG_ENTERED:
                fileDropOverlay.setVisibility(View.VISIBLE);
                fileDropOverlay.setDropActive(true);
                fileDropOverlay.setTargetCell(cellRectForPoint(event.getX(), event.getY()));
                return true;
            case DragEvent.ACTION_DRAG_LOCATION:
                fileDropOverlay.setDropActive(true);
                fileDropOverlay.setTargetCell(cellRectForPoint(event.getX(), event.getY()));
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                fileDropOverlay.setDropActive(false);
                fileDropOverlay.setTargetCell(null);
                return true;
            case DragEvent.ACTION_DROP:
                fileDropOverlay.setVisibility(View.GONE);
                fileDropOverlay.setDropActive(false);
                fileDropOverlay.setTargetCell(null);
                DragAndDropPermissions permissions = null;
                try {
                    permissions = requestDragAndDropPermissions(event);
                } catch (Exception exception) {
                    Log.w(TAG, "requestDragAndDropPermissions failed", exception);
                }
                final DragAndDropPermissions finalPermissions = permissions;
                Runnable releasePermissions = () -> {
                    if (finalPermissions != null) {
                        try {
                            finalPermissions.release();
                        } catch (Exception ignored) {
                        }
                    }
                };
                ClipData clipData = event.getClipData();
                List<Uri> uris = desktopStore.extractUrisFromClipData(clipData);
                if (uris.isEmpty()) {
                    releasePermissions.run();
                    Toast.makeText(this,
                            "Nie wykryto pliku w upuszczonym elemencie.", Toast.LENGTH_SHORT).show();
                    return false;
                }
                String fallbackMime = firstConcreteMime(clipData != null ? clipData.getDescription() : null);
                int[] cell = gridCellFromPoint(event.getX(), event.getY());
                importUrisToDesktop(uris, fallbackMime, cell[0], cell[1], releasePermissions);
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                fileDropOverlay.setVisibility(View.GONE);
                fileDropOverlay.setDropActive(false);
                fileDropOverlay.setTargetCell(null);
                return true;
            default:
                return true;
        }
    }

    private Rect windowBoundsAt(float x, float y) {
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int windowWidth = Math.min(screenWidth - dp(48), Math.round(screenWidth * 0.52f));
        int windowHeight = Math.min(screenHeight - dp(96), Math.round(screenHeight * 0.66f));
        int[] rootLocation = new int[2];
        rootView.getLocationOnScreen(rootLocation);
        int centerX = rootLocation[0] + Math.round(x);
        int centerY = rootLocation[1] + Math.round(y);
        int left = clamp(centerX - windowWidth / 2, dp(16), screenWidth - windowWidth - dp(16));
        int top = clamp(centerY - windowHeight / 2, dp(36), screenHeight - windowHeight - dp(48));
        return new Rect(left, top, left + windowWidth, top + windowHeight);
    }

    private boolean isOverLauncherControl(float x, float y) {
        return isPointInside(drawerView, x, y)
                || isPointInside(settingsView, x, y)
                || isPointInside(appManagerView, x, y)
                || isPointInside(appPickerView, x, y)
                || isPointInside(dockView, x, y)
                || isPointInside(trayView, x, y);
    }

    private boolean isPointInside(View target, float x, float y) {
        if (target == null || target.getVisibility() != View.VISIBLE) {
            return false;
        }
        Rect bounds = new Rect();
        target.getHitRect(bounds);
        return bounds.contains(Math.round(x), Math.round(y));
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, Math.max(min, max)));
    }

    private void animateLauncherReturn() {
        if (rootView == null || dockView == null || trayView == null) {
            return;
        }
        for (SpringAnimation animation : returnAnimations) {
            animation.cancel();
        }
        returnAnimations.clear();
        rootView.setAlpha(0.72f);
        dockView.setAlpha(0.48f);
        dockView.setScaleX(0.82f);
        dockView.setScaleY(0.82f);
        dockView.setTranslationY(dp(22));
        trayView.setAlpha(0.48f);
        trayView.setScaleX(0.82f);
        trayView.setScaleY(0.82f);
        trayView.setTranslationY(dp(22));
        returnAnimations.add(returnSpringTo(rootView, DynamicAnimation.ALPHA, 1f));
        returnAnimations.add(returnSpringTo(dockView, DynamicAnimation.ALPHA, 1f));
        returnAnimations.add(returnSpringTo(dockView, DynamicAnimation.SCALE_X, 1f));
        returnAnimations.add(returnSpringTo(dockView, DynamicAnimation.SCALE_Y, 1f));
        returnAnimations.add(returnSpringTo(dockView, DynamicAnimation.TRANSLATION_Y, 0f));
        returnAnimations.add(returnSpringTo(trayView, DynamicAnimation.ALPHA, 1f));
        returnAnimations.add(returnSpringTo(trayView, DynamicAnimation.SCALE_X, 1f));
        returnAnimations.add(returnSpringTo(trayView, DynamicAnimation.SCALE_Y, 1f));
        returnAnimations.add(returnSpringTo(trayView, DynamicAnimation.TRANSLATION_Y, 0f));
        resetLaunchSource(lastLaunchSource);
        lastLaunchSource = null;
    }

    private SpringAnimation returnSpringTo(View view, DynamicAnimation.ViewProperty property, float target) {
        SpringForce force = new SpringForce(target)
                .setDampingRatio(0.68f)
                .setStiffness(360f);
        SpringAnimation animation = new SpringAnimation(view, property, target);
        animation.setSpring(force);
        animation.start();
        return animation;
    }

    private void resetLaunchSource(View source) {
        if (source == null || !source.isAttachedToWindow()) {
            return;
        }
        returnAnimations.add(returnSpringTo(source, DynamicAnimation.SCALE_X, 1f));
        returnAnimations.add(returnSpringTo(source, DynamicAnimation.SCALE_Y, 1f));
        returnAnimations.add(returnSpringTo(source, DynamicAnimation.ALPHA, 1f));
    }

    private ArrayList<AppEntry> loadApps() {
        PackageManager packageManager = getPackageManager();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> activities = packageManager.queryIntentActivities(launcherIntent, 0);
        ArrayList<AppEntry> result = new ArrayList<>();
        for (ResolveInfo info : activities) {
            if (info.activityInfo != null) {
                result.add(new AppEntry(info, info.loadLabel(packageManager).toString()));
            }
        }
        Collections.sort(result, (left, right) ->
                left.label.compareToIgnoreCase(right.label));
        return result;
    }

    private AppEntry findApp(String packageName) {
        for (AppEntry app : apps) {
            if (packageName.equals(app.resolveInfo.activityInfo.packageName)) {
                return app;
            }
        }
        return null;
    }

    private Set<String> readPackageSet(String key) {
        String encoded = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString(key, "");
        Set<String> result = new HashSet<>();
        if (!encoded.isEmpty()) {
            Collections.addAll(result, encoded.split(","));
        }
        return result;
    }

    private void savePackagePreferences() {
        StringBuilder hidden = new StringBuilder();
        for (String packageName : hiddenPackages) {
            if (hidden.length() > 0) {
                hidden.append(',');
            }
            hidden.append(packageName);
        }
        StringBuilder pinned = new StringBuilder();
        for (String packageName : pinnedPackages) {
            if (pinned.length() > 0) {
                pinned.append(',');
            }
            pinned.append(packageName);
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putString(PREF_HIDDEN_PACKAGES, hidden.toString())
                .putString(PREF_PINNED_PACKAGES, pinned.toString())
                .apply();
    }

    private final class WallpaperView extends View {
        private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ribbonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path ribbon = new Path();
        private Bitmap selectedWallpaper;

        WallpaperView(Context context) {
            super(context);
        }

        void setWallpaper(Bitmap bitmap) {
            selectedWallpaper = bitmap;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
                if (selectedWallpaper != null) {
                float scale = Math.max(width / selectedWallpaper.getWidth(),
                    height / selectedWallpaper.getHeight());
                float scaledWidth = selectedWallpaper.getWidth() * scale;
                float scaledHeight = selectedWallpaper.getHeight() * scale;
                float left = (width - scaledWidth) / 2f;
                float top = (height - scaledHeight) / 2f;
                basePaint.setShader(null);
                basePaint.setAlpha(255);
                basePaint.setFilterBitmap(true);
                canvas.save();
                canvas.clipRect(0f, 0f, width, height);
                canvas.drawBitmap(selectedWallpaper, null,
                    new RectF(left, top, left + scaledWidth, top + scaledHeight), basePaint);
                canvas.restore();
                return;
                }
            basePaint.setShader(new LinearGradient(0f, 0f, width, height,
                    lightTheme
                        ? new int[]{0xFFB6C7D7, 0xFFD7C8C9, 0xFFE3D5B7, 0xFFAFC7C4}
                        : new int[]{0xFF111827, 0xFF27364D, 0xFF5B4654, 0xFF18343B},
                    new float[]{0f, 0.38f, 0.68f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0f, 0f, width, height, basePaint);

            ribbon.reset();
            ribbon.moveTo(-width * 0.08f, height * 0.72f);
            ribbon.cubicTo(width * 0.22f, height * 0.40f, width * 0.42f, height * 0.81f,
                    width * 0.69f, height * 0.56f);
            ribbon.cubicTo(width * 0.84f, height * 0.41f, width * 0.98f, height * 0.47f,
                    width * 1.08f, height * 0.31f);
            ribbon.lineTo(width * 1.08f, height * 0.80f);
            ribbon.cubicTo(width * 0.78f, height * 0.91f, width * 0.29f, height * 0.88f,
                    -width * 0.08f, height * 0.95f);
            ribbon.close();
            ribbonPaint.setShader(new LinearGradient(0f, height * 0.45f, width, height * 0.86f,
                    new int[]{0x004EC9C0, 0x5C78C4C7, 0x327895C0, 0x00A57E91},
                    new float[]{0f, 0.42f, 0.76f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(ribbon, ribbonPaint);

            ribbon.reset();
            ribbon.moveTo(-width * 0.08f, height * 0.42f);
            ribbon.cubicTo(width * 0.20f, height * 0.22f, width * 0.52f, height * 0.52f,
                    width * 0.79f, height * 0.29f);
            ribbon.cubicTo(width * 0.92f, height * 0.18f, width * 1.02f, height * 0.23f,
                    width * 1.08f, height * 0.14f);
            ribbon.lineTo(width * 1.08f, height * 0.33f);
            ribbon.cubicTo(width * 0.73f, height * 0.61f, width * 0.30f, height * 0.36f,
                    -width * 0.08f, height * 0.59f);
            ribbon.close();
            ribbonPaint.setShader(new LinearGradient(0f, height * 0.2f, width, height * 0.56f,
                    new int[]{0x00D58B9B, 0x45D98E9C, 0x26D4B7A1, 0x00D7BBA7},
                    null, Shader.TileMode.CLAMP));
            canvas.drawPath(ribbon, ribbonPaint);
        }
    }

    private final class GlassBorderView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int cornerRadius;

        GlassBorderView(Context context, int cornerRadius) {
            super(context);
            this.cornerRadius = cornerRadius;
            setClickable(false);
            setFocusable(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float stroke = dp(1);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setShader(new LinearGradient(0f, 0f, 0f, getHeight(),
                    new int[]{0xA8FFFFFF, 0x45FFFFFF, 0x17FFFFFF, 0x35FFFFFF},
                    new float[]{0f, 0.36f, 0.76f, 1f}, Shader.TileMode.CLAMP));
            float inset = stroke / 2f;
            canvas.drawRoundRect(new RectF(inset, inset, getWidth() - inset, getHeight() - inset),
                    cornerRadius, cornerRadius, paint);
        }
    }

    private final class StartGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        StartGlyphView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float density = getResources().getDisplayMetrics().density;
            float cell = 4.5f * density;
            float gap = 3f * density;
            float total = cell * 3f + gap * 2f;
            float left = (getWidth() - total) / 2f;
            float top = (getHeight() - total) / 2f;
            paint.setColor(textColor);
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 3; column++) {
                    float x = left + column * (cell + gap);
                    float y = top + row * (cell + gap);
                    canvas.drawRoundRect(x, y, x + cell, y + cell,
                            density, density, paint);
                }
            }
        }
    }

    private final class SettingsGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        SettingsGlyphView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float density = getResources().getDisplayMetrics().density;
            float centerX = getWidth() / 2f;
            float centerY = getHeight() / 2f;
            paint.setColor(textColor);
            paint.setStrokeWidth(1.7f * density);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(centerX, centerY, 5.2f * density, paint);
            for (int tooth = 0; tooth < 8; tooth++) {
                double angle = Math.PI * tooth / 4d;
                float innerX = centerX + (float) Math.cos(angle) * 7f * density;
                float innerY = centerY + (float) Math.sin(angle) * 7f * density;
                float outerX = centerX + (float) Math.cos(angle) * 10f * density;
                float outerY = centerY + (float) Math.sin(angle) * 10f * density;
                canvas.drawLine(innerX, innerY, outerX, outerY, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(centerX, centerY, 2f * density, paint);
        }
    }

    private final class WifiGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        WifiGlyphView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float density = getResources().getDisplayMetrics().density;
            float centerX = getWidth() / 2f;
            float centerY = getHeight() * 0.64f;
            paint.setColor(textColor);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(TRAY_ICON_STROKE_DP * density);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (float radius : new float[]{8.5f, 5.5f, 2.5f}) {
                float scaledRadius = radius * density;
                RectF arc = new RectF(centerX - scaledRadius, centerY - scaledRadius,
                        centerX + scaledRadius, centerY + scaledRadius);
                canvas.drawArc(arc, 225f, 90f, false, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(centerX, centerY + density, 1.35f * density, paint);
        }
    }

    private final class BatteryGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int level;

        BatteryGlyphView(Context context) {
            super(context);
        }

        void setLevel(int level) {
            this.level = Math.max(0, Math.min(100, level));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float density = getResources().getDisplayMetrics().density;
            float left = density;
            float top = 2f * density;
            float right = getWidth() - 4f * density;
            float bottom = getHeight() - 2f * density;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(TRAY_ICON_STROKE_DP * density);
            paint.setColor(textColor);
            canvas.drawRoundRect(new RectF(left, top, right, bottom), 2f * density,
                    2f * density, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(right, getHeight() * 0.37f, getWidth() - density,
                    getHeight() * 0.63f, density, density, paint);
            float fillWidth = Math.max(0f, (right - left - 4f * density) * level / 100f);
            canvas.drawRoundRect(left + 2f * density, top + 2f * density,
                    left + 2f * density + fillWidth, bottom - 2f * density,
                    density, density, paint);
        }
    }

    private static final class AppEntry {
        final ResolveInfo resolveInfo;
        final String label;

        AppEntry(ResolveInfo resolveInfo, String label) {
            this.resolveInfo = resolveInfo;
            this.label = label;
        }

        Drawable loadIcon(Context context) {
            return resolveInfo.loadIcon(context.getPackageManager());
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // ==================== Desktop Icons, Paste & External File Drop ====================

    private LinearLayout buildStartMenuQuickActions() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView pasteBtn = quickActionPill("Wklej plik");
        pasteBtn.setOnClickListener(v -> {
            closeStartMenu();
            pasteFromClipboard(-1, -1);
        });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p1.rightMargin = dp(6);
        row.addView(pasteBtn, p1);

        TextView importBtn = quickActionPill("Importuj plik");
        importBtn.setOnClickListener(v -> {
            closeStartMenu();
            pickFilesToImport(-1, -1);
        });
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        p2.rightMargin = dp(6);
        row.addView(importBtn, p2);

        TextView arrangeBtn = quickActionPill("Wyrównaj");
        arrangeBtn.setOnClickListener(v -> {
            closeStartMenu();
            arrangeDesktopIcons();
        });
        row.addView(arrangeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.85f));
        return row;
    }

    private TextView quickActionPill(String label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextColor(textColor);
        view.setTextSize(12);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setBackground(roundBackground(lightTheme ? 0x2EFFFFFF : 0x26FFFFFF, dp(12)));
        view.setOnHoverListener(this::handleHover);
        return view;
    }

    private BlurView buildAddIconDropZone() {
        BlurView zone = createGlassSurface(26f, dp(26), lightTheme ? 0x80FFFFFF : 0x45182230);
        zone.setVisibility(View.GONE);
        zone.setAlpha(0f);
        zone.setTranslationY(-dp(20));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(dp(20), 0, dp(20), 0);

        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextColor(Color.rgb(53, 200, 179));
        plus.setTextSize(20);
        plus.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams plusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plusParams.rightMargin = dp(10);
        inner.addView(plus, plusParams);

        addIconDropZoneLabel = new TextView(this);
        addIconDropZoneLabel.setText("Upuść tutaj, aby dodać ikonę na pulpit");
        addIconDropZoneLabel.setTextColor(textColor);
        addIconDropZoneLabel.setTextSize(13);
        addIconDropZoneLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        inner.addView(addIconDropZoneLabel);

        zone.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        addGlassBorder(zone, dp(26));
        return zone;
    }

    private void showAddIconDropZone(boolean show, String appLabel) {
        if (addIconDropZone == null) {
            return;
        }
        addIconDropZone.animate().cancel();
        if (show) {
            updateAddIconDropZoneStyle(false, appLabel);
            addIconDropZone.setVisibility(View.VISIBLE);
            addIconDropZone.animate().alpha(1f).translationY(0f)
                    .setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
        } else {
            addIconDropZone.animate().alpha(0f).translationY(-dp(20))
                    .setDuration(140)
                    .withEndAction(() -> {
                        if (!addIconDropHover) {
                            addIconDropZone.setVisibility(View.GONE);
                        }
                    }).start();
        }
    }

    private void updateAddIconDropZoneStyle(boolean highlighted, String appLabel) {
        if (addIconDropZone == null || addIconDropZoneLabel == null) {
            return;
        }
        addIconDropZone.setOverlayColor(highlighted
                ? 0xAA35C8B3 : (lightTheme ? 0x80FFFFFF : 0x45182230));
        addIconDropZone.animate().scaleX(highlighted ? 1.07f : 1f)
                .scaleY(highlighted ? 1.07f : 1f).setDuration(120).start();
        addIconDropZoneLabel.setText(highlighted
                ? "Puść, aby dodać „" + appLabel + "” na pulpit"
                : "Upuść tutaj, aby dodać ikonę na pulpit");
    }

    private boolean isOverAddIconDropZone(float x, float y) {
        if (addIconDropZone == null || addIconDropZone.getVisibility() != View.VISIBLE) {
            return false;
        }
        Rect bounds = new Rect();
        addIconDropZone.getHitRect(bounds);
        bounds.inset(-dp(24), -dp(24));
        return bounds.contains(Math.round(x), Math.round(y));
    }

    private void setupDesktopBackgroundGestures(View target) {
        GestureDetector detector = new GestureDetector(this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown(MotionEvent e) {
                        lastDesktopTouchX = e.getX();
                        lastDesktopTouchY = e.getY();
                        return true;
                    }

                    @Override
                    public boolean onSingleTapUp(MotionEvent e) {
                        dismissOverlays();
                        return true;
                    }

                    @Override
                    public void onLongPress(MotionEvent e) {
                        if (drawerOpen || settingsOpen || appManagerOpen || appPickerOpen) {
                            return;
                        }
                        target.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        showDesktopContextMenu(e.getX(), e.getY());
                    }
                });
        target.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0) {
                if (!drawerOpen && !settingsOpen && !appManagerOpen && !appPickerOpen) {
                    showDesktopContextMenu(event.getX(), event.getY());
                }
                return true;
            }
            return detector.onTouchEvent(event);
        });
    }

    private int[] gridDimensions() {
        int width = desktopIconsLayer != null && desktopIconsLayer.getWidth() > 0
                ? desktopIconsLayer.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int height = desktopIconsLayer != null && desktopIconsLayer.getHeight() > 0
                ? desktopIconsLayer.getHeight() : getResources().getDisplayMetrics().heightPixels;
        int usableW = Math.max(dp(ICON_CELL_WIDTH_DP), width - dp(GRID_MARGIN_LEFT_DP) * 2);
        int usableH = Math.max(dp(ICON_CELL_HEIGHT_DP),
                height - dp(GRID_MARGIN_TOP_DP) - dp(GRID_BOTTOM_RESERVE_DP));
        int cols = Math.max(1, usableW / dp(ICON_CELL_WIDTH_DP));
        int rows = Math.max(1, usableH / dp(ICON_CELL_HEIGHT_DP));
        return new int[]{cols, rows};
    }

    private int cellLeftPx(int col) {
        return dp(GRID_MARGIN_LEFT_DP) + col * dp(ICON_CELL_WIDTH_DP);
    }

    private int cellTopPx(int row) {
        return dp(GRID_MARGIN_TOP_DP) + row * dp(ICON_CELL_HEIGHT_DP);
    }

    private int[] gridCellFromPoint(float x, float y) {
        int[] dims = gridDimensions();
        int col = Math.round((x - dp(GRID_MARGIN_LEFT_DP) - dp(ICON_CELL_WIDTH_DP) / 2f)
                / (float) dp(ICON_CELL_WIDTH_DP));
        int row = Math.round((y - dp(GRID_MARGIN_TOP_DP) - dp(ICON_CELL_HEIGHT_DP) / 2f)
                / (float) dp(ICON_CELL_HEIGHT_DP));
        return new int[]{clamp(col, 0, dims[0] - 1), clamp(row, 0, dims[1] - 1)};
    }

    private Rect cellRectForPoint(float x, float y) {
        int[] cell = gridCellFromPoint(x, y);
        if (isCellBlockedByWidgets(cell[0], cell[1]) || isCellOccupied(cell[0], cell[1], null)) {
            cell = findFreeCell(cell[0], cell[1], null);
        }
        int left = cellLeftPx(cell[0]);
        int top = cellTopPx(cell[1]);
        return new Rect(left, top, left + dp(ICON_CELL_WIDTH_DP), top + dp(ICON_CELL_HEIGHT_DP));
    }

    private boolean isCellBlockedByWidgets(int col, int row) {
        if (!showClockWidget && !showCalendarWidget) {
            return false;
        }
        int left = cellLeftPx(col);
        int top = cellTopPx(row);
        Rect cell = new Rect(left, top, left + dp(ICON_CELL_WIDTH_DP), top + dp(ICON_CELL_HEIGHT_DP));
        int pad = dp(8);
        int wx = dp(28);
        int wy = dp(52);
        if (showClockWidget) {
            Rect clockRect = new Rect(wx - pad, wy - pad, wx + dp(240) + pad, wy + dp(116) + pad);
            if (Rect.intersects(cell, clockRect)) {
                return true;
            }
        }
        if (showCalendarWidget) {
            int calTop = wy + (showClockWidget ? dp(116) + dp(12) : 0);
            Rect calRect = new Rect(wx - pad, calTop - pad, wx + dp(190) + pad, calTop + dp(82) + pad);
            if (Rect.intersects(cell, calRect)) {
                return true;
            }
        }
        return false;
    }

    private void nudgeIconsOffWidgets() {
        boolean changed = false;
        for (DesktopItem item : desktopItems) {
            if (isCellBlockedByWidgets(item.col, item.row)) {
                int[] free = findFreeCell(item.col, item.row, item);
                if (free[0] != item.col || free[1] != item.row) {
                    item.col = free[0];
                    item.row = free[1];
                    changed = true;
                }
            }
        }
        if (changed) {
            desktopStore.saveItems(desktopItems);
        }
        refreshDesktopIcons();
    }

    private boolean isCellOccupied(int col, int row, DesktopItem ignore) {
        for (DesktopItem item : desktopItems) {
            if (item == ignore) {
                continue;
            }
            if (item.col == col && item.row == row) {
                return true;
            }
        }
        return false;
    }

    private int[] findFreeCell(int preferredCol, int preferredRow, DesktopItem ignore) {
        int[] dims = gridDimensions();
        int cols = dims[0];
        int rows = dims[1];
        if (preferredCol >= 0 && preferredRow >= 0) {
            int pCol = clamp(preferredCol, 0, cols - 1);
            int pRow = clamp(preferredRow, 0, rows - 1);
            if (!isCellBlockedByWidgets(pCol, pRow) && !isCellOccupied(pCol, pRow, ignore)) {
                return new int[]{pCol, pRow};
            }
            // Search outward from preferred cell, strictly skipping widgets
            for (int dist = 1; dist < Math.max(cols, rows); dist++) {
                for (int dc = -dist; dc <= dist; dc++) {
                    for (int dr = -dist; dr <= dist; dr++) {
                        if (Math.abs(dc) + Math.abs(dr) != dist) {
                            continue;
                        }
                        int c = pCol + dc;
                        int r = pRow + dr;
                        if (c >= 0 && c < cols && r >= 0 && r < rows
                                && !isCellBlockedByWidgets(c, r)
                                && !isCellOccupied(c, r, ignore)) {
                            return new int[]{c, r};
                        }
                    }
                }
            }
        }
        // Column-major scan skipping widget area
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!isCellBlockedByWidgets(c, r) && !isCellOccupied(c, r, ignore)) {
                    return new int[]{c, r};
                }
            }
        }
        // Ultimate fallback only if entire screen outside widgets is full
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!isCellOccupied(c, r, ignore)) {
                    return new int[]{c, r};
                }
            }
        }
        return new int[]{0, 0};
    }

    private boolean isAppOnDesktop(String packageName) {
        for (DesktopItem item : desktopItems) {
            if (item.isApp() && packageName.equals(item.packageName)) {
                return true;
            }
        }
        return false;
    }

    private void toggleAppOnDesktop(AppEntry app) {
        String packageName = app.resolveInfo.activityInfo.packageName;
        DesktopItem existing = null;
        for (DesktopItem item : desktopItems) {
            if (item.isApp() && packageName.equals(item.packageName)) {
                existing = item;
                break;
            }
        }
        if (existing != null) {
            removeDesktopItem(existing);
            Toast.makeText(this, "Usunięto „" + app.label + "” z pulpitu", Toast.LENGTH_SHORT).show();
        } else {
            addAppToDesktop(app, -1, -1);
        }
    }

    private void addAppToDesktop(AppEntry app, int preferredCol, int preferredRow) {
        String packageName = app.resolveInfo.activityInfo.packageName;
        if (pendingFolderTarget != null) {
            DesktopItem folder = pendingFolderTarget;
            pendingFolderTarget = null;
            if (isAppInFolder(folder, packageName)) {
                Toast.makeText(this, "„" + app.label + "” jest już w folderze", Toast.LENGTH_SHORT).show();
                return;
            }
            DesktopItem item = DesktopItem.createApp(
                    "app_" + packageName + "_" + System.currentTimeMillis(),
                    app.label, packageName, app.resolveInfo.activityInfo.name, 0, 0);
            folder.children.add(item);
            desktopStore.saveItems(desktopItems);
            refreshDesktopIcons();
            if (folderOpen && openFolderItem == folder) {
                refreshFolderContents();
            } else {
                openFolderPanel(folder);
            }
            Toast.makeText(this, "Dodano „" + app.label + "” do „" + folder.label + "”", Toast.LENGTH_SHORT).show();
            return;
        }
        for (DesktopItem existing : desktopItems) {
            if (existing.isApp() && packageName.equals(existing.packageName)) {
                Toast.makeText(this, "„" + app.label + "” jest już na pulpicie", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        int[] cell = findFreeCell(preferredCol, preferredRow, null);
        DesktopItem item = DesktopItem.createApp(
                "app_" + packageName + "_" + System.currentTimeMillis(),
                app.label, packageName, app.resolveInfo.activityInfo.name, cell[0], cell[1]);
        desktopItems.add(item);
        desktopStore.saveItems(desktopItems);
        refreshDesktopIcons();
        if (appAdapter != null) {
            appAdapter.notifyDataSetChanged();
        }
        Toast.makeText(this, "Dodano „" + app.label + "” na pulpit", Toast.LENGTH_SHORT).show();
    }

    private void removeDesktopItem(DesktopItem item) {
        desktopItems.remove(item);
        if (item.isFile() || item.isFolder()) {
            desktopStore.deleteFileIfOwned(item);
        }
        desktopStore.saveItems(desktopItems);
        refreshDesktopIcons();
        if (appAdapter != null) {
            appAdapter.notifyDataSetChanged();
        }
    }

    private void arrangeDesktopIcons() {
        int[] dims = gridDimensions();
        int cols = dims[0];
        int rows = dims[1];
        int col = 0;
        int row = 0;
        for (DesktopItem item : desktopItems) {
            while (col < cols && isCellBlockedByWidgets(col, row)) {
                row++;
                if (row >= rows) {
                    row = 0;
                    col++;
                }
            }
            if (col >= cols) {
                col = cols - 1;
                row = rows - 1;
            }
            item.col = col;
            item.row = row;
            row++;
            if (row >= rows) {
                row = 0;
                col++;
            }
        }
        desktopStore.saveItems(desktopItems);
        refreshDesktopIcons();
        if (!desktopItems.isEmpty()) {
            Toast.makeText(this, "Wyrównano ikony na pulpicie", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshDesktopIcons() {
        if (desktopIconsLayer == null) {
            return;
        }
        desktopIconsLayer.removeAllViews();
        int[] dims = gridDimensions();
        int cellW = dp(ICON_CELL_WIDTH_DP);
        int cellH = dp(ICON_CELL_HEIGHT_DP);
        for (DesktopItem item : desktopItems) {
            int clampedCol = clamp(item.col, 0, dims[0] - 1);
            int clampedRow = clamp(item.row, 0, dims[1] - 1);
            View iconView = buildDesktopIconView(item);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    cellW, cellH, Gravity.TOP | Gravity.START);
            params.leftMargin = 0;
            params.topMargin = 0;
            iconView.setX(cellLeftPx(clampedCol));
            iconView.setY(cellTopPx(clampedRow));
            desktopIconsLayer.addView(iconView, params);
        }
    }

    private View buildDesktopIconView(DesktopItem item) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(4), dp(4), dp(4), dp(4));
        container.setContentDescription(item.label);
        container.setTooltipText(item.label);
        container.setOnHoverListener(this::handleHover);

        FrameLayout tile = new FrameLayout(this);
        int tileSize = dp(ICON_TILE_DP);
        tile.setBackground(roundBackground(lightTheme ? 0x66FFFFFF : 0x38192230, dp(16)));
        tile.setElevation(dp(4));
        tile.setClipToOutline(true);
        tile.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

        if (item.isApp()) {
            AppEntry app = findApp(item.packageName);
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setPadding(dp(6), dp(6), dp(6), dp(6));
            if (app != null) {
                img.setImageDrawable(app.loadIcon(this));
            } else {
                try {
                    img.setImageDrawable(getPackageManager().getApplicationIcon(item.packageName));
                } catch (Exception ignored) {
                    img.setImageResource(android.R.drawable.sym_def_app_icon);
                }
            }
            tile.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (item.isFolder()) {
            tile.setBackground(roundBackground(lightTheme ? 0x5AFFFFFF : 0x30FFFFFF, dp(16)));
            tile.addView(buildFolderPreviewView(item), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (item.isWeb()) {
            WebGlyphView web = new WebGlyphView(this, item.label, item.shortHost());
            tile.addView(web, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (item.isImage()) {
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(thumb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            desktopStore.loadThumbnail(item, tileSize, bitmap -> {
                thumb.setImageBitmap(bitmap);
                thumb.setAlpha(0f);
                thumb.animate().alpha(1f).setDuration(180).start();
            });
        } else {
            FileGlyphView glyph = new FileGlyphView(this, item.extension(), item.mimeType);
            tile.addView(glyph, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        // Subtle dock-matching glass rim
        tile.addView(new GlassBorderView(this, dp(16)), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        container.addView(tile, new LinearLayout.LayoutParams(tileSize, tileSize));

        TextView label = new TextView(this);
        label.setText(item.label);
        label.setTextColor(Color.WHITE);
        label.setTextSize(11);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setShadowLayer(dp(4), 0f, dp(1), 0xCC000000);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(5);
        container.addView(label, labelParams);

        attachDesktopIconTouchHandler(container, item);
        return container;
    }

    private void attachDesktopIconTouchHandler(View view, DesktopItem item) {
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] downRaw = new float[2];
        final float[] startPos = new float[2];
        final boolean[] dragging = new boolean[1];
        final boolean[] longPressTriggered = new boolean[1];
        final Runnable longPressRunnable = () -> {
            if (!dragging[0] && view.isAttachedToWindow()) {
                longPressTriggered[0] = true;
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                view.bringToFront();
                view.animate().cancel();
                view.animate().scaleX(1.06f).scaleY(1.06f).alpha(1f).setDuration(140)
                        .setInterpolator(new DecelerateInterpolator()).start();
                view.setElevation(dp(12));
                showIconContextMenu(item, view);
            }
        };

        view.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if ((event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0) {
                    showIconContextMenu(item, v);
                    return true;
                }
                dismissContextMenu();
                downRaw[0] = event.getRawX();
                downRaw[1] = event.getRawY();
                startPos[0] = v.getX();
                startPos[1] = v.getY();
                dragging[0] = false;
                longPressTriggered[0] = false;
                v.animate().cancel();
                v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
                handler.postDelayed(longPressRunnable, 420);
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (longPressTriggered[0]) {
                    return true;
                }
                float dx = event.getRawX() - downRaw[0];
                float dy = event.getRawY() - downRaw[1];
                if (!dragging[0] && Math.hypot(dx, dy) > touchSlop) {
                    dragging[0] = true;
                    handler.removeCallbacks(longPressRunnable);
                    v.bringToFront();
                    v.animate().cancel();
                    v.animate().scaleX(1.06f).scaleY(1.06f).setDuration(100).start();
                    v.setElevation(dp(14));
                }
                if (dragging[0]) {
                    float newX = startPos[0] + dx;
                    float newY = startPos[1] + dy;
                    v.setX(newX);
                    v.setY(newY);
                    int[] hoverCell = gridCellFromPoint(newX + v.getWidth() / 2f,
                            newY + v.getHeight() / 2f);
                    boolean blocked = isCellBlockedByWidgets(hoverCell[0], hoverCell[1]);
                    v.setAlpha(blocked ? 0.5f : 1f);
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(longPressRunnable);
                if (longPressTriggered[0]) {
                    // Keep subtle lift while the icon context menu is open; dismissContextMenu resets it
                    return true;
                }
                v.animate().cancel();
                v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start();
                v.setElevation(0f);
                if (dragging[0]) {
                    int[] dims = gridDimensions();
                    float centerX = v.getX() + v.getWidth() / 2f;
                    float centerY = v.getY() + v.getHeight() / 2f;
                    int[] target = gridCellFromPoint(centerX, centerY);
                    target[0] = clamp(target[0], 0, dims[0] - 1);
                    target[1] = clamp(target[1], 0, dims[1] - 1);
                    if (isCellBlockedByWidgets(target[0], target[1])) {
                        // Snap back cleanly — icons cannot be placed on widgets
                        springTo(v, DynamicAnimation.X, cellLeftPx(item.col));
                        springTo(v, DynamicAnimation.Y, cellTopPx(item.row));
                        return true;
                    }
                    if (isCellOccupied(target[0], target[1], item)) {
                        target = findFreeCell(target[0], target[1], item);
                    }
                    item.col = target[0];
                    item.row = target[1];
                    desktopStore.saveItems(desktopItems);
                    springTo(v, DynamicAnimation.X, cellLeftPx(item.col));
                    springTo(v, DynamicAnimation.Y, cellTopPx(item.row));
                } else if (action == MotionEvent.ACTION_UP) {
                    openDesktopItem(item, v);
                }
                return true;
            }
            return false;
        });
    }

    private void openDesktopItem(DesktopItem item, View source) {
        if (item.isFolder()) {
            openFolderPanel(item);
        } else if (item.isWeb()) {
            try {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(item.url));
                browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(browserIntent);
            } catch (Exception exception) {
                Toast.makeText(this, "Nie można otworzyć adresu: " + item.url, Toast.LENGTH_SHORT).show();
            }
        } else if (item.isApp()) {
            AppEntry app = findApp(item.packageName);
            if (app != null) {
                pressAndLaunch(source, app);
            } else {
                try {
                    Intent launch = getPackageManager().getLaunchIntentForPackage(item.packageName);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    } else {
                        Toast.makeText(this, "Nie można uruchomić aplikacji", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ignored) {
                    Toast.makeText(this, "Aplikacja nie jest zainstalowana", Toast.LENGTH_SHORT).show();
                }
            }
        } else {
            try {
                Intent viewIntent = desktopStore.buildOpenIntent(item);
                startActivity(Intent.createChooser(viewIntent, "Otwórz „" + item.label + "”"));
            } catch (Exception exception) {
                Log.w(TAG, "Failed opening file " + item.label, exception);
                Toast.makeText(this, "Brak aplikacji do otwarcia tego pliku", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void dismissContextMenu() {
        if (activeContextIcon != null) {
            View icon = activeContextIcon;
            activeContextIcon = null;
            if (icon.isAttachedToWindow()) {
                icon.animate().cancel();
                icon.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start();
                icon.setElevation(0f);
            }
        }
        if (activeContextMenu != null && rootView != null) {
            final View menu = activeContextMenu;
            activeContextMenu = null;
            menu.animate().cancel();
            menu.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f).setDuration(110)
                    .withEndAction(() -> rootView.removeView(menu)).start();
        }
    }

    private int glassChipColor() {
        return lightTheme ? 0x30FFFFFF : 0x1EFFFFFF;
    }

    private int glassDividerColor() {
        return lightTheme ? 0x24000000 : 0x36FFFFFF;
    }

    private int glassHoverColor() {
        return lightTheme ? 0x1F000000 : 0x22FFFFFF;
    }

    private int glassDestructiveColor() {
        return lightTheme ? Color.rgb(208, 52, 52) : Color.rgb(255, 118, 118);
    }

    private int glassDestructiveHoverColor() {
        return lightTheme ? 0x1CD03434 : 0x26FF6B6B;
    }

    private Drawable glassInteractiveBackground(int baseColor, int hoverColor, int rippleColor, int radiusPx) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_hovered}, roundBackground(hoverColor, radiusPx));
        states.addState(new int[]{android.R.attr.state_focused}, roundBackground(hoverColor, radiusPx));
        states.addState(new int[]{}, roundBackground(baseColor, radiusPx));
        return new RippleDrawable(
                ColorStateList.valueOf(rippleColor),
                states,
                roundBackground(Color.WHITE, radiusPx));
    }

    private FrameLayout glassGlyphActionButton(String glyphKey, String description, int sizeDp) {
        FrameLayout button = new FrameLayout(this);
        button.setContentDescription(description);
        button.setTooltipText(description);
        button.setBackground(glassInteractiveBackground(
                glassChipColor(),
                lightTheme ? 0x48FFFFFF : 0x30FFFFFF,
                lightTheme ? 0x26000000 : 0x2EFFFFFF,
                dp(14)));
        button.setOnHoverListener(this::handleHover);
        MenuGlyphView glyph = new MenuGlyphView(this, glyphKey, textColor);
        int iconSize = dp(Math.max(16, sizeDp / 2 - 2));
        button.addView(glyph, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        return button;
    }

    private void showContextMenuAt(float x, float y, String headerTitle, View anchorIcon,
                                   String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, null, headerTitle, anchorIcon, false, labels, actions);
    }

    private void showContextMenuWithPreview(float x, float y, View previewCard,
                                            String headerTitle, View anchorIcon,
                                            String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, previewCard, headerTitle, anchorIcon, false, labels, actions);
    }

    private void showDesktopContextMenuAt(float x, float y, String headerTitle,
                                          String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, null, headerTitle, null, false, true, labels, actions);
    }

    private void showDesktopContextMenuAt(float x, float y, String headerTitle, View anchorIcon,
                                          String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, null, headerTitle, anchorIcon, false, true, labels, actions);
    }

    private void showDesktopContextMenuWithPreview(float x, float y, View previewCard,
                                                   String headerTitle, View anchorIcon,
                                                   String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, previewCard, headerTitle, anchorIcon, false, true, labels, actions);
    }

    private void showContextMenuPositioned(float x, float y, View previewCard,
                                           String headerTitle, View anchorIcon,
                                           boolean aboveAnchor,
                                           String[] labels, Runnable[] actions) {
        showContextMenuPositioned(x, y, previewCard, headerTitle, anchorIcon,
                aboveAnchor, false, labels, actions);
    }

    private void showContextMenuPositioned(float x, float y, View previewCard,
                                           String headerTitle, View anchorIcon,
                                           boolean aboveAnchor, boolean desktopStyle,
                                           String[] labels, Runnable[] actions) {
        dismissContextMenu();
        activeContextIcon = anchorIcon;

        int menuCorner = desktopStyle ? dp(16) : dp(PILL_CORNER_RADIUS_DP);
        int menuWidth = desktopStyle
                ? (previewCard != null ? dp(258) : dp(232))
                : (previewCard != null ? dp(264) : dp(246));
        int padV = desktopStyle ? dp(6) : dp(10);
        int listPadH = desktopStyle ? dp(7) : dp(10);
        int previewH = previewCard != null ? dp(68) : 0;
        int headerH = (previewCard == null && headerTitle != null && !headerTitle.isEmpty())
                ? (desktopStyle ? dp(32) : dp(36)) : 0;
        int rowH = desktopStyle ? dp(38) : dp(44);
        int dividerH = desktopStyle ? dp(7) : dp(10);
        int totalH = padV * 2 + previewH + headerH;
        for (int i = 0; i < labels.length; i++) {
            boolean isDestructive = isDestructiveMenuLabel(labels[i]);
            if (isDestructive && i > 0) {
                totalH += dividerH;
            }
            totalH += rowH;
        }
        if (previewH > 0 || headerH > 0) {
            totalH += dividerH;
        }

        BlurView menu = createGlassSurface(PILL_BLUR_RADIUS, menuCorner, glassTint);
        menu.setElevation(dp(34));
        menu.setClickable(true);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(listPadH, padV, listPadH, padV);

        if (previewCard != null) {
            list.addView(previewCard, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, previewH));
            list.addView(buildMenuDivider(), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dividerH));
        } else if (headerH > 0) {
            TextView header = new TextView(this);
            header.setText(headerTitle);
            header.setTextColor(mutedColor);
            header.setTextSize(desktopStyle ? 11.5f : 12);
            header.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(desktopStyle ? 10 : 14), 0, dp(desktopStyle ? 10 : 14), 0);
            header.setSingleLine(true);
            header.setEllipsize(TextUtils.TruncateAt.END);
            list.addView(header, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, headerH));
            list.addView(buildMenuDivider(), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dividerH));
        }

        for (int i = 0; i < labels.length; i++) {
            boolean isDestructive = isDestructiveMenuLabel(labels[i]);
            if (isDestructive && i > 0) {
                list.addView(buildMenuDivider(), new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dividerH));
            }
            final Runnable action = actions[i];
            final String labelText = labels[i];
            int rowTint = isDestructive ? glassDestructiveColor() : textColor;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(desktopStyle ? 10 : 12), 0, dp(desktopStyle ? 12 : 14), 0);
            row.setBackground(glassInteractiveBackground(
                    Color.TRANSPARENT,
                    isDestructive ? glassDestructiveHoverColor() : glassHoverColor(),
                    isDestructive ? 0x33FF6B6B : (lightTheme ? 0x26000000 : 0x2EFFFFFF),
                    dp(desktopStyle ? 9 : 22)));

            MenuGlyphView glyph = new MenuGlyphView(this, glyphKeyForMenuLabel(labelText), rowTint);
            int glyphSize = desktopStyle ? dp(16) : dp(18);
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(glyphSize, glyphSize);
            gp.rightMargin = dp(desktopStyle ? 10 : 12);
            row.addView(glyph, gp);

            TextView label = new TextView(this);
            label.setText(labelText);
            label.setTextColor(rowTint);
            label.setTextSize(desktopStyle ? 13f : 13.5f);
            label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(label, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.setOnClickListener(v -> {
                dismissContextMenu();
                action.run();
            });
            list.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, rowH));
        }

        menu.addView(list, new FrameLayout.LayoutParams(menuWidth, totalH));
        menu.addView(new GlassBorderView(this, menuCorner),
                new FrameLayout.LayoutParams(menuWidth, totalH));

        int screenW = rootView.getWidth() > 0
                ? rootView.getWidth() : getResources().getDisplayMetrics().widthPixels;
        int screenH = rootView.getHeight() > 0
                ? rootView.getHeight() : getResources().getDisplayMetrics().heightPixels;
        float posX = aboveAnchor ? x - menuWidth / 2f : x;
        float posY = aboveAnchor ? y - totalH : y;
        if (anchorIcon != null && !aboveAnchor) {
            int[] iconLoc = new int[2];
            int[] rootLoc = new int[2];
            anchorIcon.getLocationOnScreen(iconLoc);
            rootView.getLocationOnScreen(rootLoc);
            float relX = iconLoc[0] - rootLoc[0];
            float relY = iconLoc[1] - rootLoc[1];
            float rightCandidate = relX + anchorIcon.getWidth() + dp(10);
            float leftCandidate = relX - menuWidth - dp(10);
            if (rightCandidate + menuWidth <= screenW - dp(12)) {
                posX = rightCandidate;
            } else {
                posX = leftCandidate;
            }
            posY = relY;
        }
        int bottomReserve = aboveAnchor ? dp(PILL_BOTTOM_MARGIN_DP + PILL_HEIGHT_DP + 10) : dp(108);
        int left = clamp(Math.round(posX), dp(14), screenW - menuWidth - dp(14));
        int top = clamp(Math.round(posY), dp(36), screenH - totalH - bottomReserve);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                menuWidth, totalH, Gravity.TOP | Gravity.START);
        params.leftMargin = left;
        params.topMargin = top;

        activeContextMenu = menu;
        if (aboveAnchor) {
            menu.setPivotX(Math.max(dp(16), Math.min(menuWidth - dp(16), x - left)));
            menu.setPivotY(totalH);
        } else {
            menu.setPivotX(anchorIcon != null && left < x ? menuWidth : 0f);
            menu.setPivotY(0f);
        }
        menu.setAlpha(0f);
        menu.setScaleX(0.92f);
        menu.setScaleY(0.92f);
        menu.setTranslationY(aboveAnchor ? dp(8) : -dp(4));
        rootView.addView(menu, params);
        menu.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(160).setInterpolator(new DecelerateInterpolator()).start();
    }

    private boolean isDestructiveMenuLabel(String label) {
        return label.startsWith("Usuń") || label.startsWith("Zamknij");
    }

    private String glyphKeyForMenuLabel(String label) {
        if (label == null) {
            return "open";
        }
        if (label.startsWith("Otwórz w oknie")) return "window";
        if (label.startsWith("Otwórz")) return "open";
        if (label.startsWith("Przypnij")) return "pin";
        if (label.startsWith("Odepnij")) return "unpin";
        if (label.startsWith("Zamknij")) return "close";
        if (label.startsWith("Usuń")) return "delete";
        if (label.startsWith("Dodaj")) return "add";
        if (label.startsWith("Wklej")) return "paste";
        if (label.startsWith("Importuj")) return "import";
        if (label.startsWith("Utwórz skrót")) return "web";
        if (label.startsWith("Utwórz folder")) return "folder";
        if (label.startsWith("Zmień nazwę")) return "edit";
        if (label.startsWith("Wyrównaj")) return "arrange";
        if (label.startsWith("Ustawienia")) return "settings";
        if (label.startsWith("Udostępnij")) return "share";
        if (label.startsWith("Informacje")) return "info";
        if (label.startsWith("Przenieś")) return "move_out";
        return "open";
    }

    private View buildAppPreviewCard(AppEntry app, boolean isRunning) {
        String pkg = app.resolveInfo.activityInfo.packageName;
        FrameLayout card = new FrameLayout(this);
        card.setPadding(dp(2), dp(2), dp(2), dp(2));

        FrameLayout wrapped = new FrameLayout(this);
        wrapped.setBackground(roundBackground(lightTheme ? 0x2EFFFFFF : 0x1AFFFFFF, dp(22)));
        wrapped.setClipToOutline(true);
        wrapped.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        body.setPadding(dp(11), dp(8), dp(12), dp(8));

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.loadIcon(this));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setBackground(roundBackground(lightTheme ? 0x34FFFFFF : 0x18FFFFFF, dp(12)));
        icon.setPadding(dp(3), dp(3), dp(3), dp(3));
        icon.setClipToOutline(true);
        body.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(11), 0, dp(6), 0);
        TextView name = new TextView(this);
        name.setText(app.label);
        name.setTextColor(textColor);
        name.setTextSize(14);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(name);

        Long lastUsed = lastUsedTimestamps.get(pkg);
        TextView sub = new TextView(this);
        if (lastUsed != null && lastUsed > 0) {
            sub.setText(formatRelativeTime(lastUsed));
        } else if (isRunning) {
            sub.setText("W tle");
        } else {
            sub.setText("Nieaktywna");
        }
        sub.setTextColor(mutedColor);
        sub.setTextSize(11);
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(sub);
        body.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Dock-matching running status dot
        int dotSize = dp(6);
        View dot = new View(this);
        dot.setBackground(roundBackground(
                isRunning
                        ? (lightTheme ? 0xAA202734 : 0xCCFFFFFF)
                        : (lightTheme ? 0x30202734 : 0x34FFFFFF),
                dotSize));
        body.addView(dot, new LinearLayout.LayoutParams(dotSize, dotSize));

        wrapped.addView(body, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wrapped.addView(new GlassBorderView(this, dp(22)), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        card.addView(wrapped, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private String formatRelativeTime(long timeMs) {
        long diffSec = Math.max(0, (System.currentTimeMillis() - timeMs) / 1000L);
        if (diffSec < 45) {
            return "przed chwilą";
        }
        long min = diffSec / 60;
        if (min < 60) {
            return min + " min temu";
        }
        long hrs = min / 60;
        if (hrs < 24) {
            return hrs + " godz. temu";
        }
        return (hrs / 24) + " dn. temu";
    }

    private View buildMenuDivider() {
        FrameLayout holder = new FrameLayout(this);
        View line = new View(this);
        line.setBackgroundColor(glassDividerColor());
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)), Gravity.CENTER_VERTICAL);
        lp.leftMargin = dp(10);
        lp.rightMargin = dp(10);
        holder.addView(line, lp);
        return holder;
    }

    private void showDesktopContextMenu(float x, float y) {
        int[] cell = gridCellFromPoint(x, y);
        pendingFolderTarget = null;
        showContextMenuAt(x, y, null, null,
                new String[]{
                        "Dodaj aplikację…",
                        "Wklej plik",
                        "Importuj plik…",
                        "Utwórz skrót web…",
                        "Utwórz folder…",
                        "Wyrównaj ikony",
                        "Ustawienia pulpitu"
                },
                new Runnable[]{
                        () -> showAppPickerPanel(cell[0], cell[1]),
                        () -> pasteFromClipboard(cell[0], cell[1]),
                        () -> pickFilesToImport(cell[0], cell[1]),
                        () -> showCreateWebShortcutDialog(cell[0], cell[1], null),
                        () -> showCreateFolderDialog(cell[0], cell[1]),
                        this::arrangeDesktopIcons,
                        this::showSettingsPanel
                });
    }

    private void showIconContextMenu(DesktopItem item, View anchor) {
        if (item.isFolder()) {
            showDesktopContextMenuAt(anchor.getX(), anchor.getY(), item.label, anchor,
                    new String[]{
                            "Otwórz folder",
                            "Utwórz folder…",
                            "Dodaj aplikację…",
                            "Importuj plik…",
                            "Wklej plik",
                            "Utwórz skrót web…",
                            "Zmień nazwę…",
                            "Usuń folder"
                    },
                    new Runnable[]{
                            () -> openFolderPanel(item),
                            () -> showCreateFolderDialog(-1, -1, item),
                            () -> {
                                pendingFolderTarget = item;
                                showAppPickerPanel(-1, -1);
                            },
                            () -> {
                                pendingFolderTarget = item;
                                pickFilesToImport(-1, -1);
                            },
                            () -> {
                                pendingFolderTarget = item;
                                pasteFromClipboard(-1, -1);
                            },
                            () -> showCreateWebShortcutDialog(-1, -1, item),
                            () -> showRenameFolderDialog(item),
                            () -> removeDesktopItem(item)
                    });
        } else if (item.isWeb()) {
            showContextMenuAt(anchor.getX(), anchor.getY(), item.label, anchor,
                    new String[]{
                            "Otwórz stronę",
                            "Informacje",
                            "Usuń z pulpitu"
                    },
                    new Runnable[]{
                            () -> openDesktopItem(item, anchor),
                            () -> showGlassInfoDialog(item.label,
                                    "Adres: " + item.url, "Otwórz",
                                    () -> openDesktopItem(item, null)),
                            () -> removeDesktopItem(item)
                    });
        } else if (item.isApp()) {
            AppEntry app = findApp(item.packageName);
            boolean isPinned = pinnedPackages.contains(item.packageName);
            boolean isRunning = activeBackgroundPackages.contains(item.packageName);
            ArrayList<String> labels = new ArrayList<>();
            ArrayList<Runnable> actions = new ArrayList<>();
            labels.add("Otwórz");
            actions.add(() -> openDesktopItem(item, anchor));
            labels.add("Otwórz w oknie");
            actions.add(() -> {
                if (app != null) {
                    launchApp(app, anchor,
                            windowBoundsAt(anchor.getX(), anchor.getY()), true);
                }
            });
            labels.add(isPinned ? "Odepnij z docka" : "Przypnij do docka");
            actions.add(() -> togglePinnedPackage(item.packageName));
            if (isRunning) {
                labels.add("Zamknij aplikację");
                actions.add(() -> closeRunningApp(item.packageName, item.label));
            }
            labels.add("Usuń z pulpitu");
            actions.add(() -> removeDesktopItem(item));

            View preview = app != null ? buildAppPreviewCard(app, isRunning) : null;
            showContextMenuWithPreview(anchor.getX(), anchor.getY(), preview, item.label, anchor,
                    labels.toArray(new String[0]), actions.toArray(new Runnable[0]));
        } else {
            showContextMenuAt(anchor.getX(), anchor.getY(), item.label, anchor,
                    new String[]{
                            "Otwórz",
                            "Udostępnij…",
                            "Informacje",
                            "Usuń z pulpitu"
                    },
                    new Runnable[]{
                            () -> openDesktopItem(item, anchor),
                            () -> {
                                try {
                                    startActivity(desktopStore.buildShareIntent(item));
                                } catch (Exception exception) {
                                    Toast.makeText(this, "Nie można udostępnić pliku", Toast.LENGTH_SHORT).show();
                                }
                            },
                            () -> showFileInfoDialog(item),
                            () -> removeDesktopItem(item)
                    });
        }
    }

    private void showFileInfoDialog(DesktopItem item) {
        String message = "Nazwa: " + item.label
                + "\nTyp: " + (item.mimeType != null ? item.mimeType : "nieznany")
                + "\nRozmiar: " + item.formattedSize();
        showGlassInfoDialog("Informacje o pliku", message, "Otwórz",
                () -> openDesktopItem(item, null));
    }

    private void pasteFromClipboard(int preferredCol, int preferredRow) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            Toast.makeText(this, "Schowek jest pusty.", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipData clip = clipboard.getPrimaryClip();
        List<Uri> uris = desktopStore.extractUrisFromClipData(clip);
        if (uris.isEmpty()) {
            Toast.makeText(this,
                    "W schowku nie ma pliku. Przeciągnij plik z Plików Huawei, użyj „Udostępnij → Dodaj na pulpit” lub „Importuj plik…”.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        String fallbackMime = firstConcreteMime(clip != null ? clip.getDescription() : null);
        importUrisToDesktop(uris, fallbackMime, preferredCol, preferredRow, null);
    }

    private void pickFilesToImport(int preferredCol, int preferredRow) {
        pendingPickCol = preferredCol;
        pendingPickRow = preferredRow;
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, FILE_PICK_REQUEST);
        } catch (Exception exception) {
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.addCategory(Intent.CATEGORY_OPENABLE);
                fallback.setType("*/*");
                fallback.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                startActivityForResult(Intent.createChooser(fallback, "Wybierz plik"), FILE_PICK_REQUEST);
            } catch (Exception ignored) {
                Toast.makeText(this, "Nie można otworzyć wyboru plików.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleIncomingShareIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_SEND.equals(action) && !Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            return;
        }
        ArrayList<Uri> uris = new ArrayList<>();
        desktopStore.extractUrisFromIntent(intent, uris);
        // Clear action so recreating activity on theme switch won't re-import
        intent.setAction(Intent.ACTION_MAIN);
        if (uris.isEmpty()) {
            Toast.makeText(this, "Nie wykryto pliku do dodania na pulpit.", Toast.LENGTH_SHORT).show();
            return;
        }
        importUrisToDesktop(uris, intent.getType(), -1, -1, null);
    }

    private void importUrisToDesktop(List<Uri> uris, String fallbackMime,
                                     int preferredCol, int preferredRow, Runnable onFinish) {
        if (uris == null || uris.isEmpty()) {
            if (onFinish != null) {
                onFinish.run();
            }
            return;
        }
        final DesktopItem targetFolder = pendingFolderTarget != null
                ? pendingFolderTarget
                : (folderOpen && openFolderItem != null ? openFolderItem : null);
        pendingFolderTarget = null;
        Toast.makeText(this, uris.size() == 1
                ? "Dodawanie pliku…" : "Dodawanie plików…",
                Toast.LENGTH_SHORT).show();
        desktopStore.importUris(uris, fallbackMime, onFinish,
                (imported, failedCount, needsPermission) -> {
                    if (targetFolder != null) {
                        for (DesktopItem item : imported) {
                            targetFolder.children.add(item);
                        }
                    } else {
                        int nextCol = preferredCol;
                        int nextRow = preferredRow;
                        for (DesktopItem item : imported) {
                            int[] cell = findFreeCell(nextCol, nextRow, null);
                            item.col = cell[0];
                            item.row = cell[1];
                            desktopItems.add(item);
                            if (nextCol >= 0 && nextRow >= 0) {
                                nextRow++;
                            }
                        }
                    }
                    if (!imported.isEmpty()) {
                        desktopStore.saveItems(desktopItems);
                        refreshDesktopIcons();
                        if (folderOpen && openFolderItem == targetFolder) {
                            refreshFolderContents();
                        }
                        String where = targetFolder != null ? " do „" + targetFolder.label + "”" : " na pulpit";
                        String msg = imported.size() == 1
                                ? "Dodano plik: " + imported.get(0).label + where
                                : "Dodano plików: " + imported.size() + where;
                        if (failedCount > 0) {
                            msg += " (pominięto: " + failedCount + ")";
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    } else if (needsPermission
                            && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                                != PackageManager.PERMISSION_GRANTED) {
                        pendingPermissionUris = new ArrayList<>(uris);
                        pendingPermissionMime = fallbackMime;
                        pendingPermissionCol = preferredCol;
                        pendingPermissionRow = preferredRow;
                        requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                                STORAGE_PERMISSION_REQUEST);
                    } else {
                        Toast.makeText(this,
                                "Nie udało się zaimportować pliku.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String firstConcreteMime(ClipDescription desc) {
        if (desc == null) {
            return null;
        }
        for (int i = 0; i < desc.getMimeTypeCount(); i++) {
            String mime = desc.getMimeType(i);
            if (mime != null && !mime.contains("*") && !mime.equals("text/plain")) {
                return mime;
            }
        }
        return null;
    }

    private BlurView buildAppPickerPanel() {
        BlurView panel = createGlassSurface(34f, dp(30), glassTint);
        panel.setVisibility(View.GONE);
        panel.setClickable(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = settingsAction("‹", "Zamknij");
        back.setTextSize(27);
        back.setOnClickListener(v -> {
            pendingFolderTarget = null;
            closeAppPickerPanel();
        });
        header.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView title = new TextView(this);
        title.setText("Dodaj aplikację na pulpit");
        title.setTextColor(textColor);
        title.setTextSize(18);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, dp(42), 1f);
        titleParams.leftMargin = dp(8);
        header.addView(title, titleParams);
        content.addView(header);

        appPickerSearch = new EditText(this);
        appPickerSearch.setSingleLine(true);
        appPickerSearch.setTextSize(14);
        appPickerSearch.setTextColor(textColor);
        appPickerSearch.setHintTextColor(mutedColor);
        appPickerSearch.setHint("Szukaj aplikacji");
        appPickerSearch.setPadding(dp(14), 0, dp(14), 0);
        appPickerSearch.setBackground(roundBackground(0x22FFFFFF, dp(14)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        searchParams.topMargin = dp(10);
        searchParams.bottomMargin = dp(10);
        content.addView(appPickerSearch, searchParams);
        appPickerSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                rebuildAppPickerRows(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        appPickerRows = new LinearLayout(this);
        appPickerRows.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(appPickerRows, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(panel, dp(30));
        return panel;
    }

    private void showAppPickerPanel(int preferredCol, int preferredRow) {
        pendingPickCol = preferredCol;
        pendingPickRow = preferredRow;
        if (drawerOpen) {
            drawerOpen = false;
            drawerView.setVisibility(View.GONE);
        }
        if (settingsOpen) {
            settingsOpen = false;
            settingsView.setVisibility(View.GONE);
        }
        if (appManagerOpen) {
            appManagerOpen = false;
            appManagerView.setVisibility(View.GONE);
        }
        if (folderOpen && pendingFolderTarget == null) {
            folderOpen = false;
            folderView.setVisibility(View.GONE);
        }
        appPickerOpen = true;
        if (appPickerSearch != null) {
            appPickerSearch.setText("");
        }
        rebuildAppPickerRows("");
        appPickerView.setVisibility(View.VISIBLE);
        appPickerView.setAlpha(0f);
        appPickerView.setScaleX(0.94f);
        appPickerView.setScaleY(0.94f);
        appPickerView.setTranslationY(dp(18));
        animateGlassPanel(appPickerView, true);
    }

    private void closeAppPickerPanel() {
        if (!appPickerOpen) {
            return;
        }
        appPickerOpen = false;
        if (appPickerSearch != null) {
            appPickerSearch.clearFocus();
        }
        animateGlassPanel(appPickerView, false);
    }

    private void rebuildAppPickerRows(String queryText) {
        if (appPickerRows == null) {
            return;
        }
        String query = queryText.trim().toLowerCase(Locale.ROOT);
        pickerFilteredApps.clear();
        for (AppEntry app : apps) {
            if (hiddenPackages.contains(app.resolveInfo.activityInfo.packageName)) {
                continue;
            }
            if (query.isEmpty() || app.label.toLowerCase(Locale.ROOT).contains(query)) {
                pickerFilteredApps.add(app);
            }
        }
        appPickerRows.removeAllViews();
        for (AppEntry app : pickerFilteredApps) {
            String pkg = app.resolveInfo.activityInfo.packageName;
            boolean alreadyOnDesktop = pendingFolderTarget != null
                    ? isAppInFolder(pendingFolderTarget, pkg)
                    : isAppOnDesktop(pkg);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(5), dp(10), dp(5));
            row.setBackground(roundBackground(Color.TRANSPARENT, dp(12)));
            row.setOnHoverListener(this::handleHover);

            ImageView icon = new ImageView(this);
            icon.setImageDrawable(app.loadIcon(this));
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setBackground(roundBackground(0x26FFFFFF, dp(10)));
            icon.setClipToOutline(true);
            row.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));

            TextView label = new TextView(this);
            label.setText(app.label);
            label.setTextColor(textColor);
            label.setTextSize(14);
            label.setMaxLines(1);
            label.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            lp.leftMargin = dp(12);
            row.addView(label, lp);

            TextView badge = new TextView(this);
            badge.setText(alreadyOnDesktop
                    ? (pendingFolderTarget != null ? "W folderze" : "Na pulpicie") : "Dodaj");
            badge.setTextColor(alreadyOnDesktop ? Color.rgb(53, 200, 179) : textColor);
            badge.setTextSize(12);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(dp(12), 0, dp(12), 0);
            badge.setBackground(roundBackground(
                    alreadyOnDesktop ? 0x2E35C8B3 : (lightTheme ? 0x2EFFFFFF : 0x26FFFFFF), dp(10)));
            row.addView(badge, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));

            row.setOnClickListener(v -> {
                if (alreadyOnDesktop) {
                    if (pendingFolderTarget != null) {
                        Toast.makeText(this, "Aplikacja jest już w folderze", Toast.LENGTH_SHORT).show();
                    } else {
                        toggleAppOnDesktop(app);
                        rebuildAppPickerRows(appPickerSearch != null ? appPickerSearch.getText().toString() : "");
                    }
                } else {
                    int col = pendingPickCol;
                    int rowIdx = pendingPickRow;
                    pendingPickCol = -1;
                    pendingPickRow = -1;
                    closeAppPickerPanel();
                    addAppToDesktop(app, col, rowIdx);
                }
            });
            appPickerRows.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));
        }
    }

    private final class FileDropOverlayView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final DashPathEffect dash = new DashPathEffect(new float[]{14f, 10f}, 0f);
        private boolean dropActive;
        private Rect targetCell;

        FileDropOverlayView(Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
        }

        void setDropActive(boolean active) {
            dropActive = active;
            invalidate();
        }

        void setTargetCell(Rect cell) {
            targetCell = cell;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            paint.setPathEffect(null);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(dropActive ? 0x3A101D2A : 0x22101D2A);
            canvas.drawRect(0f, 0f, w, h, paint);

            float inset = dp(18);
            float bottomInset = dp(106);
            RectF frame = new RectF(inset, inset + dp(12), w - inset, h - bottomInset);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setPathEffect(dash);
            paint.setColor(dropActive ? 0xEE35C8B3 : 0xAAFFFFFF);
            canvas.drawRoundRect(frame, dp(26), dp(26), paint);
            paint.setPathEffect(null);

            if (targetCell != null && dropActive) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x4435C8B3);
                canvas.drawRoundRect(new RectF(targetCell), dp(16), dp(16), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setColor(0xFF35C8B3);
                canvas.drawRoundRect(new RectF(targetCell), dp(16), dp(16), paint);
            }

            float pillW = dp(310);
            float pillH = dp(52);
            RectF pill = new RectF((w - pillW) / 2f, dp(24), (w + pillW) / 2f, dp(24) + pillH);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(dropActive ? 0xDD1A3035 : 0xCC18202E);
            canvas.drawRoundRect(pill, dp(26), dp(26), paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(dropActive ? 0xFF35C8B3 : 0x88FFFFFF);
            canvas.drawRoundRect(pill, dp(26), dp(26), paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            paint.setTextSize(sp(13));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            String text = dropActive
                    ? "Puść plik, aby dodać go na pulpit"
                    : "Przeciągnij plik tutaj z Plików Huawei";
            canvas.drawText(text, pill.centerX(), pill.centerY() + sp(4.5f), paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }
    }

    private final class FileGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path pagePath = new Path();
        private final String ext;
        private final int badgeColor;

        FileGlyphView(Context context, String extension, String mimeType) {
            super(context);
            this.ext = extension != null && !extension.isEmpty() ? extension : "PLIK";
            this.badgeColor = pickBadgeColor(this.ext, mimeType);
        }

        private int pickBadgeColor(String e, String mime) {
            if ("PDF".equals(e) || (mime != null && mime.contains("pdf"))) {
                return 0xFFE5534B;
            }
            if ("ZIP".equals(e) || "RAR".equals(e) || "7Z".equals(e) || "TAR".equals(e) || "GZ".equals(e)) {
                return 0xFFD8963A;
            }
            if ("MP3".equals(e) || "WAV".equals(e) || "FLAC".equals(e) || "M4A".equals(e)
                    || (mime != null && mime.startsWith("audio/"))) {
                return 0xFF8B6CE8;
            }
            if ("MP4".equals(e) || "MKV".equals(e) || "MOV".equals(e) || "AVI".equals(e)
                    || (mime != null && mime.startsWith("video/"))) {
                return 0xFFDF6B57;
            }
            if ("DOC".equals(e) || "DOCX".equals(e) || "ODT".equals(e) || "RTF".equals(e)) {
                return 0xFF3B82D6;
            }
            if ("XLS".equals(e) || "XLSX".equals(e) || "CSV".equals(e) || "ODS".equals(e)) {
                return 0xFF3CA370;
            }
            if ("APK".equals(e)) {
                return 0xFF66B042;
            }
            if ("TXT".equals(e) || "MD".equals(e) || "JSON".equals(e) || "XML".equals(e)
                    || (mime != null && mime.startsWith("text/"))) {
                return 0xFF5C748F;
            }
            return 0xFF359E9A;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            float left = 11f * d;
            float top = 8f * d;
            float right = getWidth() - 11f * d;
            float bottom = getHeight() - 8f * d;
            float fold = 9f * d;
            float r = 4f * d;

            pagePath.reset();
            pagePath.moveTo(left + r, top);
            pagePath.lineTo(right - fold, top);
            pagePath.lineTo(right, top + fold);
            pagePath.lineTo(right, bottom - r);
            pagePath.quadTo(right, bottom, right - r, bottom);
            pagePath.lineTo(left + r, bottom);
            pagePath.quadTo(left, bottom, left, bottom - r);
            pagePath.lineTo(left, top + r);
            pagePath.quadTo(left, top, left + r, top);
            pagePath.close();

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xF5F6F8FB);
            canvas.drawPath(pagePath, paint);

            // Fold triangle
            Path foldPath = new Path();
            foldPath.moveTo(right - fold, top);
            foldPath.lineTo(right - fold, top + fold);
            foldPath.lineTo(right, top + fold);
            foldPath.close();
            paint.setColor(0xFFD0D8E4);
            canvas.drawPath(foldPath, paint);

            // Subtle lines on document
            paint.setColor(0x33768396);
            paint.setStrokeWidth(1.4f * d);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(left + 5f * d, top + 11f * d, right - 9f * d, top + 11f * d, paint);
            canvas.drawLine(left + 5f * d, top + 16f * d, right - 6f * d, top + 16f * d, paint);

            // Extension badge pill
            float badgeTop = bottom - 17f * d;
            RectF badge = new RectF(left + 2.5f * d, badgeTop, right - 2.5f * d, bottom - 3.5f * d);
            paint.setColor(badgeColor);
            canvas.drawRoundRect(badge, 4f * d, 4f * d, paint);

            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            paint.setTextSize((ext.length() >= 4 ? 7.2f : 8.2f) * d);
            canvas.drawText(ext, badge.centerX(), badge.centerY() + 2.7f * d, paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }
    }

    // ==================== Folders & Web Shortcuts ====================

    private boolean isAppInFolder(DesktopItem folder, String packageName) {
        if (folder == null) {
            return false;
        }
        for (DesktopItem child : folder.children) {
            if (child.isApp() && packageName.equals(child.packageName)) {
                return true;
            }
            if (child.isFolder() && isAppInFolder(child, packageName)) {
                return true;
            }
        }
        return false;
    }

    private View buildMiniFolderPreviewCell(DesktopItem child) {
        FrameLayout cell = new FrameLayout(this);
        cell.setBackground(roundBackground(lightTheme ? 0x55FFFFFF : 0x38FFFFFF, dp(5)));
        cell.setClipToOutline(true);
        cell.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        if (child == null) {
            cell.setAlpha(0.22f);
            return cell;
        }
        if (child.isApp()) {
            AppEntry app = findApp(child.packageName);
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (app != null) {
                img.setImageDrawable(app.loadIcon(this));
            } else {
                try {
                    img.setImageDrawable(getPackageManager().getApplicationIcon(child.packageName));
                } catch (Exception ignored) {
                }
            }
            cell.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isFolder()) {
            cell.setBackground(roundBackground(lightTheme ? 0x44FFFFFF : 0x2CFFFFFF, dp(5)));
            FolderGlyphView fg = new FolderGlyphView(this);
            cell.addView(fg, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isWeb()) {
            TextView w = new TextView(this);
            String t = child.label != null && !child.label.isEmpty()
                    ? child.label.substring(0, 1).toUpperCase(Locale.ROOT) : "W";
            w.setText(t);
            w.setTextColor(Color.WHITE);
            w.setTextSize(9);
            w.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            w.setGravity(Gravity.CENTER);
            cell.setBackground(roundBackground(0xFF3588C8, dp(5)));
            cell.addView(w, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isImage()) {
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cell.addView(thumb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            desktopStore.loadThumbnail(child, dp(22), thumb::setImageBitmap);
        } else {
            cell.setBackground(roundBackground(0xFFE5EDF5, dp(5)));
            TextView ext = new TextView(this);
            String e = child.extension();
            ext.setText(e.length() > 3 ? e.substring(0, 3) : (e.isEmpty() ? "P" : e));
            ext.setTextColor(0xFF2B3A4E);
            ext.setTextSize(6.5f);
            ext.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            ext.setGravity(Gravity.CENTER);
            cell.addView(ext, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return cell;
    }

    private View buildFolderPreviewView(DesktopItem folder) {
        if (folder.children.isEmpty()) {
            FrameLayout glyphWrap = new FrameLayout(this);
            glyphWrap.addView(new FolderGlyphView(this), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return glyphWrap;
        }
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(7), dp(7), dp(7), dp(7));
        grid.setGravity(Gravity.CENTER);
        for (int r = 0; r < 2; r++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setGravity(Gravity.CENTER);
            for (int c = 0; c < 2; c++) {
                int idx = r * 2 + c;
                View mini = buildMiniFolderPreviewCell(
                        idx < folder.children.size() ? folder.children.get(idx) : null);
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(19), dp(19));
                if (c == 1) {
                    mp.leftMargin = dp(4);
                }
                rowLayout.addView(mini, mp);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r == 1) {
                rp.topMargin = dp(4);
            }
            grid.addView(rowLayout, rp);
        }
        return grid;
    }

    private LinearLayout folderToolbarButton(String label, String glyphKey, Runnable action) {
        LinearLayout button = new LinearLayout(this);
        button.setOrientation(LinearLayout.HORIZONTAL);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), 0, dp(10), 0);
        button.setContentDescription(label);
        button.setTooltipText(label);
        button.setBackground(glassInteractiveBackground(
                glassChipColor(),
                lightTheme ? 0x48FFFFFF : 0x30FFFFFF,
                lightTheme ? 0x26000000 : 0x2EFFFFFF,
                dp(10)));
        button.setOnHoverListener(this::handleHover);
        MenuGlyphView glyph = new MenuGlyphView(this, glyphKey, textColor);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(14), dp(14));
        gp.rightMargin = dp(5);
        button.addView(glyph, gp);
        TextView text = new TextView(this);
        text.setText(label);
        text.setTextColor(textColor);
        text.setTextSize(12);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setSingleLine(true);
        button.addView(text);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void showFolderMenuAtTouch(DesktopItem folder, View source, MotionEvent event) {
        if (folder == null || rootView == null) {
            return;
        }
        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        source.getLocationOnScreen(loc);
        rootView.getLocationOnScreen(rootLoc);
        showFolderContextMenuAt(folder,
                loc[0] - rootLoc[0] + event.getX(),
                loc[1] - rootLoc[1] + event.getY());
    }

    private BlurView buildFolderPanel() {
        int folderCorner = dp(24);
        BlurView panel = createGlassSurface(PILL_BLUR_RADIUS, folderCorner, glassTint);
        panel.setVisibility(View.GONE);
        panel.setClickable(true);
        panel.setOnClickListener(v -> {
            if (activeContextMenu != null) {
                dismissContextMenu();
            }
        });

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(16), dp(20), dp(16));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        folderBackBtn = glassGlyphActionButton("back", "Wróć", 40);
        folderBackBtn.setOnClickListener(v -> navigateFolderBack());
        LinearLayout.LayoutParams backParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        backParams.rightMargin = dp(6);
        header.addView(folderBackBtn, backParams);

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        titleWrap.setGravity(Gravity.CENTER_VERTICAL);
        titleWrap.setOnClickListener(v -> {
            if (openFolderItem != null) {
                showRenameFolderDialog(openFolderItem);
            }
        });

        folderTitleView = new TextView(this);
        folderTitleView.setText("Folder");
        folderTitleView.setTextColor(textColor);
        folderTitleView.setTextSize(18);
        folderTitleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        folderTitleView.setSingleLine(true);
        folderTitleView.setEllipsize(TextUtils.TruncateAt.END);
        titleWrap.addView(folderTitleView);

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);

        folderCountView = new TextView(this);
        folderCountView.setText("0 elementów");
        folderCountView.setTextColor(mutedColor);
        folderCountView.setTextSize(11);
        folderCountView.setIncludeFontPadding(false);
        metaRow.addView(folderCountView);

        folderPathView = new TextView(this);
        folderPathView.setText("");
        folderPathView.setTextColor(mutedColor);
        folderPathView.setTextSize(11);
        folderPathView.setIncludeFontPadding(false);
        folderPathView.setSingleLine(true);
        folderPathView.setEllipsize(TextUtils.TruncateAt.START);
        LinearLayout.LayoutParams pathParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        pathParams.leftMargin = dp(10);
        metaRow.addView(folderPathView, pathParams);
        titleWrap.addView(metaRow);
        header.addView(titleWrap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout menuBtn = glassGlyphActionButton("more", "Menu folderu", 40);
        menuBtn.setOnClickListener(v -> {
            if (openFolderItem != null) {
                showFolderAddMenu(openFolderItem, v);
            }
        });
        LinearLayout.LayoutParams menuParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        menuParams.leftMargin = dp(8);
        header.addView(menuBtn, menuParams);

        FrameLayout closeBtn = glassGlyphActionButton("close", "Zamknij folder", 40);
        closeBtn.setOnClickListener(v -> closeFolderPanel());
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        closeParams.leftMargin = dp(8);
        header.addView(closeBtn, closeParams);
        content.addView(header);

        View headerDivider = new View(this);
        headerDivider.setBackgroundColor(glassDividerColor());
        LinearLayout.LayoutParams hdParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        hdParams.topMargin = dp(12);
        content.addView(headerDivider, hdParams);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(0, dp(10), 0, dp(2));

        LinearLayout newFolderBtn = folderToolbarButton("Nowy folder", "folder", () -> {
            if (openFolderItem != null) {
                showCreateFolderDialog(-1, -1, openFolderItem);
            }
        });
        LinearLayout.LayoutParams tb1 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        tb1.rightMargin = dp(6);
        toolbar.addView(newFolderBtn, tb1);

        LinearLayout addAppBtn = folderToolbarButton("Dodaj aplikację", "add", () -> {
            if (openFolderItem != null) {
                pendingFolderTarget = openFolderItem;
                showAppPickerPanel(-1, -1);
            }
        });
        LinearLayout.LayoutParams tb2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        tb2.rightMargin = dp(6);
        toolbar.addView(addAppBtn, tb2);

        LinearLayout importBtn = folderToolbarButton("Importuj plik", "import", () -> {
            if (openFolderItem != null) {
                pendingFolderTarget = openFolderItem;
                pickFilesToImport(-1, -1);
            }
        });
        LinearLayout.LayoutParams tb3 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        tb3.rightMargin = dp(6);
        toolbar.addView(importBtn, tb3);

        LinearLayout pasteBtn = folderToolbarButton("Wklej", "paste", () -> {
            if (openFolderItem != null) {
                pendingFolderTarget = openFolderItem;
                pasteFromClipboard(-1, -1);
            }
        });
        LinearLayout.LayoutParams tb4 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        tb4.rightMargin = dp(6);
        toolbar.addView(pasteBtn, tb4);

        LinearLayout webBtn = folderToolbarButton("Skrót web", "web", () -> {
            if (openFolderItem != null) {
                showCreateWebShortcutDialog(-1, -1, openFolderItem);
            }
        });
        LinearLayout.LayoutParams tb5 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        tb5.rightMargin = dp(6);
        toolbar.addView(webBtn, tb5);

        LinearLayout renameBtn = folderToolbarButton("Zmień nazwę", "edit", () -> {
            if (openFolderItem != null) {
                showRenameFolderDialog(openFolderItem);
            }
        });
        toolbar.addView(renameBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        HorizontalScrollView toolbarScroll = new HorizontalScrollView(this);
        toolbarScroll.setHorizontalScrollBarEnabled(false);
        toolbarScroll.addView(toolbar, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(toolbarScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout emptyBox = new LinearLayout(this);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(Gravity.CENTER);
        emptyBox.setPadding(dp(24), dp(24), dp(24), dp(24));
        emptyBox.setBackground(glassInteractiveBackground(
                Color.TRANSPARENT, glassHoverColor(),
                lightTheme ? 0x20000000 : 0x26FFFFFF, dp(16)));
        emptyBox.setOnHoverListener(this::handleHover);

        FrameLayout emptyBadge = new FrameLayout(this);
        emptyBadge.setBackground(roundBackground(glassChipColor(), dp(18)));
        emptyBadge.addView(new FolderGlyphView(this), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emptyBadge.addView(new GlassBorderView(this, dp(18)), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emptyBox.addView(emptyBadge, new LinearLayout.LayoutParams(dp(60), dp(60)));

        TextView emptyHint = new TextView(this);
        emptyHint.setText("Folder jest pusty");
        emptyHint.setTextColor(textColor);
        emptyHint.setTextSize(15);
        emptyHint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        emptyHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ehParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ehParams.topMargin = dp(14);
        emptyBox.addView(emptyHint, ehParams);

        TextView emptySub = new TextView(this);
        emptySub.setText("Użyj przycisków u góry lub kliknij prawym przyciskiem");
        emptySub.setTextColor(mutedColor);
        emptySub.setTextSize(12);
        emptySub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams esParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        esParams.topMargin = dp(4);
        emptyBox.addView(emptySub, esParams);

        emptyBox.setOnClickListener(v -> {
            if (openFolderItem != null) {
                showFolderAddMenu(openFolderItem, v);
            }
        });
        emptyBox.setOnLongClickListener(v -> {
            if (openFolderItem != null) {
                showFolderAddMenu(openFolderItem, v);
            }
            return true;
        });
        emptyBox.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0
                    && openFolderItem != null) {
                showFolderMenuAtTouch(openFolderItem, v, event);
                return true;
            }
            return false;
        });
        folderEmptyView = emptyBox;
        content.addView(folderEmptyView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        folderGridContainer = new LinearLayout(this);
        folderGridContainer.setOrientation(LinearLayout.VERTICAL);
        folderGridContainer.setPadding(0, dp(12), 0, dp(8));
        GestureDetector folderEmptyGesture = new GestureDetector(this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown(MotionEvent e) {
                        return true;
                    }

                    @Override
                    public void onLongPress(MotionEvent e) {
                        if (openFolderItem != null) {
                            folderGridContainer.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            showFolderMenuAtTouch(openFolderItem, folderGridContainer, e);
                        }
                    }
                });
        scroll.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0
                    && openFolderItem != null) {
                showFolderMenuAtTouch(openFolderItem, v, event);
                return true;
            }
            folderEmptyGesture.onTouchEvent(event);
            return false;
        });
        scroll.addView(folderGridContainer, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        panel.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addGlassBorder(panel, folderCorner);
        return panel;
    }

    private void openFolderPanel(DesktopItem folder) {
        dismissContextMenu();
        if (drawerOpen) {
            drawerOpen = false;
            drawerView.setVisibility(View.GONE);
        }
        if (settingsOpen) {
            settingsOpen = false;
            settingsView.setVisibility(View.GONE);
        }
        if (appManagerOpen) {
            appManagerOpen = false;
            appManagerView.setVisibility(View.GONE);
        }
        if (appPickerOpen) {
            appPickerOpen = false;
            appPickerView.setVisibility(View.GONE);
        }
        folderStack.clear();
        folderStack.add(folder);
        openFolderItem = folder;
        folderOpen = true;
        refreshFolderContents();
        folderView.setVisibility(View.VISIBLE);
        folderView.setAlpha(0f);
        folderView.setScaleX(0.92f);
        folderView.setScaleY(0.92f);
        folderView.setTranslationY(dp(14));
        animateGlassPanel(folderView, true);
    }

    private void openNestedFolder(DesktopItem folder) {
        if (folder == null) {
            return;
        }
        if (!folderOpen || openFolderItem == null) {
            openFolderPanel(folder);
            return;
        }
        dismissContextMenu();
        folderStack.add(folder);
        openFolderItem = folder;
        refreshFolderContents();
        folderGridContainer.setAlpha(0f);
        folderGridContainer.animate().alpha(1f).setDuration(140).start();
    }

    private void navigateFolderBack() {
        if (!folderOpen) {
            return;
        }
        dismissContextMenu();
        if (folderStack.size() > 1) {
            folderStack.remove(folderStack.size() - 1);
            openFolderItem = folderStack.get(folderStack.size() - 1);
            refreshFolderContents();
            folderGridContainer.setAlpha(0f);
            folderGridContainer.animate().alpha(1f).setDuration(140).start();
        } else {
            closeFolderPanel();
        }
    }

    private void closeFolderPanel() {
        if (!folderOpen) {
            return;
        }
        folderOpen = false;
        dismissContextMenu();
        folderStack.clear();
        animateGlassPanel(folderView, false);
        openFolderItem = null;
    }

    private void refreshFolderContents() {
        if (openFolderItem == null || folderGridContainer == null || folderTitleView == null) {
            return;
        }
        folderTitleView.setText(openFolderItem.label);
        if (folderCountView != null) {
            int count = openFolderItem.children.size();
            folderCountView.setText(formatFolderItemCount(count));
        }
        if (folderPathView != null) {
            StringBuilder path = new StringBuilder("Pulpit");
            for (DesktopItem stackItem : folderStack) {
                path.append(" › ").append(stackItem.label);
            }
            folderPathView.setText(path.toString());
        }
        if (folderBackBtn != null) {
            String backDescription = folderStack.size() > 1
                    ? "Wróć do folderu nadrzędnego" : "Zamknij folder";
            folderBackBtn.setContentDescription(backDescription);
            folderBackBtn.setTooltipText(backDescription);
        }
        folderGridContainer.removeAllViews();
        boolean empty = openFolderItem.children.isEmpty();
        if (folderEmptyView != null) {
            folderEmptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        }
        if (empty) {
            return;
        }
        int panelWidth = folderView != null && folderView.getWidth() > 0
                ? folderView.getWidth()
                : Math.min(dp(720), getResources().getDisplayMetrics().widthPixels - dp(72));
        int available = Math.max(dp(240), panelWidth - dp(40));
        int cols = Math.max(4, Math.min(8, available / dp(98)));
        LinearLayout currentRow = null;
        for (int i = 0; i < openFolderItem.children.size(); i++) {
            if (i % cols == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setGravity(Gravity.START);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) {
                    rp.topMargin = dp(10);
                }
                folderGridContainer.addView(currentRow, rp);
            }
            DesktopItem child = openFolderItem.children.get(i);
            View childView = buildFolderChildIconView(openFolderItem, child);
            currentRow.addView(childView, new LinearLayout.LayoutParams(
                    0, dp(ICON_CELL_HEIGHT_DP), 1f));
        }
        // Pad last row so icons stay left-aligned in crisp columns
        int remainder = openFolderItem.children.size() % cols;
        if (remainder != 0 && currentRow != null) {
            for (int k = remainder; k < cols; k++) {
                currentRow.addView(new View(this), new LinearLayout.LayoutParams(0, dp(1), 1f));
            }
        }
    }

    private View buildFolderChildIconView(DesktopItem folder, DesktopItem child) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        container.setPadding(dp(4), dp(4), dp(4), dp(4));
        container.setContentDescription(child.label);
        container.setTooltipText(child.label);
        container.setOnHoverListener(this::handleHover);

        FrameLayout tile = new FrameLayout(this);
        int tileSize = dp(ICON_TILE_DP);
        tile.setBackground(roundBackground(lightTheme ? 0x34FFFFFF : 0x18FFFFFF, dp(16)));
        tile.setClipToOutline(true);
        tile.setOutlineProvider(ViewOutlineProvider.BACKGROUND);

        if (child.isApp()) {
            AppEntry app = findApp(child.packageName);
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setPadding(dp(5), dp(5), dp(5), dp(5));
            if (app != null) {
                img.setImageDrawable(app.loadIcon(this));
            } else {
                try {
                    img.setImageDrawable(getPackageManager().getApplicationIcon(child.packageName));
                } catch (Exception ignored) {
                    img.setImageResource(android.R.drawable.sym_def_app_icon);
                }
            }
            tile.addView(img, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isFolder()) {
            tile.setBackground(roundBackground(lightTheme ? 0x5AFFFFFF : 0x30FFFFFF, dp(16)));
            tile.addView(buildFolderPreviewView(child), new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isWeb()) {
            tile.addView(new WebGlyphView(this, child.label, child.shortHost()),
                    new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else if (child.isImage()) {
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tile.addView(thumb, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            desktopStore.loadThumbnail(child, tileSize, thumb::setImageBitmap);
        } else {
            tile.addView(new FileGlyphView(this, child.extension(), child.mimeType),
                    new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        tile.addView(new GlassBorderView(this, dp(16)), new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        container.addView(tile, new LinearLayout.LayoutParams(tileSize, tileSize));

        TextView label = new TextView(this);
        label.setText(child.label);
        label.setTextColor(textColor);
        label.setTextSize(11);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(5);
        container.addView(label, lp);

        if (child.isApp() && activeBackgroundPackages.contains(child.packageName)) {
            float d = getResources().getDisplayMetrics().density;
            int dotSize = Math.max(4, Math.round(3.5f * d));
            View dot = new View(this);
            dot.setBackground(roundBackground(lightTheme ? 0x6B202734 : 0x88FFFFFF, dotSize));
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotLp.topMargin = dp(3);
            container.addView(dot, dotLp);
        }

        container.setBackground(glassInteractiveBackground(
                Color.TRANSPARENT, glassHoverColor(),
                lightTheme ? 0x20000000 : 0x26FFFFFF, dp(16)));
        container.setOnClickListener(v -> {
            v.animate().cancel();
            v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                    .start();
            if (child.isFolder()) {
                openNestedFolder(child);
            } else {
                openDesktopItem(child, v);
            }
        });
        container.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            showFolderChildMenu(folder, child, v);
            return true;
        });
        container.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                    && (event.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0) {
                showFolderChildMenu(folder, child, v);
                return true;
            }
            return false;
        });
        return container;
    }

    private void showFolderAddMenu(DesktopItem folder, View anchor) {
        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        anchor.getLocationOnScreen(loc);
        rootView.getLocationOnScreen(rootLoc);
        showFolderContextMenuAt(folder, loc[0] - rootLoc[0], loc[1] - rootLoc[1] + anchor.getHeight() + dp(6));
    }

    private void showFolderContextMenuAt(DesktopItem folder, float x, float y) {
        showDesktopContextMenuAt(x, y, folder.label,
                new String[]{
                        "Utwórz folder…",
                        "Dodaj aplikację…",
                        "Importuj plik…",
                        "Wklej plik",
                        "Utwórz skrót web…",
                        "Zmień nazwę…"
                },
                new Runnable[]{
                        () -> showCreateFolderDialog(-1, -1, folder),
                        () -> {
                            pendingFolderTarget = folder;
                            showAppPickerPanel(-1, -1);
                        },
                        () -> {
                            pendingFolderTarget = folder;
                            pickFilesToImport(-1, -1);
                        },
                        () -> {
                            pendingFolderTarget = folder;
                            pasteFromClipboard(-1, -1);
                        },
                        () -> showCreateWebShortcutDialog(-1, -1, folder),
                        () -> showRenameFolderDialog(folder)
                });
    }

    private void showFolderChildMenu(DesktopItem folder, DesktopItem child, View anchor) {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        if (child.isFolder()) {
            labels.add("Otwórz");
            actions.add(() -> openNestedFolder(child));
            labels.add("Zmień nazwę…");
            actions.add(() -> showRenameFolderDialog(child));
            labels.add("Przenieś na pulpit");
            actions.add(() -> {
                folder.children.remove(child);
                int[] cell = findFreeCell(-1, -1, null);
                child.col = cell[0];
                child.row = cell[1];
                desktopItems.add(child);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                refreshFolderContents();
                Toast.makeText(this, "Przeniesiono „" + child.label + "” na pulpit", Toast.LENGTH_SHORT).show();
            });
            labels.add("Usuń folder");
            actions.add(() -> {
                folder.children.remove(child);
                desktopStore.deleteFileIfOwned(child);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                refreshFolderContents();
            });
        } else {
            labels.add("Otwórz");
            actions.add(() -> openDesktopItem(child, anchor));
            if (child.isFile()) {
                labels.add("Udostępnij…");
                actions.add(() -> {
                    try {
                        startActivity(desktopStore.buildShareIntent(child));
                    } catch (Exception ignored) {
                        Toast.makeText(this, "Nie można udostępnić pliku", Toast.LENGTH_SHORT).show();
                    }
                });
                labels.add("Informacje");
                actions.add(() -> showFileInfoDialog(child));
            }
            if (child.isApp() && activeBackgroundPackages.contains(child.packageName)) {
                labels.add("Zamknij aplikację");
                actions.add(() -> closeRunningApp(child.packageName, child.label));
            }
            labels.add("Przenieś na pulpit");
            actions.add(() -> {
                folder.children.remove(child);
                int[] cell = findFreeCell(-1, -1, null);
                child.col = cell[0];
                child.row = cell[1];
                desktopItems.add(child);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                refreshFolderContents();
                Toast.makeText(this, "Przeniesiono „" + child.label + "” na pulpit", Toast.LENGTH_SHORT).show();
            });
            labels.add("Usuń z folderu");
            actions.add(() -> {
                folder.children.remove(child);
                if (child.isFile()) {
                    desktopStore.deleteFileIfOwned(child);
                }
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                refreshFolderContents();
            });
        }

        int[] loc = new int[2];
        int[] rootLoc = new int[2];
        anchor.getLocationOnScreen(loc);
        rootView.getLocationOnScreen(rootLoc);
        View preview = child.isApp() && findApp(child.packageName) != null
                ? buildAppPreviewCard(findApp(child.packageName),
                    activeBackgroundPackages.contains(child.packageName))
                : null;
        showDesktopContextMenuWithPreview(
                loc[0] - rootLoc[0] + anchor.getWidth() + dp(4),
                loc[1] - rootLoc[1],
                preview, child.label, anchor,
                labels.toArray(new String[0]), actions.toArray(new Runnable[0]));
    }

    private void dismissGlassDialog() {
        if (activeGlassDialog != null && rootView != null) {
            final View dialog = activeGlassDialog;
            activeGlassDialog = null;
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
            dialog.animate().cancel();
            dialog.animate().alpha(0f).setDuration(120)
                    .withEndAction(() -> rootView.removeView(dialog)).start();
        }
    }

    private EditText makeGlassInput(String hint, String initialText) {
        EditText input = new EditText(this);
        input.setHint(hint);
        if (initialText != null) {
            input.setText(initialText);
            input.setSelection(initialText.length());
        }
        input.setSingleLine(true);
        input.setTextColor(textColor);
        input.setHintTextColor(mutedColor);
        input.setTextSize(14);
        input.setPadding(dp(14), 0, dp(14), 0);
        input.setBackground(roundBackground(lightTheme ? 0x36FFFFFF : 0x22FFFFFF, dp(14)));
        return input;
    }

    private void showGlassDialog(String title, View body, String negativeLabel,
                                 String positiveLabel, Runnable onPositive, View focusTarget) {
        dismissContextMenu();
        dismissGlassDialog();

        FrameLayout scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0x28000000);
        scrim.setElevation(dp(36));
        scrim.setClickable(true);
        scrim.setOnClickListener(v -> dismissGlassDialog());

        int dialogWidth = Math.min(dp(380),
                (rootView.getWidth() > 0 ? rootView.getWidth() : getResources().getDisplayMetrics().widthPixels) - dp(40));

        BlurView card = createGlassSurface(PILL_BLUR_RADIUS, dp(28), glassTint);
        card.setClickable(true);
        card.setElevation(dp(38));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(20), dp(22), dp(18));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(textColor);
        titleView.setTextSize(17);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        content.addView(titleView);

        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin = dp(14);
        bodyParams.bottomMargin = dp(18);
        content.addView(body, bodyParams);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        if (negativeLabel != null) {
            TextView cancelBtn = new TextView(this);
            cancelBtn.setText(negativeLabel);
            cancelBtn.setTextColor(mutedColor);
            cancelBtn.setTextSize(13.5f);
            cancelBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            cancelBtn.setGravity(Gravity.CENTER);
            cancelBtn.setPadding(dp(16), 0, dp(16), 0);
            cancelBtn.setBackground(roundBackground(lightTheme ? 0x26FFFFFF : 0x18FFFFFF, dp(14)));
            cancelBtn.setOnHoverListener(this::handleHover);
            cancelBtn.setOnClickListener(v -> dismissGlassDialog());
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
            cp.rightMargin = dp(8);
            buttons.addView(cancelBtn, cp);
        }

        TextView okBtn = new TextView(this);
        okBtn.setText(positiveLabel);
        okBtn.setTextColor(textColor);
        okBtn.setTextSize(13.5f);
        okBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setPadding(dp(18), 0, dp(18), 0);
        okBtn.setBackground(roundBackground(lightTheme ? 0x80FFFFFF : 0x36FFFFFF, dp(14)));
        okBtn.setOnHoverListener(this::handleHover);
        okBtn.setOnClickListener(v -> {
            dismissGlassDialog();
            if (onPositive != null) {
                onPositive.run();
            }
        });
        buttons.addView(okBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        content.addView(buttons);

        content.measure(View.MeasureSpec.makeMeasureSpec(dialogWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.UNSPECIFIED);
        int dialogH = content.getMeasuredHeight();
        card.addView(content, new FrameLayout.LayoutParams(dialogWidth, dialogH));
        card.addView(new GlassBorderView(this, dp(28)),
                new FrameLayout.LayoutParams(dialogWidth, dialogH));

        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(
                dialogWidth, dialogH, Gravity.CENTER);
        scrim.addView(card, cardParams);

        activeGlassDialog = scrim;
        scrim.setAlpha(0f);
        card.setScaleX(0.93f);
        card.setScaleY(0.93f);
        rootView.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrim.animate().alpha(1f).setDuration(150).start();
        card.animate().scaleX(1f).scaleY(1f).setDuration(180)
                .setInterpolator(new DecelerateInterpolator()).start();

        if (focusTarget != null) {
            focusTarget.post(() -> {
                focusTarget.requestFocus();
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(focusTarget,
                            android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                }
            });
        }
    }

    private void showGlassInfoDialog(String title, String message, String actionLabel, Runnable action) {
        TextView msg = new TextView(this);
        msg.setText(message);
        msg.setTextColor(mutedColor);
        msg.setTextSize(13.5f);
        msg.setLineSpacing(dp(3), 1f);
        showGlassDialog(title, msg, actionLabel != null ? "Zamknij" : null,
                actionLabel != null ? actionLabel : "OK", action, null);
    }

    private void showCreateFolderDialog(int col, int row) {
        showCreateFolderDialog(col, row, null);
    }

    private void showCreateFolderDialog(int col, int row, DesktopItem targetFolder) {
        EditText input = makeGlassInput("np. Praca, Gry, Dokumenty", null);
        input.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));

        String title = targetFolder != null ? "Nowy folder w „" + targetFolder.label + "”" : "Nowy folder";
        showGlassDialog(title, wrap, "Anuluj", "Utwórz", () -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                name = "Nowy folder";
            }
            if (targetFolder != null) {
                DesktopItem folder = DesktopItem.createFolder(
                        "folder_" + System.currentTimeMillis(), name, 0, 0);
                targetFolder.children.add(folder);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                if (folderOpen && openFolderItem == targetFolder) {
                    refreshFolderContents();
                }
                Toast.makeText(this, "Utworzono folder „" + name + "” w „"
                        + targetFolder.label + "”", Toast.LENGTH_SHORT).show();
                return;
            }
            int[] cell = findFreeCell(col, row, null);
            DesktopItem folder = DesktopItem.createFolder(
                    "folder_" + System.currentTimeMillis(), name, cell[0], cell[1]);
            desktopItems.add(folder);
            desktopStore.saveItems(desktopItems);
            refreshDesktopIcons();
            Toast.makeText(this, "Utworzono folder „" + name + "”", Toast.LENGTH_SHORT).show();
        }, input);
    }

    private void showRenameFolderDialog(DesktopItem folder) {
        EditText input = makeGlassInput("Nazwa folderu", folder.label);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));

        showGlassDialog("Zmień nazwę folderu", wrap, "Anuluj", "Zapisz", () -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                folder.label = name;
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                if (folderOpen) {
                    refreshFolderContents();
                }
            }
        }, input);
    }

    private void showCreateWebShortcutDialog(int col, int row, DesktopItem targetFolder) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        EditText urlInput = makeGlassInput("https://example.com", null);
        urlInput.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
        form.addView(urlInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));

        EditText nameInput = makeGlassInput("Nazwa skrótu (opcjonalnie)", null);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        np.topMargin = dp(10);
        form.addView(nameInput, np);

        showGlassDialog("Nowy skrót web", form, "Anuluj", "Utwórz", () -> {
            String rawUrl = urlInput.getText().toString().trim();
            if (rawUrl.isEmpty()) {
                Toast.makeText(this, "Podaj adres strony", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                rawUrl = "https://" + rawUrl;
            }
            String name = nameInput.getText().toString().trim();
            DesktopItem webItem = DesktopItem.createWeb(
                    "web_" + System.currentTimeMillis(), name.isEmpty() ? rawUrl : name,
                    rawUrl, 0, 0);
            if (name.isEmpty()) {
                webItem.label = webItem.shortHost();
            }
            if (targetFolder != null) {
                targetFolder.children.add(webItem);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                if (folderOpen && openFolderItem == targetFolder) {
                    refreshFolderContents();
                }
                Toast.makeText(this, "Dodano skrót „" + webItem.label + "” do folderu",
                        Toast.LENGTH_SHORT).show();
            } else {
                int[] cell = findFreeCell(col, row, null);
                webItem.col = cell[0];
                webItem.row = cell[1];
                desktopItems.add(webItem);
                desktopStore.saveItems(desktopItems);
                refreshDesktopIcons();
                Toast.makeText(this, "Utworzono skrót „" + webItem.label + "”",
                        Toast.LENGTH_SHORT).show();
            }
        }, urlInput);
    }

    private final class WebGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String initial;
        private final int accent;

        WebGlyphView(Context context, String label, String host) {
            super(context);
            String src = label != null && !label.isEmpty() ? label : host;
            this.initial = src != null && !src.isEmpty()
                    ? src.substring(0, 1).toUpperCase(Locale.ROOT) : "W";
            int hash = Math.abs((host != null ? host : "web").hashCode());
            int[] palette = new int[]{
                    0xFF2D86C9, 0xFF2E9E8F, 0xFF7B63D6, 0xFFD97B48, 0xFF429E6E, 0xFFC85D78
            };
            this.accent = palette[hash % palette.length];
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            paint.setShader(new LinearGradient(0, 0, w, h,
                    accent, Color.argb(235, Math.max(0, Color.red(accent) - 34),
                    Math.max(0, Color.green(accent) - 26), Math.max(0, Color.blue(accent) - 18)),
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);

            // Subtle globe ring
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * d);
            paint.setColor(0x45FFFFFF);
            canvas.drawCircle(w / 2f, h / 2f, w * 0.34f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(22f * d);
            canvas.drawText(initial, w / 2f, h / 2f + 7.5f * d, paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }
    }

    private String formatFolderItemCount(int count) {
        if (count == 1) {
            return "1 element";
        }
        int mod10 = count % 10;
        int mod100 = count % 100;
        if (mod10 >= 2 && mod10 <= 4 && !(mod100 >= 12 && mod100 <= 14)) {
            return count + " elementy";
        }
        return count + " elementów";
    }

    private final class FolderGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        FolderGlyphView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            float left = getWidth() * 0.2f;
            float right = getWidth() * 0.8f;
            float top = getHeight() * 0.29f;
            float bottom = getHeight() * 0.74f;
            float r = 3.2f * d;
            float tabW = (right - left) * 0.42f;
            float tabDrop = 4f * d;
            path.reset();
            path.moveTo(left + r, top);
            path.lineTo(left + tabW - r * 0.6f, top);
            path.lineTo(left + tabW + 2.5f * d, top + tabDrop);
            path.lineTo(right - r, top + tabDrop);
            path.quadTo(right, top + tabDrop, right, top + tabDrop + r);
            path.lineTo(right, bottom - r);
            path.quadTo(right, bottom, right - r, bottom);
            path.lineTo(left + r, bottom);
            path.quadTo(left, bottom, left, bottom - r);
            path.lineTo(left, top + r);
            path.quadTo(left, top, left + r, top);
            path.close();

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(lightTheme ? 0x2A202734 : 0x38FFFFFF);
            canvas.drawPath(path, paint);
            paint.setColor(lightTheme ? 0xB8202734 : 0xE6FFFFFF);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(TRAY_ICON_STROKE_DP * d);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawPath(path, paint);
        }
    }

    private final class MenuGlyphView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String kind;
        private final int tint;

        MenuGlyphView(Context context, String kind, int tint) {
            super(context);
            this.kind = kind;
            this.tint = tint;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float pad = Math.min(w, h) * 0.16f;
            float s = Math.min(w, h) - pad * 2f;

            paint.setColor(tint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.45f * d, s * 0.115f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            path.reset();

            switch (kind) {
                case "back":
                    path.moveTo(pad + s * 0.62f, pad);
                    path.lineTo(pad + s * 0.12f, cy);
                    path.lineTo(pad + s * 0.62f, h - pad);
                    canvas.drawPath(path, paint);
                    break;
                case "more":
                    paint.setStyle(Paint.Style.FILL);
                    float dotR = Math.max(1.4f * d, s * 0.085f);
                    canvas.drawCircle(cx - s * 0.32f, cy, dotR, paint);
                    canvas.drawCircle(cx, cy, dotR, paint);
                    canvas.drawCircle(cx + s * 0.32f, cy, dotR, paint);
                    break;
                case "close":
                    canvas.drawLine(pad + 1f * d, pad + 1f * d, w - pad - 1f * d, h - pad - 1f * d, paint);
                    canvas.drawLine(w - pad - 1f * d, pad + 1f * d, pad + 1f * d, h - pad - 1f * d, paint);
                    break;
                case "add":
                    canvas.drawLine(cx, pad, cx, h - pad, paint);
                    canvas.drawLine(pad, cy, w - pad, cy, paint);
                    break;
                case "edit":
                    path.moveTo(pad + s * 0.1f, h - pad - s * 0.1f);
                    path.lineTo(pad + s * 0.18f, h - pad - s * 0.36f);
                    path.lineTo(w - pad - s * 0.24f, pad + s * 0.06f);
                    path.lineTo(w - pad - s * 0.06f, pad + s * 0.24f);
                    path.lineTo(pad + s * 0.36f, h - pad - s * 0.18f);
                    path.close();
                    canvas.drawPath(path, paint);
                    break;
                case "window":
                    canvas.drawRoundRect(new RectF(pad, pad + s * 0.08f, w - pad, h - pad - s * 0.08f),
                            2.5f * d, 2.5f * d, paint);
                    canvas.drawLine(pad, pad + s * 0.34f, w - pad, pad + s * 0.34f, paint);
                    break;
                case "open":
                    canvas.drawRoundRect(new RectF(pad, pad + s * 0.18f, w - pad - s * 0.18f, h - pad),
                            2.5f * d, 2.5f * d, paint);
                    canvas.drawLine(cx, cy, w - pad, pad, paint);
                    canvas.drawLine(w - pad - s * 0.32f, pad, w - pad, pad, paint);
                    canvas.drawLine(w - pad, pad, w - pad, pad + s * 0.32f, paint);
                    break;
                case "pin":
                case "unpin":
                    canvas.drawLine(pad + s * 0.22f, pad + s * 0.16f, w - pad - s * 0.22f, pad + s * 0.16f, paint);
                    canvas.drawLine(pad + s * 0.3f, pad + s * 0.16f, pad + s * 0.24f, cy + s * 0.06f, paint);
                    canvas.drawLine(w - pad - s * 0.3f, pad + s * 0.16f, w - pad - s * 0.24f, cy + s * 0.06f, paint);
                    canvas.drawLine(pad + s * 0.14f, cy + s * 0.06f, w - pad - s * 0.14f, cy + s * 0.06f, paint);
                    canvas.drawLine(cx, cy + s * 0.06f, cx, h - pad, paint);
                    if ("unpin".equals(kind)) {
                        canvas.drawLine(pad, pad, w - pad, h - pad, paint);
                    }
                    break;
                case "delete":
                    canvas.drawLine(pad + s * 0.08f, pad + s * 0.22f, w - pad - s * 0.08f, pad + s * 0.22f, paint);
                    canvas.drawLine(pad + s * 0.32f, pad + s * 0.08f, w - pad - s * 0.32f, pad + s * 0.08f, paint);
                    canvas.drawRoundRect(new RectF(pad + s * 0.2f, pad + s * 0.22f, w - pad - s * 0.2f, h - pad),
                            2f * d, 2f * d, paint);
                    canvas.drawLine(cx - s * 0.1f, pad + s * 0.42f, cx - s * 0.1f, h - pad - s * 0.2f, paint);
                    canvas.drawLine(cx + s * 0.1f, pad + s * 0.42f, cx + s * 0.1f, h - pad - s * 0.2f, paint);
                    break;
                case "folder":
                    path.moveTo(pad, pad + s * 0.28f);
                    path.lineTo(pad + s * 0.38f, pad + s * 0.28f);
                    path.lineTo(pad + s * 0.48f, pad + s * 0.42f);
                    path.lineTo(w - pad, pad + s * 0.42f);
                    path.lineTo(w - pad, h - pad - s * 0.1f);
                    path.lineTo(pad, h - pad - s * 0.1f);
                    path.close();
                    canvas.drawPath(path, paint);
                    break;
                default:
                    drawSecondaryGlyph(canvas, d, w, h, cx, cy, pad, s);
                    break;
            }
        }

        private void drawSecondaryGlyph(Canvas canvas, float d, float w, float h,
                                        float cx, float cy, float pad, float s) {
            switch (kind) {
                case "paste":
                    canvas.drawRoundRect(new RectF(pad + s * 0.12f, pad + s * 0.16f, w - pad - s * 0.12f, h - pad),
                            2f * d, 2f * d, paint);
                    canvas.drawRoundRect(new RectF(pad + s * 0.3f, pad + s * 0.04f, w - pad - s * 0.3f, pad + s * 0.24f),
                            1.5f * d, 1.5f * d, paint);
                    break;
                case "import":
                    canvas.drawLine(cx, pad, cx, cy + s * 0.16f, paint);
                    canvas.drawLine(cx - s * 0.2f, cy - s * 0.04f, cx, cy + s * 0.16f, paint);
                    canvas.drawLine(cx + s * 0.2f, cy - s * 0.04f, cx, cy + s * 0.16f, paint);
                    canvas.drawLine(pad + s * 0.08f, h - pad - s * 0.06f, w - pad - s * 0.08f, h - pad - s * 0.06f, paint);
                    break;
                case "share":
                    canvas.drawLine(cx, h - pad - s * 0.22f, cx, pad + s * 0.08f, paint);
                    canvas.drawLine(cx - s * 0.2f, pad + s * 0.28f, cx, pad + s * 0.08f, paint);
                    canvas.drawLine(cx + s * 0.2f, pad + s * 0.28f, cx, pad + s * 0.08f, paint);
                    canvas.drawLine(pad + s * 0.14f, h - pad - s * 0.06f, w - pad - s * 0.14f, h - pad - s * 0.06f, paint);
                    break;
                case "web":
                    canvas.drawCircle(cx, cy, s * 0.44f, paint);
                    canvas.drawLine(pad + s * 0.08f, cy, w - pad - s * 0.08f, cy, paint);
                    canvas.drawOval(new RectF(cx - s * 0.2f, pad + s * 0.06f, cx + s * 0.2f, h - pad - s * 0.06f), paint);
                    break;
                case "info":
                    canvas.drawCircle(cx, cy, s * 0.44f, paint);
                    canvas.drawLine(cx, cy - s * 0.04f, cx, cy + s * 0.24f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(cx, cy - s * 0.2f, Math.max(1.2f * d, s * 0.07f), paint);
                    break;
                case "arrange":
                    float q = s * 0.36f;
                    canvas.drawRoundRect(new RectF(pad, pad, pad + q, pad + q), 1.5f * d, 1.5f * d, paint);
                    canvas.drawRoundRect(new RectF(w - pad - q, pad, w - pad, pad + q), 1.5f * d, 1.5f * d, paint);
                    canvas.drawRoundRect(new RectF(pad, h - pad - q, pad + q, h - pad), 1.5f * d, 1.5f * d, paint);
                    canvas.drawRoundRect(new RectF(w - pad - q, h - pad - q, w - pad, h - pad), 1.5f * d, 1.5f * d, paint);
                    break;
                case "settings":
                    canvas.drawCircle(cx, cy, s * 0.26f, paint);
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI * i / 3d;
                        canvas.drawLine(cx + (float) Math.cos(a) * s * 0.33f,
                                cy + (float) Math.sin(a) * s * 0.33f,
                                cx + (float) Math.cos(a) * s * 0.48f,
                                cy + (float) Math.sin(a) * s * 0.48f, paint);
                    }
                    break;
                case "move_out":
                    canvas.drawLine(pad + s * 0.08f, h - pad - s * 0.14f, w - pad - s * 0.22f, pad + s * 0.16f, paint);
                    canvas.drawLine(w - pad - s * 0.52f, pad + s * 0.16f, w - pad - s * 0.22f, pad + s * 0.16f, paint);
                    canvas.drawLine(w - pad - s * 0.22f, pad + s * 0.16f, w - pad - s * 0.22f, pad + s * 0.46f, paint);
                    break;
                default:
                    canvas.drawCircle(cx, cy, s * 0.24f, paint);
                    break;
            }
        }
    }
}