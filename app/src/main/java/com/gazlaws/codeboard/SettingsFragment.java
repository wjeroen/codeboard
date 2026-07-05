package com.gazlaws.codeboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;

import com.gazlaws.codeboard.theme.IOnFocusListenable;
import com.gazlaws.codeboard.theme.ThemeDefinitions;
import com.gazlaws.codeboard.theme.ThemeInfo;
import com.github.evilbunny2008.androidmaterialcolorpickerdialog.ColorPicker;
import com.github.evilbunny2008.androidmaterialcolorpickerdialog.ColorPickerCallback;

import static android.provider.Settings.Secure.DEFAULT_INPUT_METHOD;


/**
 * One fragment class drives every settings screen. The root screen (no "screen" argument) shows
 * the category list, and each category opens a fresh instance of this same class loading that
 * category's XML (via MainActivity's OnPreferenceStartFragmentCallback). Because any given screen
 * only holds some of the keys, every findPreference here is null-guarded.
 */
public class SettingsFragment extends PreferenceFragmentCompat implements IOnFocusListenable {
    KeyboardPreferences keyboardPreferences;

    private static final String EXPORT_FILE_NAME = "codeboard_settings.json";

    private final ActivityResultLauncher<Intent> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() == Activity.RESULT_OK
                                    && result.getData() != null) {
                                Uri uri = result.getData().getData();
                                if (uri != null) {
                                    writeSettingsToUri(uri);
                                }
                            }
                        }
                    });

    private final ActivityResultLauncher<Intent> importLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() == Activity.RESULT_OK
                                    && result.getData() != null) {
                                Uri uri = result.getData().getData();
                                if (uri != null) {
                                    readSettingsFromUri(uri);
                                }
                            }
                        }
                    });

    /** Maps the "screen" argument to its XML. No argument = the root category list. */
    private static int screenResFor(String screen) {
        if (screen == null) {
            return R.xml.preferences;
        }
        switch (screen) {
            case "layout": return R.xml.preferences_layout_features;
            case "theme": return R.xml.preferences_theme;
            case "custom_rows": return R.xml.preferences_custom_rows;
            case "clipboard": return R.xml.preferences_clipboard;
            case "ai": return R.xml.preferences_ai;
            case "backup_restore": return R.xml.preferences_backup_restore;
            case "about": return R.xml.preferences_about;
            default: return R.xml.preferences;
        }
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        Bundle args = getArguments();
        String screen = args != null ? args.getString("screen") : null;
        boolean isRoot = (screen == null);
        setPreferencesFromResource(screenResFor(screen), rootKey);
        keyboardPreferences = new KeyboardPreferences(requireActivity());
        DebugLog.init(requireActivity());

        // First-run tutorial: only from the root screen, and only once.
        if (isRoot) {
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    if (keyboardPreferences.isFirstStart()) {
                        Intent i = new Intent(getActivity(), IntroActivity.class);
                        startActivity(i);
                        keyboardPreferences.setFirstStart(false);
                    }
                }
            });
            t.start();

            Preference ime = findPreference("change_keyboard");
            if (ime != null) {
                ime.setSummary(getCurrentImeLabel(requireActivity().getApplicationContext()));
            }
        }

        // Number-only fields (present only on the Layout and Features screen).
        String[] numberOnlyPreferences = {"vibrate_ms", "font_size", "size_portrait",
                "size_landscape", "split_side_margin", "scroll_lines", "ghost_opacity"};
        for (String key : numberOnlyPreferences) {
            EditTextPreference etp = findPreference(key);
            if (etp != null) {
                etp.setOnBindEditTextListener(new EditTextPreference.OnBindEditTextListener() {
                    @Override
                    public void onBindEditText(@NonNull EditText editText) {
                        editText.setInputType(
                                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
                    }
                });
            }
        }

        // Theme picker (Theme screen only).
        ListPreference themePreference = findPreference("theme");
        if (themePreference != null) {
            if (keyboardPreferences.getCustomTheme()) {
                themePreference.setSummary("Custom Theme is set");
            } else {
                themePreference.setSummary(
                        getResources().getStringArray(R.array.Themes)[keyboardPreferences.getThemeIndex()]);
            }
            themePreference.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    if (!keyboardPreferences.getCustomTheme()) {
                        int index = Integer.parseInt(newValue.toString());
                        preference.setSummary(getResources().getStringArray(R.array.Themes)[index]);
                        setThemeByIndex(index);
                        return true;
                    }
                    preference.setSummary("Custom Theme is set");
                    return false;
                }
            });
        }

        // Reasoning effort (AI screen only): the Custom field only shows when "Custom" is chosen.
        ListPreference reasoning = findPreference("ai_reasoning");
        final EditTextPreference reasoningCustom = findPreference("ai_reasoning_custom");
        if (reasoning != null && reasoningCustom != null) {
            reasoningCustom.setVisible("custom".equals(reasoning.getValue()));
            reasoning.setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
                @Override
                public boolean onPreferenceChange(Preference preference, Object newValue) {
                    reasoningCustom.setVisible("custom".equals(newValue));
                    return true;
                }
            });
        }

        // Notification shortcut deep-link: the setting now lives on Layout and Features.
        if (isRoot && args != null && args.getInt("notification") == 1) {
            final Preference layout = findPreference("screen_layout");
            if (layout != null) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        layout.performClick();
                    }
                });
            }
        }
    }

    public static CharSequence getCurrentImeLabel(Context context) {
        CharSequence readableName = null;
        String keyboard = Settings.Secure.getString(context.getContentResolver(), DEFAULT_INPUT_METHOD);
        ComponentName componentName = ComponentName.unflattenFromString(keyboard);
        if (componentName != null) {
            String packageName = componentName.getPackageName();
            try {
                PackageManager packageManager = context.getPackageManager();
                ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
                readableName = info.loadLabel(packageManager);
            } catch (PackageManager.NameNotFoundException e) {
                e.printStackTrace();
            }
        }
        return readableName;
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference == null || preference.getKey() == null) {
            return false;
        }
        switch (preference.getKey()) {
            case "change_keyboard":
                InputMethodManager imm = (InputMethodManager)
                        requireActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.showInputMethodPicker();
                preference.setSummary(getCurrentImeLabel(getActivity().getApplicationContext()));
                break;
            case "bg_colour_picker":
            case "fg_colour_picker": {
                openColourPicker(preference.getKey());
                Preference themePref = findPreference("theme");
                if (themePref != null) {
                    themePref.setSummary("Custom Theme is set");
                }
                break;
            }
            case "restore_default":
                confirmReset();
                break;
            case "restore_old":
                classicSymbols();
                break;
            case "export_settings":
                launchExport();
                break;
            case "import_settings":
                launchImport();
                break;
            case "debug_log":
                showDebugLog();
                break;
            default:
                break;
        }
        return super.onPreferenceTreeClick(preference);
    }

    private void launchExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, EXPORT_FILE_NAME);
        exportLauncher.launch(intent);
    }

    private void launchImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // Use a permissive type so exported files are visible regardless of how the
        // storage provider reports their MIME type.
        intent.setType("*/*");
        importLauncher.launch(intent);
    }

    private void writeSettingsToUri(Uri uri) {
        OutputStream os = null;
        try {
            String json = keyboardPreferences.exportToJson();
            os = requireActivity().getContentResolver().openOutputStream(uri, "wt");
            if (os != null) {
                os.write(json.getBytes(Charset.forName("UTF-8")));
                os.flush();
            }
            Toast.makeText(getActivity(), "Settings exported", Toast.LENGTH_SHORT).show();
            DebugLog.log("Backup", "settings exported");
        } catch (Exception e) {
            Log.e(getClass().getSimpleName(), "writeSettingsToUri: " + e.getMessage(), e);
            DebugLog.log("Backup", "export failed: " + e.getMessage());
            Toast.makeText(getActivity(), "Export failed", Toast.LENGTH_SHORT).show();
        } finally {
            closeQuietly(os);
        }
    }

    private void readSettingsFromUri(Uri uri) {
        InputStream is = null;
        try {
            is = requireActivity().getContentResolver().openInputStream(uri);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while (is != null && (read = is.read(buffer)) != -1) {
                baos.write(buffer, 0, read);
            }
            String json = new String(baos.toByteArray(), Charset.forName("UTF-8"));
            keyboardPreferences.importFromJson(json);
            Toast.makeText(getActivity(), "Settings imported", Toast.LENGTH_SHORT).show();
            DebugLog.log("Backup", "settings imported");
            // Rebuild everything so the imported values show on every screen.
            requireActivity().recreate();
        } catch (Exception e) {
            Log.e(getClass().getSimpleName(), "readSettingsFromUri: " + e.getMessage(), e);
            DebugLog.log("Backup", "import failed: " + e.getMessage());
            Toast.makeText(getActivity(), "Import failed - not a valid settings file",
                    Toast.LENGTH_SHORT).show();
        } finally {
            closeQuietly(is);
        }
    }

    private void closeQuietly(java.io.Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** Shows the app-wide debug log so the user can troubleshoot any feature (AI, spellchecker, ...). */
    private void showDebugLog() {
        java.util.List<String> lines = DebugLog.getLines(requireActivity());
        // Copy gives the whole log. The dialog shows only the most recent lines so it stays snappy.
        final String full = android.text.TextUtils.join("\n", lines);
        int tail = 300;
        String shown = lines.size() > tail
                ? "… last " + tail + " of " + lines.size() + " lines (Copy gets them all) …\n"
                        + android.text.TextUtils.join("\n",
                                lines.subList(lines.size() - tail, lines.size()))
                : full;
        final String dialogText = lines.isEmpty()
                ? "Nothing logged yet. Use the keyboard (for example an AI key), then reopen this."
                : shown;
        new AlertDialog.Builder(getActivity())
                .setTitle("Debug log")
                .setMessage(dialogText)
                .setPositiveButton("Close", null)
                .setNeutralButton("Copy", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                requireActivity().getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Debug log", full));
                            Toast.makeText(getActivity(), "Log copied", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Clear", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        DebugLog.clear(requireActivity());
                        Toast.makeText(getActivity(), "Log cleared", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(getActivity())
                .setTitle("Reset?")
                .setMessage("This will reset all your custom symbols to the default")
                .setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        keyboardPreferences.resetAllToDefault();
                        requireActivity().recreate();
                    }
                })
                .setNegativeButton("No", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                    }
                })
                .show();
    }

    public void classicSymbols() {
        new AlertDialog.Builder(getActivity())
                .setTitle("Reset?")
                .setMessage("This will reset all your custom symbols to the old CodeBoard layout")
                .setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        keyboardPreferences.resetAllToDefault();
                        String newValue = "()1234567890#";
                        keyboardPreferences.setCustomSymbolsMain(newValue);
                        keyboardPreferences.setCustomSymbolsSym(newValue);
                        newValue = "+-=:*/{}+$[]";
                        keyboardPreferences.setCustomSymbolsMain2(newValue);
                        keyboardPreferences.setCustomSymbolsSym2(newValue);
                        // The old "bottom row" symbols now live on the main page's extra rows
                        // only. The bottom rows keep their editable comma/period defaults.
                        requireActivity().recreate();
                    }
                })
                .setNegativeButton("No", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                    }
                })
                .show();
    }

    private void setThemeByIndex(int index) {
        // Shared index -> theme mapping (ThemeDefinitions.byIndex). This copy used to have its
        // own switch, which had drifted from the keyboard's, it ignored the system dark-mode
        // flag for "System Default" (index 0). Now both follow it.
        boolean nightMode = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_NO;
        ThemeInfo themeInfo = ThemeDefinitions.byIndex(index, nightMode);
        keyboardPreferences.setBgColor(String.valueOf(themeInfo.backgroundColor));
        keyboardPreferences.setFgColor(String.valueOf(themeInfo.foregroundColor));
    }

    public void openColourPicker(final String key) {
        int color = 0;
        if (key.equals("bg_colour_picker")) {
            color = keyboardPreferences.getBgColor();
        } else if (key.equals("fg_colour_picker")) {
            color = keyboardPreferences.getFgColor();
        }
        ColorPicker cp = new ColorPicker(getActivity(),
                Color.red(color),
                Color.green(color),
                Color.blue(color));
        cp.show();
        cp.enableAutoClose();
        cp.setCallback(new ColorPickerCallback() {
            @Override
            public void onColorChosen(@ColorInt int color) {
                if (key.equals("bg_colour_picker")) {
                    keyboardPreferences.setBgColor(String.valueOf(color));
                } else if (key.equals("fg_colour_picker")) {
                    keyboardPreferences.setFgColor(String.valueOf(color));
                }
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        if (hasFocus) {
            Preference imePreference = findPreference("change_keyboard");
            if (imePreference != null) {
                imePreference.setSummary(getCurrentImeLabel(getActivity().getApplicationContext()));
            }
        }
    }
}
