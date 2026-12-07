package com.harvana.app;

import android.animation.*;
import android.app.*;
import android.app.Activity;
import android.content.*;
import android.content.SharedPreferences;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.util.*;
import android.view.*;
import android.view.View;
import android.view.View.*;
import android.view.animation.*;
import android.widget.*;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.*;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerView.Adapter;
import androidx.recyclerview.widget.RecyclerView.ViewHolder;
import com.budiyev.android.codescanner.*;
import com.bumptech.glide.*;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.card.*;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.GenericTypeIndicator;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.*;
import java.io.*;
import java.text.*;
import java.util.*;
import java.util.HashMap;
import java.util.regex.*;
import org.json.*;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import com.harvana.app.group.FixedDayGridAdapter;
import com.harvana.app.group.FixedPaymentEngine;
import com.harvana.app.sync.HarvanaNodeClient;
import java.util.concurrent.TimeUnit;
import com.harvana.app.group.GroupPaymentHelper;
import com.harvana.app.group.GroupValidation;
import com.harvana.app.group.NodePayActions;
import android.os.CountDownTimer;


public class GroupPaymentFragmentActivity extends Fragment {

	/** Runs on the UI thread only while this screen is still attached. The old getActivity().runOnUiThread(...) crashed
	 *  (null activity / null context) when a network answer came back after the member had left the tab. */
	private void runOnUiThreadSafe(final Runnable r) {
		final android.app.Activity a = getActivity();
		if (a == null || a.isFinishing()) return;
		a.runOnUiThread(() -> {
			if (isAdded() && getActivity() != null) r.run();
		});
	}

        private FirebaseDatabase _firebase = FirebaseDatabase.getInstance();

        private LinearLayout linear126;
        private MaterialCardView card_group_wallet;
        private MaterialCardView cardview23;
        private LinearLayout panel_fixed_days;
        private LinearLayout panel_type_board;
        private LinearLayout layout_type_board;
        private TextView tv_type_board_title;
        private TextView tv_type_board_subtitle;
        private TextView tv_type_board_legend;
        private LinearLayout linear129;
        private LinearProgressIndicator progress_round_paid;
        private RecyclerView recycler_payments;
        private TextView tv_payments_empty;
        private LinearLayout linear3;
        private TextView textview7;
        private TextView tv_group_wallet_balance;
        private TextView tv_group_wallet_ngn;
        private LinearLayout panel_per_slot_amount;
        private View view27;
        private LinearLayout linear28;
        private LinearLayout linear29;
        private TextView btn_edit_slot_amount;
        private TextView textview2;
        private TextView tv_per_slot_amount;
        private LinearLayout linear127;
        private LinearLayout linear128;
        private CardView cardview24;
        private TextView tv_my_payment_label;
        private TextView tv_my_payment_amount;
        private TextView tv_my_payment_due;
        private TextView btn_pay_now;
        private TextView textview8;
        private TextView tv_fixed_progress;
        private RecyclerView recycler_fixed_days;
        private TextView textview9;
        private TextView textview72;
        private TextView tv_round_paid_count;

        private SharedPreferences groupsp;
        private FirebaseAuth fbauth;
        private OnCompleteListener<AuthResult> _fbauth_create_user_listener;
        private OnCompleteListener<AuthResult> _fbauth_sign_in_listener;
        private OnCompleteListener<Void> _fbauth_reset_password_listener;
        private OnCompleteListener<Void> fbauth_updateEmailListener;
        private OnCompleteListener<Void> fbauth_updatePasswordListener;
        private OnCompleteListener<Void> fbauth_emailVerificationSentListener;
        private OnCompleteListener<Void> fbauth_deleteUserListener;
        private OnCompleteListener<Void> fbauth_updateProfileListener;
        private OnCompleteListener<AuthResult> fbauth_phoneAuthListener;
        private OnCompleteListener<AuthResult> fbauth_googleSignInListener;

        @NonNull
        @Override
        public View onCreateView(@NonNull LayoutInflater _inflater, @Nullable ViewGroup _container, @Nullable Bundle _savedInstanceState) {
                View _view = _inflater.inflate(R.layout.group_payment_fragment, _container, false);
                initialize(_savedInstanceState, _view);
                FirebaseApp.initializeApp(getContext());
                initializeLogic();
                return _view;
        }

        private void initialize(Bundle _savedInstanceState, View _view) {
                linear126 = _view.findViewById(R.id.linear126);
                card_group_wallet = _view.findViewById(R.id.card_group_wallet);
                cardview23 = _view.findViewById(R.id.cardview23);
                panel_fixed_days = _view.findViewById(R.id.panel_fixed_days);
                panel_type_board = _view.findViewById(R.id.panel_type_board);
                layout_type_board = _view.findViewById(R.id.layout_type_board);
                tv_type_board_title = _view.findViewById(R.id.tv_type_board_title);
                tv_type_board_subtitle = _view.findViewById(R.id.tv_type_board_subtitle);
                tv_type_board_legend = _view.findViewById(R.id.tv_type_board_legend);
                linear129 = _view.findViewById(R.id.linear129);
                progress_round_paid = _view.findViewById(R.id.progress_round_paid);
                recycler_payments = _view.findViewById(R.id.recycler_payments);
                tv_payments_empty = _view.findViewById(R.id.tv_payments_empty);
                linear3 = _view.findViewById(R.id.linear3);
                textview7 = _view.findViewById(R.id.textview7);
                tv_group_wallet_balance = _view.findViewById(R.id.tv_group_wallet_balance);
                tv_group_wallet_ngn = _view.findViewById(R.id.tv_group_wallet_ngn);
                panel_per_slot_amount = _view.findViewById(R.id.panel_per_slot_amount);
                view27 = _view.findViewById(R.id.view27);
                linear28 = _view.findViewById(R.id.linear28);
                linear29 = _view.findViewById(R.id.linear29);
                btn_edit_slot_amount = _view.findViewById(R.id.btn_edit_slot_amount);
                textview2 = _view.findViewById(R.id.textview2);
                tv_per_slot_amount = _view.findViewById(R.id.tv_per_slot_amount);
                linear127 = _view.findViewById(R.id.linear127);
                linear128 = _view.findViewById(R.id.linear128);
                cardview24 = _view.findViewById(R.id.cardview24);
                tv_my_payment_label = _view.findViewById(R.id.tv_my_payment_label);
                tv_my_payment_amount = _view.findViewById(R.id.tv_my_payment_amount);
                tv_my_payment_due = _view.findViewById(R.id.tv_my_payment_due);
                btn_pay_now = _view.findViewById(R.id.btn_pay_now);
                textview8 = _view.findViewById(R.id.textview8);
                tv_fixed_progress = _view.findViewById(R.id.tv_fixed_progress);
                recycler_fixed_days = _view.findViewById(R.id.recycler_fixed_days);
                textview9 = _view.findViewById(R.id.textview9);
                textview72 = _view.findViewById(R.id.textview72);
                tv_round_paid_count = _view.findViewById(R.id.tv_round_paid_count);
                groupsp = getContext().getSharedPreferences("groupsp", Activity.MODE_PRIVATE);
                fbauth = FirebaseAuth.getInstance();

                btn_pay_now.setOnClickListener(_v -> _onPayClicked());



                fbauth_updateEmailListener = _param1 -> {};
                fbauth_updatePasswordListener = _param1 -> {};
                fbauth_emailVerificationSentListener = _param1 -> {};
                fbauth_deleteUserListener = _param1 -> {};
                fbauth_phoneAuthListener = task -> {};
                fbauth_updateProfileListener = _param1 -> {};
                fbauth_googleSignInListener = task -> {};
                _fbauth_create_user_listener = _param1 -> {};
                _fbauth_sign_in_listener = _param1 -> {};
                _fbauth_reset_password_listener = _param1 -> {};
        }

        private void initializeLogic() {
                groupId = getArguments() != null ? getArguments().getString("groupId", "") : "";
                myUid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
                monthKey = FixedPaymentEngine.currentMonthKey();
                if (btn_pay_now != null) btn_pay_now.setOnClickListener(v -> _onPayClicked());
                _loadAll();

        }

        @Override
        public void onResume() {
                super.onResume();
                if (!groupId.isEmpty()) _loadAll();
        }

        @Override
        public void onDestroy() {
                super.onDestroy();
                if (countdownTimer != null) countdownTimer.cancel();
        }

        public void _MORE() {
        }
        
        private boolean hasPaidThisCycle = false;
        private double contributionAmount = 0;
        private String groupWalletAddress = "";
        private String groupId = "";
        private int mySlot = 0;
        private static final String PREF_PAY = "harvana_group_pay_state";
        private String myUid = "";
        private String groupType = "";
        private String groupName = "";
        private long totalSlots = 1;
        private long currentRound = 1;
        private int currentPayerSlot = 1;
        private boolean iHavePaidThisRound = false;
        private String frequency = "Weekly";
        private String monthKey = FixedPaymentEngine.currentMonthKey();
        private List<Integer> fixedDaysPaid = new ArrayList<>();
        private CountDownTimer countdownTimer;
        private final ArrayList<HashMap<String, Object>> paymentRows = new ArrayList<>();
        private FixedDayGridAdapter dayAdapter;
        private List<Map<String, Object>> boardMembers = new ArrayList<>();
        private String linkedNodeId = "";
        private String groupCreatorId = "";
        private boolean viewerIsAdmin = false;
        // The group's own coin. Drives the suffix on every amount on this tab; without it we would always show bare
        // numbers even on a stable-coin group, which used to confuse the per-slot amount and the group wallet card.
        private String groupCoin = "";

        private void _applyCachedPayContext() {
                Map<String, Object> cached = com.harvana.app.offline.OfflineCacheManager.load(
                getContext(), "group_" + groupId);
                if (cached != null) {
                        if (contributionAmount <= 0) contributionAmount = num(cached, "contributionAmount");
                        if (totalSlots <= 1) totalSlots = Math.max(1, (long) num(cached, "totalSlots"));
                        currentRound = Math.max(1, (long) num(cached, "currentRound"));
                        frequency = str(cached, "frequency", frequency);
                        groupType = str(cached, "groupType", groupType);
                        groupName = str(cached, "groupName", groupName);
                        groupWalletAddress = str(cached, "groupWalletAddress",
                        str(cached, "group_wallet", groupWalletAddress));
                        if (groupCoin == null || groupCoin.isEmpty()) groupCoin = str(cached, "asset", "").trim();
                        currentPayerSlot = (int) ((currentRound - 1) % Math.max(1, totalSlots)) + 1;
                }
                List<HashMap<String, Object>> cachedMembers =
                com.harvana.app.offline.OfflineCacheManager.loadList(getContext(), "members_" + groupId);
                if (cachedMembers != null) {
                        for (HashMap<String, Object> m : cachedMembers) {
                                if (str(m, "memberUid", "").equals(myUid)) {
                                        mySlot = (int) num(m, "slot");
                                        break;
                                }
                        }
                }
                _updatePayButtonState();
        }

        private void _loadAll() {
                if (groupId.isEmpty() || getContext() == null) return;
                _applyCachedPayContext();
                com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                .getGroup(groupId, new com.harvana.app.firestore.GroupFirestoreManager.DocCallback() {
                        @Override
                        public void onSuccess(Map<String, Object> data) {
                                contributionAmount = num(data, "contributionAmount");
                                totalSlots = Math.max(1, (long) num(data, "totalSlots"));
                                currentRound = Math.max(1, (long) num(data, "currentRound"));
                                frequency = str(data, "frequency", "Weekly");
                                groupType = str(data, "groupType", "");
                                groupName = str(data, "groupName", groupName);
                                groupWalletAddress = str(data, "groupWalletAddress", str(data, "group_wallet", ""));
                                currentPayerSlot = (int) ((currentRound - 1) % totalSlots) + 1;
                                groupCreatorId = str(data, "creatorId", "");
                                viewerIsAdmin = com.harvana.app.group.AdminSeat.current(myUid, null, groupCreatorId, "", "");
                                linkedNodeId = com.harvana.app.group.GroupKinds.nodeId(data);
                                groupCoin = str(data, "asset", "").trim();
                                if (getActivity() == null) return;
                                runOnUiThreadSafe(() -> {
                                        if (tv_my_payment_amount != null) {
                                                tv_my_payment_amount.setText(_formatUIBalance(contributionAmount));
                                        }
                                        boolean isFixed = groupType != null && groupType.toLowerCase(Locale.US).contains("fixed");
                                        if (panel_fixed_days != null) {
                                                panel_fixed_days.setVisibility(View.GONE);
                                        }
                                        if (!linkedNodeId.isEmpty()) {
                                                _hideLegacyPaymentChrome();
                                                _embedNodeRecord(linkedNodeId);
                                        } else if (isFixed) {
                                                _setupFixedGrid();
                                        }
                                        _loadMyMemberThenPayments();
                                        _loadGroupWalletBalance();
                                });
                        }
                        @Override public void onError(String error) { _loadPaymentsOnly(); }
                });
        }

        private void _setupFixedGrid() {
                if (recycler_fixed_days == null || getContext() == null) return;
                if (dayAdapter == null) {
                        dayAdapter = new FixedDayGridAdapter();
                        recycler_fixed_days.setLayoutManager(new GridLayoutManager(getContext(), 7));
                        recycler_fixed_days.setAdapter(dayAdapter);
                        dayAdapter.setListener((day, alreadyPaid) -> {
                                if (alreadyPaid) {
                                        SketchwareUtil.showMessage(getContext(), "Day " + day + " already paid");
                                } else if (day == FixedPaymentEngine.todayDayOfMonth()) {
                                        _onPayClicked();
                                } else {
                                        SketchwareUtil.showMessage(getContext(), "You can only pay for today (day "
                                        + FixedPaymentEngine.todayDayOfMonth() + ")");
                                }
                        });
                }
                dayAdapter.setPaidDays(fixedDaysPaid);
                if (tv_fixed_progress != null) {
                        tv_fixed_progress.setText(FixedPaymentEngine.paidCount(fixedDaysPaid) + " / " + FixedPaymentEngine.daysInMonth(monthKey) + " days · month " + monthKey
                        + " · admin fee 1 day at close");
                }
        }

        private void _loadMyMemberThenPayments() {
                com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                .getMembers(groupId, new com.harvana.app.firestore.GroupFirestoreManager.ListCallback() {
                        @Override
                        public void onSuccess(List<Map<String, Object>> members) {
                                mySlot = 0;
                                fixedDaysPaid = new ArrayList<>();
                                boardMembers = new ArrayList<>();
                                if (members != null) {
                                        for (Map<String, Object> m : members) {
                                                boardMembers.add(m);
                                                if (str(m, "memberUid", "").equals(myUid)) {
                                                        mySlot = (int) num(m, "slot");
                                                        fixedDaysPaid = FixedPaymentEngine.daysPaidFromMember(m, monthKey);
                                                        String role = str(m, "role", "");
                                                        viewerIsAdmin = com.harvana.app.group.AdminSeat.current(
                                                                        myUid, null, groupCreatorId, "", role);
                                                }
                                        }
                                }
                                
                                if (getActivity() != null) {
                                        runOnUiThreadSafe(() -> {
                                                if (!linkedNodeId.isEmpty()) _embedNodeRecord(linkedNodeId);
                                                if (dayAdapter != null) dayAdapter.setPaidDays(fixedDaysPaid);
                                                if (tv_fixed_progress != null && groupType.toLowerCase(Locale.US).contains("fixed")) {
                                                        tv_fixed_progress.setText(FixedPaymentEngine.paidCount(fixedDaysPaid)
                                                        + " / " + FixedPaymentEngine.daysInMonth(monthKey) + " days paid · " + monthKey);
                                                }
                                        });
                                }
                                _loadPaymentsOnly();
                        }
                        @Override public void onError(String error) { _loadPaymentsOnly(); }
                });
        }

        private void _processPaymentsList(List<Map<String, Object>> items, boolean isCached) {
                paymentRows.clear();
                iHavePaidThisRound = false;
                long myLatestPaymentTs = 0;
                final List<Map<String, Object>> stalePending = new ArrayList<>();

                if (items != null) {
                        for (Map<String, Object> p : items) {
                                paymentRows.add(new HashMap<>(p));
                                String st = str(p, "status", "");
                                boolean confirmed = "CONFIRMED".equalsIgnoreCase(st) || "PAID".equalsIgnoreCase(st);
                                boolean pending = "PENDING".equalsIgnoreCase(st);
                                long round = (long) num(p, "round");
                                if (round <= 0) round = currentRound;

                                if (confirmed && str(p, "memberUid", "").equals(myUid) && round == currentRound) {
                                        iHavePaidThisRound = true;
                                        long ts = (long) num(p, "timestamp");
                                        if (ts > myLatestPaymentTs) myLatestPaymentTs = ts;
                                }

                                String txRef = str(p, "txRef", "");
                                String docId = str(p, "_docId", "");
                                if (!isCached && pending && !txRef.isEmpty() && !docId.isEmpty()) {
                                        stalePending.add(p);
                                }
                        }
                }

                if (iHavePaidThisRound && myLatestPaymentTs > 0) {
                        getContext().getSharedPreferences(PREF_PAY, Activity.MODE_PRIVATE)
                        .edit().putLong(groupId + "_" + myUid + "_paidAt", myLatestPaymentTs).apply();
                }

                if (!isCached) {
                        com.harvana.app.offline.OfflineCacheManager.saveList(getContext(), "payments_" + groupId, paymentRows);
                }

                _renderPaymentRows();

                if (!isCached && !stalePending.isEmpty()) {
                        _reconcilePendingPayments(stalePending);
                }
        }

        private void _loadPaymentsOnly() {
                List<HashMap<String, Object>> cached = com.harvana.app.offline.OfflineCacheManager.loadList(
                getContext(), "payments_" + groupId);
                if (cached != null && !cached.isEmpty() && paymentRows.isEmpty()) {
                        _processPaymentsList(new ArrayList<>(cached), true);
                }

                com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                .getPayments(groupId, new com.harvana.app.firestore.GroupFirestoreManager.ListCallback() {
                        @Override
                        public void onSuccess(List<Map<String, Object>> items) {
                                if (getActivity() == null) return;
                                _processPaymentsList(items, false);
                        }
                        @Override public void onError(String error) {
                                if (getActivity() != null) runOnUiThreadSafe(() -> _updatePayButtonState());
                        }
                });
        }

        private void _renderPaymentRows() {
                java.util.Collections.sort(paymentRows, (a, b) -> Long.compare((long) num(b, "timestamp"), (long) num(a, "timestamp")));

                int paidThisRound = 0;
                for (Map<String, Object> p : paymentRows) {
                        String st = str(p, "status", "");
                        boolean ok = "CONFIRMED".equalsIgnoreCase(st) || "PAID".equalsIgnoreCase(st);
                        long round = (long) num(p, "round");
                        if (round <= 0) round = currentRound;
                        if (ok && round == currentRound) paidThisRound++;
                }
                final int fPaid = paidThisRound;

                if (getActivity() == null) return;
                runOnUiThreadSafe(() -> {
                        if (tv_round_paid_count != null) {
                                if (groupType.toLowerCase(Locale.US).contains("fixed")) {
                                        int paidDays = FixedPaymentEngine.paidCount(fixedDaysPaid);
                                        tv_round_paid_count.setText(paidDays + " / " + FixedPaymentEngine.daysInMonth(monthKey) + " days");
                                        if (progress_round_paid != null) {
                                                progress_round_paid.setProgress((int) Math.round((paidDays / (double) FixedPaymentEngine.daysInMonth(monthKey)) * 100));
                                        }
                                } else {
                                        tv_round_paid_count.setText(fPaid + " / " + totalSlots + " paid this round");
                                        if (progress_round_paid != null) {
                                                int percent = totalSlots > 0 ? (int) Math.round((fPaid / (double) totalSlots) * 100) : 0;
                                                progress_round_paid.setProgress(percent);
                                        }
                                }
                        }
                        if (textview72 != null) textview72.setText("PAYMENT RECORDS");
                        _bindTypeBoard();
                        if (tv_payments_empty != null) {
                                boolean goal = linkedNodeId != null && linkedNodeId.startsWith("FIXED-");
                                boolean onNetwork = linkedNodeId != null && !com.harvana.app.sync.NodeGroupClient.familyOf(linkedNodeId).isEmpty();
                                if (paymentRows.isEmpty() && (goal || onNetwork)) {
                                        // A network group's payments are its boxes above (and the History tab), not this old list.
                                        tv_payments_empty.setVisibility(View.GONE);
                                } else {
                                        tv_payments_empty.setText("No payment records for this round yet.");
                                        tv_payments_empty.setVisibility(paymentRows.isEmpty() ? View.VISIBLE : View.GONE);
                                }
                        }
                        if (recycler_payments != null) {
                                if (recycler_payments.getLayoutManager() == null) {
                                        recycler_payments.setLayoutManager(new LinearLayoutManager(getContext()));
                                }
                                recycler_payments.setAdapter(new PayAdapter(paymentRows));
                        }
                        _updatePayButtonState();
                });
        }

        private void _reconcilePendingPayments(List<Map<String, Object>> stalePending) {
                if (getContext() == null) return;
                final int[] remaining = {stalePending.size()};
                final boolean[] anyChanged = {false};

                for (Map<String, Object> p : stalePending) {
                        String txRef = str(p, "txRef", "");
                        String docId = str(p, "_docId", "");

                        com.harvana.app.sync.HarvanaNodeClient.getTxStatus(txRef, new com.harvana.app.sync.HarvanaNodeClient.JsonCallback() {
                                @Override
                                public void onSuccess(org.json.JSONObject json) {
                                        String status = json.optString("status", "");
                                        int confirmations = json.optInt("confirmations", 0);
                                        boolean nowConfirmed = "CONFIRMED".equalsIgnoreCase(status) || confirmations >= 1;

                                        if (nowConfirmed) {
                                                Map<String, Object> update = new HashMap<>();
                                                update.put("status", "CONFIRMED");
                                                com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                                                .updatePaymentStatus(groupId, docId, update,
                                                new com.harvana.app.firestore.GroupFirestoreManager.SimpleCallback() {
                                                        @Override public void onSuccess() { anyChanged[0] = true; _checkReconcileDone(); }
                                                        @Override public void onError(String error) { _checkReconcileDone(); }
                                                });
                                        } else {
                                                _checkReconcileDone();
                                        }
                                }
                                @Override
                                public void onError(String error) { _checkReconcileDone(); }

                                private void _checkReconcileDone() {
                                        remaining[0]--;
                                        if (remaining[0] <= 0 && anyChanged[0] && getActivity() != null) {
                                                runOnUiThreadSafe(() -> _loadAll());
                                        }
                                }
                        });
                }
        }

        private void _loadGroupWalletBalance() {
                if (groupWalletAddress == null || !groupWalletAddress.startsWith("HV0x")) return;
                if (com.harvana.app.husd.Stable.isStable(groupCoin)) {
                        com.harvana.app.husd.HusdClient.balance(groupCoin, groupWalletAddress, new com.harvana.app.husd.HusdClient.Cb() {
                                @Override public void ok(org.json.JSONObject b) {
                                        double v = b.optLong("balanceRaw", 0L) / (double) com.harvana.app.husd.HusdClient.UNIT;
                                        if (getActivity() == null) return;
                                        runOnUiThreadSafe(() -> {
                                                if (tv_group_wallet_balance != null) tv_group_wallet_balance.setText(_formatUIBalance(v));
                                                if (tv_group_wallet_ngn != null) tv_group_wallet_ngn.setVisibility(View.GONE);
                                        });
                                }
                                @Override public void fail(String e) {}
                        });
                        return;
                }

                Map<String, Object> cachedBalance = com.harvana.app.offline.OfflineCacheManager.load(
                getContext(), "wallet_balance_" + groupWalletAddress);
                if (cachedBalance != null && cachedBalance.containsKey("show")) {
                        double cachedHarv = num(cachedBalance, "show");
                        if (tv_group_wallet_balance != null) {
                                tv_group_wallet_balance.setText(_formatUIBalance(cachedHarv));
                        }
                        if (tv_group_wallet_ngn != null) tv_group_wallet_ngn.setVisibility(View.GONE);
                }

                HarvanaNodeClient.getWallet(groupWalletAddress, new HarvanaNodeClient.JsonCallback() {
                        @Override
                        public void onSuccess(org.json.JSONObject json) {
                                double harv = HarvanaNodeClient.toHarvDisplay(json.optLong("balance", 0L));
                                Map<String, Object> toCache = new HashMap<>();
                                toCache.put("show", harv);
                                com.harvana.app.offline.OfflineCacheManager.save(getContext(), "wallet_balance_" + groupWalletAddress, toCache);
                                if (getActivity() == null) return;
                                runOnUiThreadSafe(() -> {
                                        if (tv_group_wallet_balance != null) {
                                                tv_group_wallet_balance.setText(_formatUIBalance(harv));
                                        }
                                        if (tv_group_wallet_ngn != null) tv_group_wallet_ngn.setVisibility(View.GONE);
                                });
                        }
                        @Override
                        public void onError(String error) {}
                });
        }

        private void _bindTypeBoard() {
                if (panel_type_board == null || layout_type_board == null || getContext() == null) return;
                if (linkedNodeId != null && !linkedNodeId.isEmpty()) return;
                Map<String, Object> group = new HashMap<>();
                group.put("groupType", groupType);
                group.put("totalSlots", totalSlots);
                group.put("currentRound", currentRound);
                group.put("frequency", frequency);
                group.put("contributionAmount", contributionAmount);
                List<Map<String, Object>> pays = new ArrayList<>();
                pays.addAll(paymentRows);
                boolean accum = com.harvana.app.group.GroupTypeBoard.ACCUMULATIVE.equals(
                                com.harvana.app.group.GroupTypeBoard.kindOf(groupType));
                boolean personalBook = !accum || !viewerIsAdmin;
                com.harvana.app.group.GroupTypeBoard.Board board =
                        com.harvana.app.group.GroupTypeBoard.fromFirestore(
                                group, boardMembers, pays, myUid, personalBook, System.currentTimeMillis(), java.util.TimeZone.getDefault());
                if (board.kind == null || board.kind.isEmpty()) {
                        panel_type_board.setVisibility(View.GONE);
                        return;
                }
                panel_type_board.setVisibility(View.VISIBLE);
                if (tv_type_board_title != null) tv_type_board_title.setText(board.title);
                if (tv_type_board_subtitle != null) tv_type_board_subtitle.setText(board.subtitle);
                if (tv_type_board_legend != null) tv_type_board_legend.setText(board.legend);
                com.harvana.app.group.GroupTypeBoardView.fill(layout_type_board, board, cell -> {
                        if (cell.payToday && btn_pay_now != null && btn_pay_now.isEnabled()) {
                                _onPayClicked();
                        } else if (getContext() != null) {
                                com.harvana.app.group.GroupTypeBoardView.showDetail(getContext(), cell);
                        }
                });
        }

        private int nodeLoadGen = 0;

        private void _hideLegacyPaymentChrome() {
                if (card_group_wallet != null) card_group_wallet.setVisibility(View.GONE);
                if (cardview23 != null) cardview23.setVisibility(View.GONE);
                if (linear129 != null) linear129.setVisibility(View.GONE);
                if (panel_fixed_days != null) panel_fixed_days.setVisibility(View.GONE);
                if (btn_pay_now != null) btn_pay_now.setVisibility(View.GONE);
        }

        private void _embedNodeRecord(String nodeId) {
                if (nodeId == null || nodeId.isEmpty() || getContext() == null) return;
                _showNodeActionsPending();
                final int gen = ++nodeLoadGen;
                final String family = com.harvana.app.sync.NodeGroupClient.familyOf(nodeId);
                final String me = com.harvana.app.wallet.WalletManager.getActiveWalletAddress(getContext());
                com.harvana.app.sync.NodeGroupClient.Callback onGroup = new com.harvana.app.sync.NodeGroupClient.Callback() {
                        @Override public void onSuccess(org.json.JSONObject json) {
                                if (gen != nodeLoadGen) return;
                                Map<String, Object> group = com.harvana.app.utils.JsonMaps.toMap(json);
                                boolean admin = com.harvana.app.group.AdminSeat.current(
                                                myUid, me, groupCreatorId, str(group, "creatorAddress", ""), "");
                                viewerIsAdmin = admin;
                                if ("FIXED".equals(family)) {
                                        _finishNodeRecord(gen, family, group, null, null, me, admin);
                                }
                                _loadMyNodePosition(gen, family, nodeId, me, group, admin);
                        }
                        @Override public void onError(String e) {
                                if (gen != nodeLoadGen || getActivity() == null) return;
                                runOnUiThreadSafe(() -> {
                                        if (getContext() == null || panel_type_board == null) return;
                                        if (nodeActionHost == null) {
                                                nodeActionHost = new LinearLayout(getContext());
                                                nodeActionHost.setOrientation(LinearLayout.VERTICAL);
                                                panel_type_board.addView(nodeActionHost);
                                        }
                                        nodeActionHost.removeAllViews();
                                        Button again = com.harvana.app.group.NodePayActions.button(getActivity(),
                                                "Couldn't read this group. Tap to try again.", true, v -> _embedNodeRecord(nodeId));
                                        nodeActionHost.addView(again);
                                        panel_type_board.setVisibility(View.VISIBLE);
                                });
                        }
                };
                if ("CIRCLE".equals(family)) com.harvana.app.sync.NodeGroupClient.getCircle(nodeId, onGroup);
                else if ("ACCUM".equals(family)) com.harvana.app.sync.NodeGroupClient.getAccumGroup(nodeId, onGroup);
                else if ("FIXED".equals(family)) com.harvana.app.sync.NodeGroupClient.getFixedGroup(nodeId, onGroup);
        }

        private void _loadMyNodePosition(int gen, String family, String nodeId, String me,
                        Map<String, Object> group, boolean admin) {
                if (me == null || me.isEmpty()) {
                        _finishNodeRecord(gen, family, group, null, null, me, admin);
                        return;
                }
                com.harvana.app.sync.NodeGroupClient.Callback cb = new com.harvana.app.sync.NodeGroupClient.Callback() {
                        @Override public void onSuccess(org.json.JSONObject json) {
                                if (gen != nodeLoadGen) return;
                                Map<String, Object> member = com.harvana.app.utils.JsonMaps.toMap(json);
                                if (!"ACCUM".equals(family)) {
                                        _finishNodeRecord(gen, family, group, member, null, me, admin);
                                        return;
                                }
                                Object lid = member.get("currentLineId");
                                if (lid == null || String.valueOf(lid).isEmpty()) {
                                        _finishNodeRecord(gen, family, group, member, null, me, admin);
                                        return;
                                }
                                com.harvana.app.sync.NodeGroupClient.getAccumLine(nodeId, String.valueOf(lid), new com.harvana.app.sync.NodeGroupClient.Callback() {
                                        @Override public void onSuccess(org.json.JSONObject lineJson) {
                                                if (gen != nodeLoadGen) return;
                                                _finishNodeRecord(gen, family, group, member, com.harvana.app.utils.JsonMaps.toMap(lineJson), me, admin);
                                        }
                                        @Override public void onError(String e) {
                                                _finishNodeRecord(gen, family, group, member, null, me, admin);
                                        }
                                });
                        }
                        @Override public void onError(String e) {
                                _finishNodeRecord(gen, family, group, null, null, me, admin);
                        }
                };
                if ("CIRCLE".equals(family)) com.harvana.app.sync.NodeGroupClient.getCircleMember(nodeId, me, cb);
                else if ("ACCUM".equals(family)) com.harvana.app.sync.NodeGroupClient.getAccumMember(nodeId, me, cb);
                else com.harvana.app.sync.NodeGroupClient.getFixedMember(nodeId, me, cb);
        }

        private void _finishNodeRecord(int gen, String family, Map<String, Object> group,
                        Map<String, Object> member, Map<String, Object> line, String me, boolean admin) {
                if (!admin || !"ACCUM".equals(family)) {
                        _paintNodeRecord(gen, family, group, member, line, me, false, null);
                        return;
                }
                final List<Object[]> others = new ArrayList<>();
                List<Map<String, Object>> targets = new ArrayList<>();
                if (boardMembers != null) {
                        for (Map<String, Object> m : boardMembers) {
                                String wallet = str(m, "walletAddress", str(m, "wallet_address", str(m, "wallet", "")));
                                if (wallet.isEmpty() || (me != null && wallet.equalsIgnoreCase(me))) continue;
                                targets.add(m);
                        }
                }
                if (targets.isEmpty()) {
                        _paintNodeRecord(gen, family, group, member, line, me, true, others);
                        return;
                }
                final java.util.concurrent.atomic.AtomicInteger left = new java.util.concurrent.atomic.AtomicInteger(targets.size());
                for (Map<String, Object> m : targets) {
                        final String wallet = str(m, "walletAddress", str(m, "wallet_address", str(m, "wallet", "")));
                        final String name = str(m, "displayName", str(m, "memberName", str(m, "name", _shortWallet(wallet))));
                        com.harvana.app.sync.NodeGroupClient.getAccumMember(linkedNodeId, wallet, new com.harvana.app.sync.NodeGroupClient.Callback() {
                                @Override public void onSuccess(org.json.JSONObject json) {
                                        Map<String, Object> mem = com.harvana.app.utils.JsonMaps.toMap(json);
                                        Object lid = mem.get("currentLineId");
                                        if (lid == null || String.valueOf(lid).isEmpty()) {
                                                if (left.decrementAndGet() == 0) _paintNodeRecord(gen, family, group, member, line, me, true, others);
                                                return;
                                        }
                                        com.harvana.app.sync.NodeGroupClient.getAccumLine(linkedNodeId, String.valueOf(lid), new com.harvana.app.sync.NodeGroupClient.Callback() {
                                                @Override public void onSuccess(org.json.JSONObject lineJson) {
                                                        synchronized (others) { others.add(new Object[]{name, com.harvana.app.utils.JsonMaps.toMap(lineJson)}); }
                                                        if (left.decrementAndGet() == 0) _paintNodeRecord(gen, family, group, member, line, me, true, others);
                                                }
                                                @Override public void onError(String e) {
                                                        if (left.decrementAndGet() == 0) _paintNodeRecord(gen, family, group, member, line, me, true, others);
                                                }
                                        });
                                }
                                @Override public void onError(String e) {
                                        if (left.decrementAndGet() == 0) _paintNodeRecord(gen, family, group, member, line, me, true, others);
                                }
                        });
                }
        }

        private void _paintNodeRecord(int gen, String family, Map<String, Object> group,
                        Map<String, Object> member, Map<String, Object> line, String me, boolean admin, List<Object[]> others) {
                if (gen != nodeLoadGen || getActivity() == null) return;
                runOnUiThreadSafe(() -> {
                        if (gen != nodeLoadGen || getContext() == null || layout_type_board == null || panel_type_board == null) return;
                        _hideLegacyPaymentChrome();
                        long now = System.currentTimeMillis();
                        java.util.TimeZone zone = java.util.TimeZone.getDefault();
                        com.harvana.app.group.GroupTypeBoard.Board mine =
                                        com.harvana.app.group.GroupTypeBoard.fromNode(family, group, member, line, me, now, zone);
                        boolean accum = "ACCUM".equals(family);
                        panel_type_board.setVisibility(View.VISIBLE);
                        if (tv_type_board_title != null) {
                                tv_type_board_title.setText(accum ? (admin ? "Members' savings cards" : "Your savings card") : mine.title);
                        }
                        if (tv_type_board_subtitle != null) {
                                tv_type_board_subtitle.setText(accum && admin
                                                ? "You see every member. Each member only sees their own card."
                                                : mine.subtitle);
                        }
                        if (tv_type_board_legend != null) tv_type_board_legend.setText(mine.legend);
                        layout_type_board.removeAllViews();
                        _addRecordSection(accum && admin ? "You" : null, mine, cell -> _onNodeCell(cell), accum ? line : null);
                        final int mineEnd = layout_type_board.getChildCount();
                        if (accum) _loadSlotCarousel(gen, mine, line, me, admin, mineEnd);
                        if (accum && admin && others != null) {
                                for (Object[] row : others) {
                                        @SuppressWarnings("unchecked") Map<String, Object> theirLine = (Map<String, Object>) row[1];
                                        com.harvana.app.group.GroupTypeBoard.Board theirs =
                                                        com.harvana.app.group.GroupTypeBoard.fromNode("ACCUM", group, null, theirLine, "", now, zone);
                                        _addRecordSection(String.valueOf(row[0]), theirs, cell -> {
                                                if (getContext() != null) com.harvana.app.group.GroupTypeBoardView.showDetail(getContext(), cell);
                                        });
                                }
                        }
                        _applyPayGate(family, group, member, line);
                });
        }

        private LinearLayout nodeActionHost;
        private Map<String, Object> nodeGroupMap, nodeMemberMap, nodeLineMap;
        private String nodeMe = "";

        private void _applyPayGate(String family, Map<String, Object> group, Map<String, Object> member, Map<String, Object> line) {
                if (getActivity() == null || panel_type_board == null) return;
                nodeGroupMap = group;
                nodeMemberMap = member;
                nodeLineMap = line;
                nodeMe = com.harvana.app.wallet.WalletManager.getActiveWalletAddress(getContext());
                if (nodeMe == null) nodeMe = "";
                if (nodeActionHost == null) {
                        nodeActionHost = new LinearLayout(getContext());
                        nodeActionHost.setOrientation(LinearLayout.VERTICAL);
                        panel_type_board.addView(nodeActionHost);
                }
                nodeActionHost.removeAllViews();
                String me = nodeMe;
                com.harvana.app.engine.GroupSnapshot snap = "CIRCLE".equals(family)
                                ? com.harvana.app.engine.CircleSnapshot.of(group, member)
                                : "ACCUM".equals(family) ? com.harvana.app.engine.AccumSnapshot.of(group, member, line, me)
                                : com.harvana.app.engine.FixedSnapshot.of(group, member, me);
                NodePayActions.Ctx ctx = _payCtx();
                for (com.harvana.app.engine.GroupAction a : snap.actions) {
                        // Crucial: never hide WITHDRAW_BOND, CLAIM_ROUND, or ACCUM_CLAIM - members must always be able to claim payouts and withdraw bonds!
                        if (!"FIXED".equals(family) && isDecisionAction(a.id) 
                                && !com.harvana.app.engine.GroupAction.WITHDRAW_BOND.equals(a.id)
                                && !com.harvana.app.engine.GroupAction.ACCUM_CLAIM.equals(a.id)
                                && !com.harvana.app.engine.GroupAction.ACCUM_PACK.equals(a.id)) {
                            continue;
                        }
                        final com.harvana.app.engine.GroupAction action = a;
                        Button b = NodePayActions.button(getActivity(), a.label, (a.primary || com.harvana.app.engine.GroupAction.WITHDRAW_BOND.equals(a.id) || com.harvana.app.engine.GroupAction.ACCUM_CLAIM.equals(a.id)) && a.enabled, v -> {
                                ctx.pressed = (Button) v;
                                NodePayActions.run(ctx, action);
                        });
                        b.setEnabled(a.enabled);
                        if (!a.enabled) b.setAlpha(0.55f);
                        nodeActionHost.addView(b);
                }
                if (linkedNodeId != null && !linkedNodeId.isEmpty()) {
                        nodeActionHost.addView(NodePayActions.button(getActivity(), "Actions, Votes & Governance", false, v -> {
                                android.content.Intent it = new android.content.Intent(getActivity(), com.harvana.app.group.GroupActionsActivity.class);
                                it.putExtra("nodeGroupId", linkedNodeId);
                                it.putExtra("firestoreGroupId", groupId);
                                startActivity(it);
                        }));
                }
                if ("FIXED".equals(family)) com.harvana.app.group.GoalGroupPanel.render(ctx, nodeActionHost);
                nodeActionHost.addView(NodePayActions.button(getActivity(), "Copy group ID", false,
                                v -> NodePayActions.copyId(getActivity(), linkedNodeId)));
        }

        private NodePayActions.Ctx _payCtx() {
                NodePayActions.Ctx ctx = new NodePayActions.Ctx();
                ctx.activity = getActivity();
                ctx.nodeId = linkedNodeId == null ? "" : linkedNodeId;
                ctx.fsGroupId = groupId == null ? "" : groupId;
                ctx.me = nodeMe;
                ctx.group = nodeGroupMap;
                ctx.member = nodeMemberMap;
                ctx.line = nodeLineMap;
                ctx.groupName = groupName == null ? "" : groupName;
                ctx.reload = () -> { if (linkedNodeId != null) _embedNodeRecord(linkedNodeId); };
                return ctx;
        }

        /** Decisions (payout, milestone and grant requests, withdrawals and their approval, getting a bond back) are not payments. */
        private static boolean isDecisionAction(String id) {
                return com.harvana.app.engine.GroupAction.FIXED_REQUEST_DISBURSEMENT.equals(id)
                        || com.harvana.app.engine.GroupAction.FIXED_REQUEST_MILESTONE.equals(id)
                        || com.harvana.app.engine.GroupAction.FIXED_REQUEST_GRANT.equals(id)
                        || com.harvana.app.engine.GroupAction.ACCUM_PACK.equals(id)
                        || com.harvana.app.engine.GroupAction.ACCUM_CLAIM.equals(id)
                        || com.harvana.app.engine.GroupAction.ACCUM_APPROVE_PACK.equals(id)
                        || com.harvana.app.engine.GroupAction.WITHDRAW_BOND.equals(id);
        }

        private void _addRecordSection(String label, com.harvana.app.group.GroupTypeBoard.Board board,
                        com.harvana.app.group.GroupTypeBoardView.Click click) {
                _addRecordSection(label, board, click, null);
        }

        /**
         * A member with more than one savings slot (a finished line and maybe a new one) swipes between them: the views of
         * their own card (the first {@code mineEnd} children) are replaced by a carousel, newest slot open.
         */
        private void _loadSlotCarousel(int gen, com.harvana.app.group.GroupTypeBoard.Board mine, Map<String, Object> line,
                        String me, boolean admin, int mineEnd) {
                if (me == null || me.isEmpty() || linkedNodeId == null || linkedNodeId.isEmpty()) return;
                com.harvana.app.sync.NodeGroupClient.getAccumMemberLines(linkedNodeId, me, new com.harvana.app.sync.NodeGroupClient.Callback() {
                        @Override public void onSuccess(org.json.JSONObject json) {
                                Map<String, Object> out = com.harvana.app.utils.JsonMaps.toMap(json);
                                if (!(out.get("lines") instanceof List)) return;
                                final List<Map<String, Object>> lines = new java.util.ArrayList<>();
                                for (Object o : (List<?>) out.get("lines")) {
                                        if (o instanceof Map) {
                                                @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) o;
                                                lines.add(m);
                                        }
                                }
                                if (lines.size() < 2 && !(lines.size() == 1 && (line == null || line.isEmpty()))) return;
                                Object cur = out.get("currentLineId");
                                final String currentId = cur == null ? "" : String.valueOf(cur);
                                if (getActivity() == null) return;
                                runOnUiThreadSafe(() -> {
                                        if (gen != nodeLoadGen || getContext() == null || layout_type_board == null) return;
                                        if (layout_type_board.getChildCount() < mineEnd) return;
                                        for (int i = mineEnd - 1; i >= 0; i--) layout_type_board.removeViewAt(i);
                                        if (admin) {
                                                TextView t = new TextView(getContext());
                                                t.setText("You");
                                                t.setTextSize(12);
                                                t.setTypeface(null, android.graphics.Typeface.BOLD);
                                                t.setTextColor(com.harvana.app.utils.UiColors.textPrimary());
                                                layout_type_board.addView(t, 0);
                                        }
                                        View carousel = com.harvana.app.group.SlotCarousel.create(getContext(), lines, currentId,
                                                        host -> _addRecordSection(host, null, mine, cell -> _onNodeCell(cell), line),
                                                        cell -> { if (getContext() != null) com.harvana.app.group.GroupTypeBoardView.showDetail(getContext(), cell); });
                                        layout_type_board.addView(carousel, admin ? 1 : 0, new LinearLayout.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                                });
                        }
                        @Override public void onError(String e) { }
                });
        }

        /** {@code ownLine} is the member's own savings line when this board is theirs: its missed days can then be picked and paid back. */
        private void _addRecordSection(String label, com.harvana.app.group.GroupTypeBoard.Board board,
                        com.harvana.app.group.GroupTypeBoardView.Click click, Map<String, Object> ownLine) {
                _addRecordSection(layout_type_board, label, board, click, ownLine);
        }

        private void _addRecordSection(LinearLayout layout_type_board, String label, com.harvana.app.group.GroupTypeBoard.Board board,
                        com.harvana.app.group.GroupTypeBoardView.Click click, Map<String, Object> ownLine) {
                if (getContext() == null || layout_type_board == null || board == null) return;
                if (label != null && !label.isEmpty()) {
                        TextView t = new TextView(getContext());
                        t.setText(label);
                        t.setTextSize(12);
                        t.setTypeface(null, android.graphics.Typeface.BOLD);
                        t.setTextColor(com.harvana.app.utils.UiColors.textPrimary());
                        t.setPadding(0, (int) (10 * getResources().getDisplayMetrics().density), 0, 0);
                        layout_type_board.addView(t);
                }
                LinearLayout host = new LinearLayout(getContext());
                host.setOrientation(LinearLayout.VERTICAL);
                layout_type_board.addView(host, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                if (ownLine == null) {
                        com.harvana.app.group.GroupTypeBoardView.fill(host, board, click);
                        return;
                }
                final com.harvana.app.group.GroupTypeBoardView.Selection sel = new com.harvana.app.group.GroupTypeBoardView.Selection();
                long dailyRaw = ownLine.get("dailyAmountRaw") instanceof Number ? ((Number) ownLine.get("dailyAmountRaw")).longValue() : 0L;
                LinearLayout bar = com.harvana.app.group.BackpayBar.create(getContext(), sel, dailyRaw,
                                com.harvana.app.engine.Amounts.assetOf(ownLine), dates -> {
                        NodePayActions.Ctx ctx = _payCtx();
                        ctx.line = ownLine;
                        NodePayActions.backpay(ctx, dates);
                });
                layout_type_board.addView(bar);
                com.harvana.app.group.GroupTypeBoardView.fill(host, board, click, sel);
        }

        private void _onNodeCell(com.harvana.app.group.GroupTypeBoard.Cell cell) {
                if (cell != null && cell.newGoal && getActivity() != null) {      // the "+ New goal" box on a goal group
                        com.harvana.app.group.GoalGroupPanel.newGoalSheet(_payCtx());
                        return;
                }
                if (cell != null && cell.payToday && nodeActionHost != null && nodeActionHost.getChildCount() > 0) {
                        nodeActionHost.getChildAt(0).performClick();
                        return;
                }
                if (getContext() != null) com.harvana.app.group.GroupTypeBoardView.showDetail(getContext(), cell);
        }

        private void _showNodeActionsPending() {
                if (getActivity() == null || panel_type_board == null) return;
                runOnUiThreadSafe(() -> {
                        if (nodeActionHost == null) {
                                nodeActionHost = new LinearLayout(getContext());
                                nodeActionHost.setOrientation(LinearLayout.VERTICAL);
                                panel_type_board.addView(nodeActionHost);
                        }
                        nodeActionHost.removeAllViews();
                        Button b = NodePayActions.button(getActivity(), "Reading your record…", false, null);
                        b.setEnabled(false);
                        b.setAlpha(0.55f);
                        nodeActionHost.addView(b);
                });
        }

        private static String _shortWallet(String wallet) {
                if (wallet == null || wallet.length() < 10) return wallet == null ? "Member" : wallet;
                return wallet.substring(0, 6) + "…" + wallet.substring(wallet.length() - 4);
        }

        private void _updatePayButtonState() {
                if (btn_pay_now == null) return;
                if (countdownTimer != null) { countdownTimer.cancel(); countdownTimer = null; }

                boolean typeKnown = groupType != null && !groupType.isEmpty();
                if (!typeKnown || contributionAmount <= 0) {
                        btn_pay_now.setVisibility(View.GONE);
                        btn_pay_now.setEnabled(false);
                        return;
                }

                boolean fixed = groupType.toLowerCase(Locale.US).contains("fixed");
                boolean rotating = groupType.toLowerCase(Locale.US).contains("rotating");

                if (tv_my_payment_label != null) {
                        tv_my_payment_label.setText(mySlot > 0 ? "MY PAYMENT · SLOT " + mySlot : "MY PAYMENT");
                }

                if (mySlot <= 0) {
                        btn_pay_now.setVisibility(View.GONE);
                        btn_pay_now.setEnabled(false);
                        if (tv_my_payment_due != null) tv_my_payment_due.setText("Join the group to pay");
                        return;
                }

                btn_pay_now.setVisibility(View.VISIBLE);

                if (fixed) {
                        if (FixedPaymentEngine.canPayToday(fixedDaysPaid)) {
                                btn_pay_now.setEnabled(true);
                                btn_pay_now.setText("Pay today · " + _formatUIBalance(contributionAmount));
                                if (tv_my_payment_due != null) tv_my_payment_due.setText("Day " + FixedPaymentEngine.todayDayOfMonth() + " · " + monthKey);
                        } else if (FixedPaymentEngine.isDayPaid(fixedDaysPaid, FixedPaymentEngine.todayDayOfMonth())) {
                                btn_pay_now.setEnabled(false);
                                btn_pay_now.setText("Today paid ✓");
                                if (tv_my_payment_due != null) tv_my_payment_due.setText("You have paid today's contribution");
                        } else {
                                btn_pay_now.setEnabled(false);
                                btn_pay_now.setText("No payment due");
                        }
                        return;
                }

                if (iHavePaidThisRound) {
                        long paidAt = getContext().getSharedPreferences(PREF_PAY, Activity.MODE_PRIVATE)
                        .getLong(groupId + "_" + myUid + "_paidAt", System.currentTimeMillis());
                        long openAt = com.harvana.app.group.PaymentDueResolver.nextOpenMs(frequency, paidAt, java.util.TimeZone.getDefault());
                        long remain = openAt - System.currentTimeMillis();
                        if (remain > 0) {
                                btn_pay_now.setEnabled(false);
                                if (tv_my_payment_due != null) {
                                        tv_my_payment_due.setText("You have paid for Round " + currentRound);
                                }
                                _startCountdown(remain);
                                return;
                        }
                        iHavePaidThisRound = false;
                }

                if (rotating) {
                        if (mySlot != currentPayerSlot) {
                                btn_pay_now.setEnabled(false);
                                btn_pay_now.setText("Waiting · Slot " + currentPayerSlot + " pays");
                                if (tv_my_payment_due != null) {
                                        tv_my_payment_due.setText("Your slot " + mySlot + " · not this round");
                                }
                                return;
                        }
                        btn_pay_now.setEnabled(true);
                        btn_pay_now.setText("Pay slot " + mySlot + " · "
                        + _formatUIBalance(contributionAmount));
                        if (tv_my_payment_due != null) {
                                tv_my_payment_due.setText("Your turn · Round " + currentRound);
                        }
                        return;
                }

                btn_pay_now.setEnabled(true);
                btn_pay_now.setText("Pay " + _formatUIBalance(contributionAmount));
                if (tv_my_payment_due != null) {
                        tv_my_payment_due.setText("Pay anytime · " + frequency);
                }
        }

        private void _startCountdown(long millis) {
                countdownTimer = new CountDownTimer(millis, 1000) {
                        @Override public void onTick(long ms) {
                                long h = TimeUnit.MILLISECONDS.toHours(ms);
                                long m = TimeUnit.MILLISECONDS.toMinutes(ms) % 60;
                                long s = TimeUnit.MILLISECONDS.toSeconds(ms) % 60;
                                if (btn_pay_now != null) {
                                        btn_pay_now.setText(String.format(Locale.US, "Next in %02d:%02d:%02d", h, m, s));
                                }
                        }
                        @Override public void onFinish() {
                                iHavePaidThisRound = false;
                                _updatePayButtonState();
                        }
                }.start();
        }

        private long _frequencyToMillis(String freq) {
                if (freq == null) return TimeUnit.DAYS.toMillis(7);
                String f = freq.toLowerCase(Locale.US);
                if (f.contains("daily")) return TimeUnit.DAYS.toMillis(1);
                if (f.contains("month")) return TimeUnit.DAYS.toMillis(30);
                if (f.contains("bi") || f.contains("fortnight")) return TimeUnit.DAYS.toMillis(14);
                return TimeUnit.DAYS.toMillis(7);
        }

        private void _onPayClicked() {
                if (btn_pay_now == null || !btn_pay_now.isEnabled()) return;
                if (contributionAmount <= 0) {
                        SketchwareUtil.showMessage(getContext(), "Contribution not loaded");
                        return;
                }
                if (groupWalletAddress == null || !groupWalletAddress.startsWith("HV0x")) {
                        SketchwareUtil.showMessage(getContext(), "Group wallet not ready");
                        return;
                }
                SharedPreferences prefs = getContext().getSharedPreferences("wallet", Activity.MODE_PRIVATE);
                String from = prefs.getString("wallet_address", "").trim();
                if (from.isEmpty()) {
                        prefs = getContext().getSharedPreferences("harv_wallet_prefs", Activity.MODE_PRIVATE);
                        from = prefs.getString("active_wallet_address", "").trim();
                }
                try {
                        String via = com.harvana.app.wallet.WalletManager.getActiveWalletAddress(getContext());
                        if (via != null && !via.isEmpty()) from = via;
                } catch (Throwable ignored) {}
                if (from.isEmpty() || !from.startsWith("HV0x")) {
                        SketchwareUtil.showMessage(getContext(), ("Link your " + com.harvana.app.CoinInfo.ticker() + " wallet first"));
                        return;
                }
                final String fromAddr = from;
                String who = groupName == null || groupName.trim().isEmpty() ? "this group" : groupName.trim();
                boolean fixed = groupType != null && groupType.toLowerCase(Locale.US).contains("fixed");
                boolean rotating = groupType != null && groupType.toLowerCase(Locale.US).contains("rotating");
                String purpose = fixed
                                ? "Today's saving in " + who
                                : rotating
                                ? "Round " + currentRound + " contribution in " + who
                                : frequency + " contribution in " + who;
                java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();
                rows.add(new String[]{"For", purpose});
                if (groupName != null && !groupName.trim().isEmpty()) rows.add(new String[]{"Group", groupName.trim()});
                rows.add(new String[]{"To", "Group wallet"});
                rows.add(new String[]{"Wallet", groupWalletAddress});
                rows.add(new String[]{"From", fromAddr});
                rows.add(new String[]{"Schedule", frequency});
                rows.add(new String[]{"tFare", "Taken from your wallet when this is sent"});
                android.content.Context host = getActivity() != null ? getActivity() : getContext();
                if (host == null) return;
                com.harvana.app.group.PaymentConfirmSheet.reviewThenAuthorize(host,
                                "Pay this contribution", _formatUIBalance(contributionAmount), rows,
                                () -> _submitPayment(fromAddr));
        }

        private void _submitPayment(String fromAddr) {
                try {
                        if (!com.harvana.app.group.PendingSpendGuard.tryReserve(getContext(), fromAddr, contributionAmount + 0.1)) {
                                SketchwareUtil.showMessage(getContext(), "A transfer is still in progress. Wait a moment, then try again.");
                                return;
                        }
                } catch (Throwable ignored) {}

                btn_pay_now.setEnabled(false);
                btn_pay_now.setText("Paying…");
                final com.harvana.app.group.TransactionProgressSheet progress =
                com.harvana.app.group.TransactionProgressSheet.show(getActivity(), "Sending Payment", contributionAmount);
                final boolean isFixed = groupType != null && groupType.toLowerCase(Locale.US).contains("fixed");
                final int payDay = FixedPaymentEngine.todayDayOfMonth();

                progress.advanceTo(2);

                com.harvana.app.tx.TransactionRouter.routeTransaction(
                        getActivity(), fromAddr, groupWalletAddress,
                        BigDecimal.valueOf(contributionAmount), null,
                        "Group contribution - Round " + currentRound,
                        new com.harvana.app.tx.TransactionRouter.RouterCallback() {
                                @Override
                                public void onSuccess(String txHash) {
                                        com.harvana.app.trust.AppActivity.note(getContext(), "PAY", "Paid a contribution");
                                        try {
                                                com.harvana.app.group.PendingSpendGuard.markBroadcast(
                                                getContext(), fromAddr, contributionAmount + 0.1, txHash);
                                        } catch (Throwable ignored) {}

                                        _recordPayment(fromAddr, txHash, isFixed, payDay, (paymentDocId) -> {
                                                if (!isAdded() || getActivity() == null) return;
                                                runOnUiThreadSafe(() -> {
                                                        if (!isAdded()) return;
                                                        progress.advanceTo(3);
                                                        iHavePaidThisRound = true;

                                                        if (getContext() != null) {
                                                                getContext().getSharedPreferences(PREF_PAY, Activity.MODE_PRIVATE)
                                                                .edit().putLong(groupId + "_" + myUid + "_paidAt", System.currentTimeMillis()).apply();
                                                        }
                                                        if (isFixed) {
                                                                fixedDaysPaid = new ArrayList<>(fixedDaysPaid);
                                                                if (!fixedDaysPaid.contains(payDay)) fixedDaysPaid.add(payDay);
                                                        }

                                                        com.harvana.app.wallet.WalletNodeBalanceHelper.watchConfirmation(txHash, 30,
                                                        () -> {
                                                                if (!isAdded() || getActivity() == null || getContext() == null) return;
                                                                runOnUiThreadSafe(() -> {
                                                                        if (!isAdded()) return;
                                                                        try {
                                                                                com.harvana.app.group.PendingSpendGuard.release(getContext(), fromAddr);
                                                                        } catch (Throwable ignored) {}
                                                                        progress.showConfirmed();

                                                                        com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                                                                        .postSystemNotice(groupId, "Contribution received",
                                                                        "A member paid " + _formatUIBalance(contributionAmount)
                                                                        + (isFixed ? "" : " · Round " + currentRound));

                                                                        Map<String, Object> walletUpdate = new HashMap<>();
                                                                        walletUpdate.put("walletAddress", fromAddr);
                                                                        com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                                                                        .updateMemberFields(groupId, myUid, walletUpdate,
                                                                        new com.harvana.app.firestore.GroupFirestoreManager.SimpleCallback() {
                                                                                @Override public void onSuccess() {}
                                                                                @Override public void onError(String error) {}
                                                                        });

                                                                        if (paymentDocId != null) {
                                                                                GroupPaymentHelper.confirmPayment(
                                                                                getContext(), groupId, paymentDocId, txHash,
                                                                                new GroupPaymentHelper.Callback() {
                                                                                        @Override public void onSuccess(String id) { if (isAdded()) _loadAll(); }
                                                                                        @Override public void onError(String error) { if (isAdded()) _loadAll(); }
                                                                                });
                                                                        } else {
                                                                                if (isAdded()) _loadAll();
                                                                        }
                                                                });
                                                        },
                                                        () -> {
                                                                try {
                                                                        if (getContext() != null) com.harvana.app.group.PendingSpendGuard.release(getContext(), fromAddr);
                                                                } catch (Throwable ignored) {}
                                                                if (isAdded() && getActivity() != null) {
                                                                        runOnUiThreadSafe(() -> { if (isAdded()) _loadAll(); });
                                                                }
                                                        });
                                                });
                                        });
                                }
                                @Override
                                public void onError(String code, String msg) {
                                        try {
                                                if (getContext() != null) com.harvana.app.group.PendingSpendGuard.release(getContext(), fromAddr);
                                        } catch (Throwable ignored) {}
                                        if (!isAdded() || getActivity() == null) return;
                                        runOnUiThreadSafe(() -> {
                                                if (!isAdded()) return;
                                                progress.showError("Pay failed: " + msg);
                                                _updatePayButtonState();
                                        });
                                }
                        });
        }

        private void _recordPayment(String from, String txHash, boolean isFixed, int day, androidx.core.util.Consumer<String> done) {
                _resolveMemberName(name -> {
                        if (isFixed) {
                                GroupPaymentHelper.recordFixedDailyPending(
                                getContext(), groupId, myUid, name,
                                contributionAmount, day, monthKey,
                                from, groupWalletAddress, txHash,
                                fixedDaysPaid,
                                new GroupPaymentHelper.Callback() {
                                        @Override public void onSuccess(String paymentDocId) {
                                                if (done != null) done.accept(paymentDocId);
                                        }
                                        @Override public void onError(String error) {
                                                if (done != null) done.accept(null);
                                        }
                                });
                        } else {
                                GroupPaymentHelper.recordContributionPending(
                                getContext(), groupId, myUid, mySlot,
                                contributionAmount, from, groupWalletAddress, txHash,
                                new GroupPaymentHelper.Callback() {
                                        @Override public void onSuccess(String paymentDocId) {
                                                Map<String, Object> update = new HashMap<>();
                                                update.put("memberName", name);
                                                com.harvana.app.firestore.GroupFirestoreManager.getInstance(getContext())
                                                .updatePaymentStatus(groupId, paymentDocId, update, new com.harvana.app.firestore.GroupFirestoreManager.SimpleCallback() {
                                                        @Override public void onSuccess() {}
                                                        @Override public void onError(String error) {}
                                                });
                                                if (done != null) done.accept(paymentDocId);
                                        }
                                        @Override public void onError(String error) {
                                                if (com.harvana.app.offline.NetworkStatus.isConnectivityError(error)) {
                                                        java.util.Map<String, Object> payload = new java.util.HashMap<>();
                                                        payload.put("groupId", groupId);
                                                        payload.put("memberUid", myUid);
                                                        payload.put("memberName", name);
                                                        payload.put("slot", mySlot);
                                                        payload.put("amountHarv", contributionAmount);
                                                        payload.put("from", from);
                                                        payload.put("groupWallet", groupWalletAddress);
                                                        payload.put("txRef", txHash);
                                                        com.harvana.app.offline.OfflineActionQueue.enqueue(getContext(), "CONTRIBUTION", payload);
                                                }
                                                if (done != null) done.accept(null);
                                        }
                                });
                        }
                });
        }

        private void _resolveMemberName(androidx.core.util.Consumer<String> done) {
                if (myUid == null || myUid.isEmpty()) {
                        if (done != null) done.accept("Member");
                        return;
                }
                com.harvana.app.firestore.UserProfileManager.getInstance(getContext()).getProfile(myUid,
                new com.harvana.app.firestore.UserProfileManager.DocCallback() {
                        @Override
                        public void onSuccess(Map<String, Object> data) {
                                Object fObj = data.get("first_name");
                                Object lObj = data.get("last_name");
                                String f = fObj != null ? fObj.toString() : "";
                                String l = lObj != null ? lObj.toString() : "";
                                String full = (f + " " + l).trim();
                                if (done != null) done.accept(full.isEmpty() ? "Member" : full);
                        }
                        @Override
                        public void onError(String error) {
                                if (done != null) done.accept("Member");
                        }
                });
        }

        private class PayAdapter extends RecyclerView.Adapter<PayAdapter.VH> {
                private final List<HashMap<String, Object>> data;
                PayAdapter(List<HashMap<String, Object>> data) { this.data = data; }
                @NonNull @Override
                public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                        int lid = getResources().getIdentifier("payment_row_card", "layout", getContext().getPackageName());
                        View v = lid != 0
                        ? LayoutInflater.from(parent.getContext()).inflate(lid, parent, false)
                        : LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
                        return new VH(v);
                }
                @Override public void onBindViewHolder(@NonNull VH h, int pos) {
                        HashMap<String, Object> p = data.get(pos);
                        String memberUid = str(p, "memberUid", "");
                        String amountFallback = str(p, "memberName", "Member");
                        double amt = num(p, "amountHarv");
                        long ts = (long) num(p, "timestamp");
                        String time = ts > 0 ? new SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()).format(new Date(ts)) : "—";
                        String st = str(p, "status", "PENDING");
                        if (h.name != null) {
                                com.harvana.app.group.MemberNameResolver.resolveInto(getContext(), memberUid, amountFallback, h.name);
                        }
                        if (h.meta != null) {
                                String day = str(p, "day", "");
                                h.meta.setText(time + (day.isEmpty() ? "" : " · day " + day));
                        }
                        if (h.amount != null) h.amount.setText(_formatUIBalance(amt));
                        if (h.status != null) {
                                boolean confirmed = "CONFIRMED".equalsIgnoreCase(st) || "PAID".equalsIgnoreCase(st);
                                h.status.setText(confirmed ? "Confirmed" : "Pending");
                                h.status.setBackgroundResource(confirmed
                                ? getResources().getIdentifier("bg_chip_confirmed", "drawable", getContext().getPackageName())
                                : getResources().getIdentifier("bg_chip_pending", "drawable", getContext().getPackageName()));
                        }
                }
                @Override public int getItemCount() { return data.size(); }
                class VH extends RecyclerView.ViewHolder {
                        TextView name, meta, amount, status;
                        VH(View v) {
                                super(v);
                                int n = v.getResources().getIdentifier("tv_pay_name", "id", v.getContext().getPackageName());
                                int m = v.getResources().getIdentifier("tv_pay_meta", "id", v.getContext().getPackageName());
                                int a = v.getResources().getIdentifier("tv_pay_amount", "id", v.getContext().getPackageName());
                                int s = v.getResources().getIdentifier("tv_pay_status", "id", v.getContext().getPackageName());
                                if (n != 0) name = v.findViewById(n);
                                if (m != 0) meta = v.findViewById(m);
                                if (a != 0) amount = v.findViewById(a);
                                if (s != 0) status = v.findViewById(s);
                                if (name == null) name = v.findViewById(android.R.id.text1);
                                if (meta == null) meta = v.findViewById(android.R.id.text2);
                        }
                }
        }

        private static String str(Map<String, Object> m, String k, String d) {
                Object v = m.get(k);
                if (v == null) return d;
                String s = v.toString().trim();
                return s.isEmpty() || "null".equalsIgnoreCase(s) ? d : s;
        }

        private static double num(Map<String, Object> m, String k) {
                Object v = m.get(k);
                if (v instanceof Number) return ((Number) v).doubleValue();
                if (v != null) try { return Double.parseDouble(v.toString()); } catch (Exception e) { return 0; }
                return 0;
        }

        private String _formatUIBalance(double v) {
                try {
                        java.text.DecimalFormat uiDf = new java.text.DecimalFormat("#,##0.########", new java.text.DecimalFormatSymbols(java.util.Locale.US));
                        String suffix = _coinSymbol();
                        String display = uiDf.format(v);
                        return display.endsWith(" " + suffix) ? display : display + " " + suffix;
                } catch (Exception e) {
                        return String.valueOf(v) + " " + _coinSymbol();
                }
        }

        /** The group's own coin: stable coins carry their own symbol, everything else falls back to HARV. */
        private String _coinSymbol() {
                if (com.harvana.app.husd.Stable.isStable(groupCoin)) return com.harvana.app.husd.Stable.symbol(groupCoin);
                return com.harvana.app.CoinInfo.ticker();
        }

}
