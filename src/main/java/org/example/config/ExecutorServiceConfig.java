package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class ExecutorServiceConfig {

    @Bean(name = "jobExecutor")
    public ExecutorService jobExecutor() {
        // Creates a thread pool that creates new threads as needed, but will reuse previously
        // constructed threads when they are available.
        return Executors.newCachedThreadPool();
    }
}
