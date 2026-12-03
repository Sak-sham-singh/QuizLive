package com.Project.quizLive.entity;

import java.util.Set;

public enum SessionStatus {
    WAITING,
    LIVE,
    PAUSED,
    COMPLETED;

    /** Sessions in these states still depend on their quiz's questions staying unchanged. */
    public static final Set<SessionStatus> ACTIVE = Set.of(WAITING, LIVE, PAUSED);
}
