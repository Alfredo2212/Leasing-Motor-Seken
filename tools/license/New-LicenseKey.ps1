<#
.SYNOPSIS
  Buat token lisensi offline MotoKredit (berlaku tepat 1 jam) dan salin ke clipboard.

.PARAMETER NotBefore
  Awal berlaku, ISO-8601. Default: waktu sekarang, ditulis di offset +07:00.

.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\license\New-LicenseKey.ps1

.EXAMPLE
  powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\license\New-LicenseKey.ps1 -NotBefore "2026-11-05T08:00:00+07:00"
#>
[CmdletBinding()]
param(
  [string]$NotBefore
)

$ErrorActionPreference = 'Stop'

$keyPath = Join-Path $PSScriptRoot 'private.pem'
if (-not (Test-Path -LiteralPath $keyPath)) {
  [Console]::Error.WriteLine("Kunci privat tidak ditemukan: $keyPath")
  exit 1
}

$source = @'
using System;
using System.Globalization;
using System.IO;
using System.Security.Cryptography;
using System.Text;

public sealed class MotoKreditLicenseKey {
  private MotoKreditLicenseKey() {}

  public static string CreateToken(string privatePemPath, DateTimeOffset notBefore) {
    string pem = File.ReadAllText(privatePemPath);
    string label;
    byte[] der = DecodePem(pem, out label);
    RSAParameters parameters;
    if (label == "RSA PRIVATE KEY") {
      parameters = ParsePkcs1(der);
    } else if (label == "PRIVATE KEY") {
      parameters = ParsePkcs8(der);
    } else {
      throw new InvalidDataException("Format kunci privat tidak dikenali. Harap PEM PKCS#8 atau PKCS#1.");
    }
    parameters = Normalize(parameters);

    DateTimeOffset nbf = TruncateJakarta(notBefore);
    DateTimeOffset exp = nbf.AddHours(1);
    string nonce = NewNonce();
    string payload = "{\"v\":1,\"nbf\":\"" + FormatJakarta(nbf) + "\",\"exp\":\"" + FormatJakarta(exp) + "\",\"nonce\":\"" + nonce + "\"}";
    byte[] data = new UTF8Encoding(false).GetBytes(payload);

    using (RSA rsa = RSA.Create()) {
      rsa.ImportParameters(parameters);
      byte[] signature = rsa.SignData(data, HashAlgorithmName.SHA256, RSASignaturePadding.Pkcs1);
      return Base64Url(data) + "." + Base64Url(signature);
    }
  }

  private static DateTimeOffset TruncateJakarta(DateTimeOffset value) {
    DateTimeOffset jakarta = value.ToOffset(TimeSpan.FromHours(7));
    return new DateTimeOffset(jakarta.Year, jakarta.Month, jakarta.Day, jakarta.Hour, jakarta.Minute, jakarta.Second, TimeSpan.FromHours(7));
  }

  private static string FormatJakarta(DateTimeOffset value) {
    return value.ToString("yyyy-MM-dd'T'HH:mm:ss", CultureInfo.InvariantCulture) + "+07:00";
  }

  private static string NewNonce() {
    byte[] buffer = new byte[32];
    using (RandomNumberGenerator rng = RandomNumberGenerator.Create()) {
      rng.GetBytes(buffer);
    }
    return Base64Url(buffer);
  }

  private static string Base64Url(byte[] data) {
    return Convert.ToBase64String(data).TrimEnd('=').Replace('+', '-').Replace('/', '_');
  }

  private static byte[] DecodePem(string pem, out string label) {
    if (string.IsNullOrWhiteSpace(pem)) {
      throw new InvalidDataException("Kunci privat kosong.");
    }
    const string beginMark = "-----BEGIN ";
    int begin = pem.IndexOf(beginMark, StringComparison.Ordinal);
    if (begin < 0) {
      throw new InvalidDataException("Kunci privat bukan PEM.");
    }
    int labelStart = begin + beginMark.Length;
    int labelEnd = pem.IndexOf("-----", labelStart, StringComparison.Ordinal);
    if (labelEnd < 0) {
      throw new InvalidDataException("Header PEM tidak valid.");
    }
    label = pem.Substring(labelStart, labelEnd - labelStart).Trim();
    int bodyStart = labelEnd + 5;
    string endHeader = "-----END " + label + "-----";
    int end = pem.IndexOf(endHeader, bodyStart, StringComparison.Ordinal);
    if (end < 0) {
      throw new InvalidDataException("Footer PEM tidak valid.");
    }
    string body = pem.Substring(bodyStart, end - bodyStart).Replace("\r", "").Replace("\n", "").Replace(" ", "").Replace("\t", "");
    return Convert.FromBase64String(body);
  }

  private static RSAParameters ParsePkcs8(byte[] der) {
    DerReader reader = new DerReader(der);
    byte[] sequence = reader.ReadTlv(0x30);
    if (reader.Remaining != 0) {
      throw new InvalidDataException("PKCS#8 memiliki data sisa.");
    }
    DerReader inner = new DerReader(sequence);
    ExpectVersion(inner);
    inner.ReadTlv(0x30);
    byte[] privateKey = inner.ReadTlv(0x04);
    return ParsePkcs1(privateKey);
  }

  private static RSAParameters ParsePkcs1(byte[] der) {
    DerReader reader = new DerReader(der);
    byte[] sequence = reader.ReadTlv(0x30);
    if (reader.Remaining != 0) {
      throw new InvalidDataException("PKCS#1 memiliki data sisa.");
    }
    DerReader inner = new DerReader(sequence);
    ExpectVersion(inner);
    RSAParameters parameters = new RSAParameters();
    parameters.Modulus = Unsigned(inner.ReadTlv(0x02));
    parameters.Exponent = Unsigned(inner.ReadTlv(0x02));
    parameters.D = Unsigned(inner.ReadTlv(0x02));
    parameters.P = Unsigned(inner.ReadTlv(0x02));
    parameters.Q = Unsigned(inner.ReadTlv(0x02));
    parameters.DP = Unsigned(inner.ReadTlv(0x02));
    parameters.DQ = Unsigned(inner.ReadTlv(0x02));
    parameters.InverseQ = Unsigned(inner.ReadTlv(0x02));
    if (inner.Remaining != 0) {
      throw new InvalidDataException("PKCS#1 memiliki field tak dikenal.");
    }
    return parameters;
  }

  private static void ExpectVersion(DerReader reader) {
    byte[] version = Unsigned(reader.ReadTlv(0x02));
    if (version.Length != 1 || version[0] != 0) {
      throw new InvalidDataException("Versi kunci privat tidak didukung.");
    }
  }

  private static RSAParameters Normalize(RSAParameters parameters) {
    if (parameters.Modulus == null || parameters.Modulus.Length != 256) {
      throw new InvalidDataException("Kunci privat harus RSA-2048.");
    }
    parameters.D = Pad(parameters.D, 256);
    parameters.P = Pad(parameters.P, 128);
    parameters.Q = Pad(parameters.Q, 128);
    parameters.DP = Pad(parameters.DP, 128);
    parameters.DQ = Pad(parameters.DQ, 128);
    parameters.InverseQ = Pad(parameters.InverseQ, 128);
    return parameters;
  }

  private static byte[] Pad(byte[] value, int size) {
    if (value == null) {
      throw new InvalidDataException("Komponen RSA kosong.");
    }
    if (value.Length == size) {
      return value;
    }
    if (value.Length > size) {
      throw new InvalidDataException("Komponen RSA terlalu panjang.");
    }
    byte[] padded = new byte[size];
    Buffer.BlockCopy(value, 0, padded, size - value.Length, value.Length);
    return padded;
  }

  private static byte[] Unsigned(byte[] integerContent) {
    int index = 0;
    while (index < integerContent.Length - 1 && integerContent[index] == 0) {
      index++;
    }
    byte[] raw = new byte[integerContent.Length - index];
    Buffer.BlockCopy(integerContent, index, raw, 0, raw.Length);
    return raw;
  }

  private sealed class DerReader {
    private readonly byte[] buffer;
    private int position;

    public DerReader(byte[] buffer) {
      this.buffer = buffer;
    }

    public int Remaining {
      get { return buffer.Length - position; }
    }

    public byte[] ReadTlv(byte expectedTag) {
      if (position >= buffer.Length) {
        throw new InvalidDataException("DER terpotong.");
      }
      byte tag = buffer[position++];
      if (tag != expectedTag) {
        throw new InvalidDataException("Tag DER tidak sesuai.");
      }
      int length = ReadLength();
      if (length < 0 || position + length > buffer.Length) {
        throw new InvalidDataException("Panjang DER tidak valid.");
      }
      byte[] content = new byte[length];
      Buffer.BlockCopy(buffer, position, content, 0, length);
      position += length;
      return content;
    }

    private int ReadLength() {
      if (position >= buffer.Length) {
        throw new InvalidDataException("Panjang DER terpotong.");
      }
      int first = buffer[position++];
      if ((first & 0x80) == 0) {
        return first;
      }
      int count = first & 0x7F;
      if (count == 0 || count > 4) {
        throw new InvalidDataException("Panjang DER tidak valid.");
      }
      int length = 0;
      for (int i = 0; i < count; i++) {
        if (position >= buffer.Length) {
          throw new InvalidDataException("Panjang DER terpotong.");
        }
        length = (length << 8) | buffer[position++];
      }
      return length;
    }
  }
}
'@

if (-not ('MotoKreditLicenseKey' -as [type])) {
  Add-Type -TypeDefinition $source -Language CSharp
}

if ([string]::IsNullOrWhiteSpace($NotBefore)) {
  $notBeforeValue = [DateTimeOffset]::UtcNow
} else {
  $parsed = [DateTimeOffset]::MinValue
  $styles = [System.Globalization.DateTimeStyles]::RoundtripKind
  $ok = [DateTimeOffset]::TryParse(
    $NotBefore,
    [System.Globalization.CultureInfo]::InvariantCulture,
    $styles,
    [ref]$parsed
  )
  if (-not $ok) {
    [Console]::Error.WriteLine("NotBefore tidak valid. Gunakan waktu ISO-8601, contoh 2026-11-05T08:00:00+07:00.")
    exit 1
  }
  $notBeforeValue = $parsed
}

try {
  $token = [MotoKreditLicenseKey]::CreateToken($keyPath, $notBeforeValue)
} catch {
  [Console]::Error.WriteLine($_.Exception.Message)
  exit 1
}

Write-Output $token

try {
  Set-Clipboard -Value $token
} catch {
  $escaped = $token.Replace("'", "''")
  $clip = Start-Process -FilePath 'powershell.exe' -WindowStyle Hidden -Wait -PassThru -ArgumentList @(
    '-NoProfile', '-STA', '-Command', "Set-Clipboard -Value '$escaped'"
  )
  if ($null -eq $clip -or $clip.ExitCode -ne 0) {
    [Console]::Error.WriteLine("Token dibuat, tetapi gagal menyalin ke clipboard.")
    exit 1
  }
}
