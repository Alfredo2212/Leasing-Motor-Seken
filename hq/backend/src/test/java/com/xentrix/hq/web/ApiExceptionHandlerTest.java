package com.xentrix.hq.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {

  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new SampleController())
          .setControllerAdvice(new ApiExceptionHandler())
          .build();

  @Test
  void keepsResponseStatusExceptionMessage() throws Exception {
    mvc.perform(get("/auth"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Belum login atau sesi berakhir."));
  }

  @Test
  void hidesUnexpectedErrorDetails() throws Exception {
    mvc.perform(get("/boom"))
        .andExpect(status().isInternalServerError())
        .andExpect(
            jsonPath("$.message").value("Terjadi kesalahan pada server. Silakan coba lagi."));
  }

  @Test
  void keepsClientErrorStatus() throws Exception {
    mvc.perform(get("/param").param("id", "abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Parameter permintaan tidak valid."));
    mvc.perform(get("/param"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Permintaan tidak valid."));
    mvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Format data permintaan tidak valid."));
    mvc.perform(post("/boom"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.message").value("Metode permintaan tidak didukung."));
  }

  @RestController
  static class SampleController {
    @GetMapping("/auth")
    String auth() {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir.");
    }

    @GetMapping("/boom")
    String boom() {
      throw new IllegalStateException("detail internal");
    }

    @GetMapping("/param")
    String param(@RequestParam("id") Long id) {
      return String.valueOf(id);
    }

    @PostMapping("/body")
    String body(@RequestBody Map<String, String> body) {
      return "ok";
    }
  }
}
