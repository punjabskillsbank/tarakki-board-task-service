package com.tarakki.boardtask;

import com.tarakki.common.config.CorsConfig;
import com.tarakki.common.config.MapperConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({MapperConfig.class, CorsConfig.class})
@EntityScan({
		"com.tarakki.boardtask.entity",
		"com.tarakki.common.entity"
})
public class TarakkiBoardTaskServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(TarakkiBoardTaskServiceApplication.class, args);
	}

}
