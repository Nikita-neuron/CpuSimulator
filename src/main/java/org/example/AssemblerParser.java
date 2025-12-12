package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AssemblerParser {
    private final List<String> lines;
    private final List<Integer> data = new ArrayList<>();
    private final List<String> text = new ArrayList<>();
    private final Map<String, Integer> labels = new HashMap<>();
    private final Map<String, Integer> dataLabels = new HashMap<>();

    /**
     * Конструктор
     * @param file - Путь к файлу
     * @throws IOException - Ошибка при чтении
     */
    public AssemblerParser(String file) throws IOException {
        // Читаем файл по строчкам
        lines = Files.readAllLines(Path.of(file));
    }

    /**
     * Метод запускает алгоритм парсера
     */
    public void run() {
        // Отделяем блок с данными от блока с командами
        parse();

        // Парсим метки
        parseLabels();

        int[] cmem = parseCommands();
        int[] dmem = new int[1024];
        for (int i = 0; i < data.size(); i++) {
            dmem[i] = data.get(i);
        }

        Processor cpu = new Processor(cmem, dmem);
        cpu.run();
    }

    /**
     * Метод разделяет блоки с данными и командами в файле
     */
    private void parse() {
        boolean inData = false;
        boolean inText = false;

        // Перебираем каждую строчку
        for (String line : lines) {
            // Убираем комментарии, которые начинаются с ;
            line = line.replaceAll(";.*", "").trim();
            if (line.isEmpty()) continue;

            // Если встретилась .data то парсим данные
            if (line.equalsIgnoreCase(".data")) {
                inData = true;
                inText = false;
                continue;
            }

            // Если встретилась .text то парсим команды
            if (line.equalsIgnoreCase(".text")) {
                inText = true;
                inData = false;
                continue;
            }

            // Парсим данные
            if (inData) parseData(line);
            // Добавляем команду в массив
            if (inText) text.add(line);
        }

        if (data.size() > 1024)
            throw new RuntimeException("Переполнение памяти данных");
    }

    /**
     * Метод парсит массив
     * @param line - Строчка в файле
     */
    private void parseData(String line) {
        if (!line.contains(":")) return;

        // Получаем название массива
        String[] p = line.split(":");
        String label = p[0].trim();

        String[] nums = p[1].trim().split("\s+");

        if (nums.length < 2) {
            throw new RuntimeException("Сейчас поддерживаются только массивы");
        } else {
            // Перебираем значения и добавляем в массив
            // Первое значение это длина массива
            int arrayLen = Integer.parseInt(nums[0]);
            if (arrayLen > nums.length)
                throw new RuntimeException("Длина массива превышает количество данных");
            for (int i = 0; i <= arrayLen; i++) {
                data.add(Integer.parseInt(nums[i]));
            }
            dataLabels.put(label, arrayLen);
        }
    }

    /**
     * Метод парсит метки в тексте
     */
    private void parseLabels() {
        int pc = 0;
        for (String line : text) {
            // Если встретили метку, добавляем в отдельный map, название метки и порядок
            if (line.endsWith(":")){
                labels.put(line.replace(":", ""), pc);
            }
            else pc = pc + 1;
        }
        // Добавляем название массива как метку
        labels.putAll(dataLabels);
    }

    /**
     * Метод парсит команды и возвращает память команд
     * @return Память команд
     */
    private int[] parseCommands() {
        int[] cmem = new int[1024];
        int pc = 0;

        for (String line : text) {
            if (pc >= 1024)
                throw new RuntimeException("Переполнение памяти команд");
            if (line.endsWith(":")) continue;
            cmem[pc] = createCommand(line);
            pc = pc + 1;
        }
        return cmem;
    }

    /**
     * Метод создает команду при парсинге строчки
     * @param line - Строчка
     * @return Команда
     */
    private int createCommand(String line) {
        String[] t = line.split("\\s+|,\\s*");
        String command = t[0].toUpperCase();
        int commandCode = 0;

        switch (command) {
            case "LOAD":
                // Команда загрузки значения в регистр
                commandCode = getCmd(Processor.CMD_LOAD,  0, getReg(t[1]), getReg(t[2]), getReg(t[3]));
                break;
            case "LOADI":
                // Команда загрузки константы в регистр
                commandCode = getCmd(Processor.CMD_LOADI, getLiteral(t[2]), getReg(t[1]), 0, 0);
                break;
            case "ADD":
                // Команда сложения
                commandCode = getCmd(Processor.CMD_ADD,   0, getReg(t[1]), getReg(t[2]), getReg(t[3]));
                break;
            case "ADDI":
                // Команда сложения с константой
                commandCode = getCmd(Processor.CMD_ADDI,  getLiteral(t[3]), getReg(t[1]), getReg(t[2]), 0);
                break;
            case "SUB":
                // Команда вычитания
                commandCode = getCmd(Processor.CMD_SUB,   0, getReg(t[1]), getReg(t[2]), getReg(t[3]));
                break;
            case "SUBI":
                // Команда вычитания константы
                commandCode = getCmd(Processor.CMD_SUBI,  getLiteral(t[3]), getReg(t[1]), getReg(t[2]), 0);
                break;
            case "JMP":
                // Команда безусловного перехода
                commandCode = getCmd(Processor.CMD_JMP,   getLiteral(t[1]), 0, 0, 0);
                break;
            case "JEQ":
                // Команда условного перехода при равенстве значений
                commandCode = getCmd(Processor.CMD_JEQ,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "JNE":
                // Команда условного перехода при неравенстве значений
                commandCode = getCmd(Processor.CMD_JNE,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "JGT":
                // Команда условного перехода если op1 больше op2
                commandCode = getCmd(Processor.CMD_JGT,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "JLT":
                // Команда условного перехода если op1 меньше op2
                commandCode = getCmd(Processor.CMD_JLT,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "JGE":
                // Команда условного перехода если op1 больше или равно op2
                commandCode = getCmd(Processor.CMD_JGE,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "JLE":
                // Команда условного перехода если op1 меньше или равно op2
                commandCode = getCmd(Processor.CMD_JLE,   getLiteral(t[3]), 0, getReg(t[1]), getReg(t[2]));
                break;
            case "STOP":
                // Команда остановки
                commandCode = getCmd(Processor.CMD_STOP,  0, 0, 0, 0);
                break;
            default:
                throw new RuntimeException("Неизвестная команда: " + command);
        };
        return commandCode;
    }

    /**
     * Метод формирует команду для процессора
     * @param cmdType - Тип команды
     * @param literal - Литерал
     * @param dest - Регистр записи
     * @param op1 - Первый операнд
     * @param op2 - Второй операнд
     * @return - Команда
     */
    private int getCmd(int cmdType, int literal, int dest, int op1, int op2) {
        // Формат команды:
        // 31-28: cmdType
        // 27-12: literal
        // 11-8: dest
        // 7-4: op1
        // 3-0: op2
        return (cmdType << 28)
                | ((literal & 0xFFFF) << 12)
                | ((dest   & 0xF)   << 8)
                | ((op1    & 0xF)   << 4)
                | ( op2    & 0xF);
    }

    /**
     * Метод возвращает регистр
     * @param regName - Название регистра
     * @return Номер регистра
     */
    private int getReg(String regName) {
        // Парсим число в названии регистра после буквы R
        return Integer.parseInt(regName.substring(1));
    }

    /**
     * Метод возвращает литерал как метку по названию
     * @param literalKey - Название метки
     * @return Литерал
     */
    private int getLiteral(String literalKey) {
        // Если такая метка есть, то возвращается её значение
        if (labels.containsKey(literalKey)) return labels.get(literalKey);
        // Иначе пытаемся получить константу
        try {
            return Integer.parseInt(literalKey);
        } catch (Exception e) {
            throw new RuntimeException("Не удалось преобразовать метку в число");
        }
    }
}
