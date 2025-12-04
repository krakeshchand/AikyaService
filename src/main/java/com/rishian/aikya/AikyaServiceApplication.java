package com.rishian.aikya;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling
public class AikyaServiceApplication extends SpringBootServletInitializer {

	private static final Logger log = LoggerFactory.getLogger(AikyaServiceApplication.class);
	private ApplicationContext applicationContext;

	public AikyaServiceApplication(ApplicationContext applicationContext) {
			this.applicationContext = applicationContext;
		}

	public static void main(String[] args) {
		SpringApplication.run(AikyaServiceApplication.class, args);
	}

	@Override
	protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
		return builder.sources(AikyaServiceApplication.class);
	}

}
