package com.motokredit.bap.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.bap.domain.BapModelFolder;
import com.motokredit.bap.domain.BapModelState;
import com.motokredit.bap.repo.BapModelTrainFileRepository;
import com.motokredit.bap.service.FotoModelService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/setting/model-ai-foto")
public class ModelAiFotoController {

  private final FotoModelService service;
  private final BapModelTrainFileRepository trainFileRepository;

  public ModelAiFotoController(FotoModelService service, BapModelTrainFileRepository trainFileRepository) {
    this.service = service;
    this.trainFileRepository = trainFileRepository;
  }

  @GetMapping
  public ResponseEntity<Page> get(@AuthenticationPrincipal AppUserDetails principal) {
    BapModelState state = service.state();
    List<FolderItem> folders = new ArrayList<>();
    for (BapModelFolder folder : service.folders(principal.getUser())) {
      int count = (int) trainFileRepository.countByFolderId(folder.getId());
      folders.add(new FolderItem(folder.getId(), folder.getLabel(), folder.isIkutCetak(), count));
    }
    return ResponseEntity.ok(
        new Page(
            state.getModelVersion(),
            state.getTrainStatus(),
            state.getTrainError(),
            state.getCekIntervalMenit(),
            state.getCekHariKerja(),
            service.trainDiizinkan(),
            folders));
  }

  @PostMapping("/folders")
  public ResponseEntity<FolderItem> addFolder(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody LabelBody body) {
    BapModelFolder folder = service.addFolder(principal.getUser(), body.label());
    return ResponseEntity.ok(new FolderItem(folder.getId(), folder.getLabel(), folder.isIkutCetak(), 0));
  }

  @PatchMapping("/folders/{id}")
  public ResponseEntity<FolderItem> cetak(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody CetakBody body) {
    BapModelFolder folder = service.setIkutCetak(principal.getUser(), id, body.ikutCetak());
    int count = (int) trainFileRepository.countByFolderId(folder.getId());
    return ResponseEntity.ok(new FolderItem(folder.getId(), folder.getLabel(), folder.isIkutCetak(), count));
  }

  @DeleteMapping("/folders/{id}")
  public ResponseEntity<Void> deleteFolder(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    service.deleteFolder(principal.getUser(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping(value = "/folders/{id}/files", consumes = "multipart/form-data")
  public ResponseEntity<Void> upload(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestPart("file") MultipartFile file) {
    service.addTrainFile(principal.getUser(), id, file);
    return ResponseEntity.ok().build();
  }

  @GetMapping("/jadwal")
  public ResponseEntity<JadwalBody> getJadwal(@AuthenticationPrincipal AppUserDetails principal) {
    BapModelState state = service.jadwal(principal.getUser());
    return ResponseEntity.ok(new JadwalBody(state.getCekIntervalMenit(), state.getCekHariKerja()));
  }

  @PutMapping("/jadwal")
  public ResponseEntity<JadwalBody> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody JadwalBody body) {
    service.updateJadwal(principal.getUser(), body.intervalMenit(), body.hariKerja());
    return getJadwal(principal);
  }

  @PostMapping("/train")
  public ResponseEntity<Void> train(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody TrainBody body) {
    service.requestTrain(principal.getUser(), body.source(), body.lookbackHariKerja());
    return ResponseEntity.accepted().build();
  }

  public record LabelBody(String label) {}

  public record CetakBody(boolean ikutCetak) {}

  public record JadwalBody(int intervalMenit, int hariKerja) {}

  public record TrainBody(String source, Integer lookbackHariKerja) {}

  public record FolderItem(long id, String label, boolean ikutCetak, int jumlahGambar) {}

  public record Page(
      int modelVersion,
      String trainStatus,
      String trainError,
      int cekIntervalMenit,
      int cekHariKerja,
      boolean trainDiizinkan,
      List<FolderItem> folders) {}
}
