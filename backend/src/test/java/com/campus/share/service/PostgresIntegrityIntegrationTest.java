package com.campus.share.service;

import com.campus.share.dto.TaoPhongChatRequest;
import com.campus.share.config.EphemeralDatabaseTestGuard;
import com.campus.share.entity.NguoiDung;
import com.campus.share.entity.SanPham;
import com.campus.share.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_EPHEMERAL_DB_TESTS", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.config.import=",
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/campus_share_ci",
        "spring.datasource.username=campus_share_ci",
        "spring.datasource.hikari.connection-timeout=5000",
        "spring.datasource.hikari.connection-init-sql=SET statement_timeout = '10s'",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=test-only-key-for-isolated-postgresql-integration",
        "cloudinary.cloud-name=", "cloudinary.api-key=", "cloudinary.api-secret="
})
@ContextConfiguration(initializers = EphemeralDatabaseTestGuard.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresIntegrityIntegrationTest {
    @Autowired NguoiDungRepository users;
    @Autowired SanPhamRepository products;
    @Autowired PhongChatRepository rooms;
    @Autowired GiaoDichRepository transactions;
    @Autowired PhongChatService roomService;
    @Autowired GiaoDichService transactionService;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired TinNhanRepository messages;
    @Autowired AuthSessionRepository sessions;
    @Autowired DanhMucRepository categories;
    @Autowired TinNhanService messageService;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    private Long uploadCategoryId;
    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();
    private String syntheticPasswordHash;
    private NguoiDung seller;
    private NguoiDung firstBuyer;
    private NguoiDung secondBuyer;
    private SanPham product;

    @BeforeAll void installReviewedUniquenessConstraintOnDisposableSchema() throws Exception {
        syntheticPasswordHash = passwordEncoder.encode("Synthetic-test-only-password-789");
        jdbc.execute(Files.readString(Path.of("db/2026-12-04-phong-chat-unique.sql")));
        // Guarded temporary schema only: verify the reviewed migration, not just Hibernate DDL.
        jdbc.execute("DROP TABLE auth_session");
        jdbc.execute(Files.readString(Path.of("db/2026-12-06-auth-session.sql")));
        jdbc.execute("DROP INDEX IF EXISTS ix_tin_nhan_room_id");
        jdbc.execute(Files.readString(Path.of("db/2026-12-06-chat-history-index.sql")));
    }

    @AfterAll void closeHttpClient() { http.close(); }

    @BeforeEach void seedOnlySyntheticData() {
        seller = user("seller"); firstBuyer = user("buyer1"); secondBuyer = user("buyer2");
        product = new SanPham();
        product.setTieuDe("Synthetic integration product"); product.setMoTa("No personal data");
        product.setGia(new BigDecimal("100000")); product.setLoai("SALE");
        product.setTrangThai(SanPhamService.TRANG_THAI_AVAILABLE); product.setNguoiDung(seller);
        product.setHinhAnh("https://example.invalid/test-image.png");
        product = products.saveAndFlush(product);
    }

    private NguoiDung user(String prefix) {
        var user = new NguoiDung();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        user.setTaiKhoan(prefix + suffix); user.setTenNguoiDung("Synthetic " + prefix);
        user.setMatKhau(syntheticPasswordHash); user.setSdt("0900000000");
        user.setEmail(suffix + "@example.invalid"); user.setRole(NguoiDung.ROLE_USER);
        return users.saveAndFlush(user);
    }

    @AfterEach void cleanupOwnedFixtures() {
        sessions.deleteAll();
        SecurityContextHolder.clearContext();
        if (product != null) {
            transactions.deleteAll(transactions.findByNguoiMuaIdOrderByIdDesc(firstBuyer.getId()));
            transactions.deleteAll(transactions.findByNguoiMuaIdOrderByIdDesc(secondBuyer.getId()));
            var ownedRooms = rooms.findBySanPhamId(product.getId());
            for (var room : ownedRooms) messages.deleteAll(messages.findByPhongChatIdOrderByThoiGianGuiAsc(room.getId()));
            rooms.deleteAll(ownedRooms);
            products.deleteById(product.getId());
        }
        for (NguoiDung user : List.of(seller, firstBuyer, secondBuyer)) users.deleteById(user.getId());
        if (uploadCategoryId != null) { categories.deleteById(uploadCategoryId); uploadCategoryId = null; }
    }

    @Test void simultaneousRoomCreationReturnsTheSamePersistedRoom() throws Exception {
        var request = new TaoPhongChatRequest(); request.setSanPhamId(product.getId());
        List<Long> ids = concurrent(
                () -> authenticated(firstBuyer, () -> roomService.taoHoacLayPhongChat(request).getId()),
                () -> authenticated(firstBuyer, () -> roomService.taoHoacLayPhongChat(request).getId()));
        assertThat(ids.get(0)).isEqualTo(ids.get(1));
        assertThat(rooms.findBySanPhamId(product.getId())).hasSize(1);
    }

    @Test void profileCannotGrantAdminAndDashboardChecksStoredRole() throws Exception {
        String buyer = login(firstBuyer);
        String update = """
                {"tenNguoiDung":"Updated","email":"changed@example.invalid","sdt":"0900000001","role":"ADMIN"}
                """;
        assertThat(request("PUT", "/api/user/profile", update, buyer).statusCode()).isEqualTo(200);
        var profile = request("GET", "/api/user/profile", null, buyer);
        assertThat(profile.body()).contains("Updated", "USER").doesNotContain("matKhau");
        assertThat(request("GET", "/api/admin/dashboard", null, buyer).statusCode()).isEqualTo(403);
        seller.setRole(NguoiDung.ROLE_ADMIN);
        users.saveAndFlush(seller);
        assertThat(request("GET", "/api/admin/dashboard", null, login(seller)).statusCode()).isEqualTo(200);
    }

    @Test void ownerCanPublishEditAndDeleteWhileAnotherBuyerCannotDelete() throws Exception {
        var category = new com.campus.share.entity.DanhMuc();
        category.setTenDanhMuc("Synthetic category");
        uploadCategoryId = categories.saveAndFlush(category).getId();
        String owner = login(seller);
        String body = """
                {"tieuDe":"Sample","gia":123,"loai":"SALE","trangThai":"AVAILABLE",
                "hinhAnh":"https://example.invalid/a.jpg","danhMuc":{"id":%d}}
                """.formatted(uploadCategoryId);
        var created = request("POST", "/api/san-pham", body, owner);
        assertThat(created.statusCode()).isEqualTo(200);
        long id = json.readTree(created.body()).get("id").asLong();
        String path = "/api/san-pham/" + id;
        try {
            assertThat(request("PUT", path, body.replace("Sample", "Edited"), owner).statusCode()).isEqualTo(200);
            assertThat(request("GET", path, null, null).body()).contains("Edited");
            assertThat(request("DELETE", path, null, login(firstBuyer)).statusCode()).isEqualTo(403);
            assertThat(request("DELETE", path, null, owner).statusCode()).isEqualTo(204);
            assertThat(products.existsById(id)).isFalse();
        } finally {
            if (products.existsById(id)) products.deleteById(id);
        }
    }

    @Test void rentalHistoryHidesContactDetailsAndOnlyOwnerCanFinish() throws Exception {
        product.setLoai("RENT");
        product = products.saveAndFlush(product);
        String buyer = login(firstBuyer), owner = login(seller);
        var order = request("POST", "/api/giao-dich/dat-hang/" + product.getId(), null, buyer);
        assertThat(order.statusCode()).isEqualTo(200);
        String end = "/api/giao-dich/ket-thuc/" + json.readTree(order.body()).get("id").asLong();
        assertThat(request("POST", end, null, buyer).statusCode()).isEqualTo(403);
        assertThat(request("POST", end, null, owner).statusCode()).isEqualTo(200);
        assertThat(request("POST", end, null, owner).statusCode()).isEqualTo(400);
        assertThat(request("DELETE", "/api/san-pham/" + product.getId(), null, owner).statusCode()).isEqualTo(409);
        assertThat(products.findById(product.getId()).orElseThrow().getTrangThai())
                .isEqualTo(SanPhamService.TRANG_THAI_AVAILABLE);
        for (var response : List.of(order, request("GET", "/api/giao-dich/cua-toi", null, buyer),
                request("GET", "/api/giao-dich/ban-ra", null, owner))) {
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains(firstBuyer.getTenNguoiDung())
                    .doesNotContain("email", "sdt", "taiKhoan", "matKhau");
        }
    }

    @Test void simultaneousPurchasesCreateOnlyOneTransaction() throws Exception {
        var outcomes = concurrent(() -> purchase(firstBuyer), () -> purchase(secondBuyer));
        assertThat(outcomes).containsExactlyInAnyOrder("CREATED", "UNAVAILABLE");
        int count = transactions.findByNguoiMuaIdOrderByIdDesc(firstBuyer.getId()).size()
                + transactions.findByNguoiMuaIdOrderByIdDesc(secondBuyer.getId()).size();
        assertThat(count).isEqualTo(1);
        assertThat(products.findById(product.getId()).orElseThrow().getTrangThai())
                .isEqualTo(SanPhamService.TRANG_THAI_SOLD);
    }

    private String purchase(NguoiDung buyer) throws Exception {
        return authenticated(buyer, () -> {
            try { transactionService.taoGiaoDich(product.getId()); return "CREATED"; }
            catch (ResponseStatusException exception) {
                if (exception.getStatusCode().value() == 400) return "UNAVAILABLE";
                throw exception;
            }
        });
    }

    @Test void actualHttpRegistrationBudgetRejectsBeforeValidationAndKeepsHealthAvailable() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(request("POST", "/api/auth/register", "{}", null).statusCode()).isEqualTo(400);
        }
        var blocked = request("POST", "/api/auth/register", "{}", null);
        assertThat(blocked.statusCode()).isEqualTo(429);
        assertThat(blocked.headers().firstValue("Retry-After")).isPresent();
        assertThat(blocked.headers().firstValue("X-Request-ID")).isPresent();
        assertThat(request("GET", "/api/health/ready", null, null).statusCode()).isEqualTo(200);
    }

    @Test void actualHttpHealthAndAuthenticationBoundariesWork() throws Exception {
        assertThat(request("HEAD", "/api/health/live", null, null).statusCode()).isEqualTo(200);
        for (String path : List.of("/api/health/live", "/api/health/ready")) {
            var response = request("GET", path, null, null);
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(json.readTree(response.body()).get("status").asText()).isEqualTo("UP");
            assertThat(response.headers().firstValue("X-Request-ID")).isPresent();
            assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        }
        assertThat(request("GET", "/api/san-pham/my-posts/page", null, null).statusCode()).isEqualTo(401);
        String token = login(firstBuyer);
        assertThat(request("GET", "/api/san-pham/my-posts/page", null, token).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/admin/probe", null, token).statusCode()).isEqualTo(403);
    }

    @Test void actualHttpUsersCannotReadOrWriteAnotherBuyersChat() throws Exception {
        String buyerToken = login(firstBuyer);
        String strangerToken = login(secondBuyer);
        var created = request("POST", "/api/phong-chat", "{\"sanPhamId\":" + product.getId() + "}", buyerToken);
        assertThat(created.statusCode()).isEqualTo(200);
        long roomId = json.readTree(created.body()).get("id").asLong();
        String payload = "{\"phongChatId\":" + roomId + ",\"loaiTinNhan\":\"TEXT\",\"noiDung\":\"Synthetic test message\"}";
        var sent = request("POST", "/api/tin-nhan", payload, buyerToken);
        assertThat(sent.statusCode()).isEqualTo(200);
        assertThat(json.readTree(sent.body()).get("nguoiGuiId").asLong()).isEqualTo(firstBuyer.getId());
        assertThat(request("GET", "/api/tin-nhan/phong-chat/" + roomId, null, strangerToken).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/tin-nhan", payload, strangerToken).statusCode()).isEqualTo(403);
        assertThat(messages.findByPhongChatIdOrderByThoiGianGuiAsc(roomId)).hasSize(1);
    }

    @Test void logoutRevokesReplayAndRotationInvalidatesTheOldSessionInPostgres() throws Exception {
        String old = login(firstBuyer);
        assertThat(request("GET", "/api/auth/session", null, old).statusCode()).isEqualTo(200);
        String body = "{\"taiKhoan\":\"" + firstBuyer.getTaiKhoan() + "\",\"matKhau\":\"Synthetic-test-only-password-789\"}";
        var rotation = request("POST", "/api/auth/login", body, old);
        assertThat(rotation.statusCode()).isEqualTo(200);
        String current = rotation.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("CAMPUS_SESSION="))
                .findFirst().orElseThrow().split(";", 2)[0];
        assertThat(current).isNotEqualTo(old);
        assertThat(request("GET", "/api/auth/session", null, old).statusCode()).isEqualTo(401);
        assertThat(request("POST", "/api/auth/logout", "{}", current).statusCode()).isEqualTo(204);
        assertThat(request("GET", "/api/auth/session", null, current).statusCode()).isEqualTo(401);
        assertThat(sessions.count()).isZero();
        var unsafe = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/login"))
                .header("Content-Type", "application/json").timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var denied = http.send(unsafe, HttpResponse.BodyHandlers.ofString());
        assertThat(denied.statusCode()).isEqualTo(403);
        assertThat(json.readTree(denied.body()).get("code").asText()).isEqualTo("CSRF_INVALID");
        String expired = login(firstBuyer);
        jdbc.update("UPDATE auth_session SET expires_at = CURRENT_TIMESTAMP - interval '1 second'");
        // Issuance cleanup and revocation of an already-expired presented cookie remain idempotent.
        assertThat(request("POST", "/api/auth/login", body, expired).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/api/auth/session", null, expired).statusCode()).isEqualTo(401);
    }

    @Test void actualHttpNonOwnerCannotModifyAProduct() throws Exception {
        String token = login(firstBuyer);
        String payload = "{\"tieuDe\":\"Unwanted change\",\"gia\":1,\"loai\":\"SALE\",\"trangThai\":\"AVAILABLE\","
                + "\"hinhAnh\":\"https://example.invalid/test.png\"}";
        assertThat(request("PUT", "/api/san-pham/" + product.getId(), payload, token).statusCode()).isEqualTo(403);
        assertThat(products.findById(product.getId()).orElseThrow().getTieuDe()).isEqualTo("Synthetic integration product");
    }

    @Test void actualHttpImageValidationAndUnconfiguredProviderNeverChangeStoredProducts() throws Exception {
        var category = new com.campus.share.entity.DanhMuc(); category.setTenDanhMuc("Synthetic upload category");
        uploadCategoryId = categories.saveAndFlush(category).getId();
        String owner = login(seller), stranger = login(firstBuyer);
        byte[] disguised = "<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String path = "/api/san-pham/" + product.getId();
        assertThat(multipartUpload("PUT", path, disguised, owner).statusCode()).isEqualTo(415);
        assertThat(multipartUpload("PUT", path, disguised, stranger).statusCode()).isEqualTo(403);
        byte[] jpeg = ImageUploadValidatorTest.image("jpg", 3, 2);
        var unavailable = multipartUpload("PUT", path, jpeg, owner);
        assertThat(unavailable.statusCode()).isEqualTo(503); // Test Cloudinary credentials are deliberately empty.
        assertThat(unavailable.body()).doesNotContain("Cloudinary", "api_key", "api_secret");
        assertThat(multipartUpload("POST", "/api/san-pham", jpeg, owner).statusCode()).isEqualTo(503);
        var unchanged = products.findById(product.getId()).orElseThrow();
        assertThat(unchanged.getTieuDe()).isEqualTo("Synthetic integration product");
        assertThat(unchanged.getHinhAnh()).isEqualTo("https://example.invalid/test-image.png");
        assertThat(products.count()).isEqualTo(1);
    }

    private HttpResponse<String> multipartUpload(String method, String path, byte[] file, String cookies) throws Exception {
        String csrf = json.readTree(request("GET", "/api/auth/csrf", null, null).body()).get("token").asText();
        String boundary = "nfr-" + UUID.randomUUID();
        var body = new java.io.ByteArrayOutputStream();
        body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"sanPham\"\r\nContent-Type: application/json\r\n\r\n"
                + "{\"tieuDe\":\"Synthetic upload replacement\",\"gia\":100000,\"loai\":\"SALE\",\"trangThai\":\"AVAILABLE\",\"danhMuc\":{\"id\":" + uploadCategoryId + "}}\r\n"
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"anh\"; filename=\"claimed.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        body.write(file); body.write(("\r\n--" + boundary + "--\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10)).header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Cookie", cookies + "; XSRF-TOKEN=" + csrf).header("X-XSRF-TOKEN", csrf)
                .method(method, HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void participantsExchangeLocationWithoutExposingBuyerContacts() throws Exception {
        String buyer = login(firstBuyer), owner = login(seller);
        var room = request("POST", "/api/phong-chat", "{\"sanPhamId\":" + product.getId() + "}", buyer);
        assertThat(room.statusCode()).isEqualTo(200);
        long id = json.readTree(room.body()).get("id").asLong();
        var roomsResponse = request("GET", "/api/phong-chat/san-pham/" + product.getId(), null, owner);
        assertThat(roomsResponse.statusCode()).isEqualTo(200);
        assertThat(roomsResponse.body()).contains(firstBuyer.getTenNguoiDung())
                .doesNotContain("emailNguoiMua", "sdtNguoiMua", firstBuyer.getEmail(), firstBuyer.getSdt());
        String location = """
                {"phongChatId":%d,"loaiTinNhan":"LOCATION","noiDung":"Synthetic","viDo":1.25,"kinhDo":2.5}
                """.formatted(id);
        assertThat(request("POST", "/api/tin-nhan", location, buyer).statusCode()).isEqualTo(200);
        var read = request("GET", "/api/tin-nhan/phong-chat/" + id + "/page", null, owner);
        var item = json.readTree(read.body()).get("items").get(0);
        assertThat(item.get("loaiTinNhan").asText()).isEqualTo("LOCATION");
        assertThat(item.get("viDo").asDouble()).isEqualTo(1.25);
        assertThat(item.get("kinhDo").asDouble()).isEqualTo(2.5);
    }

    @Test void actualHttpChatPagesAreBoundedExclusiveAndPermissionChecked() throws Exception {
        var request = new TaoPhongChatRequest(); request.setSanPhamId(product.getId());
        long room = authenticated(firstBuyer, () -> roomService.taoHoacLayPhongChat(request).getId());
        jdbc.update("INSERT INTO tin_nhan (phong_chat_id,nguoi_gui_id,loai_tin_nhan,noi_dung,thoi_gian_gui) "
                + "SELECT ?,?,'TEXT','Synthetic ' || n,CURRENT_TIMESTAMP FROM generate_series(1,120) n", room, firstBuyer.getId());
        String token = login(firstBuyer), outsider = login(secondBuyer);
        String path = "/api/tin-nhan/phong-chat/" + room;
        var latest = request("GET", path + "/page?size=50", null, token);
        assertThat(latest.statusCode()).isEqualTo(200);
        var page = json.readTree(latest.body());
        assertThat(page.get("items").size()).isEqualTo(50); assertThat(page.get("hasMore").asBoolean()).isTrue();
        long oldest = page.get("oldestId").asLong(), newest = page.get("newestId").asLong();
        var older = json.readTree(request("GET", path + "/page?size=50&beforeId=" + oldest, null, token).body());
        assertThat(older.get("items").size()).isEqualTo(50); assertThat(older.get("newestId").asLong()).isLessThan(oldest);
        var oldestPage = json.readTree(request("GET", path + "/page?beforeId=" + older.get("oldestId").asLong(), null, token).body());
        assertThat(oldestPage.get("items").size()).isEqualTo(20); assertThat(oldestPage.get("hasMore").asBoolean()).isFalse();
        assertThat(json.readTree(request("GET", path + "/page?afterId=" + newest, null, token).body()).get("items").size()).isZero();
        var legacy = request("GET", path, null, token);
        assertThat(json.readTree(legacy.body()).size()).isEqualTo(50);
        assertThat(legacy.headers().firstValue("X-Chat-History-Limit")).contains("50");
        assertThat(request("GET", path + "/page?afterId=0", null, outsider).statusCode()).isEqualTo(403);
        assertThat(request("GET", path + "/page?size=101", null, token).statusCode()).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pg_indexes WHERE indexname='ix_tin_nhan_room_id'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT i.indisvalid FROM pg_index i JOIN pg_class c ON c.oid=i.indexrelid WHERE c.relname='ix_tin_nhan_room_id'", Boolean.class)).isTrue();
    }

    @Test void roomLockHoldsAllocationUntilCommitSoForwardPollingCannotSkipAnEarlierMessage() throws Exception {
        var create = new TaoPhongChatRequest(); create.setSanPhamId(product.getId());
        long room = authenticated(firstBuyer, () -> roomService.taoHoacLayPhongChat(create).getId());
        var firstAllocated = new CountDownLatch(1); var release = new CountDownLatch(1);
        var firstPid = new java.util.concurrent.atomic.AtomicInteger();
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        var body = new com.campus.share.dto.GuiTinNhanRequest(); body.setPhongChatId(room); body.setNoiDung("First transaction");
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> authenticated(firstBuyer, () -> tx.execute(status -> {
                firstPid.set(jdbc.queryForObject("SELECT pg_backend_pid()", Integer.class));
                var message = messageService.guiTinNhan(body); firstAllocated.countDown();
                try { if (!release.await(8, TimeUnit.SECONDS)) throw new IllegalStateException("Test release timeout"); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); throw new IllegalStateException(interrupted); }
                return message.getId();
            })));
            assertThat(firstAllocated.await(5, TimeUnit.SECONDS)).isTrue();
            var second = executor.submit(() -> authenticated(seller, () -> messageService.guiTinNhan(body).getId()));
            try {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
                int blocked;
                do {
                    blocked = jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE ? = ANY(pg_blocking_pids(pid))", Integer.class, firstPid.get());
                    if (blocked == 0) Thread.sleep(20);
                } while (blocked == 0 && System.nanoTime() < deadline);
                assertThat(blocked).isPositive(); assertThat(second.isDone()).isFalse();
                assertThat(authenticated(firstBuyer, () -> messageService.layTrang(room, 1, null, 0L).items())).isEmpty();
            } finally { release.countDown(); }
            long earlier = first.get(5, TimeUnit.SECONDS), later = second.get(5, TimeUnit.SECONDS);
            assertThat(later).isGreaterThan(earlier);
            var page = authenticated(firstBuyer, () -> messageService.layTrang(room, 1, null, 0L));
            assertThat(page.items()).extracting("id").containsExactly(earlier); assertThat(page.hasMore()).isTrue();
            assertThat(authenticated(firstBuyer, () -> messageService.layTrang(room, 1, null, earlier).items()))
                    .extracting("id").containsExactly(later);
        } finally { release.countDown(); }
    }

    private String login(NguoiDung user) throws Exception {
        String body = "{\"taiKhoan\":\"" + user.getTaiKhoan() + "\",\"matKhau\":\"Synthetic-test-only-password-789\"}";
        var response = request("POST", "/api/auth/login", body, null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(json.readTree(response.body()).has("token")).isFalse();
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("CAMPUS_SESSION="))
                .findFirst().orElseThrow().split(";", 2)[0];
    }

    private HttpResponse<String> request(String method, String path, String body, String token) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(10));
        String cookies = token == null ? "" : token;
        if (!List.of("GET", "HEAD", "OPTIONS").contains(method)) {
            var csrf = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/auth/csrf"))
                    .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            String value = json.readTree(csrf.body()).get("token").asText();
            cookies += (cookies.isEmpty() ? "" : "; ") + "XSRF-TOKEN=" + value;
            builder.header("X-XSRF-TOKEN", value);
        }
        if (!cookies.isEmpty()) builder.header("Cookie", cookies);
        if (body != null) builder.header("Content-Type", "application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void failedTransactionInsertRollsBackProductStatus() throws Exception {
        // Trigger exists only in the guarded disposable database and matches this fixture ID.
        jdbc.execute("CREATE FUNCTION test_nfr_fail_insert() RETURNS trigger LANGUAGE plpgsql AS $$ "
                + "BEGIN RAISE EXCEPTION 'synthetic integration failure'; END; $$");
        try {
            jdbc.execute("CREATE TRIGGER test_nfr_fail_insert BEFORE INSERT ON giao_dich FOR EACH ROW "
                    + "WHEN (NEW.san_pham_id = " + product.getId() + ") EXECUTE FUNCTION test_nfr_fail_insert()");
            assertThatThrownBy(() -> authenticated(firstBuyer,
                    () -> transactionService.taoGiaoDich(product.getId())))
                    .isInstanceOf(RuntimeException.class);
            assertThat(products.findById(product.getId()).orElseThrow().getTrangThai())
                    .isEqualTo(SanPhamService.TRANG_THAI_AVAILABLE);
            assertThat(transactions.findByNguoiMuaIdOrderByIdDesc(firstBuyer.getId())).isEmpty();
        } finally {
            jdbc.execute("DROP TRIGGER IF EXISTS test_nfr_fail_insert ON giao_dich");
            jdbc.execute("DROP FUNCTION IF EXISTS test_nfr_fail_insert()");
        }
    }

    private <T> T authenticated(NguoiDung user, Callable<T> action) throws Exception {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(user.getTaiKhoan(), null, List.of()));
        SecurityContextHolder.setContext(context);
        try { return action.call(); }
        finally { SecurityContextHolder.clearContext(); }
    }

    private <T> List<T> concurrent(Callable<T> first, Callable<T> second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2); var start = new CountDownLatch(1);
        try {
            Callable<T> a = () -> { ready.countDown(); start.await(); return first.call(); };
            Callable<T> b = () -> { ready.countDown(); start.await(); return second.call(); };
            Future<T> left = pool.submit(a); Future<T> right = pool.submit(b);
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); start.countDown();
            return List.of(left.get(30, TimeUnit.SECONDS), right.get(30, TimeUnit.SECONDS));
        } finally {
            start.countDown(); pool.shutdownNow();
            if (!pool.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Integration workers did not stop; do not reuse the disposable database");
            }
        }
    }
}
