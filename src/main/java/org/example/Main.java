package org.example;

import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        AssemblerParser assemblerParser = new AssemblerParser("src/main/java/org/example/sum.txt");
        assemblerParser.run();
    }

    private static int instr(int cmd, int literal, int dest, int op1, int op2) {
        return (cmd << 28)
                | ((literal & 0xFFFF) << 12)
                | ((dest   & 0x0F)   << 8)
                | ((op1    & 0x0F)   << 4)
                | ( op2    & 0x0F);
    }
}