package com.tdb.vazhipadu.order;

import java.util.List;

/**
 * A page of search results. Pass {@code nextCursor} as {@code cursor} to get the next page; it is null on the
 * last page.
 */
public record OrderPage(List<OrderSummary> items, Long nextCursor) {
}
