package com.ems.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EmsApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmsApiApplication.class, args);
        System.out.println("\n==============================================");
        System.out.println("  EMS API is running at http://localhost:8080");
        System.out.println("==============================================");
        System.out.println("  POST /api/auth/login       <- get token");
        System.out.println("  GET  /api/employees        <- list employees");
        System.out.println("  GET  /api/payroll          <- list payroll");
        System.out.println("  GET  /api/leaves           <- list leaves");
        System.out.println("==============================================\n");
    }
}
