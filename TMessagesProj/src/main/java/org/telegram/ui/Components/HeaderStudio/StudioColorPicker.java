package org.telegram.ui.Components.HeaderStudio;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.AlertDialog;

import static org.telegram.messenger.AndroidUtilities.dp;

/**
 * Compact RGB/HEX color picker with alpha slider, preset swatches and reset — used by
 * Main Header Studio settings.
 */
public final class StudioColorPicker {

    public interface ColorCallback {
        void onColorPicked(int color, boolean reset);
    }

    private StudioColorPicker() {}

    public static void show(Context context, String title, int initialColor, ColorCallback callback) {
        if (context == null) {
            return;
        }
        Picker picker = new Picker(context, title, initialColor, callback);
        picker.show();
    }

    private static final class Picker {

        private final Context context;
        private final ColorCallback callback;
        private int current;
        private int initial;

        private View swatch;
        private GradientDrawable swatchDrawable;
        private EditText hexInput;
        private final SeekBar[] sliders = new SeekBar[4];
        private boolean syncing;

        private Picker(Context context, String title, int initialColor, ColorCallback callback) {
            this.context = context;
            this.callback = callback;
            this.current = initialColor;
            this.initial = initialColor;
        }

        public void show() {
            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(16);
            root.setPadding(pad, dp(8), pad, 0);

            swatch = new View(context);
            swatchDrawable = new GradientDrawable();
            swatchDrawable.setCornerRadius(dp(10));
            swatchDrawable.setColor(current);
            swatch.setBackground(swatchDrawable);
            root.addView(swatch, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

            LinearLayout hexRow = new LinearLayout(context);
            hexRow.setOrientation(LinearLayout.HORIZONTAL);
            hexRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView hexLabel = new TextView(context);
            hexLabel.setText("HEX");
            hexLabel.setTextSize(14);
            hexRow.addView(hexLabel, new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
            hexInput = new EditText(context);
            hexInput.setTextSize(16);
            hexInput.setSingleLine(true);
            hexInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            hexInput.setFilters(new InputFilter.LengthFilter[]{new InputFilter.LengthFilter(9)});
            hexInput.setText(colorToHex(current));
            hexInput.setTextColor(0xFF222222);
            hexInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    if (syncing) {
                        return;
                    }
                    int parsed = parseHex(s.toString());
                    if (parsed != Integer.MIN_VALUE && parsed != current) {
                        current = parsed;
                        for (int i = 0; i < 4; i++) {
                            sliders[i].setProgress(channelOf(parsed, i));
                        }
                        refreshSwatch();
                    }
                }
            });
            hexRow.addView(hexInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            root.addView(hexRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            final String[] labels = {"R", "G", "B", "A"};
            for (int i = 0; i < 4; i++) {
                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                TextView label = new TextView(context);
                label.setText(labels[i]);
                label.setTextSize(14);
                row.addView(label, new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
                SeekBar seekBar = new SeekBar(context);
                seekBar.setMax(255);
                seekBar.setProgress(channelOf(current, i));
                sliders[i] = seekBar;
                row.addView(seekBar, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                final int channel = i;
                seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                        if (!fromUser) {
                            return;
                        }
                        current = withChannel(current, channel, progress);
                        syncing = true;
                        hexInput.setText(colorToHex(current));
                        hexInput.setSelection(hexInput.getText().length());
                        syncing = false;
                        refreshSwatch();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar bar) {}

                    @Override
                    public void onStopTrackingTouch(SeekBar bar) {}
                });
                root.addView(row, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(34)));
            }

            LinearLayout swatchesRow = new LinearLayout(context);
            swatchesRow.setOrientation(LinearLayout.HORIZONTAL);
            swatchesRow.setGravity(Gravity.CENTER_VERTICAL);
            int[] presets = {0xFFFFFFFF, 0xFF000000, 0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF4CAF50, 0xFFFFC107, 0xFFFF9800, 0xFF607D8B};
            for (int preset : presets) {
                View sw = new View(context);
                GradientDrawable pd = new GradientDrawable();
                pd.setShape(GradientDrawable.OVAL);
                pd.setColor(preset);
                pd.setStroke(dp(1), 0x33000000);
                sw.setBackground(pd);
                sw.setOnClickListener(v -> {
                    current = preset;
                    for (int i = 0; i < 4; i++) {
                        sliders[i].setProgress(channelOf(preset, i));
                    }
                    syncing = true;
                    hexInput.setText(colorToHex(current));
                    hexInput.setSelection(hexInput.getText().length());
                    syncing = false;
                    refreshSwatch();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(26));
                lp.rightMargin = dp(6);
                swatchesRow.addView(sw, lp);
            }
            root.addView(swatchesRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)));

            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle("Color");
            builder.setView(root);
            builder.setPositiveButton("OK", (dialog, which) -> callback.onColorPicked(current, false));
            builder.setNegativeButton("Cancel", null);
            builder.setNeutralButton("Reset", (dialog, which) -> callback.onColorPicked(initial, true));
            builder.show();
        }

        private void refreshSwatch() {
            if (swatchDrawable != null) {
                swatchDrawable.setColor(current);
                swatch.invalidate();
            }
        }

        private static int channelOf(int color, int channel) {
            switch (channel) {
                case 0:
                    return Color.red(color);
                case 1:
                    return Color.green(color);
                case 2:
                    return Color.blue(color);
                default:
                    return Color.alpha(color);
            }
        }

        private static int withChannel(int color, int channel, int value) {
            switch (channel) {
                case 0:
                    return Color.argb(Color.alpha(color), value, Color.green(color), Color.blue(color));
                case 1:
                    return Color.argb(Color.alpha(color), Color.red(color), value, Color.blue(color));
                case 2:
                    return Color.argb(Color.alpha(color), Color.red(color), Color.green(color), value);
                default:
                    return Color.argb(value, Color.red(color), Color.green(color), Color.blue(color));
            }
        }

        private static String colorToHex(int color) {
            if (Color.alpha(color) == 0xFF) {
                return String.format("#%06X", 0xFFFFFF & color);
            }
            return String.format("#%08X", color);
        }

        private static int parseHex(String s) {
            if (s == null) {
                return Integer.MIN_VALUE;
            }
            s = s.replace("#", "").replace("0x", "").replace("0X", "").trim();
            try {
                if (s.length() == 6) {
                    return (int) (0xFF000000L | Long.parseLong(s, 16));
                } else if (s.length() == 8) {
                    return (int) Long.parseLong(s, 16);
                }
            } catch (Exception ignore) {}
            return Integer.MIN_VALUE;
        }
    }
}
