package com.taskmanager.domain;

/** Resolved delivery target (after audience resolution). Confirmed, actionable info. */
public record ResolvedRecipient(long userId, String name, String email, String locale) {}
