package top.hytrix.journal;

import com.aliyun.oss.*;
import com.aliyun.oss.common.auth.Credentials;
import com.aliyun.oss.common.auth.CredentialsProvider;
import com.aliyun.oss.common.auth.DefaultCredentials;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyuncs.auth.BasicSessionCredentials;
import com.aliyuncs.auth.InstanceProfileCredentialsProvider;
import com.aliyun.oss.common.comm.SignVersion;
import com.aliyun.oss.model.ObjectMetadata;
import jakarta.annotation.PreDestroy;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class PhotoController {
    private static final int LIMIT = 1024 * 1024;
    private final OSS client;
    private final String bucket;
    private final Path local;

    PhotoController(@Value("${JOURNAL_OSS_BUCKET:}") String bucket,
                    @Value("${JOURNAL_OSS_REGION:}") String region,
                    @Value("${JOURNAL_OSS_ROLE:}") String role,
                    @Value("${JOURNAL_LOCAL_PHOTOS:}") String folder,
                    @Value("${CREDENTIALS_DIRECTORY:}") String credentialsDir) throws IOException {
        this.bucket = bucket;
        local = folder.isBlank() ? null : Path.of(folder);
        if (bucket.isBlank() || region.isBlank()) {
            client = null;
            return;
        }
        var config = new ClientBuilderConfiguration();
        config.setSignatureVersion(SignVersion.V4);
        config.setMaxConnections(4);
        config.setConnectionTimeout(3000);
        config.setSocketTimeout(6000);
        config.setMaxErrorRetry(1);
        client = OSSClientBuilder.create().endpoint("https://oss-" + region + "-internal.aliyuncs.com")
                .region(region).credentialsProvider(role.isBlank() ? serviceCredentials(credentialsDir) : instanceRole(role))
                .clientConfiguration(config).build();
    }

    private static CredentialsProvider serviceCredentials(String directory) throws IOException {
        if (directory.isBlank()) throw new IOException("Missing OSS credential directory");
        var lines = Files.readAllLines(Path.of(directory, "journal-oss"));
        if (lines.size() != 2 || lines.stream().anyMatch(String::isBlank))
            throw new IOException("Invalid OSS credential file");
        return new DefaultCredentialProvider(lines.get(0).strip(), lines.get(1).strip());
    }

    // Use the ECS SDK's IMDSv2 provider, including automatic session refresh.
    private static CredentialsProvider instanceRole(String role) {
        var provider = InstanceProfileCredentialsProvider.builder().roleName(role)
                .disableIMDSv1(true).connectionTimeout(2000).readTimeout(2000).build();
        return new CredentialsProvider() {
            public synchronized Credentials getCredentials() {
                try {
                    var session = (BasicSessionCredentials) provider.getCredentials();
                    return new DefaultCredentials(session.getAccessKeyId(), session.getAccessKeySecret(),
                            session.getSessionToken());
                } catch (com.aliyuncs.exceptions.ClientException e) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
                }
            }
            public void setCredentials(Credentials credentials) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @PreDestroy void close() { if (client != null) client.shutdown(); }

    @PostMapping(value="/admin/photos", consumes=MediaType.IMAGE_JPEG_VALUE)
    synchronized Map<String,String> upload(InputStream body) throws IOException {
        byte[] data = body.readNBytes(LIMIT+1);
        if (data.length > LIMIT) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        BackgroundController.validateJpeg(data);
        String id = UUID.randomUUID().toString().replace("-", "");
        if (client != null) {
            var meta = new ObjectMetadata();
            meta.setContentType(MediaType.IMAGE_JPEG_VALUE);
            meta.setContentLength(data.length);
            client.putObject(bucket,"moments/"+id+".jpg",new ByteArrayInputStream(data),meta);
        } else if (local != null) {
            Files.createDirectories(local);
            Files.write(local.resolve(id+".jpg"),data,StandardOpenOption.CREATE_NEW);
        } else throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        return Map.of("url","/api/photos/"+id);
    }

    @GetMapping(value="/photos/{id:[a-f0-9]{32}}", produces=MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> read(@PathVariable String id) throws IOException {
        byte[] data;
        if (client != null) {
            try (var obj = client.getObject(bucket,"moments/"+id+".jpg")) {
                data = obj.getObjectContent().readNBytes(LIMIT+1);
            } catch (OSSException ex) {
                throw new ResponseStatusException("NoSuchKey".equals(ex.getErrorCode()) ?
                        HttpStatus.NOT_FOUND : HttpStatus.BAD_GATEWAY);
            }
        } else if (local != null && Files.isRegularFile(local.resolve(id+".jpg"))) {
            data = Files.readAllBytes(local.resolve(id+".jpg"));
        } else throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (data.length > LIMIT) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        return ResponseEntity.ok().header("Cache-Control","public, max-age=86400")
                .header("X-Content-Type-Options","nosniff").body(data);
    }
}
