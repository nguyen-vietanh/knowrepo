package com.knowrepo;

import org.springframework.boot.SpringApplication;

public class TestKnowrepoApplication {

	public static void main(String[] args) {
		SpringApplication.from(KnowrepoApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
