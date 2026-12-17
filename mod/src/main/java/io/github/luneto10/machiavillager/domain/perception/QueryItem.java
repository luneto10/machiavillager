package io.github.luneto10.machiavillager.domain.perception;

import java.util.Objects;

/**
 * One thing to look at. The arg is null when the kind takes none; it is checked against the allowlist of its kind
 * when it is answered, so an unknown name becomes a fact rather than a failure.
 *
 * @param kind what to look at
 * @param arg the name to look for, or null
 */
public record QueryItem(QueryKind kind, String arg) {

    /** Null check on the kind only: the schema checks the arg. */
    public QueryItem {
        Objects.requireNonNull(kind, "kind");
    }
}
