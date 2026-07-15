package demo.dms.storage;

import java.io.IOException;
import java.io.InputStream;

/**
 * 檔案本體儲存抽象層。路徑約定：{docId}/v{versionNo}_{filename}（相對路徑，不含開頭斜線）。
 */
public interface StorageService {

    void store(String path, InputStream in) throws IOException;

    InputStream read(String path) throws IOException;

    void delete(String path) throws IOException;
}
