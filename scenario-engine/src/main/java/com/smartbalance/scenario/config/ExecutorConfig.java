package com.smartbalance.scenario.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExecutorConfig {

  @Bean
  public ExecutorService scenarioExecutor(@Value("${app.executor.type:threadpool}") String type) {
    if ("virtual".equals(type)) {
      return Executors.newVirtualThreadPerTaskExecutor();
    }
    return new ThreadPoolExecutor(4, 8, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(100));
  }
}
