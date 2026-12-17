package com.example.gestao.suporte;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DemoGestaoSuporteApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoGestaoSuporteApplication.class, args);
	}

}
