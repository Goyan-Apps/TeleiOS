package tw.nekomimi.nekogram.settings;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.statusbar.StatusBarConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.HeaderStudio.StudioColorPicker;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.StatusBar.StatusBarOverlayView;
import org.telegram.ui.Components.StatusBar.StatusBarStateProvider;

import java.util.ArrayList;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * iOS Status Bar Studio — settings screen with a pinned live preview (the real
 * StatusBarOverlayView in preview mode over a device-like strip) and scrollable
 * sections: General, Icons, Layout, Appearance, Advanced.
 * Every control writes to StatusBarConfig, which the live StatusBarController and the
 * preview apply in real time. Nothing is cosmetic: each setting is connected to
 * actual rendering or system state.
 */
public class StatusBarStudioActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SLIDER = 2;
    private static final int TYPE_COLOR = 3;
    private static final int TYPE_BUTTON = 4;
    private static final int TYPE_SHADOW = 5;
    private static final int TYPE_INFO = 6;
    private static final int TYPE_SELECT = 7;

    private static class Row {
        int type;
        String title;
        String key;
        int min, max;
        String action;
        String prefix;
        String[] options;
        int[] optionValues;
        int iconIndex = -1;

        static Row header(String title, String prefix) {
            Row r = new Row();
            r.type = TYPE_HEADER;
            r.title = title;
            r.prefix = prefix;
            return r;
        }

        static Row check(String title, String key, String prefix) {
            Row r = new Row();
            r.type = TYPE_CHECK;
            r.title = title;
            r.key = key;
            r.prefix = prefix;
            return r;
        }

        static Row slider(String title, String key, int min, int max, String prefix) {
            Row r = new Row();
            r.type = TYPE_SLIDER;
            r.title = title;
            r.key = key;
            r.min = min;
            r.max = max;
            r.prefix = prefix;
            return r;
        }

        static Row color(String title, String key, String prefix) {
            Row r = new Row();
            r.type = TYPE_COLOR;
            r.title = title;
            r.key = key;
            r.prefix = prefix;
            return r;
        }

        static Row button(String title, String action, String prefix) {
            Row r = new Row();
            r.type = TYPE_BUTTON;
            r.title = title;
            r.action = action;
            r.prefix = prefix;
            return r;
        }

        static Row select(String title, String key, String prefix, String[] options, int[] values) {
            Row r = new Row();
            r.type = TYPE_SELECT;
            r.title = title;
            r.key = key;
            r.prefix = prefix;
            r.options = options;
            r.optionValues = values;
            return r;
        }

        static Row shadow() {
            Row r = new Row();
            r.type = TYPE_SHADOW;
            return r;
        }

        static Row info(String title) {
            Row r = new Row();
            r.type = TYPE_INFO;
            r.title = title;
            return r;
        }
    }

    private final ArrayList<Row> rows = new ArrayList<>();
    private ListAdapter listAdapter;
    private RecyclerListView listView;
    private PreviewContainer previewContainer;

    private static String S(int res) {
        return LocaleController.getString(res);
    }

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        buildRows();
        return true;
    }

    private void buildRows() {
        rows.clear();
        // ---- General ----
        rows.add(Row.header(S(R.string.SB_SectionGeneral), "sb"));
        rows.add(Row.check(S(R.string.SB_EnableCustomStatusBar), StatusBarConfig.K_ENABLED, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowClock), StatusBarConfig.K_SHOW_CLOCK, "sb"));
        rows.add(Row.check(S(R.string.SB_BoldClock), StatusBarConfig.K_CLOCK_BOLD, "sb"));
        rows.add(Row.check(S(R.string.SB_BoldClock), StatusBarConfig.K_CLOCK_BOLD, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowBatteryPercent), StatusBarConfig.K_SHOW_BATTERY_PERCENT, "sb"));
        rows.add(Row.button(S(R.string.SB_RestoreAndroidStatusBar), "restore_android", "sb"));
        rows.add(Row.shadow());

        // ---- Icons ----
        rows.add(Row.header(S(R.string.SB_SectionIcons), "sb"));
        rows.add(Row.check(S(R.string.SB_ShowCellular), StatusBarConfig.K_SHOW_CELLULAR, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowWiFi), StatusBarConfig.K_SHOW_WIFI, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowSilent), StatusBarConfig.K_SHOW_SILENT, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowVibration), StatusBarConfig.K_SHOW_VIBRATION, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowAlarm), StatusBarConfig.K_SHOW_ALARM, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowVPN), StatusBarConfig.K_SHOW_VPN, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowBattery), StatusBarConfig.K_SHOW_BATTERY, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowNetworkTech), StatusBarConfig.K_SHOW_NETWORK, "sb"));
        rows.add(Row.check(S(R.string.SB_ShowGPS), StatusBarConfig.K_SHOW_GPS, "sb"));
        rows.add(Row.button(S(R.string.SB_ConfigureIcons), "configure_icons", "sb"));
        rows.add(Row.shadow());

        // ---- Layout ----
        rows.add(Row.header(S(R.string.SB_SectionLayout), "sb"));
        rows.add(Row.select(S(R.string.SB_ClockPosition), StatusBarConfig.K_CLOCK_POS, "sb",
            new String[]{S(R.string.SB_PosLeft), S(R.string.SB_PosRight)}, new int[]{0, 1}));
        rows.add(Row.select(S(R.string.SB_IconsPosition), StatusBarConfig.K_ICONS_POS, "sb",
            new String[]{S(R.string.SB_PosRight), S(R.string.SB_PosLeft)}, new int[]{0, 1}));
        rows.add(Row.slider(S(R.string.SB_HorizontalPadding), StatusBarConfig.K_PADDING_H, 4, 48, "sb"));
        rows.add(Row.slider(S(R.string.SB_VerticalOffset), StatusBarConfig.K_OFFSET_V, -10, 20, "sb"));
        rows.add(Row.slider(S(R.string.SB_IconSpacing), StatusBarConfig.K_ICON_SPACING, 2, 16, "sb"));
        rows.add(Row.slider(S(R.string.SB_ClockSize), StatusBarConfig.K_CLOCK_SIZE, 10, 22, "sb"));
        rows.add(Row.slider(S(R.string.SB_IconSize), StatusBarConfig.K_ICON_SIZE, 10, 20, "sb"));
        rows.add(Row.slider(S(R.string.SB_BarHeight), StatusBarConfig.K_BAR_HEIGHT, 0, 48, "sb"));
        rows.add(Row.shadow());

        // ---- Appearance ----
        rows.add(Row.header(S(R.string.SB_SectionAppearance), "sb"));
        rows.add(Row.color(S(R.string.SB_LightThemeColor), StatusBarConfig.K_COLOR_LIGHT, "sb"));
        rows.add(Row.color(S(R.string.SB_DarkThemeColor), StatusBarConfig.K_COLOR_DARK, "sb"));
        rows.add(Row.color(S(R.string.SB_CustomClockColor), StatusBarConfig.K_CLOCK_CUSTOM, "sb"));
        rows.add(Row.color(S(R.string.SB_CustomIconColor), StatusBarConfig.K_ICON_CUSTOM, "sb"));
        rows.add(Row.shadow());

        // ---- Advanced ----
        rows.add(Row.header(S(R.string.SB_SectionAdvanced), "sb"));
        rows.add(Row.button(S(R.string.SB_ResetIOSDefaults), "reset_ios", "sb"));
        rows.add(Row.button(S(R.string.SB_ResetAll), "reset_all", "sb"));
        rows.add(Row.button(S(R.string.SB_SaveConfiguration), "save_config", "sb"));
        rows.add(Row.shadow());
        rows.add(Row.info(S(R.string.SB_LivePreviewInfo)));
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(S(R.string.SB_StudioTitle));
        actionBar.setAllowOverlayTitle(true);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));

        previewContainer = new PreviewContainer(context);
        root.addView(previewContainer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        listAdapter = new ListAdapter(context);
        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setAdapter(listAdapter);
        listView.setClipToPadding(false);
        listView.setVerticalScrollBarEnabled(false);
        listView.setOnItemClickListener((view, position) -> onItemClick(position));
        root.addView(listView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (listView != null) {
            listView.setPadding(0, 0, 0, bottom);
            listView.setClipToPadding(false);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
        if (previewContainer != null) {
            previewContainer.refreshPreview();
        }
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (previewContainer != null) {
            previewContainer.stopAutoRefresh();
        }
    }

    private Row rowAt(int position) {
        return position >= 0 && position < rows.size() ? rows.get(position) : null;
    }

    private void onItemClick(int position) {
        Row row = rowAt(position);
        if (row == null) {
            return;
        }
        StatusBarConfig c = StatusBarConfig.get();
        switch (row.type) {
            case TYPE_CHECK:
                c.setBool(row.key, !c.getBool(row.key));
                if (listAdapter != null) {
                    listAdapter.notifyItemChanged(position);
                }
                if (previewContainer != null) {
                    previewContainer.refreshPreview();
                }
                break;
            case TYPE_COLOR:
                StudioColorPicker.show(getParentActivity(), row.title, c.getInt(row.key), (color, reset) -> {
                    if (reset) {
                        c.resetKey(row.key);
                    } else {
                        c.setInt(row.key, color);
                    }
                    if (listAdapter != null) {
                        listAdapter.notifyDataSetChanged();
                    }
                    if (previewContainer != null) {
                        previewContainer.refreshPreview();
                    }
                });
                break;
            case TYPE_SELECT:
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(row.title);
                builder.setItems(row.options, (dialog, which) -> {
                    c.setInt(row.key, row.optionValues[which]);
                    if (listAdapter != null) {
                        listAdapter.notifyItemChanged(position);
                    }
                });
                builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
                builder.show();
                break;
            case TYPE_BUTTON:
                handleButton(row);
                break;
        }
    }

    private void handleButton(Row row) {
        String action = row.action;
        if (action == null) {
            return;
        }
        switch (action) {
            case "restore_android": {
                AlertDialog.Builder confirm = new AlertDialog.Builder(getParentActivity());
                confirm.setTitle(S(R.string.SB_RestoreAndroidStatusBar));
                confirm.setMessage(S(R.string.SB_RestoreAndroidConfirm));
                confirm.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
                    StatusBarConfig.get().setBool(StatusBarConfig.K_ENABLED, false);
                    if (listAdapter != null) {
                        listAdapter.notifyDataSetChanged();
                    }
                    if (previewContainer != null) {
                        previewContainer.refreshPreview();
                    }
                });
                confirm.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
                confirm.show();
                break;
            }
            case "configure_icons":
                showIconEditorDialog(0);
                break;
            case "reset_ios":
                StatusBarConfig.get().resetVisualKeys();
                if (listAdapter != null) {
                    listAdapter.notifyDataSetChanged();
                }
                if (previewContainer != null) {
                    previewContainer.refreshPreview();
                }
                break;
            case "reset_all": {
                AlertDialog.Builder confirm = new AlertDialog.Builder(getParentActivity());
                confirm.setTitle(S(R.string.SB_ResetAll));
                confirm.setMessage(S(R.string.SB_ResetAllConfirm));
                confirm.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
                    StatusBarConfig.get().resetAll();
                    if (listAdapter != null) {
                        listAdapter.notifyDataSetChanged();
                    }
                    if (previewContainer != null) {
                        previewContainer.refreshPreview();
                    }
                });
                confirm.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
                confirm.show();
                break;
            }
            case "save_config":
                // configuration persists automatically on every change; this forces an
                // immediate re-apply (controller + preview) and confirms to the user
                StatusBarConfig.get().notifyListeners();
                if (previewContainer != null) {
                    previewContainer.refreshPreview();
                }
                try {
                    BulletinFactory.of(this)
                        .createSimpleBulletin(R.raw.info, S(R.string.SB_ConfigurationSaved))
                        .show();
                } catch (Throwable ignore) {}
                break;
        }
    }

    /** Per-icon editor: visibility is already in the list; this edits order, scale and color. */
    private void showIconEditorDialog(int firstIconIndex) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);

        // icon selector row
        TextView selectorTitle = new TextView(context);
        selectorTitle.setTextSize(13);
        selectorTitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, getResourceProvider()));
        selectorTitle.setPadding(dp(21), dp(14), dp(21), dp(6));
        selectorTitle.setText(S(R.string.SB_IconSettingsTitle));
        container.addView(selectorTitle);

        TextView iconSelector = new TextView(context);
        iconSelector.setTextSize(16);
        int selectorColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider());
        iconSelector.setTextColor(selectorColor);
        iconSelector.setPadding(dp(21), dp(8), dp(21), dp(8));
        Runnable[] updateSelector = new Runnable[1];
        final int[] selected = {firstIconIndex};
        updateSelector[0] = () -> iconSelector.setText(S(iconTitleRes(selected[0])));
        updateSelector[0].run();
        iconSelector.setOnClickListener(v -> {
            String[] names = new String[StatusBarConfig.ICON_NAMES.length];
            for (int i = 0; i < names.length; i++) {
                names[i] = S(iconTitleRes(i));
            }
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(S(R.string.SB_SelectIcon));
            builder.setItems(names, (dialog, which) -> {
                selected[0] = which;
                updateSelector[0].run();
            });
            builder.show();
        });
        container.addView(iconSelector);

        TextView orderLabel = new TextView(context);
        orderLabel.setTextSize(13);
        orderLabel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, getResourceProvider()));
        orderLabel.setPadding(dp(21), dp(10), dp(21), dp(2));
        container.addView(orderLabel);

        Runnable[] updateOrder = new Runnable[1];
        Runnable updateOrderText = () -> orderLabel.setText(S(R.string.SB_IconOrder) + ": " + (StatusBarConfig.get().orderOf(selected[0]) + 1));
        updateOrder[0] = updateOrderText;
        updateOrderText.run();

        TextView orderButtons = new TextView(context);
        orderButtons.setTextSize(15);
        orderButtons.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider()));
        orderButtons.setPadding(dp(21), dp(6), dp(21), dp(6));
        orderButtons.setText("−   /   +");
        orderButtons.setOnClickListener(v -> {
            // cycle: tap decrements; long-press increments (both wired below via dialog choice)
        });
        // use two dedicated rows instead of ambiguous gestures
        LinearLayout orderRow = new LinearLayout(context);
        orderRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView minus = new TextView(context);
        minus.setTextSize(18);
        minus.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider()));
        minus.setPadding(dp(21), dp(6), dp(21), dp(6));
        minus.setText("−");
        minus.setOnClickListener(v -> {
            int order = StatusBarConfig.get().orderOf(selected[0]);
            StatusBarConfig.get().setOrderOf(selected[0], order - 1);
            updateOrder[0].run();
        });
        TextView plus = new TextView(context);
        plus.setTextSize(18);
        plus.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider()));
        plus.setPadding(dp(21), dp(6), dp(21), dp(6));
        plus.setText("+");
        plus.setOnClickListener(v -> {
            int order = StatusBarConfig.get().orderOf(selected[0]);
            StatusBarConfig.get().setOrderOf(selected[0], order + 1);
            updateOrder[0].run();
        });
        orderRow.addView(minus, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        orderRow.addView(plus, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        container.removeView(orderButtons);
        container.addView(orderRow);

        IconSlider scaleSlider = new IconSlider(context, selected, updateSelector, true);
        container.addView(scaleSlider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        TextView colorLabel = new TextView(context);
        colorLabel.setTextSize(13);
        colorLabel.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, getResourceProvider()));
        colorLabel.setPadding(dp(21), dp(10), dp(21), dp(4));
        colorLabel.setText(S(R.string.SB_CustomIconColor));
        container.addView(colorLabel);

        TextView colorSwatch = new TextView(context);
        colorSwatch.setTextSize(14);
        colorSwatch.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider()));
        colorSwatch.setPadding(dp(21), dp(6), dp(21), dp(10));
        Runnable[] updateColor = new Runnable[1];
        updateColor[0] = () -> {
            int v = StatusBarConfig.get().getInt(StatusBarConfig.K_COLOR_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]]);
            colorSwatch.setText(v == 0 ? S(R.string.SB_ColorAuto) : String.format("#%08X", v));
        };
        updateColor[0].run();
        colorSwatch.setOnClickListener(v -> {
            int current = StatusBarConfig.get().getInt(StatusBarConfig.K_COLOR_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]]);
            StudioColorPicker.show(getParentActivity(), S(iconTitleRes(selected[0])), current, (color, reset) -> {
                if (reset) {
                    StatusBarConfig.get().resetKey(StatusBarConfig.K_COLOR_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]]);
                } else {
                    StatusBarConfig.get().setInt(StatusBarConfig.K_COLOR_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]], color);
                }
                updateColor[0].run();
            });
        });
        container.addView(colorSwatch);

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(S(R.string.SB_ConfigureIcons));
        builder.setView(container);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
            if (previewContainer != null) {
                previewContainer.refreshPreview();
            }
        });
        builder.show();
    }

    private static int iconTitleRes(int iconIndex) {
        switch (iconIndex) {
            case StatusBarConfig.ICON_CELLULAR:
                return R.string.SB_IconCellular;
            case StatusBarConfig.ICON_WIFI:
                return R.string.SB_IconWiFi;
            case StatusBarConfig.ICON_SILENT:
                return R.string.SB_IconSilent;
            case StatusBarConfig.ICON_VIBRATION:
                return R.string.SB_IconVibration;
            case StatusBarConfig.ICON_ALARM:
                return R.string.SB_IconAlarm;
            case StatusBarConfig.ICON_VPN:
                return R.string.SB_IconVPN;
            case StatusBarConfig.ICON_BATTERY:
                return R.string.SB_IconBattery;
            case StatusBarConfig.ICON_NETWORK:
                return R.string.SB_IconNetwork;
            case StatusBarConfig.ICON_GPS:
            default:
                return R.string.SB_IconGPS;
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;

        public ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_CHECK || type == TYPE_BUTTON || type == TYPE_COLOR || type == TYPE_SELECT;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case TYPE_HEADER:
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_CHECK:
                    view = new TextCheckCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_SLIDER:
                    view = new SliderCell(mContext);
                    break;
                case TYPE_COLOR:
                    view = new ColorCell(mContext);
                    break;
                case TYPE_BUTTON:
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_SHADOW:
                    view = new ShadowSectionCell(mContext);
                    break;
                case TYPE_INFO:
                    TextInfoPrivacyCell info = new TextInfoPrivacyCell(mContext);
                    info.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider_bottom, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    view = info;
                    break;
                case TYPE_SELECT:
                default:
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = rows.get(position);
            switch (holder.getItemViewType()) {
                case TYPE_HEADER:
                    ((HeaderCell) holder.itemView).setText(row.title);
                    break;
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    cell.setTextAndCheck(row.title, StatusBarConfig.get().getBool(row.key), false);
                    break;
                }
                case TYPE_SLIDER:
                    ((SliderCell) holder.itemView).bind(row);
                    break;
                case TYPE_COLOR:
                    ((ColorCell) holder.itemView).bind(row);
                    break;
                case TYPE_BUTTON:
                    ((TextSettingsCell) holder.itemView).setText(row.title, false);
                    break;
                case TYPE_SELECT: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    int v = StatusBarConfig.get().getInt(row.key);
                    String value = "";
                    if (row.options != null && row.optionValues != null) {
                        for (int i = 0; i < row.optionValues.length; i++) {
                            if (row.optionValues[i] == v) {
                                value = row.options[i];
                                break;
                            }
                        }
                    }
                    cell.setTextAndValue(row.title, value, false);
                    break;
                }
            }
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        @Override
        public int getItemViewType(int position) {
            Row row = rows.get(position);
            return row == null ? TYPE_SHADOW : row.type;
        }
    }

    // ---------------- cells ----------------

    private class SliderCell extends FrameLayout {

        private final TextView titleView;
        private final TextView valueView;
        private final SeekBar seekBar;
        private Row boundRow;

        public SliderCell(Context context) {
            super(context);
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            setPadding(dp(21), dp(8), dp(21), dp(4));

            titleView = new TextView(context);
            titleView.setTextSize(15);
            titleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(titleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));

            valueView = new TextView(context);
            valueView.setTextSize(15);
            valueView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteValueText));
            addView(valueView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.RIGHT));

            seekBar = new SeekBar(context);
            int accent = getThemedColor(Theme.key_windowBackgroundWhiteValueText);
            seekBar.setThumbTintList(ColorStateList.valueOf(accent));
            seekBar.setProgressTintList(ColorStateList.valueOf(accent));
            seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x33000000));
            addView(seekBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 28, 0, 0));

            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (!fromUser || boundRow == null) {
                        return;
                    }
                    int value = Math.max(boundRow.min, Math.min(boundRow.max, boundRow.min + progress));
                    valueView.setText(formatSliderValue(boundRow, value));
                    StatusBarConfig.get().setInt(boundRow.key, value);
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {}

                @Override
                public void onStopTrackingTouch(SeekBar bar) {}
            });

            setMinimumHeight(dp(56));
        }

        public void bind(Row row) {
            boundRow = row;
            titleView.setText(row.title);
            seekBar.setMax(row.max - row.min);
            int v = StatusBarConfig.get().getInt(row.key);
            int clamped = Math.max(row.min, Math.min(row.max, v));
            seekBar.setProgress(clamped - row.min);
            valueView.setText(formatSliderValue(row, clamped));
        }
    }

    /** Slider bound to a specific icon's scale (used inside the per-icon editor dialog). */
    private class IconSlider extends FrameLayout {

        private final TextView titleView;
        private final TextView valueView;
        private final SeekBar seekBar;
        private final int[] selected;
        private final Runnable[] updateSelector;
        private final boolean isScale;

        public IconSlider(Context context, int[] selectedRef, Runnable[] selectorUpdater, boolean scale) {
            super(context);
            selected = selectedRef;
            updateSelector = selectorUpdater;
            isScale = scale;
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite, getResourceProvider()));
            setPadding(dp(21), dp(8), dp(21), dp(4));

            titleView = new TextView(context);
            titleView.setTextSize(15);
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, getResourceProvider()));
            addView(titleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT));

            valueView = new TextView(context);
            valueView.setTextSize(15);
            valueView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider()));
            addView(valueView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP | Gravity.RIGHT));

            seekBar = new SeekBar(context);
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteValueText, getResourceProvider());
            seekBar.setThumbTintList(ColorStateList.valueOf(accent));
            seekBar.setProgressTintList(ColorStateList.valueOf(accent));
            seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x33000000));
            addView(seekBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 28, 0, 0));

            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (!fromUser) {
                        return;
                    }
                    int value = 50 + progress; // 50..150
                    valueView.setText(value + "%");
                    StatusBarConfig.get().setInt(StatusBarConfig.K_SCALE_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]], value);
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {}

                @Override
                public void onStopTrackingTouch(SeekBar bar) {}
            });

            setMinimumHeight(dp(56));
            bind();
        }

        public void bind() {
            titleView.setText(S(R.string.SB_IconScale));
            int v = StatusBarConfig.get().getInt(StatusBarConfig.K_SCALE_PREFIX + StatusBarConfig.ICON_NAMES[selected[0]]);
            int clamped = Math.max(50, Math.min(150, v));
            seekBar.setMax(100);
            seekBar.setProgress(clamped - 50);
            valueView.setText(clamped + "%");
        }
    }

    private String formatSliderValue(Row row, int value) {
        if (StatusBarConfig.K_BAR_HEIGHT.equals(row.key)) {
            return value == 0 ? S(R.string.SB_HeightAuto) : value + " dp";
        }
        if (StatusBarConfig.K_OFFSET_V.equals(row.key)) {
            return (value > 0 ? "+" : "") + value + " dp";
        }
        return value + " dp";
    }

    private class ColorCell extends FrameLayout {

        private final TextView titleView;
        private final GradientDrawable swatchDrawable;
        private final View swatchView;
        private Row boundRow;

        public ColorCell(Context context) {
            super(context);
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            setPadding(dp(21), 0, dp(21), 0);
            setMinimumHeight(dp(48));

            titleView = new TextView(context);
            titleView.setTextSize(15);
            titleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            addView(titleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.LEFT));

            swatchDrawable = new GradientDrawable();
            swatchDrawable.setCornerRadius(dp(6));
            swatchDrawable.setStroke(dp(1), 0x33000000);
            swatchView = new View(context);
            swatchView.setBackground(swatchDrawable);
            addView(swatchView, LayoutHelper.createFrame(dp(26), dp(26), Gravity.CENTER_VERTICAL | Gravity.RIGHT));
        }

        public void bind(Row row) {
            boundRow = row;
            titleView.setText(row.title);
            int value = StatusBarConfig.get().getInt(row.key);
            if (value == 0) {
                swatchDrawable.setColor(0x00000000);
            } else {
                swatchDrawable.setColor(value);
            }
            swatchView.invalidate();
        }
    }

    // ---------------- live preview ----------------

    private class PreviewContainer extends FrameLayout implements StatusBarConfig.Listener {

        private final FrameLayout deviceStrip;
        private final StatusBarOverlayView overlayView;
        private final TextView caption;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable refreshRunnable = this::refreshPreview;
        private int lastStripHeight;

        public PreviewContainer(Context context) {
            super(context);
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
            setPadding(dp(12), dp(12), dp(12), 0);
            setClipToPadding(false);
            setClipChildren(false);

            deviceStrip = new FrameLayout(context);
            GradientDrawable stripBackground = new GradientDrawable();
            stripBackground.setCornerRadius(dp(16));
            deviceStrip.setBackground(stripBackground);
            deviceStrip.setClipToOutline(true);
            deviceStrip.setElevation(dp(2));

            overlayView = new StatusBarOverlayView(context, true);
            deviceStrip.addView(overlayView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

            addView(deviceStrip, LayoutHelper.createLinear(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP, 0, 0, 0, 8));

            caption = new TextView(context);
            caption.setTextSize(12);
            caption.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
            caption.setGravity(Gravity.CENTER);
            caption.setPadding(dp(8), dp(6), dp(8), dp(10));
            caption.setText(S(R.string.SB_LivePreviewInfo));
            addView(caption, LayoutHelper.createLinear(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            // keep the preview strip background in sync with the theme (light/dark split like iOS)
        }

        private void updateStripBackground() {
            int behind = getThemedColor(Theme.key_windowBackgroundWhite);
            GradientDrawable stripBackground = new GradientDrawable();
            stripBackground.setColor(behind);
            stripBackground.setCornerRadii(new float[]{dp(16), dp(16), dp(16), dp(16), dp(16), dp(16), 0, 0});
            deviceStrip.setBackground(stripBackground);
        }

        public void refreshPreview() {
            updateStripBackground();
            int height = dp(Math.max(18, StatusBarConfig.get().getInt(StatusBarConfig.K_BAR_HEIGHT) > 0
                ? StatusBarConfig.get().getInt(StatusBarConfig.K_BAR_HEIGHT) : 24));
            if (height != lastStripHeight) {
                lastStripHeight = height;
                deviceStrip.getLayoutParams().height = height + dp(12);
                deviceStrip.requestLayout();
            }
            overlayView.invalidate();
        }

        public void stopAutoRefresh() {
            handler.removeCallbacksAndMessages(null);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            StatusBarConfig.get().addListener(this);
            refreshPreview();
            // refresh real device state in the preview periodically (no per-frame work)
            handler.postDelayed(refreshRunnable, 10_000);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            StatusBarConfig.get().removeListener(this);
            stopAutoRefresh();
        }

        @Override
        public void onStatusBarConfigChanged() {
            refreshPreview();
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            // caption under the strip; strip itself is a child view
            super.dispatchDraw(canvas);
        }
    }
}
