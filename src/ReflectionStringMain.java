import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ReflectionStringMain {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // 1) Строковий літерал
        String literal = "HELLO";
        System.out.println("=== ЛІТЕРАЛ ===");
        System.out.println("До  : \"" + literal + "\"");
        System.out.print("Нове значення: ");
        String newLiteralValue = sc.nextLine();

        try {
            mutateString(literal, newLiteralValue);
            System.out.println("Після: \"" + literal + "\"");
        } catch (Exception e) {
            System.out.println("Помилка рефлексії: " + e);
        }

        // 2) Рядок з клавіатури
        System.out.println("\n=== ВВЕДЕННЯ З КЛАВІАТУРИ ===");
        System.out.print("Введи рядок: ");
        String input = sc.nextLine();
        System.out.println("До  : \"" + input + "\"");
        System.out.print("Нове значення: ");
        String newInputValue = sc.nextLine();

        try {
            mutateString(input, newInputValue);
            System.out.println("Після: \"" + input + "\"");
        } catch (Exception e) {
            System.out.println("Помилка рефлексії: " + e);
        }
    }

    private static void mutateString(String target, String newValue) throws Exception {
        Field valueField = String.class.getDeclaredField("value");
        valueField.setAccessible(true);

        Object storage = valueField.get(target);

        if (storage instanceof char[]) {
            // Старий формат: char[]
            valueField.set(target, newValue.toCharArray());
            return;
        }

        if (storage instanceof byte[]) {
            // Сучасний формат: byte[] + coder (Compact Strings)
            Field coderField = null;
            try {
                coderField = String.class.getDeclaredField("coder");
                coderField.setAccessible(true);
            } catch (NoSuchFieldException ignored) {
            }

            byte coder = 1; // 0=LATIN1, 1=UTF16 (звично в JDK)
            byte[] bytes;

            if (isLatin1(newValue)) {
                bytes = newValue.getBytes(StandardCharsets.ISO_8859_1);
                coder = 0;
            } else {
                // UTF-16BE без BOM
                bytes = newValue.getBytes(StandardCharsets.UTF_16BE);
                coder = 1;
            }

            valueField.set(target, bytes);
            if (coderField != null) {
                coderField.setByte(target, coder);
            }
            return;
        }

        throw new IllegalStateException("Невідомий тип поля String.value: " + storage.getClass());
    }

    private static boolean isLatin1(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 255) return false;
        }
        return true;
    }
}
