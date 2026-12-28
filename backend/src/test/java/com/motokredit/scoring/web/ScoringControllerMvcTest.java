package com.motokredit.scoring.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ApiExceptionHandler;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.service.ScoringParameterService;
import com.motokredit.scoring.service.ScoringPdfService;
import com.motokredit.scoring.service.ScoringPdfService.ScoringPdf;
import com.motokredit.scoring.service.ScoringService;
import com.motokredit.scoring.service.ScoringValidasiException;
import com.motokredit.scoring.web.dto.ScoringDtos.PageResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ScoringControllerMvcTest {

  @Mock private ScoringService scoringService;
  @Mock private ScoringPdfService pdfService;
  @Mock private ScoringParameterService parameterService;

  private MockMvc mockMvc;
  private UserAccount user;
  private Authentication authentication;

  @BeforeEach
  void setUp() {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 7L);
    user.setUsername("analis");
    user.setPasswordHash("hash");
    user.setFullName("Analis");
    user.setAccountStatus(AccountStatus.ACTIVE);
    AppUserDetails principal = new AppUserDetails(user);
    authentication =
        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new ScoringController(scoringService, pdfService),
                new ScoringParameterController(parameterService))
            .setControllerAdvice(new ApiExceptionHandler())
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .build();
  }

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void listMeneruskanFilter() throws Exception {
    when(scoringService.list(
            user, "budi", "FINAL", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), 2, 50))
        .thenReturn(new PageResponse(List.of(), 0, 2, 50));

    mockMvc
        .perform(
            withAuth(
                get("/api/pengajuan/scoring")
                    .param("q", "budi")
                    .param("status", "FINAL")
                    .param("from", "2026-01-01")
                    .param("to", "2026-12-31")
                    .param("page", "2")
                    .param("size", "50")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page").value(2))
        .andExpect(jsonPath("$.size").value(50));
  }

  @Test
  void finalkanDitolakMengembalikanDaftarPesan() throws Exception {
    when(scoringService.finalkan(user, 3L))
        .thenThrow(
            new ScoringValidasiException(
                "Scoring belum dapat difinalkan",
                List.of(
                    ScoringPesan.blocking("dataPemohon.pekerjaan", "Pekerjaan wajib dipilih"),
                    ScoringPesan.blocking("character[0].skala", "Character: skala belum diisi"))));

    mockMvc
        .perform(withAuth(post("/api/pengajuan/scoring/3/final")))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value("Scoring belum dapat difinalkan: Pekerjaan wajib dipilih (+1 pesan lain)"))
        .andExpect(jsonPath("$.pesan.length()").value(2))
        .andExpect(jsonPath("$.pesan[0].severity").value("BLOCKING"))
        .andExpect(jsonPath("$.pesan[0].field").value("dataPemohon.pekerjaan"))
        .andExpect(jsonPath("$.pesan[1].pesan").value("Character: skala belum diisi"));
  }

  @Test
  void ubahScoringFinalDitolakConflict() throws Exception {
    when(scoringService.update(eq(user), eq(4L), any(ScoringInput.class)))
        .thenThrow(
            new ApiException(HttpStatus.CONFLICT, "Scoring sudah final dan tidak dapat diubah"));

    mockMvc
        .perform(
            withAuth(
                put("/api/pengajuan/scoring/4")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"dataPemohon\":{\"namaPemohon\":\"Budi\"}}")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("Scoring sudah final dan tidak dapat diubah"))
        .andExpect(jsonPath("$.pesan").doesNotExist());
  }

  @Test
  void createMembacaBodyScoringInput() throws Exception {
    mockMvc
        .perform(
            withAuth(
                post("/api/pengajuan/scoring")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"dataPemohon\":{\"namaPemohon\":\"Budi\",\"pekerjaan\":\"PENGUSAHA\"},"
                            + "\"konsumsi\":{\"usulanPlafonOverride\":true,\"usulanPlafon\":5000000},"
                            + "\"character\":[{\"skala\":3,\"keterangan\":\"ok\"}]}")))
        .andExpect(status().isOk());

    ArgumentCaptor<ScoringInput> captor = ArgumentCaptor.forClass(ScoringInput.class);
    verify(scoringService).create(eq(user), captor.capture());
    ScoringInput in = captor.getValue();
    assertEquals("Budi", in.dataPemohon().namaPemohon());
    assertTrue(in.konsumsi().usulanPlafonOverride());
    assertEquals(3, in.character().get(0).skala());
  }

  @Test
  void hapusMengembalikanNoContent() throws Exception {
    mockMvc
        .perform(withAuth(delete("/api/pengajuan/scoring/5")))
        .andExpect(status().isNoContent());
    verify(scoringService).delete(user, 5L);
  }

  @Test
  void hitungTanpaIdMemakaiParameterSaatIni() throws Exception {
    mockMvc
        .perform(
            withAuth(
                post("/api/pengajuan/scoring/hitung")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}")))
        .andExpect(status().isOk());
    verify(scoringService).hitung(eq(user), any(ScoringInput.class), isNull());
  }

  @Test
  void hitungDenganIdMeneruskanId() throws Exception {
    mockMvc
        .perform(
            withAuth(
                post("/api/pengajuan/scoring/hitung")
                    .param("id", "12")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}")))
        .andExpect(status().isOk());
    verify(scoringService).hitung(eq(user), any(ScoringInput.class), eq(12L));
  }

  @Test
  void pdfDikirimInlineDenganNamaFile() throws Exception {
    byte[] isi = "%PDF-1.4 contoh".getBytes(StandardCharsets.US_ASCII);
    when(pdfService.pdf(user, 8L, "rekap-5c"))
        .thenReturn(new ScoringPdf("Scoring-0001-SCR-2026-rekap-5c.pdf", isi));

    mockMvc
        .perform(withAuth(get("/api/pengajuan/scoring/8/pdf/rekap-5c")))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.APPLICATION_PDF))
        .andExpect(
            header()
                .string(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "inline; filename=\"Scoring-0001-SCR-2026-rekap-5c.pdf\""))
        .andExpect(content().bytes(isi));
  }

  @Test
  void pdfScoringDraftDitolak() throws Exception {
    when(pdfService.pdf(user, 9L, "konsumsi"))
        .thenThrow(new ApiException(HttpStatus.CONFLICT, "Scoring harus final sebelum dicetak"));

    mockMvc
        .perform(withAuth(get("/api/pengajuan/scoring/9/pdf/konsumsi")))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("Scoring harus final sebelum dicetak"));
  }

  @Test
  void simpanParameterTanpaMenuMasterDitolak() throws Exception {
    when(parameterService.update(eq(user), any()))
        .thenThrow(
            new ApiException(
                HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu Master / Parameter Scoring"));

    mockMvc
        .perform(
            withAuth(
                put("/api/master/scoring-parameter")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}")))
        .andExpect(status().isForbidden())
        .andExpect(
            jsonPath("$.message")
                .value("Anda tidak memiliki akses menu Master / Parameter Scoring"));
    verifyNoInteractions(scoringService);
  }

  private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder builder) {
    return builder.with(signedIn());
  }

  private RequestPostProcessor signedIn() {
    return request -> {
      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authentication);
      SecurityContextHolder.setContext(context);
      return request;
    };
  }
}
