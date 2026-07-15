package demo.dms.storage;

import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * FTP 版儲存實作：每次操作建立連線（demo 規模足夠；量大時再導入連線池）。
 * 以 dms.storage.type=ftp 啟用。
 */
@Service
@ConditionalOnProperty(name = "dms.storage.type", havingValue = "ftp")
public class FtpStorageService implements StorageService {

    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String baseDir;

    public FtpStorageService(@Value("${dms.storage.ftp.host}") String host,
                             @Value("${dms.storage.ftp.port}") int port,
                             @Value("${dms.storage.ftp.username}") String username,
                             @Value("${dms.storage.ftp.password}") String password,
                             @Value("${dms.storage.ftp.base-dir}") String baseDir) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.baseDir = baseDir.endsWith("/") ? baseDir.substring(0, baseDir.length() - 1) : baseDir;
    }

    private FTPClient connect() throws IOException {
        FTPClient ftp = new FTPClient();
        ftp.connect(host, port);
        if (!ftp.login(username, password)) {
            ftp.disconnect();
            throw new IOException("FTP login failed: " + host);
        }
        ftp.enterLocalPassiveMode();
        ftp.setFileType(FTP.BINARY_FILE_TYPE);
        return ftp;
    }

    private static void close(FTPClient ftp) {
        try {
            if (ftp.isConnected()) {
                ftp.logout();
                ftp.disconnect();
            }
        } catch (IOException ignored) {
        }
    }

    private String fullPath(String path) {
        return baseDir + "/" + path;
    }

    private static void ensureDirs(FTPClient ftp, String dirPath) throws IOException {
        StringBuilder built = new StringBuilder();
        for (String part : dirPath.split("/")) {
            if (part.isEmpty()) continue;
            built.append("/").append(part);
            ftp.makeDirectory(built.toString());
        }
    }

    @Override
    public void store(String path, InputStream in) throws IOException {
        FTPClient ftp = connect();
        try {
            String full = fullPath(path);
            ensureDirs(ftp, full.substring(0, full.lastIndexOf('/')));
            if (!ftp.storeFile(full, in)) {
                throw new IOException("FTP store failed: " + full + " (" + ftp.getReplyString() + ")");
            }
        } finally {
            close(ftp);
        }
    }

    @Override
    public InputStream read(String path) throws IOException {
        FTPClient ftp = connect();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ftp.retrieveFile(fullPath(path), out)) {
                throw new IOException("FTP read failed: " + fullPath(path) + " (" + ftp.getReplyString() + ")");
            }
            return new ByteArrayInputStream(out.toByteArray());
        } finally {
            close(ftp);
        }
    }

    @Override
    public void delete(String path) throws IOException {
        FTPClient ftp = connect();
        try {
            ftp.deleteFile(fullPath(path));
        } finally {
            close(ftp);
        }
    }
}
