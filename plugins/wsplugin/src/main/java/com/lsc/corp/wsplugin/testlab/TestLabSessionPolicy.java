package com.lsc.corp.wsplugin.testlab;

import com.lsc.corp.wsplugin.run.RunSnapshot;

public final class TestLabSessionPolicy {
    private TestLabSessionPolicy() { }

    public static boolean activeOwner(String state, String ownerUuid, String actorUuid) {
        return "RUNNING".equals(state) && sameOwner(ownerUuid, actorUuid);
    }

    public static boolean recoverableOwner(String state, boolean restorePending,
                                           String ownerUuid, String actorUuid) {
        return sameOwner(ownerUuid, actorUuid)
                && (!RunSnapshot.isTerminalState(state) || restorePending);
    }

    private static boolean sameOwner(String ownerUuid, String actorUuid) {
        return ownerUuid != null && ownerUuid.equals(actorUuid);
    }
}
