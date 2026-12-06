package com.campus.share.dto;

import com.campus.share.entity.SanPham;
import org.springframework.data.domain.Page;

import java.util.List;

public record SanPhamPageResponse(
        List<SanPhamSummaryResponse> items, int page, int size, long totalItems, int totalPages
) {
    public static SanPhamPageResponse from(Page<SanPham> result) {
        return new SanPhamPageResponse(result.getContent().stream().map(SanPhamSummaryResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
