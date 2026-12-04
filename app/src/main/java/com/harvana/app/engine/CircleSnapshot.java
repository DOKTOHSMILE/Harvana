package com.harvana.app.engine;

import static com.harvana.app.engine.Amounts.*;

import java.util.List;
import java.util.Map;

/** Rules for a rotating circle: what the node says, and what the member can do about it. */
public final class CircleSnapshot {
    private CircleSnapshot() {}

    @SuppressWarnings("unchecked")
    public static GroupSnapshot of(Map<String, Object> circle, Map<String, Object> member) {
        GroupSnapshot s = new GroupSnapshot();
        final String coin = assetOf(circle);   // the group's coin; empty for a group made before coins (HARV)
        s.family = "CIRCLE";
        s.id = str(circle, "circleId");
        s.state = str(circle, "state");
        s.escrow = str(circle, "escrowAddress");
        long contribution = lng(circle, "contributionAmountRaw");
        int limit = (int) lng(circle, "memberLimit");
        int round = (int) lng(circle, "currentRound");
        Object order = circle.get("payoutOrder");
        int joined = order instanceof List ? ((List<Object>) order).size() : 0;
        boolean forming = "FORMING".equals(s.state);
        boolean active = "ACTIVE".equals(s.state);

        if (forming) {
            s.headline = joined + " of " + limit + " members joined";
            s.progressCurrent = joined; s.progressMax = Math.max(limit, 1);
            if (lng(circle, "formationDeadline") > 0) s.deadlineNote = "Must fill in time or it is cancelled and bonds are returned.";
        } else if (active) {
            s.headline = "Round " + round + " of " + limit;
            s.progressCurrent = Math.min(round, limit); s.progressMax = Math.max(limit, 1);
        } else {
            s.headline = "COMPLETED".equals(s.state) ? "Completed" : "ABORTED".equals(s.state) ? "Cancelled - bonds returned" : s.state;
        }

        s.term("Contribution per round", money(contribution, coin));
        s.term("Pot per round", money(contribution * Math.max(0, limit - 1), coin));
        s.term("Round length", cycle(lng(circle, "cycleDurationHours")));
        s.term("Bond to join", money(lng(circle, "requiredBondRaw"), coin));
        s.term("Members", String.valueOf(limit));

        boolean isMember = member != null && !member.isEmpty();
        String ms = isMember ? str(member, "state") : "";
        s.myState = ms;
        if (isMember) {
            long payoutRound = lng(member, "payoutRound");
            if (payoutRound > 0) s.my("You are paid in round", String.valueOf(payoutRound));
            s.my("Paid so far", money(lng(member, "paidRaw"), coin));
            if (member.containsKey("remainingObligationRaw")) s.my("Still to pay", money(lng(member, "remainingObligationRaw"), coin));
            s.my("Bond locked", money(lng(member, "bondRemainingRaw"), coin));
            if (lng(member, "penaltyAccruedRaw") > 0) s.my("Penalties", money(lng(member, "penaltyAccruedRaw"), coin));
            if (lng(member, "payoutReceivedRaw") > 0) s.my("Payout received", money(lng(member, "payoutReceivedRaw"), coin));
            if ("LATE".equals(ms)) s.notes.add("You're late. Pay now to avoid penalties taken from your bond.");
            if (active && payoutRound > 0 && payoutRound == round) s.notes.add("It's your turn to be paid this round, so nothing is due from you.");
        }

        if (forming && joined == 0) {
            s.notes.add("Nobody has joined yet. The admin joins first and locks the same bond as everyone else; then the others can join.");
        }
        if (!isMember && forming) {
            s.actions.add(new GroupAction(GroupAction.JOIN, "Join and lock bond", true));
        } else if (isMember && forming) {
            s.actions.add(GroupAction.closed("Waiting for the circle to fill"));
        } else if (isMember && active && ("DEFAULTED_PRE_PAYOUT".equals(ms) || "DEFAULTED_POST_PAYOUT".equals(ms))) {
            s.actions.add(GroupAction.closed("Can't pay — this membership defaulted"));
        } else if (isMember && active && round > 0 && lng(member, "payoutRound") == round) {
            s.actions.add(GroupAction.closed("Nothing due — you're being paid this round"));
        } else if (isMember && active && alreadyPaidThisRound(member, contribution, limit, round)) {
            s.actions.add(GroupAction.closed("Already paid this round"));
        } else if (isMember && active && ("ACTIVE".equals(ms) || "LATE".equals(ms))) {
            s.actions.add(new GroupAction(GroupAction.CONTRIBUTE, "Pay " + money(contribution, coin), true));
        } else if (isMember && "COMPLETED".equals(s.state)) {
            // The node (CircleEngine._withdrawCircleBondAtomic) releases a bond only to a COMPLETED member with bond left,
            // once bondReleaseEligibleTimestamp has passed. Anything else it rejects, so it is not offered.
            long matureAt = lng(circle, "bondReleaseEligibleTimestamp");
            if ("WITHDRAWN".equals(ms) || lng(member, "bondRemainingRaw") <= 0) {
                s.actions.add(GroupAction.closed("Bond withdrawn"));
            } else if (!"COMPLETED".equals(ms)) {
                s.actions.add(GroupAction.closed("No bond to withdraw"));
            } else if (matureAt > System.currentTimeMillis()) {
                s.actions.add(GroupAction.closed("Bond release: " + java.text.DateFormat.getDateTimeInstance(
                        java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(new java.util.Date(matureAt))));
            } else {
                s.actions.add(new GroupAction(GroupAction.WITHDRAW_BOND, "Withdraw bond", true));
            }
        } else if (isMember && "ABORTED".equals(s.state) && !"ABORTED".equals(ms) && lng(member, "bondRemainingRaw") > 0) {
            // The circle never filled and the bond refund has not arrived: ask the network to send it again.
            s.actions.add(new GroupAction(GroupAction.WITHDRAW_BOND, "Get my bond back", true));
        } else if (isMember && !active && !forming) {
            s.actions.add(GroupAction.closed("Nothing to pay"));
        }
        return s;
    }

    /** Confirmed payments reduce the remaining obligation. If that covers every round owed so far, this round is done. */
    private static boolean alreadyPaidThisRound(Map<String, Object> member,
                                                long contribution, int limit, int round) {
        if (contribution <= 0 || round <= 0 || member == null || !member.containsKey("remainingObligationRaw")) return false;
        long payoutRound = lng(member, "payoutRound");
        int owed = 0;
        for (int r = 1; r <= round; r++) if (r != payoutRound) owed++;
        long original = member.containsKey("originalContributionObligationRaw")
                ? lng(member, "originalContributionObligationRaw")
                : contribution * Math.max(0, limit - 1);
        long remaining = lng(member, "remainingObligationRaw");
        if (original < remaining) return false;
        long paidRounds = (original - remaining) / contribution;
        return paidRounds >= owed;
    }
}
