package com.jian.community.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import com.jian.community.domain.model.User;
import com.jian.community.domain.repository.crud.AccessTokenBlacklistRepository;
import com.jian.community.domain.repository.crud.RefreshTokenRepository;
import com.jian.community.domain.repository.crud.UserRepository;
import com.jian.community.global.provider.JwtTokenProvider;
import com.jian.community.presentation.util.RefreshTokenCookieWriter;
import com.redis.testcontainers.RedisContainer;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationIntegrationTest {

    @LocalServerPort
    private Integer port;

    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0.44");
    static RedisContainer redis = new RedisContainer(DockerImageName.parse("redis:8.4.0"));
    @Autowired
    private JwtTokenProvider jwtTokenProvider;


    @BeforeAll
    static void beforeAll() {
        mysql.start();
        redis.start();
    }

    @AfterAll
    static void afterAll() {
        mysql.stop();
        redis.stop();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);

        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", redis::getFirstMappedPort);
    }

    @Value("${jwt.access-token.validity}")
    private long accessTokenValidityMs;

    @Value("${jwt.refresh-token.validity}")
    private long refreshTokenValidityMs;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    AccessTokenBlacklistRepository accessTokenBlacklistRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    RefreshTokenCookieWriter refreshTokenCookieWriter;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = "http://localhost:" + port;
        refreshTokenRepository.clear();
        accessTokenBlacklistRepository.clear();
        userRepository.clear();
    }

    @Nested
    class LoginTest {

        @Test
        void 이메일과_비밀번호가_유효하면_액세스_토큰과_201을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            userRepository.save(user);

            given().contentType(ContentType.JSON)
                    .body("""
                    {"email": "example@gmail.com", "password": "example00!!"}
                    """)
                    .when().post("/tokens")
                    .then().statusCode(201);
        }

        @Test
        void 비밀번호가_틀리면_400을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            userRepository.save(user);

            given().contentType(ContentType.JSON)
                    .body("""
                    {"email": "example@gmail.com", "password": "wrong00!!"}
                    """)
            .when().post("/tokens")
            .then().statusCode(400);
        }

        @Test
        void 이메일이_존재하지_않으면_404을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            userRepository.save(user);

            given().contentType(ContentType.JSON)
                    .body("""
                    {"email": "wrong@gmail.com", "password": "example00!!"}
                    """)
                    .when().post("/tokens")
                    .then().statusCode(404);
        }
    }

    @Nested
    class LogoutTest {

        @Test
        void 액세스_토큰이_유효한_경우_블랙리스트에_등록하고_204를_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            User saved = userRepository.save(user);

            Long userId = saved.getId();
            Instant issuedAt = Instant.now();
            String accessToken = jwtTokenProvider.generateAccessToken(userId, issuedAt);

            given().header("Authorization", "Bearer " + accessToken)
            .when().delete("/tokens")
            .then().statusCode(204);

            assertThat(accessTokenBlacklistRepository.isBlacklisted(accessToken)).isTrue();
        }
    }

    @Nested
    class ReissueTest {

        @Test
        void 리프레시_토큰이_유효한_경우_액세스_토큰과_리프레시_토큰을_재발급하고_201을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            User saved = userRepository.save(user);

            Long userId = saved.getId();
            Instant issuedAt = Instant.now();
            String oldRefreshToken = jwtTokenProvider.generateRefreshToken(userId, issuedAt);
            refreshTokenRepository.save(oldRefreshToken, userId, refreshTokenValidityMs);

            String newAccessToken =
                    given().cookie(refreshTokenCookieWriter.createCookie(oldRefreshToken).toString())
                    .when().post("/tokens/reissue")
                    .then().statusCode(201)
                    .extract().jsonPath().getString("accessToken");

            assertThat(jwtTokenProvider.isInvalidToken(newAccessToken)).isFalse();
            assertThat(refreshTokenRepository.findUserIdByRefreshToken(oldRefreshToken)).isNotPresent();
        }

        @Test
        void 리프레시_토큰이_없는_경우_400을_반환한다() {
            given()
            .when().post("/tokens/reissue")
            .then().statusCode(400);
        }

        @Test
        void 리프레시_토큰이_만료된_경우_400을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            User saved = userRepository.save(user);

            Long userId = saved.getId();
            Instant issuedAt = Instant.now().minusMillis(refreshTokenValidityMs);
            String oldRefreshToken = jwtTokenProvider.generateRefreshToken(userId, issuedAt);
            refreshTokenRepository.save(oldRefreshToken, userId, refreshTokenValidityMs);

            given().cookie(refreshTokenCookieWriter.createCookie(oldRefreshToken).toString())
            .when().post("/tokens/reissue")
            .then().statusCode(400);
        }
    }

    @Nested
    class AccessTokenTest {

        @Test
        void 요청_헤더에_액세스_토큰이_없는_경우_인증이_필요한_API_접근시_401을_반환한다() {
            given()
            .when().get("/users/me")
            .then().statusCode(401);
        }

        @Test
        void 액세스_토큰이_블랙리스트에_등록된_경우_인증이_필요한_API_접근시_401을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            User saved = userRepository.save(user);

            Long userId = saved.getId();
            Instant issuedAt = Instant.now();
            String accessToken = jwtTokenProvider.generateAccessToken(userId, issuedAt);
            accessTokenBlacklistRepository.blacklist(accessToken, accessTokenValidityMs);

            given().header("Authorization", "Bearer " + accessToken)
                    .when().get("/users/me")
                    .then().statusCode(401);
        }

        @Test
        void 액세스_토큰이_만료된_경우_인증이_필요한_API_접근시_401을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            User saved = userRepository.save(user);

            Long userId = saved.getId();
            Instant issuedAt = Instant.now().minusMillis(accessTokenValidityMs);
            String accessToken = jwtTokenProvider.generateAccessToken(userId, issuedAt);

            given().header("Authorization", "Bearer " + accessToken)
                    .when().get("/users/me")
                    .then().statusCode(401);
        }

        @Test
        void 액세스_토큰의_사용자_아이디가_유효하지_않은_경우_인증이_필요한_API_접근시_401을_반환한다() {
            String email = "example@gmail.com";
            String rawPassword = "example00!!";
            User user = User.of(
                    email,
                    passwordEncoder.encode(rawPassword),
                    "예시",
                    "http://localhost:8080/files/images/img.png"
            );
            userRepository.save(user);

            Long userId = -1L;
            Instant issuedAt = Instant.now().minusMillis(accessTokenValidityMs);
            String accessToken = jwtTokenProvider.generateAccessToken(userId, issuedAt);

            given().header("Authorization", "Bearer " + accessToken)
                    .when().get("/users/me")
                    .then().statusCode(401);
        }
    }
}
