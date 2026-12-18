package com.github;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.client.reactive.JdkClientHttpConnector;
import java.net.InetAddress;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ServerIntegrationTests {
    private static final String DEMO = "0000000000000000";
    private static MockWebServer mockWebServer;

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private PaymentRepository paymentRepository;

    private WebTestClient webClient;

    @BeforeAll
    static void setupMockWebServer() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start(InetAddress.getByName("127.0.0.1"), 0);
    }

    @AfterAll
    static void closeServer() throws IOException {
        mockWebServer.shutdown();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("exchange-rate-api.base-url", () -> "http://127.0.0.1:" + mockWebServer.getPort());
    }

    @BeforeEach
    void setUp(@LocalServerPort int port) {
        webClient = WebTestClient.bindToServer(new JdkClientHttpConnector())
                .baseUrl("http://127.0.0.1:" + port).build();
    }

    @Test
    void createOrder() {
        Order order = webClient.post().uri("/order")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"amount\":\"100.0EUR\"}")
                .exchange().expectStatus().isCreated()
                .expectBody(Order.class).returnResult().getResponseBody();
        assertThat(order).isNotNull();
        Order stored = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(stored.getAmount()).isEqualByComparingTo("100.00");
        assertThat(stored.isPaid()).isFalse();
    }

    @Test
    void payOrder() {
        Order order = orderRepository.save(new Order(LocalDateTime.now(), new BigDecimal("100.00"), false));
        String path = "/order/" + order.getId() + "/payment";
        webClient.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new PaymentRequest(DEMO)).exchange().expectStatus().isCreated()
                .expectBody().jsonPath("$.orderId").isEqualTo(order.getId())
                .jsonPath("$.creditCardNumber").isEqualTo(DEMO);
        assertThat(orderRepository.findById(order.getId()).orElseThrow().isPaid()).isTrue();
        assertThat(paymentRepository.findByOrderId(order.getId())).isPresent();
        webClient.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new PaymentRequest(DEMO)).exchange().expectStatus().isEqualTo(405);
    }

    @Test
    void getReceipt() throws InterruptedException {
        Order order = orderRepository.save(new Order(LocalDateTime.now(), new BigDecimal("100.00"), true));
        paymentRepository.save(new Payment(order, DEMO));
        mockWebServer.enqueue(new MockResponse().addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .setBody("{\"result\":\"success\",\"conversion_rate\":1.25}"));
        webClient.get().uri("/order/{id}/receipt?currency=USD", order.getId())
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.amount").isEqualTo("125USD")
                .jsonPath("$.creditCardNumber").isEqualTo(DEMO);
        var request = mockWebServer.takeRequest(3, TimeUnit.SECONDS);
        assertThat(request).isNotNull();
        assertThat(request.getPath()).isEqualTo("/v6/local/pair/EUR/USD");
    }
}
