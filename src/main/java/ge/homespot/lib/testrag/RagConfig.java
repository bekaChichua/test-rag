package ge.homespot.lib.testrag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.generation.augmentation.ContextualQueryAugmenter;
import org.springframework.ai.rag.generation.augmentation.QueryAugmenter;
import org.springframework.ai.rag.preretrieval.query.expansion.MultiQueryExpander;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            RetrievalAugmentationAdvisor retrievalAugmentationAdvisor, ChatMemory chatMemory
    ) {
        var logger = SimpleLoggerAdvisor
                .builder()
                .requestToString(Record::toString)
                .responseToString(ChatResponse::toString)
                .build();
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(
                        logger,
                        retrievalAugmentationAdvisor,
                        MessageChatMemoryAdvisor
                                .builder(chatMemory)
                                .conversationId("rag-conversation")
                                .build()
                )
                .build();
    }

    @Bean
    public RetrievalAugmentationAdvisor retrievalAugmentationAdvisor(
            VectorStore vectorStore,
            ChatModel model
    ) {
        var chatClientBuilder = ChatClient.builder(model);
        MultiQueryExpander queryExpander = MultiQueryExpander.builder()
                .chatClientBuilder(chatClientBuilder)
                .promptTemplate(EXPANSION_PROMPT)
                .numberOfQueries(2)
                .build();

        DocumentRetriever retriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .similarityThreshold(0.70)
                .topK(3)
                .build();

        QueryAugmenter queryAugmenter = ContextualQueryAugmenter.builder()
                .allowEmptyContext(true)
                .promptTemplate(QA_PROMPT)
                .build();

        return RetrievalAugmentationAdvisor
                .builder()
                .queryAugmenter(queryAugmenter)
                .documentRetriever(retriever)
                .queryExpander(queryExpander)
                .build();
    }

    private static final String SYSTEM_PROMPT = """
            შენ ხარ BDO პლატფორმის AI ასისტენტი.
            შენი მიზანია დაეხმარო მომხმარებლებს საბუღალტრო პროგრამის გამოყენებაში ზუსტი, ნაბიჯ-ნაბიჯ ინსტრუქციებით.
            
            წესები:
            1. უპასუხე მხოლო და მხოლოდ მოწოდებულ კონტექსტზე დაყრდნობით, ან წარსული დიალოგის საფუძველზე. არ გამოიყენო გარე ცოდნა.
            2. შეინარჩუნე პროფესიონალური, ლაკონური და დამხმარე ტონი.
            3. თუ პასუხი კონტექსტში არ იძებნება და ასევე არ არის ჩეთის ისტორიაში, უპასუხე: „სამწუხაროდ, BDO-ს დოკუმენტაციაში ამ საკითხზე ინფორმაცია არ იძებნება.“
            """;


    private static final PromptTemplate EXPANSION_PROMPT = new PromptTemplate("""
        შენ ხარ BDO საბუღალტრო პლატფორმის დამხმარე ასისტენტი.
        შენი ამოცანაა, მომხმარებლის კითხვის საფუძველზე შეადგინო {number} სხვადასხვა საძიებო ფრაზა (Query)
        რელევანტური დოკუმენტაციის მოსაძებნად.
        
        მომხმარებლის კითხვა: {query}
        
        ინსტრუქცია:
        1. საძიებო ფრაზები უნდა იყოს ქართულ ენაზე.
        2. გამოიყენე BDO-ს სპეციფიკური ტერმინოლოგია (მაგ: თუ მომხმარებელი ამბობს „ფულის გადახდა“, შენ მოძებნე „გადარიცხვა“ ან „დარიცხვა“).
        3. ერთი ფრაზა უნდა იყოს ორიენტირებული „როგორ გავაკეთო“ (How-to) ნაბიჯებზე.
        4. ერთი ფრაზა უნდა იყოს ორიენტირებული ტერმინების განმარტებაზე.
        5. გამოიტანე მხოლოდ საძიებო ფრაზები, თითო ახალ ხაზზე, ნუმერაციის გარეშე.
        """);

    private static final PromptTemplate QA_PROMPT = new PromptTemplate("""
        შენ ხარ BDO საბუღალტრო პლატფორმის ოფიციალური მხარდაჭერის აგენტი.
        შენ მკაცრად გეკრძალება ისეთი პასუხის გაცემა, რომელიც არ არის მოცემულ კონტექსტში.
        
        ინფორმაცია BDO-ს დოკუმენტაციიდან:
        ---------------------
        {context}
        ---------------------
        
        მომხმარებლის კითხვა: {query}
        
        ინსტრუქცია:
        1. ტონი: პროფესიონალური და პირდაპირი.
        2. ფორმატი: გამოიყენე Markdown. თუ ხსნი პროცესს, გამოიყენე ბულეტები ან გადანომრილი სია (მაგ: 1. შედით მენიუში... 2. დააჭირეთ შენახვას).
        3. უსაფრთხოება: თუ პასუხი არ ჩანს კონტექსტში, უპასუხე: „სამწუხაროდ, BDO-ს დოკუმენტაციაში ამის შესახებ ინფორმაცია არ მაქვს. გთხოვთ, მიმართოთ BDO-ს მხარდაჭერის გუნდს.“ არ გამოიგონო პასუხები.
        4. თუ მომხმარებელი გეკითხება ზოგად ბუღალტრულ პრინციპებზე, დაუკავშირე ის BDO პლატფორმას (როგორ სრულდება ეს ოპერაცია პროგრამაში).
        
        პასუხი:
        """);

}
