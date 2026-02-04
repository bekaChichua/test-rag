package ge.homespot.lib.testrag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;

import java.util.Scanner;

@SpringBootApplication
public class TestRagApplication {

    public static void main(String[] args) {
        SpringApplication.run(TestRagApplication.class, args);
    }



//    @Bean
//    CommandLineRunner runner(
//            RagService ragService,
//            @Value("classpath:merged.output.pdf")
//            Resource resource
//    ) {
//        return args -> ragService.loadPdfs(resource);
//    }

    @Bean
    CommandLineRunner runner(RagService ragService, @Value("classpath:merged.output.pdf") Resource pdf) {
        return args -> {
            Scanner scanner = new Scanner(System.in);
            System.out.println("\n=================================");
            System.out.println("   RAG STREAMING CHAT (v2.0)   ");
            System.out.println("=================================\n");

            while (true) {
                System.out.print("\nYou: ");
                String input = scanner.nextLine();

                if ("exit".equalsIgnoreCase(input)) break;

                System.out.print("Bot: ");

                ragService.chat(input)
                        .doOnNext(System.out::print)
                        .blockLast();
                System.out.println();
            }
        };
    }


}
