package com.campus.share.repository;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class SanPhamRepositoryTest {

    @Test
    void repositoryKhongConMethodLocTimKiemCuKhongDung() {
        assertThat(Arrays.stream(SanPhamRepository.class.getMethods())
                .map(Method::getName))
                .doesNotContain(
                        "findByDanhMucId",
                        "findByTieuDeContainingIgnoreCase"
                );
    }
}
