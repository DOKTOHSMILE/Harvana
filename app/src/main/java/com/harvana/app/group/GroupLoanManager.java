package com.harvana.app.group;

import android.content.Context;
import android.util.Log;

import com.harvana.app.firestore.GroupFirestoreManager;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Group loan lifecycle — aligned with Group Engine Data Contract v1.0.
 *
 * Collection: GROUPS/{groupId}/loans/{loanId}
 *
 * Status machine:
 *   PENDING ──→ ACTIVE ──→ REPAID
 *          │           └──→ DEFAULTED
 *          └──→ REJECTED
 */
public final class GroupLoanManager {

    private static final String TAG = "GroupLoanManager";

    public interface Callback {
        void onSuccess(String message);
        void onError(String error);
    }

    public interface ListCallback {
        void onSuccess(List<Map<String, Object>> items);
        void onError(String error);
    }

    /** Loans being disbursed right now, so a double tap cannot move the money twice. */
    private static final java.util.Set<String> IN_FLIGHT =
            java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private GroupLoanManager() {}

    // ── Interest accrual ─────────────────────────────────────────────────

    private static long periodMillis(String period) {
        String p = period != null ? period.toUpperCase(java.util.Locale.US) : "MONTHLY";
        switch (p) {
            case "DAILY":    return 24L * 60 * 60 * 1000;
            case "ANNUALLY": return 365L * 24 * 60 * 60 * 1000;
            case "MONTHLY":
            default:         return 30L * 24 * 60 * 60 * 1000;
        }
    }

    public static double computeAccruedTotalDue(double principal, double interestRatePercent,
                                                 String period, long disbursedAtMillis, long nowMillis) {
        if (disbursedAtMillis <= 0) return principal;
        long elapsed = nowMillis - disbursedAtMillis;
        if (elapsed <= 0) return principal;

        long periodMs = periodMillis(period);
        double periodsElapsed = elapsed / (double) periodMs;
        return principal + (principal * (interestRatePercent / 100.0) * periodsElapsed);
    }

    public static double computeAccruedTotalDue(double principal, double interestRatePercent,
                                                 String period, long disbursedAtMillis) {
        return computeAccruedTotalDue(principal, interestRatePercent, period,
                disbursedAtMillis, System.currentTimeMillis());
    }

    // ── Member: apply ────────────────────────────────────────────────────

    public static void applyForLoan(Context context, String groupId, String borrowerWallet, double principalHarv,
                                    double interestRatePercent, String interestPeriod, String note, Callback callback) {
        applyForLoan(context, groupId, borrowerWallet, principalHarv, interestRatePercent, interestPeriod, note, 30, callback);
    }

    public static void applyForLoan(Context context,
                                    String groupId,
                                    String borrowerWallet,
                                    double principalHarv,
                                    double interestRatePercent,
                                    String interestPeriod,
                                    String note,
                                    int termDays,
                                    Callback callback) {
        applyForLoan(context, groupId, borrowerWallet, principalHarv, interestRatePercent, interestPeriod, note, termDays, "", callback);
    }

    /** {@code asset} is the coin the group saves in. Empty means look it up, so a stable group is not sent as HARV. */
    public static void applyForLoan(Context context,
                                    String groupId,
                                    String borrowerWallet,
                                    double principalHarv,
                                    double interestRatePercent,
                                    String interestPeriod,
                                    String note,
                                    int termDays,
                                    String asset,
                                    Callback callback) {
        if (callback == null) return;

        String err = GroupValidation.firstError(
                GroupValidation.requireUid(currentUid(), "Not signed in."),
                GroupValidation.requireGroupId(groupId),
                GroupValidation.requirePositiveAmount(principalHarv),
                GroupValidation.requireValidWallet(borrowerWallet, "Borrower wallet")
        );
        if (err != null) {
            callback.onError(err);
            return;
        }
        GroupRepository.classify(context, groupId, new GroupRepository.Classified() {
            @Override public void onError(String error) { callback.onError(error); }
            @Override public void onIdentity(GroupIdentity id) {
                if (id.onChain()) {
                    resolveAsset(context, id, asset, resolved -> {
                        GroupRepository.requestLoan(context, id, borrowerWallet, principalHarv, LoanInterest.clampDays(termDays), resolved,
                            new com.harvana.app.sync.NodeGroupClient.Callback() {
                                @Override public void onSuccess(org.json.JSONObject json) {
                                    String loanId = json.optString("loanId", "");
                                    String message = loanId.isEmpty()
                                            ? "The network accepted the loan request."
                                            : "The network accepted the loan request " + loanId + ".";
                                    if (loanId.isEmpty()) { callback.onSuccess(message); return; }
                                    java.util.Map<String, Object> mirror = new java.util.HashMap<>();
                                    mirror.put("source", "node");
                                    mirror.put("status", "PENDING_APPROVAL");
                                    mirror.put("borrowerWallet", borrowerWallet.trim());
                                    mirror.put("asset", resolved);
                                    mirror.put("principalRaw", com.harvana.app.engine.Amounts.toRaw(principalHarv, resolved));
                                    mirror.put("principalHarv", principalHarv);
                                    mirror.put("createdAt", System.currentTimeMillis());
                                    mirror.put("interestRate", interestRatePercent);
                                    mirror.put("interestPeriod", "DAILY");
                                    mirror.put("termDays", LoanInterest.clampDays(termDays));
                                    GroupFirestoreManager.getInstance(context).updateLoan(id.firestoreId, loanId, mirror,
                                            new GroupFirestoreManager.SimpleCallback() {
                                                @Override public void onSuccess() { callback.onSuccess(message); }
                                                @Override public void onError(String error) { callback.onSuccess(message); }
                                            });
                                }
                                @Override public void onError(String error) { callback.onError(error); }
                            });
                    });
                    return;
                }
                submitLegacyLoan(context, groupId, borrowerWallet, principalHarv, interestRatePercent, interestPeriod, note, termDays, callback);
            }
        });
    }

    private interface Asset { void ready(String asset); }

    private static void resolveAsset(Context context, GroupIdentity id, String given, Asset next) {
        if (given != null && !given.trim().isEmpty()) { next.ready(given.trim()); return; }
        GroupFirestoreManager.getInstance(context).getGroup(id.firestoreId, new GroupFirestoreManager.DocCallback() {
            @Override public void onSuccess(java.util.Map<String, Object> data) {
                Object a = data == null ? null : data.get("asset");
                next.ready(a == null ? "" : String.valueOf(a));
            }
            @Override public void onError(String error) { next.ready(""); }
        });
    }

    private static void submitLegacyLoan(Context context, String groupId, String borrowerWallet,
                                         double principalHarv, double interestRatePercent,
                                         String interestPeriod, String note, int termDays, Callback callback) {

        String uid = currentUid();
        String period = (interestPeriod != null && !interestPeriod.trim().isEmpty())
                ? interestPeriod.trim().toUpperCase(java.util.Locale.US) : "MONTHLY";

        Map<String, Object> loan = new HashMap<>();
        loan.put("status", "PENDING");
        loan.put("borrowerUid", uid);
        loan.put("borrowerWallet", borrowerWallet.trim());
        loan.put("principalHarv", principalHarv);
        loan.put("interestRate", interestRatePercent);
        loan.put("interestPeriod", period);
        loan.put("termDays", LoanInterest.clampDays(termDays));
        loan.put("note", note != null ? note : "");
        loan.put("createdAt", System.currentTimeMillis());

        MemberNameResolver.resolve(context, uid, "A member", memberName -> {
            GroupFirestoreManager.getInstance(context)
                    .addLoan(groupId, loan, new GroupFirestoreManager.IdCallback() {
                        @Override
                        public void onSuccess(String loanId) {
                            GroupFirestoreManager.getInstance(context)
                                    .postSystemNotice(groupId, "Loan applied",
                                            memberName + " applied for a loan of "
                                                    + com.harvana.app.wallet.BalanceFormatter.smart(principalHarv));
                            callback.onSuccess("Loan application submitted.");
                        }

                        @Override
                        public void onError(String error) {
                            if (com.harvana.app.offline.NetworkStatus.isConnectivityError(error)) {
                                Map<String, Object> payload = new HashMap<>();
                                payload.put("groupId", groupId);
                                payload.put("borrowerWallet", borrowerWallet);
                                payload.put("principalHarv", principalHarv);
                                payload.put("interestRatePercent", interestRatePercent);
                                payload.put("interestPeriod", period);
                                payload.put("note", note != null ? note : "");
                                payload.put("termDays", LoanInterest.clampDays(termDays));
                                com.harvana.app.offline.OfflineActionQueue.enqueue(context, "LOAN_APPLY", payload);

                                loan.put("_docId", "temp_" + UUID.randomUUID().toString());
                                List<HashMap<String, Object>> cachedLoans = com.harvana.app.offline.OfflineCacheManager.loadList(context, "loans_" + groupId);
                                if (cachedLoans == null) cachedLoans = new ArrayList<>();
                                cachedLoans.add(0, new HashMap<>(loan));
                                com.harvana.app.offline.OfflineCacheManager.saveList(context, "loans_" + groupId, cachedLoans);

                                callback.onSuccess("You're offline — application queued and will submit when online.");
                            } else {
                                callback.onError(error);
                            }
                        }
                    });
        });
    }

    // ── Admin: approve + disburse ────────────────────────────────────────

    public static void approveAndDisburse(Context context,
                                          String groupId,
                                          String loanId,
                                          String groupWalletAddress,
                                          String borrowerWallet,
                                          double principalHarv,
                                          GroupPayoutManager.GroupWalletTransfer transferExecutor,
                                          Callback callback) {
        if (callback == null) return;

        String adminUid = currentUid();
        String err = GroupValidation.firstError(
                GroupValidation.requireUid(adminUid, "Not signed in."),
                GroupValidation.requireGroupId(groupId),
                GroupValidation.isBlank(loanId) ? "Missing loan id." : null,
                GroupValidation.requireValidWallet(groupWalletAddress, "Group wallet"),
                GroupValidation.requireValidWallet(borrowerWallet, "Borrower wallet"),
                GroupValidation.requirePositiveAmount(principalHarv)
        );
        if (err != null) {
            callback.onError(err);
            return;
        }
        if (transferExecutor == null) {
            callback.onError("Transfer handler missing.");
            return;
        }
        GroupRepository.classify(context, groupId, new GroupRepository.Classified() {
            @Override public void onError(String error) { callback.onError(error); }
            @Override public void onIdentity(GroupIdentity id) {
                if (id.onChain()) {
                    callback.onError("The network disburses this loan after guardian signatures. The app cannot mark it paid out.");
                    return;
                }
                disburseLegacy(context, groupId, loanId, groupWalletAddress, borrowerWallet, principalHarv, transferExecutor, adminUid, callback);
            }
        });
    }

    private static void disburseLegacy(Context context, String groupId, String loanId, String groupWalletAddress,
                                       String borrowerWallet, double principalHarv,
                                       GroupPayoutManager.GroupWalletTransfer transferExecutor, String adminUid, Callback callback) {

        GroupFirestoreManager.getInstance(context).getLoan(groupId, loanId, new GroupFirestoreManager.DocCallback() {
            @Override
            public void onSuccess(Map<String, Object> loanData) {
                if (loanData == null || loanData.isEmpty()) {
                    callback.onError("Loan not found.");
                    return;
                }
                String loanStatus = String.valueOf(loanData.get("status"));
                if (!"PENDING".equalsIgnoreCase(loanStatus)) {
                    callback.onError("This loan is already " + loanStatus.toLowerCase(java.util.Locale.US) + " - nothing to disburse.");
                    return;
                }
                final String lockKey = groupId + "/" + loanId;
                if (!IN_FLIGHT.add(lockKey)) {
                    callback.onError("This loan is already being disbursed.");
                    return;
                }
                String borrowerUid = loanData.containsKey("borrowerUid") && loanData.get("borrowerUid") != null ? loanData.get("borrowerUid").toString() : "";

                transferExecutor.transfer(groupWalletAddress, borrowerWallet, principalHarv,
                        new GroupPayoutManager.Callback() {
                            @Override
                            public void onSuccess(String txRef) {
                                final String ref = txRef != null ? txRef : "";
                                final long now = System.currentTimeMillis();

                                Map<String, Object> payment = new HashMap<>();
                                payment.put("type", "LOAN_DISBURSE");
                                payment.put("status", "CONFIRMED");
                                payment.put("loanId", loanId);
                                payment.put("from", groupWalletAddress);
                                payment.put("to", borrowerWallet);
                                payment.put("amountHarv", principalHarv);
                                payment.put("adminUid", adminUid);
                                payment.put("txRef", ref);
                                payment.put("timestamp", now);
                                payment.put("confirmedAt", now);

                                GroupFirestoreManager.getInstance(context)
                                        .addPayment(groupId, payment, new GroupFirestoreManager.IdCallback() {
                                            @Override
                                            public void onSuccess(String id) {
                                                updateLoanToActive(context, groupId, loanId, adminUid, borrowerUid, ref, now, callback);
                                            }
                                            @Override
                                            public void onError(String error) {
                                                Log.w(TAG, "LOAN_DISBURSE ledger write failed: " + error);
                                                updateLoanToActive(context, groupId, loanId, adminUid, borrowerUid, ref, now, callback);
                                            }
                                        });
                            }
                            @Override
                            public void onError(String error) {
                                IN_FLIGHT.remove(lockKey);
                                callback.onError("Disburse failed: " + error);
                            }
                        });
            }
            @Override
            public void onError(String error) {
                callback.onError("Could not fetch loan details for approval: " + error);
            }
        });
    }

    private static void updateLoanToActive(Context context, String groupId, String loanId,
                                           String adminUid, String borrowerUid, String txRef, long now,
                                           Callback callback) {
        Map<String, Object> loanUpdate = new HashMap<>();
        loanUpdate.put("status", "ACTIVE");
        loanUpdate.put("approvedAt", now);
        loanUpdate.put("approvedBy", adminUid);
        loanUpdate.put("disbursedAt", now);
        loanUpdate.put("txDisburseRef", txRef);

        GroupFirestoreManager.getInstance(context)
                .updateLoan(groupId, loanId, loanUpdate, new GroupFirestoreManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        IN_FLIGHT.remove(groupId + "/" + loanId);
                        MemberNameResolver.resolve(context, borrowerUid, "a member", borrowerName -> {
                            GroupFirestoreManager.getInstance(context)
                                    .postSystemNotice(groupId, "Loan disbursed",
                                            "Loan was approved and disbursed to " + borrowerName + ".");
                            callback.onSuccess("Loan approved and disbursed.");
                        });
                    }

                    @Override
                    public void onError(String error) {
                        // The money has moved. Keep the lock until the app restarts so a second tap cannot pay it out again.
                        callback.onSuccess("Loan disbursed, but status update failed: " + error);
                    }
                });
    }

    // ── Admin: reject ────────────────────────────────────────────────────

    public static void rejectLoan(Context context, String groupId, String loanId, Callback callback) {
        if (callback == null) return;

        String adminUid = currentUid();
        String err = GroupValidation.firstError(
                GroupValidation.requireUid(adminUid, "Not signed in."),
                GroupValidation.requireGroupId(groupId),
                GroupValidation.isBlank(loanId) ? "Missing loan id." : null
        );
        if (err != null) {
            callback.onError(err);
            return;
        }

        GroupFirestoreManager.getInstance(context).getLoan(groupId, loanId, new GroupFirestoreManager.DocCallback() {
            @Override public void onSuccess(Map<String, Object> loan) {
                String st = loan == null ? "" : String.valueOf(loan.get("status"));
                if (loan != null && !loan.isEmpty() && !"PENDING".equalsIgnoreCase(st) && !"PENDING_APPROVAL".equalsIgnoreCase(st)) {
                    callback.onError("This loan is already " + st.toLowerCase(java.util.Locale.US) + " - it cannot be rejected.");
                    return;
                }
                rejectLoanNow(context, groupId, loanId, adminUid, callback);
            }
            @Override public void onError(String error) {
                if (com.harvana.app.offline.NetworkStatus.isConnectivityError(error)) rejectLoanNow(context, groupId, loanId, adminUid, callback);
                else callback.onError("Could not check the loan: " + error);
            }
        });
    }

    private static void rejectLoanNow(Context context, String groupId, String loanId, String adminUid, Callback callback) {
        Map<String, Object> loanUpdate = new HashMap<>();
        loanUpdate.put("status", "REJECTED");
        loanUpdate.put("decidedAt", System.currentTimeMillis());
        loanUpdate.put("decidedBy", adminUid);

        GroupFirestoreManager.getInstance(context)
                .updateLoan(groupId, loanId, loanUpdate, new GroupFirestoreManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        Map<String, Object> payment = new HashMap<>();
                        payment.put("type", "LOAN_REJECTED");
                        payment.put("status", "REJECTED");
                        payment.put("loanId", loanId);
                        payment.put("decidedBy", adminUid);
                        payment.put("timestamp", System.currentTimeMillis());

                        GroupFirestoreManager.getInstance(context)
                                .addPayment(groupId, payment, new GroupFirestoreManager.IdCallback() {
                                    @Override
                                    public void onSuccess(String id) { callback.onSuccess("Loan rejected."); }
                                    @Override
                                    public void onError(String error) { callback.onSuccess("Loan rejected."); }
                                });
                    }

                    @Override
                    public void onError(String error) {
                        if (com.harvana.app.offline.NetworkStatus.isConnectivityError(error)) {
                            Map<String, Object> payload = new HashMap<>();
                            payload.put("groupId", groupId);
                            payload.put("loanId", loanId);
                            com.harvana.app.offline.OfflineActionQueue.enqueue(context, "LOAN_REJECT", payload);

                            List<HashMap<String, Object>> cachedLoans = com.harvana.app.offline.OfflineCacheManager.loadList(context, "loans_" + groupId);
                            if (cachedLoans != null) {
                                for (HashMap<String, Object> cachedLoan : cachedLoans) {
                                    if (loanId.equals(cachedLoan.get("_docId"))) {
                                        cachedLoan.put("status", "REJECTED");
                                        break;
                                    }
                                }
                                com.harvana.app.offline.OfflineCacheManager.saveList(context, "loans_" + groupId, cachedLoans);
                            }
                            callback.onSuccess("You're offline — rejection queued and will sync when online.");
                        } else {
                            callback.onError("Could not reject loan: " + error);
                        }
                    }
                });
    }

    // ── Member: repay ────────────────────────────────────────────────────

    public static void recordRepayment(Context context,
                                       String groupId,
                                       String loanId,
                                       String fromMemberWallet,
                                       String groupWalletAddress,
                                       double amountHarv,
                                       String txRef,
                                       boolean markFullyRepaid,
                                       Callback callback) {
        if (callback == null) return;

        String err = GroupValidation.firstError(
                GroupValidation.requireGroupId(groupId),
                GroupValidation.isBlank(loanId) ? "Missing loan id." : null,
                GroupValidation.requireValidWallet(fromMemberWallet, "Member wallet"),
                GroupValidation.requireValidWallet(groupWalletAddress, "Group wallet"),
                GroupValidation.requirePositiveAmount(amountHarv)
        );
        if (err != null) {
            callback.onError(err);
            return;
        }

        // On-chain groups: the loan state (principal, interest, accrued, repaid) lives
        // on the node. The node is the source of truth for "is this loan repayable?" and
        // "how much is owed?" — the wallet should not try to compute it from Firestore.
        // Route the call to NodeGroupClient.genLoanRepay which signs and submits.
        // For legacy (Firestore-only) groups, keep the existing read-compute-write path.
        GroupRepository.classify(context, groupId, new GroupRepository.Classified() {
            @Override public void onError(String error) {
                // Could not reach the network to decide. Fall back to the legacy path
                // so the borrower is not locked out when the node is briefly unreachable.
                recordRepaymentLegacy(context, groupId, loanId, fromMemberWallet, groupWalletAddress,
                        amountHarv, txRef, markFullyRepaid, callback);
            }
            @Override public void onIdentity(GroupIdentity id) {
                if (id.onChain()) {
                    recordRepaymentOnChain(context, id, groupId, loanId, fromMemberWallet, amountHarv, callback);
                } else {
                    recordRepaymentLegacy(context, groupId, loanId, fromMemberWallet, groupWalletAddress,
                            amountHarv, txRef, markFullyRepaid, callback);
                }
            }
        });
    }

    /** On-chain repay: sign and submit to the node, then mirror the result into Firestore for the legacy UI. */
    private static void recordRepaymentOnChain(Context context, GroupIdentity id, String groupId,
                                              String loanId, String fromMemberWallet,
                                              double amountHarv, Callback callback) {
        long amountRaw = com.harvana.app.wallet.BalanceFormatter.harvToRaw(amountHarv);
        com.harvana.app.chain.NodeGroupClient.genLoanRepay(context, fromMemberWallet, id.protocolId(), loanId, amountRaw,
                new com.harvana.app.chain.NodeGroupClient.SignCallback() {
                    @Override public void onSuccess(org.json.JSONObject resp) {
                        // Mirror to Firestore so the overview / loans tab (which still reads
                        // from Firestore) sees the repayment. The node is the source of
                        // truth; this is a presentation copy.
                        try {
                            Context appContext = context.getApplicationContext();
                            long now = System.currentTimeMillis();
                            java.util.Map<String, Object> payment = new java.util.HashMap<>();
                            payment.put("type", "LOAN_REPAY");
                            payment.put("status", "CONFIRMED");
                            payment.put("loanId", loanId);
                            payment.put("from", fromMemberWallet);
                            payment.put("amountHarv", amountHarv);
                            payment.put("amountRaw", amountRaw);
                            payment.put("source", "node");
                            payment.put("nodeTxHash", resp.optString("txHash", ""));
                            payment.put("timestamp", now);
                            payment.put("confirmedAt", now);
                            GroupFirestoreManager.getInstance(appContext)
                                    .addPayment(groupId, payment, new GroupFirestoreManager.IdCallback() {
                                        @Override public void onSuccess(String id) { callback.onSuccess("Repayment accepted by the network."); }
                                        @Override public void onError(String error) {
                                            // The repayment is on the node; Firestore mirror failed
                                            // but the user's money already moved. Tell them anyway.
                                            callback.onSuccess("Repayment accepted by the network (local mirror failed: " + error + ").");
                                        }
                                    });
                        } catch (Exception e) {
                            callback.onSuccess("Repayment accepted by the network.");
                        }
                    }
                    @Override public void onError(String error) {
                        callback.onError(error);
                    }
                });
    }

    /** Legacy Firestore-only repay: kept verbatim from the previous implementation. */
    private static void recordRepaymentLegacy(Context context, String groupId, String loanId,
                                             String fromMemberWallet, String groupWalletAddress,
                                             double amountHarv, String txRef, boolean markFullyRepaid,
                                             Callback callback) {
        final Context appContext = context.getApplicationContext();
        final GroupFirestoreManager fs = GroupFirestoreManager.getInstance(appContext);

        fs.getLoan(groupId, loanId, new GroupFirestoreManager.DocCallback() {
            @Override
            public void onSuccess(Map<String, Object> loan) {
                if (loan == null || loan.isEmpty()) {
                    callback.onError("Loan not found.");
                    return;
                }
                String status = String.valueOf(loan.get("status"));
                if (!"ACTIVE".equalsIgnoreCase(status)) {
                    callback.onError("This loan is not active (" + status + ") — nothing to repay.");
                    return;
                }

                double principal = _asDouble(loan.get("principalHarv"));
                double interestRate = _asDouble(loan.get("interestRate"));
                String interestPeriod = loan.get("interestPeriod") != null
                        ? String.valueOf(loan.get("interestPeriod")) : "MONTHLY";
                long disbursedAt = (long) _asDouble(loan.get("disbursedAt"));

                fs.getPayments(groupId, new GroupFirestoreManager.ListCallback() {
                    @Override
                    public void onSuccess(List<Map<String, Object>> payments) {
                        double alreadyRepaid = 0;
                        if (payments != null) {
                            for (Map<String, Object> p : payments) {
                                if (!"LOAN_REPAY".equalsIgnoreCase(String.valueOf(p.get("type")))) continue;
                                if (!loanId.equals(String.valueOf(p.get("loanId")))) continue;
                                Object stObj = p.get("status");
                                String st = stObj != null ? String.valueOf(stObj) : "";
                                if (!st.isEmpty() && !"CONFIRMED".equalsIgnoreCase(st)) continue;
                                alreadyRepaid += _asDouble(p.get("amountHarv"));
                            }
                        }

                        double accruedDue = computeAccruedTotalDue(principal, interestRate, interestPeriod, disbursedAt);
                        double remainingDue = Math.max(0, accruedDue - alreadyRepaid);

                        if (remainingDue <= 0.0001) {
                            callback.onError("This loan is already fully repaid.");
                            return;
                        }

                        if (amountHarv > remainingDue + 0.0001) {
                            callback.onError("Amount exceeds what's owed ("
                                    + com.harvana.app.wallet.BalanceFormatter.smartDecimal(remainingDue) + (" " + com.harvana.app.CoinInfo.ticker() + " remaining)."));
                            return;
                        }

                        boolean fullyRepaid = amountHarv >= remainingDue - 0.0001;
                        _writeRepayment(context, fs, groupId, loanId, fromMemberWallet, groupWalletAddress,
                                amountHarv, txRef, fullyRepaid, callback);
                    }

                    @Override
                    public void onError(String error) {
                        callback.onError("Could not verify loan balance: " + error);
                    }
                });
            }

            @Override
            public void onError(String error) {
                callback.onError("Could not load loan: " + error);
            }
        });
    }

    // ── Guardian: sign off on a loan request before disbursement ─────────

    /**
     * Guardian sign-off on a pending loan. The canonical message is
     * {@code HARVANA_GENLOAN_APPROVE_V1:groupId:loanId} (no nonce — this is
     * a one-time approval stored on the node, not a replayable transaction).
     * Calls {@link com.harvana.app.chain.NodeGroupClient#genLoanGuardianSignature}
     * which handles the no-nonce sign-and-submit path.
     *
     * <p>The wallet UI is the guardian's view of the loan request; this method
     * is the one that puts the guardian's Ed25519 signature on the network.
     */
    public static void guardianSignLoan(Context context, String groupId, String loanId, Callback callback) {
        if (callback == null) return;
        String err = GroupValidation.firstError(
                GroupValidation.requireGroupId(groupId),
                GroupValidation.isBlank(loanId) ? "Missing loan id." : null);
        if (err != null) { callback.onError(err); return; }

        String guardianAddress = com.harvana.app.wallet.WalletManager.getActiveWalletAddress(context);
        if (guardianAddress == null || guardianAddress.isEmpty()) {
            callback.onError("No active wallet.");
            return;
        }

        GroupRepository.classify(context, groupId, new GroupRepository.Classified() {
            @Override public void onError(String error) { callback.onError(error); }
            @Override public void onIdentity(GroupIdentity gid) {
                if (!gid.onChain()) { callback.onError("This loan is not a network loan."); return; }
                signOnNode(context, groupId, gid.protocolId(), loanId, guardianAddress, callback);
            }
        });
    }

    private static void signOnNode(Context context, String groupId, String nodeGroupId, String loanId,
                                   String guardianAddress, Callback callback) {
        com.harvana.app.chain.NodeGroupClient.genLoanGuardianSignature(context, guardianAddress, nodeGroupId, loanId,
                new com.harvana.app.chain.NodeGroupClient.SignCallback() {
                    @Override public void onSuccess(org.json.JSONObject resp) {
                        // The signature is stored on the node; mirror a flag to Firestore
                        // so the loan request screen can show "signed by you" without
                        // re-fetching the node for every row.
                        try {
                            Context appContext = context.getApplicationContext();
                            java.util.Map<String, Object> sig = new java.util.HashMap<>();
                            com.google.firebase.auth.FirebaseUser user =
                                    com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
                            sig.put("guardianUid", user == null ? "" : user.getUid());
                            sig.put("guardianAddress", guardianAddress);
                            sig.put("signedAt", System.currentTimeMillis());
                            sig.put("source", "node");
                            GroupFirestoreManager.getInstance(appContext)
                                    .addGuardianSignature(id_nodeGroupIdFrom(groupId, loanId, guardianAddress), sig,
                                            new GroupFirestoreManager.SimpleCallback() {
                                                @Override public void onSuccess() { callback.onSuccess("Signature recorded on the network."); }
                                                @Override public void onError(String error) {
                                                    callback.onSuccess("Signature recorded on the network (local mirror failed: " + error + ").");
                                                }
                                            });
                        } catch (Exception e) {
                            callback.onSuccess("Signature recorded on the network.");
                        }
                    }
                    @Override public void onError(String error) { callback.onError(error); }
                });
    }

    /**
     * Document id for the Firestore mirror of a guardian signature. Stable so
     * the UI can subscribe to a single doc and see "signed / not signed".
     * Format: {@code groupId_loanId_guardianAddress} with non-word chars stripped.
     */
    private static String id_nodeGroupIdFrom(String groupId, String loanId, String guardianAddress) {
        return (groupId + "_" + loanId + "_" + guardianAddress).replaceAll("[^A-Za-z0-9]", "_");
    }

    private static double _asDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        try { return Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return 0; }
    }

    private static void _writeRepayment(Context context,
                                        GroupFirestoreManager fs,
                                        String groupId,
                                        String loanId,
                                        String fromMemberWallet,
                                        String groupWalletAddress,
                                        double amountHarv,
                                        String txRef,
                                        boolean markFullyRepaid,
                                        Callback callback) {
        final long now = System.currentTimeMillis();
        final String ref = txRef != null ? txRef : "";

        Map<String, Object> payment = new HashMap<>();
        payment.put("type", "LOAN_REPAY");
        payment.put("status", "CONFIRMED");
        payment.put("loanId", loanId);
        payment.put("from", fromMemberWallet.trim());
        payment.put("to", groupWalletAddress.trim());
        payment.put("amountHarv", amountHarv);
        payment.put("txRef", ref);
        payment.put("timestamp", now);
        payment.put("confirmedAt", now);
        payment.put("borrowerUid", currentUid());

        fs.addPayment(groupId, payment, new GroupFirestoreManager.IdCallback() {
            @Override
            public void onSuccess(String id) {
                MemberNameResolver.resolve(context, currentUid(), "A member", memberName -> {
                    if (markFullyRepaid) {
                        Map<String, Object> loanUpdate = new HashMap<>();
                        loanUpdate.put("status", "REPAID");
                        loanUpdate.put("repaidAt", now);
                        loanUpdate.put("txRepayRef", ref);

                        fs.updateLoan(groupId, loanId, loanUpdate,
                                new GroupFirestoreManager.SimpleCallback() {
                                    @Override
                                    public void onSuccess() {
                                        fs.postSystemNotice(groupId, "Loan repaid",
                                                memberName + " fully repaid their loan.");
                                        callback.onSuccess("Repayment recorded — loan closed.");
                                    }

                                    @Override
                                    public void onError(String error) {
                                        callback.onSuccess("Repayment recorded (loan status update failed: "
                                                + error + ")");
                                    }
                                });
                    } else {
                        fs.postSystemNotice(groupId, "Loan repayment",
                                memberName + " made a partial loan repayment of "
                                        + com.harvana.app.wallet.BalanceFormatter.smart(amountHarv) + ".");
                        callback.onSuccess("Repayment recorded.");
                    }
                });
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    public static void recordRepayment(Context context,
                                       String groupId,
                                       String loanId,
                                       String fromMemberWallet,
                                       String groupWalletAddress,
                                       double amountHarv,
                                       String txRef,
                                       Callback callback) {
        recordRepayment(context, groupId, loanId, fromMemberWallet, groupWalletAddress,
                amountHarv, txRef, false, callback);
    }

    // ── List ─────────────────────────────────────────────────────────────

    public static void listLoans(Context context, String groupId, ListCallback callback) {
        if (callback == null) return;
        if (GroupValidation.isBlank(groupId)) {
            callback.onError("Missing group id.");
            return;
        }
        GroupFirestoreManager.getInstance(context).getLoans(groupId, new GroupFirestoreManager.ListCallback() {
            @Override
            public void onSuccess(List<Map<String, Object>> items) {
                callback.onSuccess(items != null ? items : new ArrayList<>());
            }

            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    private static String currentUid() {
        return FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
    }

    // ── Offline replay ──────────────────────────────────────────────────

    public static void replayRepaymentFromQueue(Context context, Map<String, Object> payload,
                                                 com.harvana.app.offline.OfflineActionQueue.FlushCallback callback) {
        String groupId = _s(payload, "groupId");
        String loanId = _s(payload, "loanId");
        String fromWallet = _s(payload, "fromWallet");
        String groupWallet = _s(payload, "groupWallet");
        double amountHarv = payload.get("amountHarv") instanceof Number ? ((Number) payload.get("amountHarv")).doubleValue() : 0;
        String txRef = _s(payload, "txRef");
        boolean markFullyRepaid = Boolean.TRUE.equals(payload.get("markFullyRepaid"));

        recordRepayment(context, groupId, loanId, fromWallet, groupWallet, amountHarv, txRef, markFullyRepaid,
                new Callback() {
                    @Override public void onSuccess(String message) { if (callback != null) callback.onSuccess(); }
                    @Override public void onError(String error) { if (callback != null) callback.onError(error); }
                });
    }

    public static void replayLoanApplyFromQueue(Context context, Map<String, Object> payload,
                                                com.harvana.app.offline.OfflineActionQueue.FlushCallback callback) {
        String groupId = _s(payload, "groupId");
        String borrowerWallet = _s(payload, "borrowerWallet");
        double principalHarv = payload.get("principalHarv") instanceof Number ? ((Number) payload.get("principalHarv")).doubleValue() : 0;
        double interestRatePercent = payload.get("interestRatePercent") instanceof Number ? ((Number) payload.get("interestRatePercent")).doubleValue() : 0;
        String interestPeriod = _s(payload, "interestPeriod");
        String note = _s(payload, "note");

        int termDays = payload.get("termDays") instanceof Number ? ((Number) payload.get("termDays")).intValue() : 30;
        applyForLoan(context, groupId, borrowerWallet, principalHarv, interestRatePercent, interestPeriod, note, termDays, new Callback() {
            @Override public void onSuccess(String message) { if (callback != null) callback.onSuccess(); }
            @Override public void onError(String error) { if (callback != null) callback.onError(error); }
        });
    }

    public static void replayLoanRejectFromQueue(Context context, Map<String, Object> payload,
                                                 com.harvana.app.offline.OfflineActionQueue.FlushCallback callback) {
        String groupId = _s(payload, "groupId");
        String loanId = _s(payload, "loanId");

        rejectLoan(context, groupId, loanId, new Callback() {
            @Override public void onSuccess(String message) { if (callback != null) callback.onSuccess(); }
            @Override public void onError(String error) { if (callback != null) callback.onError(error); }
        });
    }

    private static String _s(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return v != null ? String.valueOf(v) : "";
    }
}