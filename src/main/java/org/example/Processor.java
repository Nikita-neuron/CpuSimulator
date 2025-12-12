package org.example;

public class Processor {
    // Команды
    public static final int CMD_LOAD  = 0x1;
    public static final int CMD_LOADI = 0x2;
    public static final int CMD_ADD   = 0x3;
    public static final int CMD_ADDI  = 0x4;
    public static final int CMD_SUB   = 0x5;
    public static final int CMD_SUBI  = 0x6;
    public static final int CMD_JMP   = 0x7;
    public static final int CMD_JEQ   = 0x8;
    public static final int CMD_JNE   = 0x9;
    public static final int CMD_JGT   = 0xA;
    public static final int CMD_JLT   = 0xB;
    public static final int CMD_JGE   = 0xC;
    public static final int CMD_JLE   = 0xD;
    public static final int CMD_STOP = 0xE;

    private int[] reg = new int[16];
    private int[] cmem = new int[1024];
    private int[] dmem = new int[1024];
    private int pc = 0;
    private int cmd = 0;

    // Формат команды:
    // 31-28: cmdType
    // 27-12: literal
    // 11-8: dest
    // 7-4: op1
    // 3-0: op2

    /**
     * Конструктор
     * @param cmemSrc - Память команд
     * @param dmemSrc - Память данных
     */
    public Processor(int[] cmemSrc, int[] dmemSrc) {
        System.arraycopy(cmemSrc, 0, cmem, 0, cmemSrc.length);
        System.arraycopy(dmemSrc, 0, dmem, 0, dmemSrc.length);
    }

    /**
     * Метод запускает алгоритм процессора
     */
    public void run() {
        boolean runFlag = true;
        while (runFlag) {
            cmd = cmem[pc];
            int cmdType = getCmdType(cmd);
            int op1;
            int op2;
            boolean conditional;
            switch (cmdType) {
                case CMD_LOAD:
                    // Команда загрузки значения в регистр
                    execLoad(cmd);
                    break;
                case CMD_LOADI:
                    // Команда загрузки константы в регистр
                    execLoadI(cmd);
                    break;
                case CMD_ADD:
                    // Команда сложения
                    execAdd(cmd);
                    break;
                case CMD_ADDI:
                    // Команда сложения с константой
                    execAddI(cmd);
                    break;
                case CMD_SUB:
                    // Команда вычитания
                    execSub(cmd);
                    break;
                case CMD_SUBI:
                    // Команда вычитания константы
                    execSubI(cmd);
                    break;
                case CMD_JMP:
                    // Команда безусловного перехода
                    execJmp(cmd);
                    break;
                case CMD_JEQ:
                    // Команда условного перехода при равенстве значений
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] == reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_JNE:
                    // Команда условного перехода при неравенстве значений
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] != reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_JGT:
                    // Команда условного перехода если op1 больше op2
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] > reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_JLT:
                    // Команда условного перехода если op1 меньше op2
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] <  reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_JGE:
                    // Команда условного перехода если op1 больше или равно op2
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] >= reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_JLE:
                    // Команда условного перехода если op1 меньше или равно op2
                    op1 = getOp1(cmd);
                    op2 = getOp2(cmd);
                    conditional = reg[op1] <= reg[op2];
                    execBranch(cmd, conditional);
                    break;
                case CMD_STOP:
                    // Команда остановки
                    runFlag = false;
                    break;
                default:
                    runFlag = false;
                    break;
            }
        }
        printRegs();
    }

    /**
     * Метод получает тип команды
     * @param cmd - Команда
     * @return Тип команды
     */
    private int getCmdType(int cmd) {
        return (cmd >> 28) & 0xF;
    }

    /**
     * Метод получает литерал (непосредственное значение)
     * @param cmd - Команда
     * @return Литерал
     */
    private int getLiteral(int cmd) {
        return (cmd >> 12) & 0xFFFF;
    }

    /**
     * Метод получает номер регистра для записи результата
     * @param cmd - Команда
     * @return Регистр результата
     */
    private int getDest(int cmd) {
        return (cmd >> 8) & 0xF;
    }

    /**
     * Метод получает номер регистра первого операнда
     * @param cmd - Команда
     * @return Регистр первого операнда
     */
    private int getOp1(int cmd) {
        return (cmd >> 4) & 0xF;
    }

    /**
     * Метод получает номер регистра второго операнда
     * @param cmd - Команда
     * @return Регистр второго операнда
     */
    private int getOp2(int cmd) {
        return cmd & 0xF;
    }

    /**
     * Команда LOADI загружает константу literal в регистр
     * @param cmd - Команда
     */
    private void execLoadI(int cmd) {
        int dest = getDest(cmd);
        int literal = getLiteral(cmd);
        reg[dest] = literal;
        pc = pc + 1;
    }

    /**
     * Команда LOAD загружает в регистр dest значение dmem по адресу как сумма значений регистров по op1 и op2
     * @param cmd - Команда
     */
    private void execLoad(int cmd) {
        int op1 = getOp1(cmd);
        int op2 = getOp2(cmd);
        int dest = getDest(cmd);
        // Адрес значения берем как сумму регистров
        int addr = reg[op1] + reg[op2];
        reg[dest] = dmem[addr];
        pc = pc + 1;
    }

    /**
     * Команда ADD суммирует значения регистров по операндам и записывает в регистр по dest
     * @param cmd - Команда
     */
    private void execAdd(int cmd) {
        int op1 = getOp1(cmd);
        int op2 = getOp2(cmd);
        int dest = getDest(cmd);
        reg[dest] = reg[op1] + reg[op2];
        pc = pc + 1;
    }

    /**
     * Команда ADDI суммирует значение с регистром по op1 с константой literal и записывает в регистр dest
     * @param cmd - Команда
     */
    private void execAddI(int cmd) {
        int op1 = getOp1(cmd);
        int literal = getLiteral(cmd);
        int dest = getDest(cmd);
        reg[dest] = reg[op1] + literal;
        pc = pc + 1;
    }

    /**
     * Команда SUB вычитает из значения регистра по op1 значение регистра по op2 и записывает в регистр dest
     * @param cmd - Команда
     */
    private void execSub(int cmd) {
        int op1 = getOp1(cmd);
        int op2 = getOp2(cmd);
        int dest = getDest(cmd);
        reg[dest] = reg[op1] - reg[op2];
        pc = pc + 1;
    }

    /**
     * Команда SUBI вычитает из значения регистра по op1 константу literal и записывает результат в регистр dest
     * @param cmd - Команда
     */
    private void execSubI(int cmd) {
        int op1 = getOp1(cmd);
        int literal = getLiteral(cmd);
        int dest = getDest(cmd);
        reg[dest] = reg[op1] - literal;
        pc = pc + 1;
    }

    /**
     * Команда JMP безусловного перехода переводит счетчик команд на значение literal
     * @param cmd - Команда
     */
    private void execJmp(int cmd) {
        pc = getLiteral(cmd);
    }

    /**
     * Команды J** условного перехода переводят счетчик команд на значение literal при ввыполнении условия
     * @param cmd - Команда
     * @param condition - Условия
     */
    private void execBranch(int cmd, boolean condition) {
        if (condition) {
            pc = getLiteral(cmd);
        }
        else pc = pc + 1;
    }

    /**
     * Метод печатает значения команды
     * @param cmd - Команда
     */
    public void printCommand(int cmd) {
        int cmdType = getCmdType(cmd);
        int literal = getLiteral(cmd);
        int dest = getDest(cmd);
        int op1 = getOp1(cmd);
        int op2 = getOp2(cmd);

        System.out.println(Integer.toBinaryString(cmd));
        System.out.printf("cmdType: %s, literal: %s, dest: %s, op1: %s, op2: %s",
                cmdType, literal, dest, op1, op2);
    }

    /**
     * Метод печатает регистры и данные
     */
    public void printRegs() {
        System.out.println("\n==== REGISTERS ====");
        for (int i = 0; i < reg.length; i++)
            System.out.printf("R%-2d = %s (%s)\n", i, reg[i], Integer.toBinaryString(reg[i]));

        System.out.println("\n==== DATA MEMORY ====");
        for (int i = 0; i < dmem.length; i++)
            if (dmem[i] != 0)
                System.out.printf("[%03d] = %s (%s)\n", i, dmem[i], Integer.toBinaryString(dmem[i]));
    }
}
