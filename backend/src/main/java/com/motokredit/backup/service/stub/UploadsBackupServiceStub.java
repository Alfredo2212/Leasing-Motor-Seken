package com.motokredit.backup.service.stub;

import com.motokredit.backup.service.UploadsBackupService;
import java.io.InputStream;
import java.io.OutputStream;
import org.springframework.stereotype.Service;

/**
 * Stub Phase 1 — belum membuat/mengembalikan zip uploads.
 *
 * @see UploadsBackupService
 */
@Service
public class UploadsBackupServiceStub implements UploadsBackupService {

  @Override
  public void zipTo(OutputStream out) {
    throw NotImplementedBackupSupport.notImplemented("backup uploads (zip)", "fase zip uploads");
  }

  @Override
  public void restoreFromZip(InputStream zip) {
    throw NotImplementedBackupSupport.notImplemented(
        "restore uploads dari zip", "fase zip uploads");
  }
}
