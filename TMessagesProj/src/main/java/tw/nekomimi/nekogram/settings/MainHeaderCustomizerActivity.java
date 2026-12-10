package tw.nekomimi.nekogram.settings;

import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import org.telegram.messenger.mainheader.MainHeaderConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.HeaderStudio.MainHeaderCapsulesView;
import org.telegram.ui.Components.HeaderStudio.StudioColorPicker;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Tele iOS — Main Header Customizer.
 *
 * A dedicated settings page for the floating main chat list header capsules,
 * fully separate from the chat header settings. A pinned live preview at the top
 * shows the real capsule views (the same MainHeaderCapsulesView the main screen
 * uses, in preview mode over a device-like fake dialogs list); only the settings
 * below it scroll. Every control writes straight into MainHeaderConfig, applies
 * immediately to the preview and to the live dialogs header, and persists across
 * restarts (SharedPreferences). Light and dark theme glass tints are configured
 * independently.
 */
public class MainHeaderCustomizerActivity extends BaseFragment {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_SLIDER = 2;
    private static final int TYPE_COLOR = 3;
    private static final int TYPE_BUTTON = 4;
    private static final int TYPE_SHADOW = 5;
    private static final int TYPE_INFO = 6;
    private static final int TYPE_TEXT = 7;

    private static class Row {
        int type;
        String title;
        String key;
        int min, max;
        String action;

        static Row header(String title) {
            Row r = new Row();
            r.type = TYPE_HEADER;
            r.title = title;
            return r;
        }

        static Row check(String title, String key) {
            Row r = new Row();
            r.type = TYPE_CHECK;
            r.title = title;
            r.key = key;
            return r;
        }

        static Row slider(String title, String key, int min, int max) {
            Row r = new Row();
            r.type = TYPE_SLIDER;
            r.title = title;
            r.key = key;
            r.min = min;
            r.max = max;
            return r;
        }

        static Row color(String title, String key) {
            Row r = new Row();
            r.type = TYPE_COLOR;
            r.title = title;
            r.key = key;
            return r;
        }

        static Row button(String title, String action) {
            Row r = new Row();
            r.type = TYPE_BUTTON;
            r.title = title;
            r.action = action;
            return r;
        }

        static Row text(String title, String key) {
            Row r = new Row();
            r.type = TYPE_TEXT;
            r.title = title;
            r.key = key;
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
        rows.add(Row.header(S(R.string.MH_SectionGeneral)));
        rows.add(Row.check(S(R.string.MH_EnableHeader), MainHeaderConfig.K_ENABLED));
        rows.add(Row.slider(S(R.string.MH_HeaderHeight), MainHeaderConfig.K_HEADER_HEIGHT, 0, 120));
        rows.add(Row.slider(S(R.string.MH_OffsetV), MainHeaderConfig.K_OFFSET_V, -10, 40));
        rows.add(Row.slider(S(R.string.MH_EdgeInset), MainHeaderConfig.K_EDGE_INSET, 0, 48));
        rows.add(Row.slider(S(R.string.MH_Gap), MainHeaderConfig.K_GAP, 0, 64));
        rows.add(Row.slider(S(R.string.MH_HeaderBg), MainHeaderConfig.K_HEADER_BG_OPACITY, 0, 100));
        rows.add(Row.shadow());

        // ---- leading (Edit) capsule ----
        rows.add(Row.header(S(R.string.MH_SectionEdit)));
        rows.add(Row.check(S(R.string.MH_EnableCapsule), MainHeaderConfig.K_L_ENABLED));
        rows.add(Row.text(S(R.string.MH_Text), MainHeaderConfig.K_L_TEXT));
        rows.add(Row.slider(S(R.string.MH_TextSize), MainHeaderConfig.K_L_TEXT_SIZE, 9, 26));
        rows.add(Row.slider(S(R.string.MH_Width), MainHeaderConfig.K_L_WIDTH, 0, 240));
        rows.add(Row.slider(S(R.string.MH_Height), MainHeaderConfig.K_L_HEIGHT, 24, 72));
        rows.add(Row.slider(S(R.string.MH_XOffset), MainHeaderConfig.K_L_X, 0, 120));
        rows.add(Row.slider(S(R.string.MH_YOffset), MainHeaderConfig.K_L_Y, 0, 60));
        rows.add(Row.slider(S(R.string.MH_Padding), MainHeaderConfig.K_L_PAD, 0, 40));
        rows.add(Row.slider(S(R.string.MH_Radius), MainHeaderConfig.K_L_RADIUS, 0, 40));
        rows.add(Row.slider(S(R.string.MH_BgOpacity), MainHeaderConfig.K_L_BG_OPACITY, 0, 100));
        rows.add(Row.slider(S(R.string.MH_Blur), MainHeaderConfig.K_L_BLUR, 0, 100));
        rows.add(Row.color(S(R.string.MH_TintLight), MainHeaderConfig.K_L_TINT_LIGHT));
        rows.add(Row.color(S(R.string.MH_TintDark), MainHeaderConfig.K_L_TINT_DARK));
        rows.add(Row.slider(S(R.string.MH_BorderOpacity), MainHeaderConfig.K_L_BORDER_OPACITY, 0, 100));
        rows.add(Row.slider(S(R.string.MH_BorderWidth), MainHeaderConfig.K_L_BORDER_WIDTH, 0, 4));
        rows.add(Row.slider(S(R.string.MH_Shadow), MainHeaderConfig.K_L_SHADOW, 0, 100));
        rows.add(Row.slider(S(R.string.MH_Highlight), MainHeaderConfig.K_L_HIGHLIGHT, 0, 100));
        rows.add(Row.slider(S(R.string.MH_TouchArea), MainHeaderConfig.K_L_TOUCH, 0, 24));
        rows.add(Row.shadow());

        // ---- trailing (Stories + New Chat) capsule ----
        rows.add(Row.header(S(R.string.MH_SectionRight)));
        rows.add(Row.check(S(R.string.MH_EnableCapsule), MainHeaderConfig.K_R_ENABLED));
        rows.add(Row.slider(S(R.string.MH_StoryIconSize), MainHeaderConfig.K_R_STORY_SIZE, 10, 40));
        rows.add(Row.slider(S(R.string.MH_ChatIconSize), MainHeaderConfig.K_R_CHAT_SIZE, 10, 40));
        rows.add(Row.slider(S(R.string.MH_IconSpacing), MainHeaderConfig.K_R_SPACING, 2, 40));
        rows.add(Row.slider(S(R.string.MH_Width), MainHeaderConfig.K_R_WIDTH, 0, 240));
        rows.add(Row.slider(S(R.string.MH_Height), MainHeaderConfig.K_R_HEIGHT, 24, 72));
        rows.add(Row.slider(S(R.string.MH_XOffset), MainHeaderConfig.K_R_X, 0, 120));
        rows.add(Row.slider(S(R.string.MH_YOffset), MainHeaderConfig.K_R_Y, 0, 60));
        rows.add(Row.slider(S(R.string.MH_Padding), MainHeaderConfig.K_R_PAD, 0, 40));
        rows.add(Row.slider(S(R.string.MH_Radius), MainHeaderConfig.K_R_RADIUS, 0, 40));
        rows.add(Row.slider(S(R.string.MH_BgOpacity), MainHeaderConfig.K_R_BG_OPACITY, 0, 100));
        rows.add(Row.slider(S(R.string.MH_Blur), MainHeaderConfig.K_R_BLUR, 0, 100));
        rows.add(Row.color(S(R.string.MH_TintLight), MainHeaderConfig.K_R_TINT_LIGHT));
        rows.add(Row.color(S(R.string.MH_TintDark), MainHeaderConfig.K_R_TINT_DARK));
        rows.add(Row.slider(S(R.string.MH_BorderOpacity), MainHeaderConfig.K_R_BORDER_OPACITY, 0, 100));
        rows.add(Row.slider(S(R.string.MH_BorderWidth), MainHeaderConfig.K_R_BORDER_WIDTH, 0, 4));
        rows.add(Row.slider(S(R.string.MH_Shadow), MainHeaderConfig.K_R_SHADOW, 0, 100));
        rows.add(Row.slider(S(R.string.MH_Highlight), MainHeaderConfig.K_R_HIGHLIGHT, 0, 100));
        rows.add(Row.slider(S(R.string.MH_TouchArea), MainHeaderConfig.K_R_TOUCH, 0, 24));
        rows.add(Row.shadow());

        // ---- actions ----
        rows.add(Row.header(S(R.string.MH_SectionActions)));
        rows.add(Row.button(S(R.string.MH_ResetDefaults), "reset_defaults"));
        rows.add(Row.button(S(R.string.MH_ResetAll), "reset_all"));
        rows.add(Row.shadow());
        rows.add(Row.info(S(R.string.MH_LivePreviewInfo)));
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(S(R.string.MH_CustomizerTitle));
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

    private Row rowAt(int position) {
        return position >= 0 && position < rows.size() ? rows.get(position) : null;
    }

    private void refreshAll() {
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
        if (previewContainer != null) {
            previewContainer.refreshPreview();
        }
    }

    private void onItemClick(int position) {
        Row row = rowAt(position);
        if (row == null) {
            return;
        }
        MainHeaderConfig c = MainHeaderConfig.get();
        switch (row.type) {
            case TYPE_CHECK:
                c.setBool(row.key, !c.getBool(row.key));
                refreshAll();
                break;
            case TYPE_COLOR:
                StudioColorPicker.show(getParentActivity(), row.title, c.getInt(row.key), (color, reset) -> {
                    if (reset) {
                        c.resetKey(row.key);
                    } else {
                        c.setInt(row.key, color);
                    }
                    refreshAll();
                });
                break;
            case TYPE_TEXT:
                showTextInputDialog(row);
                break;
            case TYPE_BUTTON:
                handleButton(row);
                break;
        }
    }

    private void showTextInputDialog(Row row) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        MainHeaderConfig c = MainHeaderConfig.get();
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(row.title);
        final EditText input = new EditText(context);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setSingleLine(true);
        input.setText(c.getString(row.key));
        input.setSelection(input.getText().length());
        input.setHint(S(R.string.MH_EditTextHint));
        input.setTextSize(16);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setPadding(dp(21), dp(10), dp(21), dp(10));
        builder.setView(input);
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            c.setString(row.key, input.getText().toString().trim());
            refreshAll();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        builder.show();
    }

    private void handleButton(Row row) {
        if (row.action == null) {
            return;
        }
        switch (row.action) {
            case "reset_defaults":
                MainHeaderConfig.get().resetAll();
                refreshAll();
                break;
            case "reset_all": {
                AlertDialog.Builder confirm = new AlertDialog.Builder(getParentActivity());
                confirm.setTitle(S(R.string.MH_ResetAll));
                confirm.setMessage(S(R.string.MH_ResetAllConfirm));
                confirm.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
                    MainHeaderConfig.get().resetAll();
                    refreshAll();
                    try {
                        BulletinFactory.of(this)
                            .createSimpleBulletin(R.raw.info, S(R.string.MH_Saved))
                            .show();
                    } catch (Throwable ignore) {
                    }
                });
                confirm.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
                confirm.show();
                break;
            }
        }
    }

    private String formatSliderValue(Row row, int value) {
        if (MainHeaderConfig.K_HEADER_HEIGHT.equals(row.key)) {
            return value == 0 ? S(R.string.MH_HeightAuto) : value + " dp";
        }
        if (MainHeaderConfig.K_OFFSET_V.equals(row.key)) {
            return (value > 0 ? "+" : "") + value + " dp";
        }
        if (MainHeaderConfig.K_L_WIDTH.equals(row.key) || MainHeaderConfig.K_R_WIDTH.equals(row.key)) {
            return value == 0 ? S(R.string.MH_WidthWrap) : value + " dp";
        }
        if (MainHeaderConfig.K_L_BG_OPACITY.equals(row.key) || MainHeaderConfig.K_R_BG_OPACITY.equals(row.key)
            || MainHeaderConfig.K_L_BLUR.equals(row.key) || MainHeaderConfig.K_R_BLUR.equals(row.key)
            || MainHeaderConfig.K_L_BORDER_OPACITY.equals(row.key) || MainHeaderConfig.K_R_BORDER_OPACITY.equals(row.key)
            || MainHeaderConfig.K_L_SHADOW.equals(row.key) || MainHeaderConfig.K_R_SHADOW.equals(row.key)
            || MainHeaderConfig.K_L_HIGHLIGHT.equals(row.key) || MainHeaderConfig.K_R_HIGHLIGHT.equals(row.key)
            || MainHeaderConfig.K_HEADER_BG_OPACITY.equals(row.key)) {
            return value + "%";
        }
        return value + " dp";
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;

        public ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type == TYPE_CHECK || type == TYPE_BUTTON || type == TYPE_COLOR || type == TYPE_TEXT;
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
                case TYPE_TEXT:
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                    break;
                case TYPE_SHADOW:
                    view = new ShadowSectionCell(mContext);
                    break;
                case TYPE_INFO:
                default:
                    TextInfoPrivacyCell info = new TextInfoPrivacyCell(mContext);
                    info.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider_bottom, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    view = info;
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
                    cell.setTextAndCheck(row.title, MainHeaderConfig.get().getBool(row.key), false);
                    break;
                }
                case TYPE_SLIDER:
                    ((SliderCell) holder.itemView).bind(row);
                    break;
                case TYPE_COLOR:
                    ((ColorCell) holder.itemView).bind(row);
                    break;
                case TYPE_TEXT: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    String value = MainHeaderConfig.get().getString(row.key);
                    cell.setTextAndValue(row.title,
                        value == null || value.trim().isEmpty() ? "Edit" : value, false);
                    break;
                }
                case TYPE_BUTTON:
                    ((TextSettingsCell) holder.itemView).setText(row.title, false);
                    break;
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
                    MainHeaderConfig.get().setInt(boundRow.key, value);
                }

                @Override
                public void onStartTrackingTouch(SeekBar bar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar bar) {
                }
            });

            setMinimumHeight(dp(56));
        }

        public void bind(Row row) {
            boundRow = row;
            titleView.setText(row.title);
            seekBar.setMax(row.max - row.min);
            int v = MainHeaderConfig.get().getInt(row.key);
            int clamped = Math.max(row.min, Math.min(row.max, v));
            seekBar.setProgress(clamped - row.min);
            valueView.setText(formatSliderValue(row, clamped));
        }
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
            int value = MainHeaderConfig.get().getInt(row.key);
            if (value == 0) {
                swatchDrawable.setColor(0x00000000);
            } else {
                swatchDrawable.setColor(value);
            }
            swatchView.invalidate();
        }
    }

    // ---------------- live preview ----------------

    /** A fake dialogs list the preview glass samples — drawn, static, theme aware. */
    private static class FakeDialogsListView extends View {

        private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FakeDialogsListView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            boolean dark = Theme.isCurrentThemeDark();
            int bg = dark ? 0xFF0F0F10 : 0xFFFFFFFF;
            canvas.drawColor(bg);

            int avatarColors[] = {0xFF64B5F6, 0xFF9575CD, 0xFF4DB6AC, 0xFFFFB74D, 0xFFE57373, 0xFF7986CB, 0xFFAED581};
            int bar = dark ? 0x2EFFFFFF : 0x24000000;
            int barStrong = dark ? 0x59FFFFFF : 0x44000000;

            timePaint.setTextSize(dp(11));
            timePaint.setColor(bar);

            float rowH = dp(64);
            float x = dp(14);
            float avatarR = dp(24);
            int count = (int) Math.ceil(getHeight() / rowH) + 1;
            for (int i = 0; i < count; i++) {
                float cy = rowH * i + rowH / 2f + dp(8);
                avatarPaint.setColor(avatarColors[i % avatarColors.length]);
                canvas.drawCircle(x + avatarR, cy, avatarR, avatarPaint);

                float textX = x + avatarR * 2 + dp(14);
                float maxW = getWidth() - textX - dp(52);
                barPaint.setColor(barStrong);
                canvas.drawRoundRect(textX, cy - dp(16), textX + maxW * (0.45f + 0.35f * ((i * 7) % 4) / 3f), cy - dp(6), dp(3), dp(3), barPaint);
                barPaint.setColor(bar);
                canvas.drawRoundRect(textX, cy + dp(2), textX + maxW * (0.62f + 0.28f * ((i * 5) % 3) / 2f), cy + dp(10), dp(3), dp(3), barPaint);

                canvas.drawRoundRect(getWidth() - dp(46), cy - dp(14), getWidth() - dp(14), cy - dp(6), dp(3), dp(3), barPaint);
            }
        }
    }

    private class PreviewContainer extends FrameLayout implements MainHeaderConfig.Listener {

        private final FrameLayout deviceStrip;
        private final FakeDialogsListView fakeList;
        private final MainHeaderCapsulesView capsules;
        private final TextView caption;
        private final Paint statusBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int stripWidth = (int) Math.min(AndroidUtilities.displaySize.x - dp(48), dp(340)); // px

        public PreviewContainer(Context context) {
            super(context);
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
            setPadding(dp(12), dp(12), dp(12), 0);
            setClipToPadding(false);
            setClipChildren(false);

            deviceStrip = new FrameLayout(context) {
                @Override
                protected void dispatchDraw(Canvas canvas) {
                    // simulated status bar: a clock strip like the iPhone one
                    statusBarPaint.setColor(Theme.isCurrentThemeDark() ? 0xFFF2F2F2 : 0xFF1A1A1A);
                    statusBarPaint.setTextSize(dp(13));
                    statusBarPaint.setFakeBoldText(true);
                    int sbH = capsules.previewStatusBarHeight;
                    canvas.drawText("9:41", dp(18), sbH / 2f + dp(5), statusBarPaint);
                    super.dispatchDraw(canvas);
                }
            };
            GradientDrawable stripBackground = new GradientDrawable();
            stripBackground.setColor(Theme.isCurrentThemeDark() ? 0xFF0F0F10 : 0xFFFFFFFF);
            stripBackground.setCornerRadius(dp(16));
            deviceStrip.setBackground(stripBackground);
            deviceStrip.setClipToOutline(true);
            deviceStrip.setElevation(dp(2));

            fakeList = new FakeDialogsListView(context);
            deviceStrip.addView(fakeList, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP));

            capsules = new MainHeaderCapsulesView(context, null, getResourceProvider(), true);
            capsules.setPreviewSource(fakeList);
            deviceStrip.addView(capsules, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

            // stripWidth is in px (displaySize.x based) — LayoutHelper.createLinear takes
            // dp, so size the strip directly in px: with a px value fed into a dp helper
            // the strip (and the trailing capsule at its right edge) landed off-screen
            addView(deviceStrip, new FrameLayout.LayoutParams(stripWidth, dp(300), Gravity.CENTER_HORIZONTAL | Gravity.TOP));

            caption = new TextView(context);
            caption.setTextSize(12);
            caption.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
            caption.setGravity(Gravity.CENTER);
            caption.setPadding(dp(8), dp(6), dp(8), dp(10));
            caption.setText(S(R.string.MH_LivePreviewInfo));
            addView(caption, LayoutHelper.createLinear(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            refreshPreview();
        }

        public void refreshPreview() {
            GradientDrawable stripBackground = new GradientDrawable();
            stripBackground.setColor(Theme.isCurrentThemeDark() ? 0xFF0F0F10 : 0xFFFFFFFF);
            stripBackground.setCornerRadius(dp(16));
            deviceStrip.setBackground(stripBackground);
            capsules.previewStatusBarHeight = dp(30);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) capsules.getLayoutParams();
            int height = dp(30) + MainHeaderConfig.headerAreaHeightPx();
            if (lp.height != height) {
                lp.height = height;
                capsules.setLayoutParams(lp);
            }
            capsules.applyConfig();
            fakeList.invalidate();
            capsules.invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            MainHeaderConfig.get().addListener(this);
            refreshPreview();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            MainHeaderConfig.get().removeListener(this);
        }

        @Override
        public void onMainHeaderConfigChanged() {
            refreshPreview();
        }
    }
}
