package model;

import java.time.Instant;

public record Match(long id, long lostId, long foundId, int score, MatchStatus status,
                    Instant createdAt, Instant decidedAt) {}
