package net.kdt.pojavlaunch.prefs;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;

import net.kdt.pojavlaunch.R;

/**
 * LaluLauncher performance preset selector.
 * Shows the three optional presets (Balanced, Compatibility, Custom) and writes the
 * matching, launcher-supported settings through {@link LauncherPreferences#applyPerformancePreset}.
 */
public class PerformancePresetPreference extends Preference {

    public PerformancePresetPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    @SuppressWarnings("unused")
    public PerformancePresetPreference(Context context) {
        this(context, null);
    }

    private void init() {
        setOnPreferenceClickListener(preference -> {
            showPresetDialog();
            return true;
        });
        updateSummary();
    }

    private void showPresetDialog() {
        final Context context = getContext();
        final String[] names = {
                context.getString(R.string.lalu_preset_balanced),
                context.getString(R.string.lalu_preset_compatibility),
                context.getString(R.string.lalu_preset_custom)
        };
        final String[] values = {
                LauncherPreferences.PRESET_BALANCED,
                LauncherPreferences.PRESET_COMPATIBILITY,
                LauncherPreferences.PRESET_CUSTOM
        };
        String current = LauncherPreferences.getPerformancePreset();
        int checked = values.length - 1;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(context)
                .setTitle(R.string.lalu_preset_dialog_title)
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    LauncherPreferences.applyPerformancePreset(context, values[which]);
                    updateSummary();
                    Toast.makeText(context,
                            context.getString(R.string.lalu_preset_applied, names[which]),
                            Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateSummary() {
        String preset = LauncherPreferences.getPerformancePreset();
        if (LauncherPreferences.PRESET_BALANCED.equals(preset)) {
            setSummary(R.string.lalu_preset_balanced_summary);
        } else if (LauncherPreferences.PRESET_COMPATIBILITY.equals(preset)) {
            setSummary(R.string.lalu_preset_compatibility_summary);
        } else {
            setSummary(R.string.lalu_preset_custom_summary);
        }
    }
}
