package com.harvana.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.harvana.app.utils.UiColors;
import com.harvana.app.utils.UiMode;

import java.util.Map;

/** The Me tab: the person, their trust and contacts, the app's settings, Simple or Pro, and log out. */
public class MeFragment extends Fragment {

    private TextView name, handle;
    private com.harvana.app.ui.AvatarView avatar;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle saved) {
        View v = inflater.inflate(R.layout.me_fragment, container, false);
        name = v.findViewById(R.id.me_name);
        handle = v.findViewById(R.id.me_handle);
        avatar = v.findViewById(R.id.me_avatar);
        avatar.setAvatarSize(com.harvana.app.ui.AvatarView.Size.PROFILE);
        v.findViewById(R.id.me_header).setOnClickListener(x -> {
            FirebaseUser me = FirebaseAuth.getInstance().getCurrentUser();
            if (me == null) { open(ProfileActivity.class); return; }
            startActivity(new Intent(requireContext(), com.harvana.app.social.PublicProfileActivity.class)
                    .putExtra(com.harvana.app.social.PublicProfileActivity.EXTRA_UID, me.getUid()));
        });

        LinearLayout account = v.findViewById(R.id.me_rows_account);
        row(account, R.drawable.icon_search_twotone, "Search", () -> open(com.harvana.app.search.SearchActivity.class));
        row(account, R.drawable.ic_shield, "Trust score", () -> open(TrustScoreActivity.class));
        row(account, R.drawable.icon_alternate_email_twotone, "My .harv name", () -> open(com.harvana.app.names.HarvNamesActivity.class));
        row(account, R.drawable.icon_group_add_twotone, "Friends", () -> open(com.harvana.app.social.FriendsActivity.class));
        row(account, R.drawable.icon_mark_unread_chat_alt_round, "Invitations", () -> open(InvitesActivity.class));
        row(account, R.drawable.icon_person_outline_outline, "My contact card", () -> open(com.harvana.app.social.ContactCardActivity.class));

        LinearLayout app = v.findViewById(R.id.me_rows_app);
        View pro = row(app, R.drawable.icon_category_twotone, "Pro mode", null);
        SwitchMaterial sw = pro.findViewById(R.id.sw_menu);
        sw.setVisibility(View.VISIBLE);
        pro.findViewById(R.id.iv_menu_chevron).setVisibility(View.GONE);
        sw.setChecked(UiMode.isPro(requireContext()));
        sw.setOnCheckedChangeListener((b, on) -> UiMode.setPro(requireContext(), on));
        pro.setOnClickListener(x -> sw.toggle());
        View usage = row(app, R.drawable.ic_pie_chart, "Usage counts", null);
        SwitchMaterial usw = usage.findViewById(R.id.sw_menu);
        usw.setVisibility(View.VISIBLE);
        usage.findViewById(R.id.iv_menu_chevron).setVisibility(View.GONE);
        usw.setChecked(com.harvana.app.utils.Funnel.isOn(requireContext()));
        usw.setOnCheckedChangeListener((b, on) -> com.harvana.app.utils.Funnel.setOn(requireContext(), on));
        usage.setOnClickListener(x -> usw.toggle());
        row(app, R.drawable.icon_settings_outline, "Settings", () -> open(SettingsActivity.class));
        row(app, R.drawable.ic_help, "Help & support", () -> open(HelpSupportActivity.class));
        row(app, R.drawable.icon_info_round, "About", () -> open(AboutActivity.class));
        row(app, R.drawable.icon_share_round, "Share Harvana", () -> com.harvana.app.share.ShareCenter.text(requireActivity(),
                "Share Harvana", "Join me on Harvana: save together in groups and manage your " + CoinInfo.ticker() + " wallet."));

        LinearLayout out = v.findViewById(R.id.me_rows_out);
        View logout = row(out, R.drawable.icon_power_settings_new_twotone, "Log out", () -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).confirmLogOut();
        });
        ((TextView) logout.findViewById(R.id.tv_menu_title)).setTextColor(UiColors.error());
        ((ImageView) logout.findViewById(R.id.iv_menu_icon)).setColorFilter(UiColors.error());
        logout.findViewById(R.id.iv_menu_chevron).setVisibility(View.GONE);
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        paintPerson();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) paintPerson();
    }

    private void paintPerson() {
        if (getContext() == null || name == null) return;
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) { name.setText(""); handle.setText(""); return; }
        String full = "", user = "", icon = "";
        try {
            Map<String, Object> cached = com.harvana.app.offline.OfflineCacheManager.load(requireContext(), "profile_" + u.getUid());
            if (cached != null) {
                full = (str(cached.get("first_name")) + " " + str(cached.get("last_name"))).trim();
                user = str(cached.get("username"));
                icon = str(cached.get("icon"));
            }
        } catch (Exception ignored) { }
        name.setText(!full.isEmpty() ? full : (u.getDisplayName() == null ? "" : u.getDisplayName()));
        String wallet = com.harvana.app.wallet.WalletManager.getActiveWalletAddress(requireContext());
        String harv = com.harvana.app.names.NameBook.name(wallet);
        handle.setText(harv != null ? harv : !user.isEmpty() ? "@" + user : (u.getEmail() == null ? "" : u.getEmail()));
        avatar.setPerson(!full.isEmpty() ? full : user);
        if (!icon.isEmpty()) {
            try { Glide.with(this).load(Uri.parse(icon)).circleCrop().into(avatar); } catch (Exception ignored) { }
        }
    }

    private View row(LinearLayout host, int icon, String title, Runnable action) {
        View r = LayoutInflater.from(host.getContext()).inflate(R.layout.item_menu_row, host, false);
        ((ImageView) r.findViewById(R.id.iv_menu_icon)).setImageResource(icon);
        ((TextView) r.findViewById(R.id.tv_menu_title)).setText(title);
        if (action != null) r.setOnClickListener(x -> action.run());
        host.addView(r);
        return r;
    }

    private void open(Class<?> cls) {
        if (getContext() == null) return;
        try { startActivity(new Intent(getContext(), cls)); }
        catch (Exception e) { android.widget.Toast.makeText(getContext(), "Couldn't open that screen", android.widget.Toast.LENGTH_SHORT).show(); }
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
