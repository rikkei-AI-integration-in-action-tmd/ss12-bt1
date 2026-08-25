package com.rikkei.mcp.transport;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TransportComparisonDemo implements CommandLineRunner {

    public static void main(String[] args) {
        SpringApplication.run(TransportComparisonDemo.class, args);
    }

    @Override
    public void run(String... args) {
        System.out.println("MCP Transport Analysis Module Initialized Successfully.");
    }
}
