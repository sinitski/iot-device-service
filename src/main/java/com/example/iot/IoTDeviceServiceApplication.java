package com.example.iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IoTDeviceServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(IoTDeviceServiceApplication.class, args);
    }
}
