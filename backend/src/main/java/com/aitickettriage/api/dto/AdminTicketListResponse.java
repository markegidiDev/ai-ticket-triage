package com.aitickettriage.api.dto;

import java.util.List;

public record AdminTicketListResponse(
        List<TicketListItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
