package org.telegram.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AccountSelectCell;
import org.telegram.ui.Components.HiddenChatsPasscodeDialog;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

import tw.nekomimi.nekogram.helpers.PasscodeHelper;

/**
 * Tele iOS — protected Hidden Accounts screen. The registry itself lives in
 * PasscodeHelper (per-account "hide" flag + salted passcode hashes); this screen
 * only manages it after authentication and never duplicates the storage.
 */
public class HiddenAccountsActivity extends BaseFragment {

    private LinearLayout listLayout;
    private boolean unlocked;

    public HiddenAccountsActivity() {
        this(false);
    }

    public HiddenAccountsActivity(boolean preUnlocked) {
        super();
        unlocked = preUnlocked;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.HiddenAccountsTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        ScrollView scrollView = new ScrollView(context);
        scrollView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        listLayout = new LinearLayout(context);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(listLayout, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        fragmentView = scrollView;
        rebuildRows();
        return fragmentView;
    }

    private void rebuildRows() {
        if (listLayout == null || getContext() == null) {
            return;
        }
        final Context context = getContext();
        listLayout.removeAllViews();

        ArrayList<Integer> hiddenAccounts = new ArrayList<>();
        ArrayList<Integer> visibleAccounts = new ArrayList<>();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (!UserConfig.getInstance(a).isClientActivated()) {
                continue;
            }
            if (PasscodeHelper.isAccountHidden(a)) {
                hiddenAccounts.add(a);
            } else if (a != currentAccount) {
                visibleAccounts.add(a);
            }
        }

        if (hiddenAccounts.isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText(LocaleController.getString(R.string.HiddenAccountsEmpty));
            empty.setTextSize(14);
            empty.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(32), AndroidUtilities.dp(24), AndroidUtilities.dp(12));
            listLayout.addView(empty, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        for (int a = 0; a < hiddenAccounts.size(); a++) {
            final int account = hiddenAccounts.get(a);
            AccountSelectCell cell = new AccountSelectCell(context, true);
            cell.setAccount(account, false);
            cell.setOnClickListener(v -> {
                if (LaunchActivity.instance != null) {
                    LaunchActivity.instance.switchToAccount(account, true);
                    finishFragment();
                }
            });
            listLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

            AlertDialog.AlertDialogCell unhide = new AlertDialog.AlertDialogCell(context, null);
            unhide.setTextAndIcon(LocaleController.getString(R.string.HiddenAccountsUnhide), R.drawable.msg_archive);
            unhide.setOnClickListener(v -> {
                PasscodeHelper.setHideAccount(account, false);
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                rebuildRows();
            });
            listLayout.addView(unhide, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        }

        if (!visibleAccounts.isEmpty()) {
            addSectionTitle(context, LocaleController.getString(R.string.HiddenAccountsHideSection));
            for (int a = 0; a < visibleAccounts.size(); a++) {
                final int account = visibleAccounts.get(a);
                AlertDialog.AlertDialogCell hide = new AlertDialog.AlertDialogCell(context, null);
                hide.setTextAndIcon(UserObject.getUserName(UserConfig.getInstance(account).getCurrentUser()), R.drawable.msg_secret_solar);
                hide.setOnClickListener(v -> {
                    // the active account is never listed, so the app always keeps a visible session
                    PasscodeHelper.setHideAccount(account, true);
                    getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                    rebuildRows();
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.chats_infotip, LocaleController.getString(R.string.HiddenChatsChatHiddenToast)).show();
                });
                listLayout.addView(hide, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            }
        }

        addSectionTitle(context, LocaleController.getString(R.string.HiddenAccountsChangePin));
        AlertDialog.AlertDialogCell changePin = new AlertDialog.AlertDialogCell(context, null);
        changePin.setTextAndIcon(LocaleController.getString(R.string.HiddenAccountsChangePin), R.drawable.msg_edit);
        changePin.setOnClickListener(v -> {
            int pinAccount = PasscodeHelper.hiddenAccountsPinAccount();
            new HiddenChatsPasscodeDialog(getParentActivity(), LocaleController.getString(R.string.HiddenAccountsSetupHint), LocaleController.getString(R.string.HiddenAccountsConfirmHint), (java.util.function.Consumer<String>) pin ->
                    PasscodeHelper.setPasscodeForAccount(pin, pinAccount)).show();
        });
        listLayout.addView(changePin, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        AlertDialog.AlertDialogCell disablePin = new AlertDialog.AlertDialogCell(context, null);
        disablePin.setTextAndIcon(LocaleController.getString(R.string.HiddenAccountsDisablePin), R.drawable.msg_block);
        disablePin.setOnClickListener(v -> {
            int pinAccount = PasscodeHelper.hiddenAccountsPinAccount();
            new HiddenChatsPasscodeDialog(getParentActivity(), LocaleController.getString(R.string.HiddenChatsEnterPassword), () -> {
                for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                    if (UserConfig.getInstance(a).isClientActivated() && PasscodeHelper.isAccountHidden(a)) {
                        PasscodeHelper.setHideAccount(a, false);
                    }
                }
                PasscodeHelper.removePasscodeForAccount(pinAccount);
                getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
                rebuildRows();
                BulletinFactory.of(this).createSimpleBulletin(R.raw.chats_infotip, LocaleController.getString(R.string.HiddenChatsHiddenToast)).show();
            }).show();
        });
        listLayout.addView(disablePin, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
    }

    private void addSectionTitle(Context context, String text) {
        TextView title = new TextView(context);
        title.setText(text.toUpperCase());
        title.setTextSize(13);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        title.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(18), AndroidUtilities.dp(16), AndroidUtilities.dp(6));
        listLayout.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getParentActivity() != null) {
            getParentActivity().getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        if (!unlocked) {
            // re-lock: leaving the section, backgrounding or inactivity always returns here
            if (getParentActivity() != null) {
                new HiddenChatsPasscodeDialog(getParentActivity(), LocaleController.getString(R.string.HiddenChatsEnterPassword), () -> {
                    unlocked = true;
                    rebuildRows();
                }).show();
            } else {
                finishFragment();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        unlocked = false;
        if (getParentActivity() != null) {
            getParentActivity().getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }
}
