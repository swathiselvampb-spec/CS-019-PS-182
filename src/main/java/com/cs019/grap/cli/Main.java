package com.cs019.grap.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("Usage: java com.cs019.grap.cli.Main <command-file>");
            System.exit(1);
        }
        Path inputPath = Path.of(args[0]);
        List<String> lines = Files.readAllLines(inputPath);
        CommandProcessor processor = new CommandProcessor();
        List<String> output = processor.processLines(lines);
        output.forEach(System.out::println);
    }
}