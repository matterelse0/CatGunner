package android.content;

/** Шим SharedPreferences: сохранение в properties-файл в домашней папке. */
public interface SharedPreferences {

    Editor edit();

    String getString(String key, String defValue);

    interface Editor {
        Editor putString(String key, String value);

        Editor remove(String key);

        void apply();
    }
}
