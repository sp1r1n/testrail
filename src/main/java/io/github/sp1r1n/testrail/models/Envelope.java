package io.github.sp1r1n.testrail.models;

import java.util.Collections;
import java.util.List;

/**
 * A list response.
 *
 * <p>TestRail 6.7 moved bulk endpoints behind a pagination envelope
 * ({@code {"offset":0,"limit":250,"size":2,"cases":[…]}}); before that the same endpoints
 * returned a bare JSON array, and a few still do. {@link EnvelopeDeserializer} accepts either
 * shape, so callers only ever deal with {@link #items()}.
 *
 * @param <T> element type
 */
public abstract class Envelope<T> {

    /** Null when the response was a bare array rather than a paginated envelope. */
    public Integer offset;

    /** Page size requested, not the total number of entities. */
    public Integer limit;

    /** Number of entries on this page. */
    public Integer size;

    public List<T> items;

    /** Never null, so callers can iterate without a guard. */
    public List<T> items() {
        return items == null ? Collections.emptyList() : items;
    }

    /** True when TestRail reported a full page, meaning more entries may follow. */
    public boolean hasMore() {
        return limit != null && size != null && size.equals(limit);
    }
}
