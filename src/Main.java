import java.io.*;
import java.net.URL;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

class ParallelImageDownloader {
    // Папка для сохранения изображений
    private static final String DOWNLOAD_FOLDER = "images/";
    // Список загруженных файлов
    private static List<String> downloadedImages = new ArrayList<>();
    // Максимальное количество одновременных загрузок
    private static final int MAX_THREADS = 3;

    public static void main(String[] args) {
        createDownloadFolder();

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n=== Загрузчик изображений ===");
            System.out.println("1 - Скачать изображение по ссылке");
            System.out.println("2 - Скачать изображения из файла (тестовый файл в корне проекта)");
            System.out.println("3 - Открыть плеер для музыки");
            System.out.println("4 - Выйти");
            System.out.print("Выберите: ");

            try {
                int choice = scanner.nextInt();
                scanner.nextLine();

                switch (choice) {
                    case 1:
                        downloadSingleImage(scanner);
                        break;
                    case 2:
                        System.out.print("Введите путь к файлу: ");
                        String filePath = scanner.nextLine().replace("\"", "");
                        downloadFromFileParallel(filePath);
                        break;
                    case 3:
                        openPlayer();
                        break;
                    case 4:
                        System.out.println("Выход...");
                        scanner.close();
                        return;
                    default:
                        System.out.println("Неверный выбор! Введите число от 1 до 4.");
                }
            } catch (Exception e) {
                System.out.println("Ошибка ввода! Введите число от 1 до 4.");
                scanner.nextLine(); // очистка неверного ввода
            }
        }
    }

    // Ввод и загрузка нескольких изображений через консоль
    public static void downloadSingleImage(Scanner scanner) {
        System.out.println("Введите ссылки на изображения (до 3 штук, пустая строка для завершения):");
        List<String> links = new ArrayList<>();

        for (int i = 0; i < 3; i++) {
            System.out.print("Ссылка " + (i + 1) + ": ");
            String link = scanner.nextLine().trim();

            if (link.isEmpty()) {
                break;
            }

            if (isValidImageUrl(link)) {
                links.add(link);
            } else {
                System.out.println("Неверная ссылка на изображение! Пропускаем...");
                i--; // не засчитываем эту попытку
            }
        }

        if (!links.isEmpty()) {
            downloadImagesParallel(links);
        } else {
            System.out.println("Нет ссылок для скачивания!");
        }
    }

    // Проверка корректности URL изображения
    public static boolean isValidImageUrl(String url) {
        return url.matches("^https?://.*\\.(jpg|jpeg|png|gif|bmp|webp)$");
    }

    // Создание папки для загрузок если отсутствует
    public static void createDownloadFolder() {
        File folder = new File(DOWNLOAD_FOLDER);
        if (!folder.exists()) {
            folder.mkdirs();
            System.out.println("Создана папка: " + DOWNLOAD_FOLDER);
        }
    }

    // Параллельная загрузка изображений из файла
    public static void downloadFromFileParallel(String filePath) {
        List<String> links = readLinksFromFile(filePath);
        if (links == null || links.isEmpty()) {
            System.out.println("Нет ссылок для скачивания!");
            return;
        }

        System.out.println("Начинаем параллельное скачивание " + links.size() + " изображений...");

        downloadImagesParallel(links);
    }

    // Чтение ссылок из текстового файла
    public static List<String> readLinksFromFile(String filePath) {
        List<String> links = new ArrayList<>();
        try {
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            String line;
            while ((line = reader.readLine()) != null) {
                String cleanedLine = line.trim();
                if (!cleanedLine.isEmpty() && isValidImageUrl(cleanedLine)) {
                    links.add(cleanedLine);
                }
            }
            reader.close();
            System.out.println("Найдено изображений: " + links.size());
            return links;
        } catch (IOException e) {
            System.out.println("Ошибка чтения файла: " + e.getMessage());
            return null;
        }
    }

    // Параллельная загрузка списка изображений
    public static void downloadImagesParallel(List<String> links) {
        ExecutorService executor = Executors.newFixedThreadPool(MAX_THREADS);

        for (String link : links) {
            executor.execute(() -> downloadImage(link));
        }

        executor.shutdown();

        try {
            boolean finished = executor.awaitTermination(10, TimeUnit.MINUTES);
            if (finished) {
                System.out.println("Все загрузки завершены!");
            } else {
                System.out.println("Таймаут! Не все загрузки завершены.");
            }
        } catch (InterruptedException e) {
            System.out.println("Загрузка прервана: " + e.getMessage());
        }
    }

    // Загрузка одного изображения по URL
    public static void downloadImage(String imageUrl) {
        try {
            // Извлечение имени файла из URL
            String fileName = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
            String filePath = DOWNLOAD_FOLDER + fileName;

            System.out.println("Скачиваем: " + fileName);

            URL url = new URL(imageUrl);
            ReadableByteChannel channel = Channels.newChannel(url.openStream());
            FileOutputStream stream = new FileOutputStream(filePath);
            stream.getChannel().transferFrom(channel, 0, Long.MAX_VALUE);
            stream.close();

            synchronized (downloadedImages) {
                downloadedImages.add(filePath);
            }

            System.out.println("Успешно: " + fileName);

        } catch (IOException e) {
            System.out.println("Ошибка скачивания: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Ошибка обработки ссылки: " + e.getMessage());
        }
    }

    // Открытие системного плеера
    public static void openPlayer() {
        System.out.println("Открываем музыкальный плеер...");

        try {
            // Открытие стандартного плеера системы
            Process process = Runtime.getRuntime().exec("cmd /c start wmplayer");
            System.out.println("Плеер открыт!");
        } catch (IOException e) {
            System.out.println("Ошибка открытия плеера: " + e.getMessage());
        }
    }
}