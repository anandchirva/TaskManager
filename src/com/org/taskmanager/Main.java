package com.org.taskmanager;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import com.org.taskmanager.ai.BreakdownStrategy;
import com.org.taskmanager.ai.LlmClient;
import com.org.taskmanager.ai.ParserFactory;
import com.org.taskmanager.ai.TaskParser;
import com.org.taskmanager.api.ApiResponse;
import com.org.taskmanager.model.TaskRequest;
import com.org.taskmanager.observer.AuditTrailListener;
import com.org.taskmanager.observer.ConsoleLogListener;
import com.org.taskmanager.query.KeywordSearchFilter;
import com.org.taskmanager.query.SortByDueDate;
import com.org.taskmanager.query.StatusFilter;
import com.org.taskmanager.query.TaskQuery;
import com.org.taskmanager.query.TaskQueryBuilder;
import com.org.taskmanager.repository.InMemoryTaskRepository;
import com.org.taskmanager.service.TaskApi;
import com.org.taskmanager.service.TaskService;
import com.org.taskmanager.store.IdempotencyStore;

public class Main {

	public static void main(String[] args) {
		// TODO Auto-generated method stub
		InMemoryTaskRepository repo = InMemoryTaskRepository.getInstance();
        IdempotencyStore idempotencyStore = IdempotencyStore.getInstance();

        String apiKey = loadApiKey();;
        LlmClient llmClient = (apiKey != null && !apiKey.isBlank()) ? LlmClient.defaultHttpClient(apiKey) : null;

        TaskParser parser = ParserFactory.createParser(llmClient);
        BreakdownStrategy breakdown = ParserFactory.createBreakdownStrategy(llmClient);

        TaskService service = new TaskService(repo, idempotencyStore, parser, breakdown);
        TaskApi api = new TaskApi(service);

        // 2. Register Observers
        ConsoleLogListener consoleListener = new ConsoleLogListener();
        AuditTrailListener auditListener = new AuditTrailListener();
        service.addListener(consoleListener);
        service.addListener(auditListener);

        System.out.println("=== 1. AI-Native Task Creation ===");
        ApiResponse r1 = api.createTaskFromText("Remind me to pay rent on the 1st of every month", "key-rent-1");
        System.out.println("Status: " + r1.getStatusCode() + " | Body: " + r1.getBody());

        System.out.println("\n=== 2. Idempotent Retry Proof ===");
        ApiResponse r1Retry = api.createTaskFromText("Remind me to pay rent on the 1st of every month", "key-rent-1");
        System.out.println("Retry Status: " + r1Retry.getStatusCode() + " | Total Tasks in Repo: " + repo.findAll().size());

        System.out.println("\n=== 3. Subtask Breakdown & Cascade Delete Proof ===");
        ApiResponse projectRes = api.createTask(
                new TaskRequest("Launch Website", "Design pages, write content and deploy server", "false", "2026-12-15", "HIGH"),
                "key-proj-1"
        );
        System.out.println("Created Parent Status: " + projectRes.getStatusCode());

        ApiResponse breakdownRes = api.breakDownTask(2, "key-breakdown-2");
        System.out.println("Breakdown Status: " + breakdownRes.getStatusCode());
        System.out.println("Repo BEFORE delete (" + repo.findAll().size() + " items): " + repo.findAll());

        api.deleteTask(2);
        System.out.println("Repo AFTER delete (" + repo.findAll().size() + " items): " + repo.findAll());

        System.out.println("\n=== 4. Filtering, Sorting & Pagination ===");
        api.createTask(new TaskRequest("Buy groceries", "Milk and bread", "false", "2026-11-30", "LOW"), null);
        TaskQuery query = new TaskQueryBuilder()
                .addFilter(new StatusFilter(false))
                .addFilter(new KeywordSearchFilter("rent"))
                .sortBy(new SortByDueDate(true))
                .page(1)
                .size(5)
                .build();
        ApiResponse listRes = api.listTasks(query);
        System.out.println("Query Status: " + listRes.getStatusCode() + " | Result: " + listRes.getBody());

        System.out.println("\n=== 5. Observer Removal Proof ===");
        System.out.println("Audit counts before removal: " + auditListener.getAllCounts());
        service.removeListener(auditListener);
        api.createTask(new TaskRequest("Call dentist", "Annual checkup", "false", null, "MEDIUM"), null);
        System.out.println("Audit counts after removal (unchanged): " + auditListener.getAllCounts());
	}

	public static String loadApiKey() {
		// TODO Auto-generated method stub
		String envKey = System.getenv("LLM_API_KEY");
        if (envKey != null && !envKey.isBlank()) {
            return envKey.trim();
        }

        Properties properties = new Properties();
        try (InputStream input = new FileInputStream("config.properties")) {
            properties.load(input);
            String fileKey = properties.getProperty("LLM_API_KEY");
            if (fileKey != null && !fileKey.isBlank()) {
                return fileKey.trim();
            }
        } catch (IOException e) {
            System.out.println("Note: config.properties not found (" + e.getMessage() + ")");
        }
        return null;
	}

}
