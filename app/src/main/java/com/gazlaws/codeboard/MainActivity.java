package com.gazlaws.codeboard;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.gazlaws.codeboard.theme.IOnFocusListenable;

/**
 * Hosts the settings. The root screen lists the categories, and tapping one opens a fresh
 * SettingsFragment for that category on the back stack, so the action bar shows a back arrow.
 */
public class MainActivity extends AppCompatActivity
        implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.new_activity_main);
        if (savedInstanceState == null) {
            SettingsFragment frag = new SettingsFragment();
            frag.setArguments(getIntent().getExtras());
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, frag)
                    .commit();
        }
        getSupportFragmentManager().addOnBackStackChangedListener(
                new FragmentManager.OnBackStackChangedListener() {
                    @Override
                    public void onBackStackChanged() {
                        updateUpButton();
                    }
                });
        updateUpButton();
    }

    /** Shows the back arrow (and keeps the category title) on a sub-screen, hides it on the root. */
    private void updateUpButton() {
        boolean onSubScreen = getSupportFragmentManager().getBackStackEntryCount() > 0;
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(onSubScreen);
        }
        if (!onSubScreen) {
            setTitle(R.string.app_name);
        }
    }

    @Override
    public boolean onPreferenceStartFragment(@androidx.annotation.NonNull PreferenceFragmentCompat caller,
                                             @androidx.annotation.NonNull Preference pref) {
        Fragment fragment = getSupportFragmentManager().getFragmentFactory()
                .instantiate(getClassLoader(), pref.getFragment());
        fragment.setArguments(pref.getExtras());
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, fragment)
                .addToBackStack(null)
                .commit();
        setTitle(pref.getTitle());
        return true;
    }

    @Override
    public boolean onSupportNavigateUp() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack();
            return true;
        }
        return super.onSupportNavigateUp();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.settings_container);
        if (currentFragment instanceof IOnFocusListenable) {
            ((IOnFocusListenable) currentFragment).onWindowFocusChanged(hasFocus);
        }
    }
}
