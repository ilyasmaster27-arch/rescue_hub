package model;

import java.time.Instant;

public record Report(long id, ReportDraft details, ReportStatus status, Instant createdAt) {}
