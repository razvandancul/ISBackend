package com.is.backend;

import com.is.backend.console.AdminConsole;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		var context = SpringApplication.run(BackendApplication.class, args);

		context.getBean(AdminConsole.class).start();
	}

}
