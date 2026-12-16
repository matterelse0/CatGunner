package android.content;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Десктопный Context: метрики экрана + SharedPreferences,
 * который хранит прогресс игры в ~/.catforest_desktop/*.properties.
 */
public class Context {

    public static final int MODE_PRIVATE = 0;

    private final Resources resources = new Resources();

    public Resources getResources() {
        return resources;
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return FileSharedPreferences.get(name);
    }

    private static final class FileSharedPreferences implements SharedPreferences {

        private static final Map<String, FileSharedPreferences> CACHE = new HashMap<>();

        private final Properties props = new Properties();
        private final File file;

        static FileSharedPreferences get(String name) {
            synchronized (CACHE) {
                return CACHE.computeIfAbsent(name, FileSharedPreferences::new);
            }
        }

        private FileSharedPreferences(String name) {
            File dir = new File(System.getProperty("user.home"), ".catforest_desktop");
            if (!dir.exists()) dir.mkdirs();
            file = new File(dir, name + ".properties");
            if (file.exists()) {
                try (InputStream in = new FileInputStream(file)) {
                    props.load(in);
                } catch (IOException ignored) {
                }
            }
        }

        @Override
        public String getString(String key, String defValue) {
            return props.getProperty(key, defValue);
        }

        @Override
        public Editor edit() {
            return new EditorImpl();
        }

        private class EditorImpl implements Editor {

            @Override
            public Editor putString(String key, String value) {
                if (value == null) {
                    props.remove(key);
                } else {
                    props.setProperty(key, value);
                }
                return this;
            }

            @Override
            public Editor remove(String key) {
                props.remove(key);
                return this;
            }

            @Override
            public void apply() {
                try (OutputStream out = new FileOutputStream(file)) {
                    props.store(out, "Cat Forest desktop save");
                } catch (IOException ignored) {
                }
            }
        }
    }
}
