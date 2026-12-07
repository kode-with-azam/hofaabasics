package com.hofaabasics.storefront;

import org.springframework.boot.SpringApplication;

public class TestStorefrontServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(StorefrontServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
