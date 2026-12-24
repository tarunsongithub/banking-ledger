package com.example.ledger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LedgerApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    @Transactional
    void createsAndListsAnAccount() throws Exception {
        String accountId=createAccount("Test Checking", "CAD");
        mvc.perform(get("/api/accounts/{id}", accountId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ownerName", is("Test Checking")))
            .andExpect(jsonPath("$.currency", is("CAD")))
            .andExpect(jsonPath("$.balanceCents", is(0)));
        mvc.perform(get("/api/accounts"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id", is(accountId)));
    }

    @Test
    @Transactional
    void depositIsIdempotentAndAppearsInHistory() throws Exception {
        String accountId=createAccount("Deposit Test", "CAD");
        String key="deposit-"+UUID.randomUUID();
        byte[] body=json.writeValueAsBytes(Map.of("accountId", accountId, "amountCents", 12_500));
        mvc.perform(post("/api/deposits").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.replayed", is(false)));
        mvc.perform(post("/api/deposits").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.replayed", is(true)));
        mvc.perform(get("/api/accounts/{id}", accountId)).andExpect(jsonPath("$.balanceCents", is(12_500)));
        mvc.perform(get("/api/accounts/{id}/history", accountId))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].type", is("DEPOSIT")));
    }

    @Test
    @Transactional
    void transferIsIdempotentAndRejectsCurrencyMismatch() throws Exception {
        String source=createAccount("Transfer Source", "CAD");
        String destination=createAccount("Transfer Destination", "CAD");
        String usd=createAccount("USD Account", "USD");
        deposit(source, 5_000, "fund-source-"+UUID.randomUUID());
        String key="transfer-"+UUID.randomUUID();
        byte[] transfer=json.writeValueAsBytes(Map.of("fromAccountId", source, "toAccountId", destination, "amountCents", 1_250));
        mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(transfer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.replayed", is(false)));
        mvc.perform(post("/api/transfers").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(transfer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.replayed", is(true)));
        mvc.perform(get("/api/accounts/{id}", source)).andExpect(jsonPath("$.balanceCents", is(3_750)));
        mvc.perform(get("/api/accounts/{id}", destination)).andExpect(jsonPath("$.balanceCents", is(1_250)));
        byte[] mismatch=json.writeValueAsBytes(Map.of("fromAccountId", source, "toAccountId", usd, "amountCents", 100));
        mvc.perform(post("/api/transfers").header("Idempotency-Key", "currency-"+UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(mismatch))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reconciliation")).andExpect(status().isOk()).andExpect(jsonPath("$.healthy", is(true)));
    }

    @Test
    @Transactional
    void withdrawalIsIdempotentAndRejectsOverspending() throws Exception {
        String accountId=createAccount("Withdrawal Test", "USD");
        deposit(accountId, 1_000, "fund-withdrawal-"+UUID.randomUUID());
        String key="withdrawal-"+UUID.randomUUID();
        byte[] body=json.writeValueAsBytes(Map.of("accountId", accountId, "amountCents", 400));
        mvc.perform(post("/api/withdrawals").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.replayed", is(false)));
        mvc.perform(post("/api/withdrawals").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.replayed", is(true)));
        mvc.perform(get("/api/accounts/{id}", accountId)).andExpect(jsonPath("$.balanceCents", is(600)));
        byte[] tooLarge=json.writeValueAsBytes(Map.of("accountId", accountId, "amountCents", 601));
        mvc.perform(post("/api/withdrawals").header("Idempotency-Key", "too-large-"+UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(tooLarge))
            .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/reconciliation")).andExpect(status().isOk()).andExpect(jsonPath("$.healthy", is(true)));
    }

    @Test
    @Transactional
    void historyCanFilterAndPaginate() throws Exception {
        String accountId=createAccount("History Test", "CAD");
        deposit(accountId, 100, "history-a-"+UUID.randomUUID());
        deposit(accountId, 200, "history-b-"+UUID.randomUUID());
        deposit(accountId, 300, "history-c-"+UUID.randomUUID());
        mvc.perform(get("/api/accounts/{id}/history", accountId).param("type", "deposit").param("page", "0").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalItems", is(3)))
            .andExpect(jsonPath("$.totalPages", is(2)))
            .andExpect(jsonPath("$.items.length()", is(2)))
            .andExpect(jsonPath("$.items[0].type", is("DEPOSIT")));
        mvc.perform(get("/api/accounts/{id}/history", accountId).param("type", "DEPOSIT").param("page", "1").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()", is(1)));
        mvc.perform(get("/api/accounts/{id}/history", accountId).param("type", "CONVERSION"))
            .andExpect(status().isBadRequest());
    }
    private String createAccount(String ownerName, String currency) throws Exception {
        MvcResult result=mvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("ownerName", ownerName, "currency", currency))))
            .andExpect(status().isCreated()).andReturn();
        JsonNode response=json.readTree(result.getResponse().getContentAsByteArray());
        return response.get("id").asText();
    }

    private void deposit(String accountId, long cents, String key) throws Exception {
        mvc.perform(post("/api/deposits").header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("accountId", accountId, "amountCents", cents))))
            .andExpect(status().isCreated());
    }
}

