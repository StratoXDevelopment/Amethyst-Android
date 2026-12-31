package net.kdt.pojavlaunch.fragments;

import static net.kdt.pojavlaunch.Tools.hasNoOnlineProfileDialog;
import static net.kdt.pojavlaunch.Tools.hasOnlineProfile;
import static net.kdt.pojavlaunch.Tools.openPath;
import static net.kdt.pojavlaunch.Tools.shareLog;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.mcAccountSpinner;
import com.kdt.mcgui.mcVersionSpinner;

import net.kdt.pojavlaunch.CustomControlsActivity;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.progresskeeper.TaskCountListener;
import net.kdt.pojavlaunch.value.MinecraftAccount;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private mcVersionSpinner mVersionSpinner;
    private TextView mVersionValue;
    private TextView mAccountValue;
    private TextView mMemoryValue;
    private TextView mInstalledValue;
    private TextView mStatusValue;

    /* Keeps the "Status" line of the LaluLauncher status card in sync with background tasks */
    private final TaskCountListener mTaskCountListener = taskCount -> {
        View view = getView();
        if (view == null) return;
        view.post(() -> updateStatusValue(taskCount > 0));
    };

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mNewsButton = view.findViewById(R.id.news_button);
        Button mDiscordButton = view.findViewById(R.id.discord_button);
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mInstallJarButton = view.findViewById(R.id.install_jar_button);
        Button mShareLogsButton = view.findViewById(R.id.share_logs_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);

        ImageButton mEditProfileButton = view.findViewById(R.id.edit_profile_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);

        mVersionValue = view.findViewById(R.id.lalu_version_value);
        mAccountValue = view.findViewById(R.id.lalu_account_value);
        mMemoryValue = view.findViewById(R.id.lalu_memory_value);
        mInstalledValue = view.findViewById(R.id.lalu_installed_value);
        mStatusValue = view.findViewById(R.id.lalu_status_value);

        // Pixel-art heading, applied in code so it also works below Android 8
        TextView title = view.findViewById(R.id.lalu_title);
        if (title != null) {
            title.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.minecraft_ten));
        }

        mNewsButton.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        mDiscordButton.setOnClickListener(v -> Tools.openURL(requireActivity(), getString(R.string.discord_invite)));
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        if (hasOnlineProfile()) {
            mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation(false));
            mInstallJarButton.setOnLongClickListener(v -> {
                runInstallerWithConfirmation(true);
                return true;
            });
        } else mInstallJarButton.setOnClickListener(v -> hasNoOnlineProfileDialog(requireActivity()));
        mEditProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));

        mPlayButton.setOnClickListener(v -> {
            if (Tools.hasMods("sodium") && !(LauncherPreferences.DEFAULT_PREF.getBoolean("sodium_override", false))) {
                AlertDialog sodiumWarningDialog = new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.sodium_warning_title)
                        .setMessage(R.string.sodium_warning_message)
                        .setNeutralButton(R.string.delete_sodium, (d,w)-> {
                            Tools.deleteSodiumMods();
                            ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
                        })
                        .create();
                sodiumWarningDialog.show();
            } else ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
        });

        mShareLogsButton.setOnClickListener((v) -> shareLog(requireContext()));

        mOpenDirectoryButton.setOnClickListener((v)-> {
            if (Tools.isDemoProfile(v.getContext())){ // Say a different message when on demo profile since they might see the hidden demo folder
                hasNoOnlineProfileDialog(getActivity(), getString(R.string.demo_unsupported), getString(R.string.change_account));
            } else if (!hasOnlineProfile()) { // Otherwise display the generic pop-up to log in
                hasNoOnlineProfileDialog(requireActivity());
            } else openPath(v.getContext(), getCurrentProfileDirectory(), false);

        });


        mNewsButton.setOnLongClickListener((v)->{
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });

        ProgressKeeper.addTaskCountListener(mTaskCountListener);
    }

    @Override
    public void onDestroyView() {
        ProgressKeeper.removeTaskCountListener(mTaskCountListener);
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        mVersionSpinner.reloadProfiles();
        updateStatusCard();
    }

    /** Refresh the LaluLauncher status card: version, account, memory, game files and launcher state */
    private void updateStatusCard() {
        if (getView() == null) return;

        // Memory allocation
        mMemoryValue.setText(getString(R.string.lalu_value_memory, LauncherPreferences.PREF_RAM_ALLOCATION));

        // Account (owned by the activity's account spinner)
        MinecraftAccount account = null;
        View accountView = requireActivity().findViewById(R.id.account_spinner);
        if (accountView instanceof mcAccountSpinner) {
            account = ((mcAccountSpinner) accountView).getSelectedAccount();
        }
        mAccountValue.setText(account != null ? account.username : getString(R.string.lalu_value_no_account));

        // Selected version and whether its files are already downloaded
        String versionText = getString(R.string.lalu_value_no_version);
        String installedText = getString(R.string.lalu_value_not_installed);
        String profileName = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "");
        LauncherProfiles.load();
        MinecraftProfile profile = null;
        if (LauncherProfiles.mainProfileJson != null && Tools.isValidString(profileName)) {
            profile = LauncherProfiles.mainProfileJson.profiles.get(profileName);
        }
        if (profile != null && Tools.isValidString(profile.lastVersionId) && !"Unknown".equals(profile.lastVersionId)) {
            versionText = profile.lastVersionId;
            File versionJson = new File(Tools.DIR_HOME_VERSION,
                    profile.lastVersionId + File.separator + profile.lastVersionId + ".json");
            if (versionJson.exists()) installedText = getString(R.string.lalu_value_installed);
        }
        mVersionValue.setText(versionText);
        mInstalledValue.setText(installedText);

        updateStatusValue(ProgressKeeper.getTaskCount() > 0);
    }

    private void updateStatusValue(boolean busy) {
        if (mStatusValue == null) return;
        mStatusValue.setText(busy ? R.string.lalu_status_busy : R.string.lalu_status_ready);
    }

    private File getCurrentProfileDirectory() {
        String currentProfile = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if(!Tools.isValidString(currentProfile)) return new File(Tools.DIR_GAME_NEW);
        LauncherProfiles.load();
        MinecraftProfile profileObject = LauncherProfiles.mainProfileJson.profiles.get(currentProfile);
        if(profileObject == null) return new File(Tools.DIR_GAME_NEW);
        return Tools.getGameDirPath(profileObject);
    }

    private void runInstallerWithConfirmation(boolean isCustomArgs) {
        if (ProgressKeeper.getTaskCount() == 0)
            Tools.installMod(requireActivity(), isCustomArgs);
        else
            Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }
}
