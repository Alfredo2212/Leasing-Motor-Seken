package com.motokredit.bap.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.bap.domain.BapModelFolder;
import com.motokredit.bap.domain.BapModelState;
import com.motokredit.bap.domain.BapModelTrainFile;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapModelFolderRepository;
import com.motokredit.bap.repo.BapModelStateRepository;
import com.motokredit.bap.repo.BapModelTrainFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.bap.service.FotoPythonRunner.ImageRef;
import com.motokredit.bap.service.FotoPythonRunner.Prediction;
import com.motokredit.bap.service.FotoPythonRunner.Sample;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.edge.sync.EdgeSyncJobType;
import com.motokredit.edge.sync.EdgeSyncWorker;
import com.motokredit.edge.sync.FotoBatchClassifier;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.parameter.service.ParameterService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FotoModelService implements FotoBatchClassifier {

  static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
  static final int CAP = 500;
  static final int MIN_PER_FOLDER = 5;
  public static final String MSG_CLOSED =
      "Training Model AI hanya boleh setelah EOD dan sebelum SOD (hari CLOSED).";
  public static final String MSG_Z =
      "Lookback latih (Z) harus berbeda dari jendela cek ulang (Y).";
  public static final String MSG_MIN =
      "Train butuh minimal 2 folder dan 5 gambar pada tiap folder yang ikut.";

  private static final Logger log = LoggerFactory.getLogger(FotoModelService.class);

  private final BapModelStateRepository stateRepository;
  private final BapModelFolderRepository folderRepository;
  private final BapModelTrainFileRepository trainFileRepository;
  private final BapFotoFileRepository fotoFileRepository;
  private final BapFotoAgunanRepository paketRepository;
  private final BapRecordRepository bapRepository;
  private final ParameterService parameterService;
  private final SystemDateService systemDateService;
  private final MenuAccessService menuAccessService;
  private final FotoPythonRunner runner;
  private final EdgeSyncWorker worker;
  private final TransactionTemplate tx;
  private final Path storageRoot;

  public FotoModelService(
      BapModelStateRepository stateRepository,
      BapModelFolderRepository folderRepository,
      BapModelTrainFileRepository trainFileRepository,
      BapFotoFileRepository fotoFileRepository,
      BapFotoAgunanRepository paketRepository,
      BapRecordRepository bapRepository,
      ParameterService parameterService,
      SystemDateService systemDateService,
      MenuAccessService menuAccessService,
      FotoPythonRunner runner,
      @Lazy EdgeSyncWorker worker,
      PlatformTransactionManager transactionManager,
      FileStorageProperties properties) {
    this.stateRepository = stateRepository;
    this.folderRepository = folderRepository;
    this.trainFileRepository = trainFileRepository;
    this.fotoFileRepository = fotoFileRepository;
    this.paketRepository = paketRepository;
    this.bapRepository = bapRepository;
    this.parameterService = parameterService;
    this.systemDateService = systemDateService;
    this.menuAccessService = menuAccessService;
    this.runner = runner;
    this.worker = worker;
    this.tx = new TransactionTemplate(transactionManager);
    this.storageRoot = Path.of(properties.getFileStoragePathBap()).toAbsolutePath().normalize();
  }

  public BapModelState state() {
    return stateRepository
        .findById(BapModelState.SINGLETON_ID)
        .orElseThrow(
            () -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Status Model AI belum ada."));
  }

  public List<BapModelFolder> folders(UserAccount actor) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    return folderRepository.findAllByOrderByLabelAsc();
  }

  public BapModelFolder addFolder(UserAccount actor, String label) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    String name = FotoAgunanService.normalizeFolder(label);
    if (BapFotoAgunan.FOLDER_MENTAH.equalsIgnoreCase(name)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama folder Mentah dipakai sistem.");
    }
    if (folderRepository.findByLabelIgnoreCase(name).isPresent()) {
      throw new ApiException(HttpStatus.CONFLICT, "Folder itu sudah ada.");
    }
    return folderRepository.save(new BapModelFolder(name));
  }

  public BapModelFolder setIkutCetak(UserAccount actor, long folderId, boolean ikutCetak) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    BapModelFolder folder = requireFolder(folderId);
    folder.setIkutCetak(ikutCetak);
    return folderRepository.save(folder);
  }

  public void deleteFolder(UserAccount actor, long folderId) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    requireFolder(folderId);
    folderRepository.deleteById(folderId);
  }

  public void addTrainFile(UserAccount actor, long folderId, MultipartFile upload) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    requireFolder(folderId);
    if (upload == null || upload.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "File foto kosong.");
    }
    byte[] bytes;
    try {
      bytes = upload.getBytes();
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Foto tidak bisa dibaca.");
    }
    if (bytes.length > FotoAgunanService.MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, FotoAgunanService.MSG_UKURAN);
    }
    boolean png = bytes.length >= 4 && (bytes[0] & 0xFF) == 0x89;
    boolean jpeg =
        bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
    if (!png && !jpeg) {
      throw new ApiException(HttpStatus.BAD_REQUEST, FotoAgunanService.MSG_JENIS);
    }
    String relative = "model-train/" + folderId + "/" + UUID.randomUUID() + (png ? ".png" : ".jpg");
    Path target = storageRoot.resolve(relative).normalize();
    try {
      Files.createDirectories(target.getParent());
      Files.write(target, bytes);
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto latih.");
    }
    String name = upload.getOriginalFilename() == null ? "latih" : upload.getOriginalFilename();
    trainFileRepository.save(
        new BapModelTrainFile(
            folderId, name, com.motokredit.edge.sync.EdgeBapChecksum.sha256(bytes), bytes.length, relative));
  }

  public BapModelState jadwal(UserAccount actor) {
    menuAccessService.requireAnyMenu(
        actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN, MenuCodes.SETTING_JADWAL_OTOMATISASI);
    return state();
  }

  public BapModelState updateJadwal(UserAccount actor, int intervalMenit, int hariKerja) {
    menuAccessService.requireAnyMenu(
        actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN, MenuCodes.SETTING_JADWAL_OTOMATISASI);
    if (intervalMenit < 1 || intervalMenit > 1440 || hariKerja < 1 || hariKerja > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Interval atau jendela hari kerja tidak valid.");
    }
    BapModelState state = state();
    state.setCekIntervalMenit(intervalMenit);
    state.setCekHariKerja(hariKerja);
    return stateRepository.save(state);
  }

  public void requestTrain(UserAccount actor, String source, Integer lookback) {
    menuAccessService.requireMenu(actor, MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN);
    if (systemDateService.isEodBusy() || systemDateService.isOpen()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_CLOSED);
    }
    if (!"MODEL".equals(source) && !"FOTO".equals(source) && !"KEDUANYA".equals(source)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Sumber Train tidak dikenal.");
    }
    BapModelState state = state();
    if (BapModelState.RUNNING.equals(state.getTrainStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Training Model AI sedang berjalan.");
    }
    boolean foto = usesFoto(source);
    if (foto && lookback == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Lookback hari kerja (Z) wajib diisi jika sumber menyertakan Foto Agunan.");
    }
    if (foto && lookback == state.getCekHariKerja()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_Z);
    }
    try {
      collect(source, lookback);
    } catch (IllegalStateException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
    state.setTrainStatus(BapModelState.RUNNING);
    state.setTrainSource(source);
    state.setTrainLookback(lookback);
    state.setTrainStart(Instant.now());
    state.setTrainFinish(null);
    state.setTrainError(null);
    stateRepository.save(state);
    if (!worker.enqueueFoto(EdgeSyncJobType.FOTO_TRAIN)) {
      state.setTrainStatus(BapModelState.IDLE);
      stateRepository.save(state);
      throw new ApiException(HttpStatus.CONFLICT, "Antrean worker sedang penuh. Coba lagi setelah pekerjaan selesai.");
    }
  }

  public void runTrainJob() {
    BapModelState state = state();
    try {
      List<Sample> samples = tx.execute(status -> collect(state.getTrainSource(), state.getTrainLookback()));
      Path model = storageRoot.resolve("model/next.pt").normalize();
      Files.createDirectories(model.getParent());
      runner.train(samples, model);
      Path current = storageRoot.resolve("model/current.pt").normalize();
      Files.move(model, current, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      tx.executeWithoutResult(
          status -> {
            BapModelState row = state();
            Instant finish = Instant.now();
            row.setModelVersion(row.getModelVersion() + 1);
            row.setModelRelativePath("model/current.pt");
            row.setTrainStatus(BapModelState.IDLE);
            row.setTrainFinish(finish);
            row.setTrainError(null);
            stateRepository.save(row);
          });
      worker.enqueueFoto(EdgeSyncJobType.FOTO_BACKLOG);
    } catch (Exception ex) {
      log.warn("Train Model AI gagal: {}", ex.getMessage());
      tx.executeWithoutResult(
          status -> {
            BapModelState row = state();
            row.setTrainStatus(BapModelState.FAILED);
            row.setTrainFinish(Instant.now());
            String message = ex.getMessage() == null ? "Train gagal." : ex.getMessage();
            row.setTrainError(message.length() > 500 ? message.substring(0, 500) : message);
            stateRepository.save(row);
          });
    }
  }

  public void runBacklogJob() {
    BapModelState state = state();
    if (state.getModelVersion() <= 0 || state.getTrainStart() == null || state.getTrainFinish() == null) {
      return;
    }
    List<BapRecord> rows =
        bapRepository.findBySubmittedAtGreaterThanEqualAndSubmittedAtLessThanEqual(
            state.getTrainStart(), state.getTrainFinish());
    for (BapRecord row : rows) {
      BapFotoAgunan paket = paketRepository.findById(row.getId()).orElse(null);
      if (paket == null
          || !BapFotoAgunan.MENTAH.equals(paket.getKlasifikasi())
          || !inTrainWindow(row.getSubmittedAt(), state.getTrainStart(), state.getTrainFinish())) {
        continue;
      }
      classify(row.getId(), false);
    }
  }

  public boolean cekUlangDue() {
    BapModelState state = state();
    if (state.getModelVersion() <= 0) {
      return false;
    }
    if (state.getLastCekAt() == null) {
      return true;
    }
    return Instant.now().isAfter(state.getLastCekAt().plusSeconds(state.getCekIntervalMenit() * 60L));
  }

  public void runCekUlangJob() {
    tx.executeWithoutResult(
        status -> {
          BapModelState row = state();
          row.setLastCekAt(Instant.now());
          stateRepository.save(row);
        });
    if (state().getModelVersion() <= 0 || BapModelState.RUNNING.equals(state().getTrainStatus())) {
      return;
    }
    Instant from = workingCutoff(state().getCekHariKerja());
    for (BapFotoAgunan paket : paketRepository.findByKlasifikasiAndAktifTrue(BapFotoAgunan.MENTAH)) {
      BapRecord row = bapRepository.findById(paket.getBapId()).orElse(null);
      if (row == null || row.getSubmittedAt().isBefore(from)) {
        continue;
      }
      classify(paket.getBapId(), true);
    }
  }

  @Override
  public void onBatchArrived(Long bapId) {
    if (bapId == null) {
      return;
    }
    BapModelState state = state();
    if (state.getModelVersion() <= 0 || BapModelState.RUNNING.equals(state.getTrainStatus())) {
      return;
    }
    classify(bapId, false);
  }

  public boolean trainDiizinkan() {
    return !systemDateService.isEodBusy() && !systemDateService.isOpen();
  }

  public boolean modelAktif() {
    BapModelState row = stateRepository.findById(BapModelState.SINGLETON_ID).orElse(null);
    return row != null && row.getModelVersion() > 0;
  }

  public List<String> cetakLabels() {
    BapModelState state = stateRepository.findById(BapModelState.SINGLETON_ID).orElse(null);
    if (state == null || state.getModelVersion() <= 0) {
      return List.of();
    }
    List<String> labels = new ArrayList<>();
    for (BapModelFolder folder : folderRepository.findAllByOrderByLabelAsc()) {
      if (folder.isIkutCetak()) {
        labels.add(folder.getLabel());
      }
    }
    return labels;
  }

  static void applyCekUlang(BapFotoAgunan paket, boolean sukses) {
    if (!BapFotoAgunan.MENTAH.equals(paket.getKlasifikasi())) {
      return;
    }
    if (sukses) {
      paket.setKlasifikasi(BapFotoAgunan.FINAL);
      return;
    }
    paket.setCekUlangUpaya(paket.getCekUlangUpaya() + 1);
    if (paket.getCekUlangUpaya() >= 3) {
      paket.setKlasifikasi(BapFotoAgunan.FINAL);
    }
  }

  static boolean inTrainWindow(Instant submitted, Instant start, Instant finish) {
    return submitted != null
        && start != null
        && finish != null
        && !submitted.isBefore(start)
        && !submitted.isAfter(finish);
  }

  static List<BapFotoFile> capEligible(List<BapFotoFile> newestFirst) {
    Map<String, Integer> counts = new HashMap<>();
    List<BapFotoFile> kept = new ArrayList<>();
    for (BapFotoFile file : newestFirst) {
      if (file.isHardOverride() || BapFotoAgunan.FOLDER_MENTAH.equalsIgnoreCase(file.getFolderLabel())) {
        continue;
      }
      int seen = counts.merge(file.getFolderLabel(), 1, Integer::sum);
      if (seen <= CAP) {
        kept.add(file);
      }
    }
    return kept;
  }

  private void classify(long bapId, boolean cekUlang) {
    try {
      Prepared prepared =
          tx.execute(
              status -> {
                BapModelState state = state();
                if (state.getModelRelativePath() == null) {
                  return null;
                }
                BapFotoAgunan paket = paketRepository.findById(bapId).orElse(null);
                if (paket == null || !BapFotoAgunan.MENTAH.equals(paket.getKlasifikasi())) {
                  return null;
                }
                List<ImageRef> refs = new ArrayList<>();
                for (BapFotoFile file : fotoFileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId)) {
                  if (!file.isHardOverride()) {
                    refs.add(
                        new ImageRef(
                            file.getId(), storageRoot.resolve(file.getRelativePath()).toString()));
                  }
                }
                return new Prepared(state.getModelRelativePath(), refs);
              });
      if (prepared == null) {
        return;
      }
      List<Prediction> predictions = List.of();
      boolean engineFailed = false;
      if (!prepared.refs.isEmpty()) {
        try {
          predictions =
              runner.predict(storageRoot.resolve(prepared.modelPath).normalize(), prepared.refs);
        } catch (RuntimeException ex) {
          engineFailed = true;
          log.warn("Klasifikasi paket {} gagal: {}", bapId, ex.getMessage());
        }
      }
      List<Prediction> found = predictions;
      boolean failed = engineFailed;
      tx.executeWithoutResult(
          status -> {
            BapFotoAgunan paket = paketRepository.findById(bapId).orElse(null);
            if (paket == null || !BapFotoAgunan.MENTAH.equals(paket.getKlasifikasi())) {
              return;
            }
            Map<Long, Prediction> byId = new LinkedHashMap<>();
            for (Prediction prediction : found) {
              byId.put(prediction.id(), prediction);
            }
            boolean sukses = !failed && !prepared.refs.isEmpty();
            for (BapFotoFile file : fotoFileRepository.findByBapIdOrderByFolderLabelAscIdAsc(bapId)) {
              if (file.isHardOverride()) {
                continue;
              }
              Prediction prediction = byId.get(file.getId());
              if (prediction == null || prediction.label() == null) {
                sukses = false;
                continue;
              }
              file.setFolderLabel(prediction.label());
              fotoFileRepository.save(file);
            }
            if (cekUlang) {
              applyCekUlang(paket, sukses);
            } else if (sukses) {
              paket.setKlasifikasi(BapFotoAgunan.FINAL);
            }
            paketRepository.save(paket);
          });
    } catch (RuntimeException ex) {
      log.warn("Klasifikasi paket {} gagal: {}", bapId, ex.getMessage());
      if (cekUlang) {
        tx.executeWithoutResult(
            status -> {
              BapFotoAgunan paket = paketRepository.findById(bapId).orElse(null);
              if (paket != null) {
                applyCekUlang(paket, false);
                paketRepository.save(paket);
              }
            });
      }
    }
  }

  private record Prepared(String modelPath, List<ImageRef> refs) {}

  private List<Sample> collect(String source, Integer lookback) {
    BapModelState state = state();
    String use = source == null ? "KEDUANYA" : source;
    Map<String, List<Sample>> grouped = new LinkedHashMap<>();
    if (!"FOTO".equals(use)) {
      for (BapModelFolder folder : folderRepository.findAllByOrderByLabelAsc()) {
        for (BapModelTrainFile file : trainFileRepository.findByFolderIdOrderByIdAsc(folder.getId())) {
          grouped
              .computeIfAbsent(folder.getLabel(), key -> new ArrayList<>())
              .add(new Sample(storageRoot.resolve(file.getRelativePath()).toString(), folder.getLabel()));
        }
      }
    }
    if (!"MODEL".equals(use)) {
      int days = lookback == null ? state.getCekHariKerja() : lookback;
      List<BapFotoFile> capped = capEligible(fotoFileRepository.findTrainCandidates(workingCutoff(days)));
      for (BapFotoFile file : capped) {
        grouped
            .computeIfAbsent(file.getFolderLabel(), key -> new ArrayList<>())
            .add(new Sample(storageRoot.resolve(file.getRelativePath()).toString(), file.getFolderLabel()));
      }
    }
    List<Sample> ready = new ArrayList<>();
    int folders = 0;
    for (List<Sample> samples : grouped.values()) {
      if (samples.size() < MIN_PER_FOLDER) {
        continue;
      }
      folders++;
      ready.addAll(samples);
    }
    if (folders < 2) {
      throw new IllegalStateException(MSG_MIN);
    }
    return ready;
  }

  private Instant workingCutoff(int days) {
    LocalDate cursor = LocalDate.now(ZONE);
    int found = 0;
    int guard = 0;
    while (found < days && guard < 400) {
      guard++;
      if (!parameterService.isLibur(cursor)) {
        found++;
      }
      if (found < days) {
        cursor = cursor.minusDays(1);
      }
    }
    if (found < days) {
      throw new IllegalStateException("Kalender hari kerja tidak cukup untuk jendela yang diminta.");
    }
    return cursor.atStartOfDay(ZONE).toInstant();
  }

  private BapModelFolder requireFolder(long id) {
    return folderRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Folder Model AI tidak ditemukan."));
  }

  private static boolean usesFoto(String source) {
    return "FOTO".equals(source) || "KEDUANYA".equals(source);
  }
}
