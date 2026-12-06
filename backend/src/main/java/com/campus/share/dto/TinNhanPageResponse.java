package com.campus.share.dto;

import java.util.List;

public record TinNhanPageResponse(List<TinNhanResponse> items, boolean hasMore, Long oldestId, Long newestId) {}
