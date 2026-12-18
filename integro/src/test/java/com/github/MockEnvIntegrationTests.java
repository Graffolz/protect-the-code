package com.github;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import javax.money.Monetary;
import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
class MockEnvIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExchangeRateClient exchangeRateClient;

    @Test
    void createOrder() throws Exception {
        mockMvc.perform(post("/order").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":\"100.0EUR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.amount").value(100.0))
                .andExpect(jsonPath("$.paid").value(false));
    }

    @Test
    @Sql("/unpaid-order.sql")
    void payOrder() throws Exception {
        mockMvc.perform(post("/order/1/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"creditCardNumber\":\"0000000000000000\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(1))
                .andExpect(jsonPath("$.creditCardNumber").value("0000000000000000"));
        mockMvc.perform(get("/order/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paid").value(true));
    }

    @Test
    @Sql("/paid-order.sql")
    void getReceipt() throws Exception {
        when(exchangeRateClient.getExchangeRate(Monetary.getCurrency("EUR"), Monetary.getCurrency("USD")))
                .thenReturn(new BigDecimal("1.15"));
        mockMvc.perform(get("/order/1/receipt").param("currency", "USD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value("115USD"))
                .andExpect(jsonPath("$.date").isNotEmpty())
                .andExpect(jsonPath("$.creditCardNumber").value("0000000000000000"));
    }

    @Test
    @Sql("/unpaid-order.sql")
    void invalidPaymentLeavesOrderUnpaid() throws Exception {
        mockMvc.perform(post("/order/1/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"creditCardNumber\":\"invalid\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/order/1")).andExpect(jsonPath("$.paid").value(false));
    }
}
