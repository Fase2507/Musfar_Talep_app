package com.musfar.talep.service;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(name = "storage.backend", havingValue = "r2")
public class R2Deposu {

    private static final Logger log = LoggerFactory.getLogger(R2Deposu.class);

    private final S3Client istemci;
    private final String bucket;
    private final String prefix;

    public R2Deposu(@Value("${storage.r2.account-id:}") String accountId,
                    @Value("${storage.r2.bucket:}") String bucket,
                    @Value("${storage.r2.access-key-id:}") String accessKeyId,
                    @Value("${storage.r2.secret-access-key:}") String secretAccessKey,
                    @Value("${storage.r2.endpoint:}") String endpoint,
                    @Value("${storage.r2.prefix:uploads/}") String prefix) {
        List<String> eksik = new ArrayList<>();
        if (bos(bucket)) {
            eksik.add("R2_BUCKET");
        }
        if (bos(accessKeyId)) {
            eksik.add("R2_ACCESS_KEY_ID");
        }
        if (bos(secretAccessKey)) {
            eksik.add("R2_SECRET_ACCESS_KEY");
        }
        String cozulenEndpoint = bos(endpoint)
                ? (bos(accountId) ? "" : "https://" + accountId.trim() + ".r2.cloudflarestorage.com")
                : endpoint.trim();
        if (cozulenEndpoint.isEmpty()) {
            eksik.add("R2_ACCOUNT_ID veya R2_ENDPOINT");
        }
        if (!eksik.isEmpty()) {
            throw new IllegalStateException("R2 modu için eksik ortam anahtarları: " + String.join(", ", eksik));
        }
        if (!cozulenEndpoint.startsWith("https://")) {
            throw new IllegalStateException("R2_ENDPOINT yalnızca https:// ile başlayabilir");
        }
        this.bucket = bucket.trim();
        this.prefix = normalizePrefix(prefix);
        this.istemci = S3Client.builder()
                .endpointOverride(URI.create(cozulenEndpoint))
                .region(Region.of("auto"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId.trim(), secretAccessKey.trim())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .chunkedEncodingEnabled(false)
                        .build())
                .build();
    }

    public byte[] oku(String ad) {
        GetObjectRequest istek = GetObjectRequest.builder().bucket(bucket).key(anahtar(ad)).build();
        ResponseBytes<GetObjectResponse> yanit = istemci.getObject(istek, ResponseTransformer.toBytes());
        log.debug("R2 okuma: {}", anahtar(ad));
        return yanit.asByteArray();
    }

    public void yaz(String ad, byte[] icerik, String icerikTuru) {
        PutObjectRequest istek = PutObjectRequest.builder()
                .bucket(bucket)
                .key(anahtar(ad))
                .contentType(icerikTuru)
                .build();
        istemci.putObject(istek, RequestBody.fromBytes(icerik));
        log.debug("R2 yazma: {}", anahtar(ad));
    }

    public void sil(String ad) {
        DeleteObjectRequest istek = DeleteObjectRequest.builder().bucket(bucket).key(anahtar(ad)).build();
        istemci.deleteObject(istek);
        log.debug("R2 silme: {}", anahtar(ad));
    }

    @PreDestroy
    public void kapat() {
        istemci.close();
    }

    private String anahtar(String ad) {
        return prefix + ad;
    }

    private static String normalizePrefix(String deger) {
        String sonuc = deger == null ? "" : deger.trim();
        if (sonuc.isEmpty() || sonuc.endsWith("/")) {
            return sonuc;
        }
        return sonuc + "/";
    }

    private static boolean bos(String deger) {
        return deger == null || deger.isBlank();
    }
}
