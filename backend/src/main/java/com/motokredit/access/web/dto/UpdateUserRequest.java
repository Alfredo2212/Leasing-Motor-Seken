package com.motokredit.access.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateUserRequest(
    @NotBlank(message = "Username wajib diisi")
    @Size(max = 64, message = "Username maksimal 64 karakter")
    String username,

    @NotBlank(message = "Nama lengkap wajib diisi")
    @Size(max = 128, message = "Nama lengkap maksimal 128 karakter")
    String fullName,

    @Size(max = 100, message = "Password maksimal 100 karakter")
    String password,

    @Size(max = 32, message = "NIK maksimal 32 karakter")
    String nik,

    @Size(max = 128, message = "Email maksimal 128 karakter")
    String email,

    @Size(max = 32, message = "No. HP maksimal 32 karakter")
    String phone,

    @Size(max = 128, message = "Jabatan maksimal 128 karakter")
    String jabatan,

    @Size(max = 128, message = "Departemen maksimal 128 karakter")
    String departemen,

    @Size(max = 128, message = "Role maksimal 128 karakter")
    String roleLabel,

    @Size(max = 16, message = "Status tidak valid")
    String accountStatus,

    LocalDate accessStartAt,
    LocalDate accessEndAt,

    String notes,

    /** Null = tidak diubah. */
    Boolean aksesEdge,

    /**
     * Home cabang. Null = tidak diubah. Mengubah nilai hanya boleh oleh SA; target harus AKTIF
     * ber-nama.
     */
    @Size(max = 3, message = "Kode home cabang maksimal 3 karakter")
    String homeBranch
) {
}
