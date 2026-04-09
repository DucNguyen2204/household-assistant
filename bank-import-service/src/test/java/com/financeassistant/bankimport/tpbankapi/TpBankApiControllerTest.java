package com.financeassistant.bankimport.tpbankapi;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financeassistant.bankimport.config.SecurityConfig;
import com.financeassistant.bankimport.imports.ImportSource;
import com.financeassistant.bankimport.imports.ImportStatus;
import com.financeassistant.bankimport.imports.dto.StatementImportResponse;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigRequest;
import com.financeassistant.bankimport.tpbankapi.dto.TpBankApiConfigResponse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TpBankApiController.class)
@Import(SecurityConfig.class)
class TpBankApiControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private TpBankApiConfigService configService;

    @MockBean
    private TpBankApiImportService importService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID HOUSEHOLD_ID = UUID.randomUUID();
    private static final UUID CONFIG_ID = UUID.randomUUID();

    @Test
    void listConfigsReturnsHouseholdConfigs() throws Exception {
        TpBankApiConfigResponse resp = new TpBankApiConfigResponse(
                CONFIG_ID, HOUSEHOLD_ID, "ACC001", "dev-123", true, null, null);
        when(configService.listForHousehold(HOUSEHOLD_ID)).thenReturn(List.of(resp));

        mvc.perform(get("/api/v1/bank-import/tpbank-api/configs")
                        .header("X-Household-Id", HOUSEHOLD_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].accountNo").value("ACC001"))
                .andExpect(jsonPath("$.data[0].deviceId").value("dev-123"));
    }

    @Test
    void createConfigReturns201() throws Exception {
        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "user", "pass", "dev-123", true);
        TpBankApiConfigResponse resp = new TpBankApiConfigResponse(
                CONFIG_ID, HOUSEHOLD_ID, "ACC001", "dev-123", true, null, null);
        when(configService.create(any(), any(), any())).thenReturn(resp);

        mvc.perform(post("/api/v1/bank-import/tpbank-api/configs")
                        .header("X-User-Id", USER_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accountNo").value("ACC001"));
    }

    @Test
    void createConfigReturns400WhenAccountNoBlank() throws Exception {
        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "", "user", "pass", "dev-123", null);

        mvc.perform(post("/api/v1/bank-import/tpbank-api/configs")
                        .header("X-User-Id", USER_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateConfigEvictsClientAndReturnsUpdated() throws Exception {
        TpBankApiConfigRequest request = new TpBankApiConfigRequest(
                "ACC001", "user", null, "dev-456", true);
        TpBankApiConfigResponse resp = new TpBankApiConfigResponse(
                CONFIG_ID, HOUSEHOLD_ID, "ACC001", "dev-456", true, null, null);
        when(configService.update(eq(HOUSEHOLD_ID), eq(CONFIG_ID), any())).thenReturn(resp);

        mvc.perform(put("/api/v1/bank-import/tpbank-api/configs/{id}", CONFIG_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deviceId").value("dev-456"));

        verify(importService).evictClient(CONFIG_ID);
    }

    @Test
    void deleteConfigEvictsClientAndReturns200() throws Exception {
        mvc.perform(delete("/api/v1/bank-import/tpbank-api/configs/{id}", CONFIG_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID))
                .andExpect(status().isOk());

        verify(importService).evictClient(CONFIG_ID);
        verify(configService).delete(HOUSEHOLD_ID, CONFIG_ID);
    }

    @Test
    void triggerOneReturnsImportResponse() throws Exception {
        StatementImportResponse importResp = new StatementImportResponse(
                UUID.randomUUID(), "ACC001", null, null, null,
                ImportStatus.SUCCESS, ImportSource.TPBANK_API, 5, 5, 0, null);
        when(importService.triggerForConfig(USER_ID, HOUSEHOLD_ID, CONFIG_ID))
                .thenReturn(importResp);

        mvc.perform(post("/api/v1/bank-import/tpbank-api/configs/{id}/trigger", CONFIG_ID)
                        .header("X-User-Id", USER_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.importSource").value("TPBANK_API"))
                .andExpect(jsonPath("$.data.importedCount").value(5));
    }

    @Test
    void triggerAllReturnsListOfImportResponses() throws Exception {
        StatementImportResponse importResp = new StatementImportResponse(
                UUID.randomUUID(), "ACC001", null, null, null,
                ImportStatus.SUCCESS, ImportSource.TPBANK_API, 10, 10, 0, null);
        when(importService.triggerForHousehold(USER_ID, HOUSEHOLD_ID))
                .thenReturn(List.of(importResp));

        mvc.perform(post("/api/v1/bank-import/tpbank-api/trigger")
                        .header("X-User-Id", USER_ID)
                        .header("X-Household-Id", HOUSEHOLD_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].importedCount").value(10));
    }
}
