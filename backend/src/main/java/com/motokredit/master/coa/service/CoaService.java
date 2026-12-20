package com.motokredit.master.coa.service;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.web.dto.CreateCoaRequest;
import com.motokredit.master.coa.web.dto.SuggestChildKodeResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaRequest;
import com.motokredit.master.transaksi.domain.MasterTransaksiCoaMap;
import com.motokredit.master.transaksi.domain.MasterTransaksiMappingCodes;
import com.motokredit.master.transaksi.repo.MasterTransaksiCoaMapRepository;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 6.1.1 — CRUD pohon COA 5 level (blueprint §12.13). Leaf postable = level 5 saja.
 * PHASE 12.1 — flag RAK leaf + binding {@code rak_kode_cabang} (Cabang §3).
 */
@Service
public class CoaService {

  public static final short LEVEL_LEAF = 5;
  public static final short LEVEL_PARENT_PICKER = 4;
  public static final String MSG_COA_KHASANAH_BELUM_DIATUR = "COA Belum diatur";
  public static final String MSG_KHASANAH_TERKUNCI_JURNAL =
      "Centang Khasanah terkunci karena akun sudah pernah dijurnal.";
  public static final String MSG_KHASANAH_HANYA_KAS_KASANAH =
      "COA Khasanah hanya dapat digunakan di Transaksi Kas Kasanah.";

  private final ChartOfAccountRepository repository;
  private final MasterCabangService masterCabangService;
  private final JournalLineRepository journalLineRepository;
  private final MasterTransaksiCoaMapRepository masterTransaksiCoaMapRepository;

  @Autowired
  public CoaService(
      ChartOfAccountRepository repository,
      MasterCabangService masterCabangService,
      JournalLineRepository journalLineRepository,
      MasterTransaksiCoaMapRepository masterTransaksiCoaMapRepository) {
    this.repository = repository;
    this.masterCabangService = masterCabangService;
    this.journalLineRepository = journalLineRepository;
    this.masterTransaksiCoaMapRepository = masterTransaksiCoaMapRepository;
  }

  /** Tes tanpa Spring — RAK binding unit tidak divalidasi ke Master Cabang. */
  public CoaService(ChartOfAccountRepository repository) {
    this(repository, null, null, null);
  }

  /** Tes tanpa Spring dengan dependensi Khasanah (jurnal + mapping Kas Teller). */
  public CoaService(
      ChartOfAccountRepository repository,
      JournalLineRepository journalLineRepository,
      MasterTransaksiCoaMapRepository masterTransaksiCoaMapRepository) {
    this(repository, null, journalLineRepository, masterTransaksiCoaMapRepository);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listRoots() {
    return repository.findByLevelOrderByKodeAsc((short) 1).stream().map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listAll() {
    return repository.findAllByOrderByKodeAsc().stream().map(this::toResponse).toList();
  }

  /**
   * Hanya level 5 aktif (postable) — pohon tunggal global untuk picker Master Transaksi /
   * Master Kredit / Produk (Cabang §15.2 · PHASE 15.15).
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listLeaves() {
    return repository.findByLevelOrderByKodeAsc(LEVEL_LEAF).stream()
        .filter(ChartOfAccount::isAktif)
        .map(this::toResponse)
        .toList();
  }

  /** Induk L4 aktif — picker “bapak” untuk mapping transfer Master Transaksi (legacy). */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listLevel4Parents() {
    return repository.findByLevelOrderByKodeAsc(LEVEL_PARENT_PICKER).stream()
        .filter(ChartOfAccount::isAktif)
        .map(this::toResponse)
        .toList();
  }

  /**
   * Induk header aktif level 2–4 (bukan root L1, bukan leaf L5) — picker Non Tunai Master
   * Transaksi.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listHeaderParentsL2toL4() {
    List<CoaNodeResponse> out = new ArrayList<>();
    for (short level = 2; level <= 4; level++) {
      repository.findByLevelOrderByKodeAsc(level).stream()
          .filter(ChartOfAccount::isAktif)
          .map(this::toResponse)
          .forEach(out::add);
    }
    out.sort(Comparator.comparing(CoaNodeResponse::kode));
    return out;
  }

  /** Anak langsung aktif di bawah induk (untuk dropdown bank di transaksi transfer). */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listChildren(Long parentId) {
    requireCoa(parentId);
    return repository.findByParentIdOrderByKodeAsc(parentId).stream()
        .filter(ChartOfAccount::isAktif)
        .map(this::toResponse)
        .toList();
  }

  /**
   * Anak aktif untuk picker Menu Transaksi — exclude leaf Laba / Rugi (Berjalan & Tahun Lalu) dan
   * leaf Khasanah.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listChildrenForTransaksi(Long parentId) {
    return listChildren(parentId).stream().filter(n -> !isExcludedFromTransaksiPicker(n)).toList();
  }

  /**
   * Semua leaf L5 aktif di bawah ancestor (keturunan, bukan hanya anak langsung) — picker bank
   * Non Tunai. Exclude akun Laba / Rugi (Berjalan & Tahun Lalu) dan leaf Khasanah.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listDescendantLeavesForTransaksi(Long ancestorId) {
    requireCoa(ancestorId);
    Set<Long> treeIds = collectSelfAndDescendantIds(ancestorId);
    return repository.findByLevelOrderByKodeAsc(LEVEL_LEAF).stream()
        .filter(ChartOfAccount::isAktif)
        .filter(c -> treeIds.contains(c.getId()))
        .filter(c -> !c.isCoaLabaRugi() && !c.isCoaLabaRugiTahunLalu() && !c.isKhasanah())
        .map(this::toResponse)
        .toList();
  }

  /**
   * Leaf aktif untuk picker Menu Transaksi — exclude akun Laba / Rugi (Berjalan & Tahun Lalu) dan
   * leaf Khasanah. Kas Kasanah runtime memakai {@link #requireKhasanahLeaf()}, bukan daftar ini.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listLeavesForTransaksi() {
    return listLeaves().stream().filter(n -> !isExcludedFromTransaksiPicker(n)).toList();
  }

  @Transactional(readOnly = true)
  public SuggestChildKodeResponse suggestChildKode(Long parentId) {
    ChartOfAccount parent = requireCoa(parentId);
    if (parent.getLevel() >= LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Leaf (level 5) tidak dapat memiliki anak.");
    }
    String suggested = nextAvailableKode(parent);
    return new SuggestChildKodeResponse(parent.getId(), (short) (parent.getLevel() + 1), suggested);
  }

  @Transactional
  public CoaNodeResponse create(CreateCoaRequest request) {
    ChartOfAccount parent = requireCoa(request.parentId());
    if (parent.getLevel() >= LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Leaf (level 5) tidak dapat memiliki anak.");
    }
    if (!parent.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tidak dapat menambah anak di bawah COA yang nonaktif.");
    }

    short childLevel = (short) (parent.getLevel() + 1);
    String kode =
        request.kode() == null || request.kode().isBlank()
            ? nextAvailableKode(parent)
            : request.kode().trim();

    validateKodeFormat(kode);
    validateKodeUnderParent(parent, kode);

    if (repository.existsByKode(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode COA sudah dipakai: " + kode);
    }

    boolean amor;
    if (parent.isAmortisasi()) {
      amor = true;
    } else if (childLevel == LEVEL_LEAF) {
      amor = parent.isAmortisasi();
    } else if (request.amortisasi() != null) {
      amor = request.amortisasi();
    } else {
      amor = false;
    }

    ChartOfAccount child = new ChartOfAccount();
    child.setKode(kode);
    child.setNama(request.nama().trim());
    child.setKeterangan(blankToNull(request.keterangan()));
    child.setLevel(childLevel);
    child.setParent(parent);
    child.setRootLocked(false);
    child.setAmortisasi(amor);
    child.setCoaLabaRugi(false);
    child.setCoaLabaRugiTahunLalu(false);
    child.setTransaksiSaldoNol(false);
    child.setRak(false);
    child.setKhasanah(false);
    child.setUsedFlag(false);
    child.setAktif(true);
    return toResponse(repository.save(child));
  }

  @Transactional
  public CoaNodeResponse update(Long id, UpdateCoaRequest request) {
    ChartOfAccount coa = requireCoa(id);

    if (coa.isRootLocked()) {
      if (!Objects.equals(coa.getNama(), request.nama().trim())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Nama root COA terkunci dan tidak dapat diubah.");
      }
      if (request.amortisasi() != null && request.amortisasi()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Root COA tidak dapat dicentang Amortisasi.");
      }
      if (request.coaLabaRugi() != null && request.coaLabaRugi()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Root COA tidak dapat dicentang Laba / Rugi Tahun Berjalan.");
      }
      if (request.coaLabaRugiTahunLalu() != null && request.coaLabaRugiTahunLalu()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Root COA tidak dapat dicentang Laba / Rugi Tahun Lalu.");
      }
      if (request.rak() != null && request.rak()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Root COA tidak dapat dicentang RAK.");
      }
      if (request.khasanah() != null && request.khasanah()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Root COA tidak dapat dicentang Khasanah.");
      }
      if (request.transaksiSaldoNol() != null && request.transaksiSaldoNol()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Root COA tidak dapat dicentang Allow Negative Saldo.");
      }
      if (request.aktif() != null && !request.aktif()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Root COA selalu aktif dan tidak dapat dinonaktifkan.");
      }
      coa.setKeterangan(blankToNull(request.keterangan()));
      coa.setAktif(true);
    } else {
      coa.setNama(request.nama().trim());
      coa.setKeterangan(blankToNull(request.keterangan()));

      if (request.amortisasi() != null) {
        if (coa.getLevel() == LEVEL_LEAF) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Flag Amortisasi hanya di parent (level 2–4); leaf mewarisi dari induk.");
        }
        if (coa.getLevel() < 2) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Root COA tidak dapat dicentang Amortisasi.");
        }
        boolean next = request.amortisasi();
        if (coa.isAmortisasi() != next) {
          coa.setAmortisasi(next);
          cascadeAmortisasi(coa, next);
        }
      }

      if (request.khasanah() != null && !request.khasanah()) {
        applyKhasanah(coa, false);
      }
      applyLabaRugiFlagsFromRequest(coa, request);
      applyRakFlagsFromRequest(coa, request);
      applyTransaksiSaldoNolFromRequest(coa, request);
      if (request.khasanah() != null && request.khasanah()) {
        applyKhasanah(coa, true);
      }

      if (request.aktif() != null) {
        applyAktif(coa, request.aktif());
      }
    }
    coa.touchUpdatedAt();
    return toResponse(repository.save(coa));
  }

  @Transactional
  public void delete(Long id) {
    ChartOfAccount coa = requireCoa(id);
    if (coa.isRootLocked()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Root COA terkunci dan tidak dapat dihapus.");
    }
    if (coa.isUsedFlag()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA sudah pernah dipakai, tidak dapat dihapus");
    }
    if (repository.existsByParentId(coa.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Hapus anak terlebih dahulu sebelum menghapus induk.");
    }
    repository.delete(coa);
  }

  /**
   * Leaf mapping Master Kredit / Produk / PPKA / Titipan — sama {@link #requireLeaf} + tolak leaf
   * Khasanah. Runtime Kas Kasanah tidak memakai method ini.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLeafForMapping(Long coaId, String label) {
    ChartOfAccount coa = requireLeaf(coaId, label);
    assertNotKhasanah(coa);
    return coa;
  }

  /** Validasi leaf postable (level 5 + aktif) — dipakai Master Transaksi / Master Kredit. */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLeaf(Long coaId, String label) {
    ChartOfAccount coa = requireCoa(coaId);
    if (coa.getLevel() != LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus leaf level 5.");
    }
    if (!coa.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA " + label + " nonaktif dan tidak dapat dipakai di mapping.");
    }
    return coa;
  }

  /**
   * Leaf untuk Menu Transaksi — sama {@link #requireLeaf} + tolak akun Laba / Rugi (Berjalan &
   * Tahun Lalu) dan leaf Khasanah. Kas Kasanah runtime memakai {@link #requireKhasanahLeaf()}.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLeafForTransaksi(Long coaId, String label) {
    ChartOfAccount coa = requireLeaf(coaId, label);
    assertNotLabaRugiExcluded(coa, label);
    assertNotKhasanah(coa);
    return coa;
  }

  @Transactional(readOnly = true)
  public boolean isCoaLabaRugi(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return repository.findById(coaId).map(ChartOfAccount::isCoaLabaRugi).orElse(false);
  }

  @Transactional(readOnly = true)
  public boolean isCoaLabaRugiTahunLalu(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return repository.findById(coaId).map(ChartOfAccount::isCoaLabaRugiTahunLalu).orElse(false);
  }

  /** True jika leaf adalah Laba / Rugi Tahun Berjalan atau Tahun Lalu (tidak boleh di transaksi). */
  @Transactional(readOnly = true)
  public boolean isLabaRugiExcludedFromTransaksi(Long coaId) {
    return isCoaLabaRugi(coaId) || isCoaLabaRugiTahunLalu(coaId);
  }

  /** Leaf Khasanah tercentang, jika ada. */
  @Transactional(readOnly = true)
  public Optional<ChartOfAccount> findKhasanahLeaf() {
    return repository.findFirstByKhasanahTrue();
  }

  /**
   * Leaf Khasanah tercentang. Jika belum ada, tolak dengan pesan {@link
   * #MSG_COA_KHASANAH_BELUM_DIATUR}.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireKhasanahLeaf() {
    return findKhasanahLeaf()
        .orElseThrow(
            () -> new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_KHASANAH_BELUM_DIATUR));
  }

  @Transactional(readOnly = true)
  public boolean isKhasanahLeaf(Long coaId) {
    if (coaId == null) {
      return false;
    }
    return repository.findById(coaId).map(ChartOfAccount::isKhasanah).orElse(false);
  }

  /**
   * Gate SOD 1 Jan: wajib ada satu leaf aktif bertanda Laba / Rugi Tahun Lalu.
   * Pesan user-facing harus exact (dipakai toast SOD).
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireAktifCoaLabaRugiTahunLalu() {
    return repository
        .findFirstByCoaLabaRugiTahunLaluTrueAndAktifTrue()
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.BAD_REQUEST, "Laba / Rugi Tahun Lalu belum di set di COA"));
  }

  /**
   * Leaf level 5 untuk jurnal sistem (mis. penutupan laba/rugi) — boleh nonaktif selama masih
   * punya saldo GL.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLeafAllowInactive(Long coaId, String label) {
    ChartOfAccount coa = requireCoa(coaId);
    if (coa.getLevel() != LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus leaf level 5.");
    }
    return coa;
  }

  /** Validasi induk L4 aktif — sisi bank mapping transfer Master Transaksi (legacy). */
  @Transactional(readOnly = true)
  public ChartOfAccount requireLevel4Parent(Long coaId, String label) {
    ChartOfAccount coa = requireCoa(coaId);
    if (coa.getLevel() != LEVEL_PARENT_PICKER) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus induk level 4 (bapak).");
    }
    if (!coa.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA " + label + " nonaktif dan tidak dapat dipakai di mapping.");
    }
    return coa;
  }

  /**
   * Validasi induk header aktif level 2–4 — mapping Non Tunai Master Transaksi (bukan root L1,
   * bukan leaf L5).
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireHeaderParentLevel2to4(Long coaId, String label) {
    ChartOfAccount coa = requireCoa(coaId);
    short level = coa.getLevel();
    if (level < 2 || level > 4) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus induk level 2–4.");
    }
    if (!coa.isAktif()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA " + label + " nonaktif dan tidak dapat dipakai di mapping.");
    }
    return coa;
  }

  /** Validasi leaf aktif yang anak langsung dari induk (dropdown bank transfer). */
  @Transactional(readOnly = true)
  public ChartOfAccount requireChildLeafOf(Long parentId, Long childId, String label) {
    if (childId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA " + label + " wajib dipilih.");
    }
    ChartOfAccount child = requireLeafForTransaksi(childId, label);
    Long actualParentId = child.getParent() == null ? null : child.getParent().getId();
    if (!Objects.equals(actualParentId, parentId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA " + label + " harus anak dari induk mapping transfer.");
    }
    return child;
  }

  /**
   * Validasi leaf L5 aktif di bawah ancestor (keturunan apa pun), bukan hanya anak langsung.
   * Ancestor sendiri bukan leaf — ditolak jika leaf di luar pohon atau sama dengan ancestor.
   */
  @Transactional(readOnly = true)
  public ChartOfAccount requireDescendantLeafOf(Long ancestorId, Long leafId, String label) {
    if (leafId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA " + label + " wajib dipilih.");
    }
    ChartOfAccount leaf = requireLeafForTransaksi(leafId, label);
    if (Objects.equals(ancestorId, leafId)
        || !collectSelfAndDescendantIds(ancestorId).contains(leafId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA " + label + " harus turunan dari induk mapping Non Tunai.");
    }
    return leaf;
  }

  /**
   * Kumpulkan id {@code rootId} + semua keturunan (BFS). Return empty jika {@code rootId} null.
   */
  @Transactional(readOnly = true)
  public Set<Long> collectSelfAndDescendantIds(Long rootId) {
    if (rootId == null) {
      return Set.of();
    }
    Set<Long> out = new LinkedHashSet<>();
    Queue<Long> queue = new ArrayDeque<>();
    queue.add(rootId);
    while (!queue.isEmpty()) {
      Long pid = queue.poll();
      if (!out.add(pid)) {
        continue;
      }
      for (ChartOfAccount child : repository.findByParentIdOrderByKodeAsc(pid)) {
        queue.add(child.getId());
      }
    }
    return out;
  }

  /**
   * Phase 6.2.1 — tandai leaf terpakai (satu arah). Dipanggil saat mapping Master Transaksi /
   * Master Kredit disimpan. Hapus COA ditolak jika {@code used_flag}.
   */
  @Transactional
  public void markUsed(Long coaId) {
    if (coaId == null) {
      return;
    }
    ChartOfAccount coa = repository.findById(coaId).orElse(null);
    if (coa != null && !coa.isUsedFlag()) {
      coa.setUsedFlag(true);
      coa.touchUpdatedAt();
      repository.save(coa);
    }
  }

  private void applyAktif(ChartOfAccount coa, boolean nextAktif) {
    if (coa.isAktif() == nextAktif) {
      return;
    }
    if (!nextAktif) {
      if (coa.isUsedFlag()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "COA sudah pernah dipakai, tidak dapat dinonaktifkan.");
      }
      if (anyDescendantUsed(coa.getId())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Ada akun turunan yang sudah terpakai, tidak dapat dinonaktifkan.");
      }
    }
    coa.setAktif(nextAktif);
  }

  /**
   * Terapkan flag Laba / Rugi dari request: clear dulu lalu set, agar swap Berjalan ↔ Tahun Lalu
   * dalam satu save tetap valid. Mutual exclusion dicek terhadap target state.
   */
  private void applyLabaRugiFlagsFromRequest(ChartOfAccount coa, UpdateCoaRequest request) {
    if (request.coaLabaRugi() == null && request.coaLabaRugiTahunLalu() == null) {
      return;
    }
    boolean targetBerjalan =
        request.coaLabaRugi() != null ? request.coaLabaRugi() : coa.isCoaLabaRugi();
    boolean targetTahunLalu =
        request.coaLabaRugiTahunLalu() != null
            ? request.coaLabaRugiTahunLalu()
            : coa.isCoaLabaRugiTahunLalu();
    if (targetBerjalan && targetTahunLalu) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun tidak dapat dicentang Laba / Rugi Tahun Berjalan dan Tahun Lalu sekaligus.");
    }
    if (request.coaLabaRugi() != null && !request.coaLabaRugi()) {
      applyCoaLabaRugi(coa, false);
    }
    if (request.coaLabaRugiTahunLalu() != null && !request.coaLabaRugiTahunLalu()) {
      applyCoaLabaRugiTahunLalu(coa, false);
    }
    if (request.coaLabaRugi() != null && request.coaLabaRugi()) {
      applyCoaLabaRugi(coa, true);
    }
    if (request.coaLabaRugiTahunLalu() != null && request.coaLabaRugiTahunLalu()) {
      applyCoaLabaRugiTahunLalu(coa, true);
    }
  }

  private void applyCoaLabaRugi(ChartOfAccount coa, boolean next) {
    if (coa.getLevel() != LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Flag Laba / Rugi Tahun Berjalan hanya untuk leaf (level 5).");
    }
    if (coa.isCoaLabaRugi() == next) {
      return;
    }
    if (next && coa.isCoaLabaRugiTahunLalu()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun tidak dapat dicentang Laba / Rugi Tahun Berjalan dan Tahun Lalu sekaligus.");
    }
    if (next && coa.isKhasanah()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun Khasanah tidak dapat dicentang Laba / Rugi Tahun Berjalan.");
    }
    if (next && repository.existsByCoaLabaRugiTrueAndIdNot(coa.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Sudah ada akun Laba / Rugi Tahun Berjalan. Hapus centang di akun yang ada terlebih dahulu.");
    }
    coa.setCoaLabaRugi(next);
  }

  private void applyCoaLabaRugiTahunLalu(ChartOfAccount coa, boolean next) {
    if (coa.getLevel() != LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Flag Laba / Rugi Tahun Lalu hanya untuk leaf (level 5).");
    }
    if (coa.isCoaLabaRugiTahunLalu() == next) {
      return;
    }
    if (next && coa.isCoaLabaRugi()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun tidak dapat dicentang Laba / Rugi Tahun Berjalan dan Tahun Lalu sekaligus.");
    }
    if (next && coa.isKhasanah()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun Khasanah tidak dapat dicentang Laba / Rugi Tahun Lalu.");
    }
    if (next && repository.existsByCoaLabaRugiTahunLaluTrueAndIdNot(coa.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Sudah ada akun Laba / Rugi Tahun Lalu. Hapus centang di akun yang ada terlebih dahulu.");
    }
    coa.setCoaLabaRugiTahunLalu(next);
  }

  private void applyTransaksiSaldoNolFromRequest(ChartOfAccount coa, UpdateCoaRequest request) {
    if (request.transaksiSaldoNol() == null) {
      return;
    }
    boolean next = request.transaksiSaldoNol();
    if (coa.getLevel() != LEVEL_LEAF) {
      if (next) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Flag Allow Negative Saldo hanya untuk leaf (level 5).");
      }
      return;
    }
    coa.setTransaksiSaldoNol(next);
  }

  private void applyRakFlagsFromRequest(ChartOfAccount coa, UpdateCoaRequest request) {
    if (request.rak() == null && request.rakKodeCabang() == null) {
      return;
    }
    boolean nextRak = request.rak() != null ? request.rak() : coa.isRak();
    String nextUnit =
        request.rakKodeCabang() != null
            ? blankToNull(request.rakKodeCabang())
            : coa.getRakKodeCabang();
    applyRak(coa, nextRak, nextUnit);
  }

  private void applyRak(ChartOfAccount coa, boolean nextRak, String nextUnitRaw) {
    if (coa.getLevel() != LEVEL_LEAF) {
      if (nextRak) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Flag RAK hanya untuk leaf (level 5).");
      }
      return;
    }
    if (!nextRak) {
      coa.setRak(false);
      coa.setRakKodeCabang(null);
      return;
    }
    if (coa.isKhasanah()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Akun Khasanah tidak dapat dicentang RAK.");
    }
    String sisi = coa.getKode() == null || coa.getKode().isEmpty() ? "" : coa.getKode().substring(0, 1);
    if (!"1".equals(sisi) && !"2".equals(sisi)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "RAK hanya boleh di leaf kelompok aktiva (1xxxxx) atau kewajiban (2xxxxx).");
    }
    if (nextUnitRaw == null || nextUnitRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Centang RAK wajib memilih unit Pusat/Cabang.");
    }
    String unit = nextUnitRaw.trim();
    if (!unit.matches("^[0-9]{3}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode cabang RAK harus 3 digit numerik.");
    }
    if (masterCabangService != null) {
      masterCabangService.require(unit);
    }
    if (repository.existsByRakTrueAndRakKodeCabangAndKodeStartingWithAndIdNot(
        unit, sisi, coa.getId())) {
      String sisiLabel = "1".equals(sisi) ? "aktiva (1xxxxx)" : "passiva (2xxxxx)";
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Sudah ada leaf RAK "
              + sisiLabel
              + " untuk cabang "
              + unit
              + ". Hapus/ubah binding yang ada terlebih dahulu (MECE).");
    }
    coa.setRak(true);
    coa.setRakKodeCabang(unit);
  }

  /**
   * Centang Khasanah: hanya L5, singleton, MECE vs RAK / Laba Rugi / Kas Teller. Sebelum ada jurnal
   * pada leaf tercentang, pindah centang otomatis melepas leaf lama. Setelah ada jurnal, centang
   * terkunci.
   */
  private void applyKhasanah(ChartOfAccount coa, boolean next) {
    if (coa.getLevel() != LEVEL_LEAF) {
      if (next) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Flag Khasanah hanya untuk leaf (level 5).");
      }
      return;
    }
    if (coa.isKhasanah() == next) {
      return;
    }
    if (coa.isKhasanah() && leafHasJurnal(coa.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KHASANAH_TERKUNCI_JURNAL);
    }
    if (!next) {
      coa.setKhasanah(false);
      return;
    }
    if (coa.isRak()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Akun RAK tidak dapat dicentang Khasanah.");
    }
    if (coa.isCoaLabaRugi()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun Laba / Rugi Tahun Berjalan tidak dapat dicentang Khasanah.");
    }
    if (coa.isCoaLabaRugiTahunLalu()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Akun Laba / Rugi Tahun Lalu tidak dapat dicentang Khasanah.");
    }
    if (isAssignedKasTeller(coa.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Leaf yang sudah dipakai sebagai Kas Teller tidak dapat dicentang Khasanah.");
    }
    Optional<ChartOfAccount> current = repository.findFirstByKhasanahTrue();
    if (current.isPresent() && !Objects.equals(current.get().getId(), coa.getId())) {
      ChartOfAccount previous = current.get();
      if (leafHasJurnal(previous.getId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KHASANAH_TERKUNCI_JURNAL);
      }
      previous.setKhasanah(false);
      previous.touchUpdatedAt();
      repository.saveAndFlush(previous);
    }
    coa.setKhasanah(true);
  }

  private boolean leafHasJurnal(Long coaId) {
    if (coaId == null || journalLineRepository == null) {
      return false;
    }
    return journalLineRepository.existsByCoaId(coaId);
  }

  private boolean isAssignedKasTeller(Long coaId) {
    if (coaId == null || masterTransaksiCoaMapRepository == null) {
      return false;
    }
    for (MasterTransaksiCoaMap row :
        masterTransaksiCoaMapRepository.findByMappingCode(MasterTransaksiMappingCodes.KAS_TELLER)) {
      if (Objects.equals(row.getCoaDebitId(), coaId) || Objects.equals(row.getCoaCreditId(), coaId)) {
        return true;
      }
    }
    return false;
  }

  private void assertNotLabaRugiExcluded(ChartOfAccount coa, String label) {
    if (coa.isCoaLabaRugi()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA "
              + label
              + " adalah akun Laba / Rugi Tahun Berjalan dan tidak dapat dipilih di transaksi.");
    }
    if (coa.isCoaLabaRugiTahunLalu()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA "
              + label
              + " adalah akun Laba / Rugi Tahun Lalu dan tidak dapat dipilih di transaksi.");
    }
  }

  private static boolean isLabaRugiExcluded(CoaNodeResponse n) {
    return n.coaLabaRugi() || n.coaLabaRugiTahunLalu();
  }

  private static boolean isExcludedFromTransaksiPicker(CoaNodeResponse n) {
    return isLabaRugiExcluded(n) || n.khasanah();
  }

  private void assertNotKhasanah(ChartOfAccount coa) {
    if (coa != null && coa.isKhasanah()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_KHASANAH_HANYA_KAS_KASANAH);
    }
  }

  private boolean anyDescendantUsed(Long parentId) {
    Queue<Long> queue = new ArrayDeque<>();
    queue.add(parentId);
    while (!queue.isEmpty()) {
      Long pid = queue.poll();
      for (ChartOfAccount child : repository.findByParentIdOrderByKodeAsc(pid)) {
        if (child.isUsedFlag()) {
          return true;
        }
        queue.add(child.getId());
      }
    }
    return false;
  }

  private void cascadeAmortisasi(ChartOfAccount parent, boolean value) {
    Queue<Long> queue = new ArrayDeque<>();
    queue.add(parent.getId());
    while (!queue.isEmpty()) {
      Long pid = queue.poll();
      for (ChartOfAccount child : repository.findByParentIdOrderByKodeAsc(pid)) {
        if (child.isAmortisasi() != value) {
          child.setAmortisasi(value);
          child.touchUpdatedAt();
          repository.save(child);
        }
        queue.add(child.getId());
      }
    }
  }

  private String nextAvailableKode(ChartOfAccount parent) {
    short childLevel = (short) (parent.getLevel() + 1);
    List<String> candidates = buildCandidateKodes(parent.getKode(), parent.getLevel());
    for (String kode : candidates) {
      if (!repository.existsByKode(kode)) {
        return kode;
      }
    }
    if (childLevel == LEVEL_LEAF) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor anak 01–99 pada induk ini sudah penuh.");
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST, "Slot anak pada induk ini sudah penuh.");
  }

  /**
   * Pola kode anak dari parent (blueprint §5.10 A):
   * L1 X00000 → L2 XX0000 (digit2 = 1..9)
   * L2 XX0000 → L3 XXX000 (digit3 = 1..9)
   * L3 XXX000 → L4 XXXX00 (digit4 = 1..9)
   * L4 XXXX00 → L5 XXXXYY (YY = 01..99)
   */
  static List<String> buildCandidateKodes(String parentKode, short parentLevel) {
    List<String> out = new ArrayList<>();
    if (parentLevel == 1) {
      char d0 = parentKode.charAt(0);
      for (int d = 1; d <= 9; d++) {
        out.add("" + d0 + d + "0000");
      }
    } else if (parentLevel == 2) {
      String prefix = parentKode.substring(0, 2);
      for (int d = 1; d <= 9; d++) {
        out.add(prefix + d + "000");
      }
    } else if (parentLevel == 3) {
      String prefix = parentKode.substring(0, 3);
      for (int d = 1; d <= 9; d++) {
        out.add(prefix + d + "00");
      }
    } else if (parentLevel == 4) {
      String prefix = parentKode.substring(0, 4);
      for (int yy = 1; yy <= 99; yy++) {
        out.add(prefix + String.format("%02d", yy));
      }
    }
    return out;
  }

  private void validateKodeFormat(String kode) {
    if (kode == null || !kode.matches("^[0-9]{6}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode COA harus 6 digit angka.");
    }
  }

  private void validateKodeUnderParent(ChartOfAccount parent, String kode) {
    List<String> allowed = buildCandidateKodes(parent.getKode(), parent.getLevel());
    if (!allowed.contains(kode)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Buat akun induk terlebih dahulu secara berurutan. Kode anak tidak sesuai pola di bawah "
              + parent.getKode()
              + ".");
    }
  }

  private ChartOfAccount requireCoa(Long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COA tidak ditemukan."));
  }

  private String blankToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.trim();
  }

  private CoaNodeResponse toResponse(ChartOfAccount c) {
    Long parentId = c.getParent() == null ? null : c.getParent().getId();
    return new CoaNodeResponse(
        c.getId(),
        c.getKode(),
        c.getNama(),
        c.getKeterangan(),
        c.getLevel(),
        parentId,
        c.isRootLocked(),
        c.isAmortisasi(),
        c.isCoaLabaRugi(),
        c.isCoaLabaRugiTahunLalu(),
        c.isTransaksiSaldoNol(),
        c.isRak(),
        c.getRakKodeCabang(),
        c.isKhasanah(),
        c.isKhasanah() && leafHasJurnal(c.getId()),
        c.isUsedFlag(),
        c.isAktif());
  }
}
